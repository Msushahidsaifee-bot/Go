package com.example.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.WebforgeAppContainer
import com.example.core.ai.AgentActionType
import com.example.core.ai.AgentToolCall
import com.example.core.ai.AiChatTurn
import com.example.core.ai.AiProviderType
import com.example.core.ai.AiProviderUiItem
import com.example.core.ai.AiStreamEvent
import com.example.core.ai.PermissionDecision
import com.example.core.ai.ProposedFileChange
import com.example.core.database.AgentActivityLogEntity
import com.example.core.database.ChatMessageEntity
import com.example.core.database.ProjectEntity
import com.example.core.datastore.WebforgeSettings
import com.example.feature.preview.PreviewConsoleEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class AgentTimelineStep(
    val id: String = UUID.randomUUID().toString(),
    val phase: String,
    val detail: String,
    val status: String // RUNNING, DONE, BLOCKED, WAITING_APPROVAL
)

data class PendingToolApproval(
    val id: String = UUID.randomUUID().toString(),
    val call: AgentToolCall,
    val reason: String
)

class AgentViewModel(
    private val container: WebforgeAppContainer
) : ViewModel() {

    val providers: StateFlow<List<AiProviderUiItem>> = container.aiProviderRepository.providersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<AgentActivityLogEntity>> = container.database.agentLogDao()
        .observeRecentLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentProjectId = MutableStateFlow<String?>(null)
    private val _messages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    val messages: StateFlow<List<ChatMessageEntity>> = _messages.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _streamingThinking = MutableStateFlow("")
    val streamingThinking: StateFlow<String> = _streamingThinking.asStateFlow()

    private val _agentPhase = MutableStateFlow("Ready")
    val agentPhase: StateFlow<String> = _agentPhase.asStateFlow()

    private val _timeline = MutableStateFlow<List<AgentTimelineStep>>(emptyList())
    val timeline: StateFlow<List<AgentTimelineStep>> = _timeline.asStateFlow()

    private val _selectedContextFiles = MutableStateFlow<Set<String>>(emptySet())
    val selectedContextFiles: StateFlow<Set<String>> = _selectedContextFiles.asStateFlow()

    private val _includePreviewErrors = MutableStateFlow(true)
    val includePreviewErrors: StateFlow<Boolean> = _includePreviewErrors.asStateFlow()

    private val _proposedChanges = MutableStateFlow<List<ProposedFileChange>>(emptyList())
    val proposedChanges: StateFlow<List<ProposedFileChange>> = _proposedChanges.asStateFlow()

    private val _pendingToolApprovals = MutableStateFlow<List<PendingToolApproval>>(emptyList())
    val pendingToolApprovals: StateFlow<List<PendingToolApproval>> = _pendingToolApprovals.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _discoveredModels = MutableStateFlow<List<String>>(emptyList())
    val discoveredModels: StateFlow<List<String>> = _discoveredModels.asStateFlow()

    private var activeJob: Job? = null
    private var conversationId: String = UUID.randomUUID().toString()
    private var chatObserveJob: Job? = null

    fun bindProject(projectId: String?) {
        if (projectId == null || projectId == _currentProjectId.value) return
        _currentProjectId.value = projectId
        _proposedChanges.value = emptyList()
        _pendingToolApprovals.value = emptyList()
        _timeline.value = emptyList()
        chatObserveJob?.cancel()
        chatObserveJob = viewModelScope.launch {
            container.database.chatDao().observeMessagesForProject(projectId).collectLatest { list ->
                _messages.value = list
            }
        }
    }

    fun toggleContextFile(relativePath: String) {
        _selectedContextFiles.update { set ->
            if (relativePath in set) set - relativePath else set + relativePath
        }
    }

    fun toggleIncludePreviewErrors() {
        _includePreviewErrors.update { !it }
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun newConversation() {
        val pid = _currentProjectId.value ?: return
        conversationId = UUID.randomUUID().toString()
        _timeline.value = emptyList()
        _proposedChanges.value = emptyList()
        _pendingToolApprovals.value = emptyList()
        viewModelScope.launch {
            container.database.chatDao().clearMessagesForProject(pid)
        }
    }

    fun stopGeneration() {
        activeJob?.cancel()
        _isStreaming.value = false
        _agentPhase.value = "Stopped"
    }

    fun sendUserPrompt(
        prompt: String,
        project: ProjectEntity?,
        activeOpenFile: EditorTabState?,
        recentConsole: List<PreviewConsoleEntry>,
        providerId: String? = null,
        onFilesApplied: () -> Unit = {}
    ) {
        if (prompt.isBlank()) return
        val pid = project?.id ?: _currentProjectId.value ?: "global"
        _errorBanner.value = null
        activeJob?.cancel()

        activeJob = viewModelScope.launch {
            val settings = container.settingsRepository.settingsFlow.first()
            if (!settings.allowNetworkAccess) {
                _errorBanner.value = "Network access is disabled in AI Agent Permissions."
                return@launch
            }
            val config = container.aiProviderRepository.getRuntimeConfig(providerId)
            if (config == null || config.apiKey.isBlank()) {
                _errorBanner.value = "No AI API key configured. Open AI Providers in Settings to connect Gemini, OpenRouter, Claude, OpenAI, or a custom endpoint."
                return@launch
            }

            container.database.chatDao().insertMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    projectId = pid,
                    role = "USER",
                    content = prompt
                )
            )

            _timeline.value = listOf(
                AgentTimelineStep(phase = "1. Understand", detail = "Analyzing request & selected context", status = "DONE"),
                AgentTimelineStep(phase = "2. Plan", detail = "Preparing implementation plan via ${config.displayName}", status = "RUNNING")
            )
            _agentPhase.value = "Understanding & Planning..."
            _isStreaming.value = true
            _streamingText.value = ""
            _streamingThinking.value = ""

            try {
                val systemPrompt = buildAgentSystemPrompt(project, activeOpenFile, recentConsole, settings)
                val historyTurns = buildSummarizedHistory(_messages.value, prompt)

                var finalText = ""
                var finalThinking = ""

                container.aiClientRouter.streamChat(
                    config = config,
                    systemPrompt = systemPrompt,
                    messages = historyTurns,
                    temperature = settings.aiTemperature,
                    deepThinking = settings.deepThinkingEnabled
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.ThinkingDelta -> {
                            _streamingThinking.update { it + event.text }
                        }
                        is AiStreamEvent.TextDelta -> {
                            _streamingText.update { it + event.text }
                        }
                        is AiStreamEvent.Completed -> {
                            finalText = event.fullText
                            finalThinking = event.thinkingText
                        }
                        is AiStreamEvent.Error -> {
                            _errorBanner.value = event.message
                        }
                    }
                }

                _isStreaming.value = false
                if (finalText.isBlank()) {
                    _agentPhase.value = "Error"
                    return@launch
                }

                // Process tool calls (Step 3 Inspect -> Step 4 Propose -> Step 5 Enforce Permissions)
                val toolCalls = container.agentToolEngine.parseToolCalls(finalText)
                val timelineSummary = StringBuilder()

                if (project != null && toolCalls.isNotEmpty()) {
                    val root = File(project.rootPath)
                    val readResults = mutableListOf<String>()

                    for (call in toolCalls) {
                        val decision = container.agentToolEngine.evaluatePermission(call.action, settings)
                        when (decision) {
                            is PermissionDecision.Denied -> {
                                _timeline.update {
                                    it + AgentTimelineStep(
                                        phase = "Permission Blocked",
                                        detail = "${call.action.label}: ${decision.reason}",
                                        status = "BLOCKED"
                                    )
                                }
                                container.agentToolEngine.logAction(pid, call.action, call.path.ifEmpty { call.query }, "DENIED", decision.reason)
                                timelineSummary.appendLine("Blocked: ${call.action.label} (${call.path})")
                            }
                            is PermissionDecision.RequiresApproval -> {
                                if (call.action.isMutating) {
                                    val proposal = container.agentToolEngine.buildProposal(root, call)
                                    _proposedChanges.update { it + proposal }
                                    _timeline.update {
                                        it + AgentTimelineStep(
                                            phase = "4. Propose Diff",
                                            detail = "${call.action.label}: ${call.path} (+${proposal.addedCount}/-${proposal.removedCount})",
                                            status = "WAITING_APPROVAL"
                                        )
                                    }
                                    timelineSummary.appendLine("Proposed diff: ${call.path}")
                                } else {
                                    _pendingToolApprovals.update {
                                        it + PendingToolApproval(call = call, reason = decision.reason)
                                    }
                                    _timeline.update {
                                        it + AgentTimelineStep(
                                            phase = "3. Inspect (Approval Needed)",
                                            detail = "${call.action.label}: ${call.path.ifEmpty { call.query }}",
                                            status = "WAITING_APPROVAL"
                                        )
                                    }
                                }
                            }
                            is PermissionDecision.Allowed -> {
                                if (!call.action.isMutating) {
                                    val resultText = container.agentToolEngine.executeReadOnlyTool(pid, root, call, recentConsole)
                                    readResults.add(resultText)
                                    _timeline.update {
                                        it + AgentTimelineStep(
                                            phase = "3. Inspect",
                                            detail = "${call.action.label}: ${call.path.ifEmpty { call.query }}",
                                            status = "DONE"
                                        )
                                    }
                                    timelineSummary.appendLine("Inspected: ${call.path.ifEmpty { call.query }}")
                                } else {
                                    val proposal = container.agentToolEngine.buildProposal(root, call)
                                    _proposedChanges.update { it + proposal }
                                    _timeline.update {
                                        it + AgentTimelineStep(
                                            phase = "4. Propose Diff",
                                            detail = "${call.action.label}: ${call.path}",
                                            status = "WAITING_APPROVAL"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // If read-only inspections ran, follow up automatically with Step 4/6 so the agent completes the loop
                    if (readResults.isNotEmpty()) {
                        _agentPhase.value = "Inspecting & Generating Fix..."
                        val followUpPrompt = "Here are the results from your requested inspection tools:\n\n" +
                            readResults.joinToString("\n\n") +
                            "\n\nNow provide your final explanation and any `<webforge_write>` proposals needed."
                        val followUpTurns = historyTurns +
                            AiChatTurn("assistant", finalText) +
                            AiChatTurn("user", followUpPrompt)
                        val followText = StringBuilder()
                        _isStreaming.value = true
                        _streamingText.value = ""
                        container.aiClientRouter.streamChat(
                            config = config,
                            systemPrompt = systemPrompt,
                            messages = followUpTurns,
                            temperature = settings.aiTemperature,
                            deepThinking = settings.deepThinkingEnabled
                        ).collect { ev ->
                            when (ev) {
                                is AiStreamEvent.TextDelta -> {
                                    followText.append(ev.text)
                                    _streamingText.value = followText.toString()
                                }
                                is AiStreamEvent.ThinkingDelta -> _streamingThinking.update { it + ev.text }
                                is AiStreamEvent.Error -> _errorBanner.value = ev.message
                                else -> {}
                            }
                        }
                        _isStreaming.value = false
                        val secondResponse = followText.toString()
                        if (secondResponse.isNotBlank()) {
                            finalText = "$finalText\n\n$secondResponse"
                            val secondCalls = container.agentToolEngine.parseToolCalls(secondResponse)
                            for (c in secondCalls.filter { it.action.isMutating }) {
                                when (val d = container.agentToolEngine.evaluatePermission(c.action, settings)) {
                                    is PermissionDecision.Denied -> {
                                        container.agentToolEngine.logAction(pid, c.action, c.path, "DENIED", d.reason)
                                    }
                                    else -> {
                                        val prop = container.agentToolEngine.buildProposal(root, c)
                                        _proposedChanges.update { it + prop }
                                        _timeline.update {
                                            it + AgentTimelineStep(
                                                phase = "4. Propose Diff",
                                                detail = "${c.action.label}: ${c.path}",
                                                status = "WAITING_APPROVAL"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                container.database.chatDao().insertMessage(
                    ChatMessageEntity(
                        id = UUID.randomUUID().toString(),
                        conversationId = conversationId,
                        projectId = pid,
                        role = "ASSISTANT",
                        content = finalText,
                        thinkingContent = finalThinking,
                        toolTimelineSummary = timelineSummary.toString().trim(),
                        modelUsed = config.model
                    )
                )
                _agentPhase.value = "Complete"
            } catch (e: CancellationException) {
                _isStreaming.value = false
                throw e
            } catch (e: Exception) {
                _isStreaming.value = false
                _errorBanner.value = e.localizedMessage ?: "Agent execution error"
                _agentPhase.value = "Error"
            }
        }
    }

    fun approvePendingReadTool(approvalId: String, project: ProjectEntity?, recentConsole: List<PreviewConsoleEntry>) {
        val approval = _pendingToolApprovals.value.firstOrNull { it.id == approvalId } ?: return
        _pendingToolApprovals.update { it.filterNot { item -> item.id == approvalId } }
        if (project == null) return
        viewModelScope.launch {
            val result = container.agentToolEngine.executeReadOnlyTool(
                projectId = project.id,
                projectRoot = File(project.rootPath),
                call = approval.call,
                recentConsole = recentConsole
            )
            container.database.chatDao().insertMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    projectId = project.id,
                    role = "SYSTEM",
                    content = "Approved tool result (${approval.call.action.label}):\n$result"
                )
            )
        }
    }

    fun rejectPendingReadTool(approvalId: String, project: ProjectEntity?) {
        val approval = _pendingToolApprovals.value.firstOrNull { it.id == approvalId } ?: return
        _pendingToolApprovals.update { it.filterNot { item -> item.id == approvalId } }
        val pid = project?.id ?: _currentProjectId.value ?: return
        viewModelScope.launch {
            container.agentToolEngine.logAction(pid, approval.call.action, approval.call.path, "DENIED", "Rejected by user")
        }
    }

    fun toggleDiffHunk(proposalId: String, hunkId: String) {
        _proposedChanges.update { list ->
            list.map { prop ->
                if (prop.id == proposalId) {
                    prop.copy(
                        hunks = prop.hunks.map { h ->
                            if (h.id == hunkId) h.copy(accepted = !h.accepted) else h
                        }
                    )
                } else prop
            }
        }
    }

    fun acceptProposal(proposalId: String, project: ProjectEntity?, onApplied: () -> Unit) {
        val proposal = _proposedChanges.value.firstOrNull { it.id == proposalId } ?: return
        if (project == null) return
        viewModelScope.launch {
            val settings = container.settingsRepository.settingsFlow.first()
            val decision = container.agentToolEngine.evaluatePermission(proposal.actionType, settings)
            if (decision is PermissionDecision.Denied) {
                _errorBanner.value = decision.reason
                return@launch
            }
            val result = container.agentToolEngine.applyProposal(project.id, File(project.rootPath), proposal)
            result.onSuccess { msg ->
                _proposedChanges.update { list ->
                    list.map { if (it.id == proposalId) it.copy(status = "APPLIED") else it }
                }
                _timeline.update {
                    it + AgentTimelineStep(phase = "5. Executed & 6. Verified", detail = msg, status = "DONE")
                }
                onApplied()
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Failed to apply change"
            }
        }
    }

    fun rejectProposal(proposalId: String, project: ProjectEntity?) {
        val proposal = _proposedChanges.value.firstOrNull { it.id == proposalId } ?: return
        _proposedChanges.update { list ->
            list.map { if (it.id == proposalId) it.copy(status = "REJECTED") else it }
        }
        val pid = project?.id ?: _currentProjectId.value ?: return
        viewModelScope.launch {
            container.agentToolEngine.logAction(pid, proposal.actionType, proposal.targetPath, "DENIED", "Rejected in diff review")
        }
    }

    fun saveProviderConfig(
        id: String?,
        displayName: String,
        type: AiProviderType,
        baseUrl: String,
        model: String,
        rawApiKey: String?,
        makeDefault: Boolean
    ) {
        viewModelScope.launch {
            container.aiProviderRepository.saveProvider(
                id = id,
                displayName = displayName,
                type = type,
                baseUrl = baseUrl,
                model = model,
                rawApiKey = rawApiKey,
                makeDefault = makeDefault
            )
        }
    }

    fun testProvider(id: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = container.aiProviderRepository.testConnection(id)
            onResult(res.fold(onSuccess = { it }, onFailure = { it.message ?: "Test failed" }))
        }
    }

    fun discoverModels(id: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = container.aiProviderRepository.discoverModels(id)
            res.onSuccess { list ->
                _discoveredModels.value = list
                onResult("Discovered ${list.size} models")
            }.onFailure { err ->
                onResult(err.message ?: "Discovery unavailable")
            }
        }
    }

    fun setDefaultProvider(id: String) {
        viewModelScope.launch { container.aiProviderRepository.setDefault(id) }
    }

    fun clearProviderKey(id: String) {
        viewModelScope.launch { container.aiProviderRepository.clearApiKey(id) }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch { container.aiProviderRepository.deleteProvider(id) }
    }

    private suspend fun buildAgentSystemPrompt(
        project: ProjectEntity?,
        activeOpenFile: EditorTabState?,
        recentConsole: List<PreviewConsoleEntry>,
        settings: WebforgeSettings
    ): String {
        val sb = StringBuilder()
        sb.appendLine("You are the Webforge AI Coding Agent, inspired by Cline. You build and debug HTML5, CSS3, JavaScript, JSON, XML, and Markdown projects on Android.")
        sb.appendLine("Follow this workflow: 1) Understand, 2) Plan, 3) Inspect files via tools if needed, 4) Propose clean edits, 5) Verify diagnostics, 6) Report clearly.")
        sb.appendLine("Available controlled tools (emit tags only when needed):")
        sb.appendLine("- <webforge_read path=\"relative/path\" />")
        sb.appendLine("- <webforge_search query=\"term\" />")
        sb.appendLine("- <webforge_diagnostics />")
        sb.appendLine("- <webforge_write path=\"relative/path\" action=\"create|edit\">\nFULL FILE CONTENT\n</webforge_write>")
        sb.appendLine("- <webforge_rename from=\"old/path\" to=\"new/path\" />")
        sb.appendLine("- <webforge_delete path=\"relative/path\" />")
        sb.appendLine("Never invent files outside the project root. Keep code clean, responsive, and accessible.")

        if (project != null) {
            val root = File(project.rootPath)
            val tree = container.fileRepository.listFileTree(root)
            sb.appendLine("\nProject: ${project.name} (${project.projectType})")
            sb.appendLine("Folder Structure:")
            tree.take(60).forEach { node ->
                sb.appendLine("- ${node.relativePath}${if (node.isDirectory) "/" else ""}")
            }

            // Include active file + user-selected context files within limit
            val selected = (_selectedContextFiles.value + listOfNotNull(activeOpenFile?.relativePath))
                .distinct()
                .take(settings.maxContextFiles)

            for (path in selected) {
                val content = if (activeOpenFile?.relativePath == path) {
                    activeOpenFile.content
                } else {
                    runCatching { container.fileRepository.readFile(root, path) }.getOrDefault("")
                }
                if (content.isNotEmpty()) {
                    sb.appendLine("\n--- Context File: $path ---\n${content.take(8000)}")
                }
            }
        }

        if (_includePreviewErrors.value) {
            val errors = recentConsole.filter { it.level == "ERROR" || it.level == "WARN" }.takeLast(10)
            if (errors.isNotEmpty()) {
                sb.appendLine("\nRecent Preview Console Errors:")
                errors.forEach { sb.appendLine("- [${it.level}] ${it.source}:${it.line} ${it.message}") }
            }
        }
        return sb.toString()
    }

    private fun buildSummarizedHistory(
        allMessages: List<ChatMessageEntity>,
        latestUserPrompt: String
    ): List<AiChatTurn> {
        // Keep recent turns verbatim and summarize older context to respect context limits
        val nonSystem = allMessages.filter { it.role == "USER" || it.role == "ASSISTANT" }
        val turns = mutableListOf<AiChatTurn>()
        if (nonSystem.size > 10) {
            val older = nonSystem.dropLast(8)
            val summary = older.joinToString("\n") { "${it.role}: ${it.content.take(140)}" }.take(1500)
            turns.add(AiChatTurn("user", "Conversation summary so far:\n$summary"))
            turns.add(AiChatTurn("assistant", "Understood. Continuing with current project context."))
        }
        nonSystem.takeLast(8).forEach { msg ->
            turns.add(
                AiChatTurn(
                    role = if (msg.role == "ASSISTANT") "assistant" else "user",
                    content = msg.content.take(6000)
                )
            )
        }
        if (turns.lastOrNull()?.content != latestUserPrompt) {
            turns.add(AiChatTurn("user", latestUserPrompt))
        }
        return turns
    }
}
