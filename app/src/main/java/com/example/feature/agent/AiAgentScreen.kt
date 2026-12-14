package com.example.feature.agent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ai.AiProviderUiItem
import com.example.core.ai.DiffLineType
import com.example.core.ai.ProposedFileChange
import com.example.core.database.ChatMessageEntity
import com.example.core.database.ProjectEntity
import com.example.core.datastore.WebforgeSettings
import com.example.core.storage.ProjectFileNode
import com.example.feature.AgentTimelineStep
import com.example.feature.EditorTabState
import com.example.feature.PendingToolApproval
import com.example.feature.preview.PreviewConsoleEntry
import com.example.ui.components.WebforgeBadge
import com.example.ui.components.WebforgeCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WebforgeThemeExtras

@Composable
fun AiAgentScreen(
    activeProject: ProjectEntity?,
    projectFiles: List<ProjectFileNode>,
    activeOpenFile: EditorTabState?,
    recentConsole: List<PreviewConsoleEntry>,
    providers: List<AiProviderUiItem>,
    messages: List<ChatMessageEntity>,
    isStreaming: Boolean,
    streamingText: String,
    streamingThinking: String,
    agentPhase: String,
    timeline: List<AgentTimelineStep>,
    selectedContextFiles: Set<String>,
    includePreviewErrors: Boolean,
    proposedChanges: List<ProposedFileChange>,
    pendingToolApprovals: List<PendingToolApproval>,
    errorBanner: String?,
    settings: WebforgeSettings,
    onSendPrompt: (String, String?) -> Unit,
    onStopGeneration: () -> Unit,
    onNewConversation: () -> Unit,
    onToggleContextFile: (String) -> Unit,
    onTogglePreviewErrors: () -> Unit,
    onApproveReadTool: (String) -> Unit,
    onRejectReadTool: (String) -> Unit,
    onToggleDiffHunk: (String, String) -> Unit,
    onAcceptProposal: (String) -> Unit,
    onRejectProposal: (String) -> Unit,
    onClearError: () -> Unit,
    onOpenAiProviders: () -> Unit,
    onOpenAgentPermissions: () -> Unit,
    onToggleDeepThinking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var promptInput by remember { mutableStateOf("") }
    var selectedProviderId by remember(providers) {
        mutableStateOf(providers.firstOrNull { it.isDefault }?.id ?: providers.firstOrNull()?.id)
    }
    var providerMenuOpen by remember { mutableStateOf(false) }
    var showContextDialog by remember { mutableStateOf(false) }

    val activeProvider = providers.firstOrNull { it.id == selectedProviderId } ?: providers.firstOrNull()

    Column(modifier = modifier.fillMaxSize()) {
        // Agent Header Bar
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Webforge Coding Agent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = activeProject?.let { "Context: ${it.name}" } ?: "No project selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showContextDialog = true }, modifier = Modifier.testTag("agent_context_btn")) {
                            Icon(Icons.Rounded.FolderShared, contentDescription = "Select Context Files")
                        }
                        IconButton(onClick = onOpenAgentPermissions, modifier = Modifier.testTag("agent_permissions_btn")) {
                            Icon(Icons.Rounded.Security, contentDescription = "Agent Permissions")
                        }
                        IconButton(onClick = onNewConversation, modifier = Modifier.testTag("agent_new_chat_btn")) {
                            Icon(Icons.Rounded.AddComment, contentDescription = "New Conversation")
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { providerMenuOpen = true }
                        ) {
                            Text(
                                text = activeProvider?.let { "${it.displayName} • ${it.model}" } ?: "Configure AI Provider",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        DropdownMenu(expanded = providerMenuOpen, onDismissRequest = { providerMenuOpen = false }) {
                            providers.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.displayName} (${p.model})") },
                                    onClick = {
                                        selectedProviderId = p.id
                                        providerMenuOpen = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Manage Providers & Keys...") },
                                leadingIcon = { Icon(Icons.Rounded.Key, null) },
                                onClick = {
                                    providerMenuOpen = false
                                    onOpenAiProviders()
                                }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (settings.deepThinkingEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { onToggleDeepThinking() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = "Deep Thinking", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (settings.deepThinkingEnabled) "High Thinking ON" else "Thinking Standard",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    WebforgeBadge(text = settings.permissionMode.name.replace('_', ' '))
                }
            }
        }

        // Error Banner
        AnimatedVisibility(visible = errorBanner != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        errorBanner.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        onClearError()
                        onOpenAiProviders()
                    }) { Text("Setup Key") }
                    IconButton(onClick = onClearError, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Conversation + Timeline + Diff Proposals
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeProvider == null || !activeProvider.hasKey) {
                item {
                    WebforgeCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Connect Your AI Provider", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Add an API key for Google Gemini (supports gemini-4-carbon High Thinking), OpenRouter, Anthropic Claude, OpenAI, or a custom endpoint. Keys are encrypted locally via Android Keystore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onOpenAiProviders, modifier = Modifier.testTag("agent_setup_provider_btn")) {
                            Text("Configure AI Provider")
                        }
                    }
                }
            }

            // Tool Activity Timeline
            if (timeline.isNotEmpty()) {
                item {
                    WebforgeCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Text("Agent Workflow ($agentPhase)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        timeline.forEach { step ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text("• ${step.phase}: ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(step.detail, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Pending Read-Tool Approvals
            items(pendingToolApprovals, key = { it.id }) { approval ->
                WebforgeCard(containerColor = WebforgeThemeExtras.colors.warningContainer.copy(alpha = 0.4f)) {
                    Text("Approval Required: ${approval.call.action.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(approval.reason, style = MaterialTheme.typography.bodySmall)
                    Text("Target: ${approval.call.path.ifEmpty { approval.call.query }}", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onApproveReadTool(approval.id) }) { Text("Allow") }
                        OutlinedButton(onClick = { onRejectReadTool(approval.id) }) { Text("Deny") }
                    }
                }
            }

            // Proposed File Changes with Interactive Hunk Diff Viewer
            items(proposedChanges, key = { it.id }) { proposal ->
                ProposedDiffCard(
                    proposal = proposal,
                    onToggleHunk = { hunkId -> onToggleDiffHunk(proposal.id, hunkId) },
                    onAccept = { onAcceptProposal(proposal.id) },
                    onReject = { onRejectProposal(proposal.id) }
                )
            }

            // Empty State Prompt Starters
            if (messages.isEmpty() && !isStreaming) {
                item {
                    WebforgeCard {
                        Text("How can Webforge Agent help?", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        val starters = listOf(
                            "Review index.html and improve mobile responsiveness & accessibility",
                            "Add a dark/light theme toggle to script.js and style.css",
                            "Inspect preview errors and fix any JavaScript issues",
                            "Create a responsive pricing section component"
                        )
                        starters.forEach { starter ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { promptInput = starter }
                            ) {
                                Text(
                                    starter,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Chat History
            items(messages, key = { it.id }) { msg ->
                ChatBubbleCard(
                    message = msg,
                    onCopy = { text -> clipboard.setText(AnnotatedString(text)) },
                    onRetry = if (msg.role == "USER") {
                        { onSendPrompt(msg.content, selectedProviderId) }
                    } else null
                )
            }

            // Live Streaming Bubble
            if (isStreaming) {
                item {
                    WebforgeCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(agentPhase, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (streamingThinking.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    "Thinking: ${streamingThinking.takeLast(600)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        if (streamingText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(streamingText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Composer Bar
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("Ask Webforge Agent to build, debug, or refactor...") },
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("agent_prompt_input")
                )
                if (isStreaming) {
                    IconButton(
                        onClick = onStopGeneration,
                        modifier = Modifier.testTag("agent_stop_btn")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop Generation", tint = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Button(
                        onClick = {
                            val text = promptInput.trim()
                            if (text.isNotEmpty()) {
                                promptInput = ""
                                onSendPrompt(text, selectedProviderId)
                            }
                        },
                        enabled = promptInput.isNotBlank(),
                        modifier = Modifier.testTag("agent_send_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }

    if (showContextDialog) {
        AlertDialog(
            onDismissRequest = { showContextDialog = false },
            title = { Text("Project Context (${selectedContextFiles.size}/${settings.maxContextFiles})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includePreviewErrors, onCheckedChange = { onTogglePreviewErrors() })
                        Text("Include Preview Console Errors (${recentConsole.count { it.level == "ERROR" }})", style = MaterialTheme.typography.bodySmall)
                    }
                    if (activeOpenFile != null) {
                        Text("Active Editor File: ${activeOpenFile.relativePath} (always included)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(projectFiles.filter { !it.isDirectory }, key = { it.relativePath }) { node ->
                            val checked = node.relativePath in selectedContextFiles
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleContextFile(node.relativePath) }
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { onToggleContextFile(node.relativePath) })
                                Text(node.relativePath, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showContextDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun ChatBubbleCard(
    message: ChatMessageEntity,
    onCopy: (String) -> Unit,
    onRetry: (() -> Unit)?
) {
    var showThinking by remember { mutableStateOf(false) }
    val isUser = message.role == "USER"
    val bg = when (message.role) {
        "USER" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        "SYSTEM" -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }

    WebforgeCard(containerColor = bg) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (message.role) {
                    "USER" -> "You"
                    "SYSTEM" -> "Tool Output"
                    else -> "Agent ${if (message.modelUsed.isNotBlank()) "• ${message.modelUsed}" else ""}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Row {
                if (onRetry != null) {
                    IconButton(onClick = onRetry, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Retry", modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = { onCopy(message.content) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                }
            }
        }

        if (message.thinkingContent.isNotBlank()) {
            TextButton(onClick = { showThinking = !showThinking }, contentPadding = PaddingValues(0.dp)) {
                Text(if (showThinking) "Hide Thinking Trace" else "Show Thinking Trace", style = MaterialTheme.typography.labelSmall)
            }
            AnimatedVisibility(visible = showThinking) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        message.thinkingContent,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }

        // Render formatted text + code fence sections with Copy button
        val segments = remember(message.content) { splitCodeSegments(message.content) }
        segments.forEach { (isCode, segment) ->
            if (isCode) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WebforgeThemeExtras.colors.codeSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                "Copy Code",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.clickable { onCopy(segment) }
                            )
                        }
                        Text(
                            text = segment,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                }
            } else {
                Text(segment, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ProposedDiffCard(
    proposal: ProposedFileChange,
    onToggleHunk: (String) -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val ext = WebforgeThemeExtras.colors
    WebforgeCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${proposal.actionType.label}: ${proposal.targetPath}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("+${proposal.addedCount} added / -${proposal.removedCount} removed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            WebforgeBadge(
                text = proposal.status,
                color = when (proposal.status) {
                    "APPLIED" -> ext.success
                    "REJECTED" -> MaterialTheme.colorScheme.error
                    else -> ext.warning
                }
            )
        }

        Spacer(Modifier.height(8.dp))
        if (proposal.hunks.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .background(ext.codeSurface, RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                proposal.hunks.take(6).forEach { hunk ->
                    Column {
                        if (proposal.status == "PENDING" && proposal.hunks.size > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onToggleHunk(hunk.id) }
                            ) {
                                Checkbox(checked = hunk.accepted, onCheckedChange = { onToggleHunk(hunk.id) })
                                Text("Accept hunk @ line ${hunk.startNewLine}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        hunk.lines.take(12).forEach { dl ->
                            val bg = when (dl.type) {
                                DiffLineType.ADDED -> ext.diffAddedBg
                                DiffLineType.REMOVED -> ext.diffRemovedBg
                                DiffLineType.UNCHANGED -> androidx.compose.ui.graphics.Color.Transparent
                            }
                            val fg = when (dl.type) {
                                DiffLineType.ADDED -> ext.diffAddedText
                                DiffLineType.REMOVED -> ext.diffRemovedText
                                DiffLineType.UNCHANGED -> MaterialTheme.colorScheme.onSurface
                            }
                            val prefix = when (dl.type) {
                                DiffLineType.ADDED -> "+ "
                                DiffLineType.REMOVED -> "- "
                                DiffLineType.UNCHANGED -> "  "
                            }
                            Text(
                                text = "$prefix${dl.text}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bg)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        if (proposal.status == "PENDING") {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAccept, modifier = Modifier.testTag("accept_proposal_btn")) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Accept Changes")
                }
                OutlinedButton(onClick = onReject, modifier = Modifier.testTag("reject_proposal_btn")) {
                    Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reject")
                }
            }
        }
    }
}

private fun splitCodeSegments(text: String): List<Pair<Boolean, String>> {
    val result = mutableListOf<Pair<Boolean, String>>()
    val regex = Regex("```[a-zA-Z0-9]*\\n([\\s\\S]*?)```")
    var lastEnd = 0
    for (m in regex.findAll(text)) {
        if (m.range.first > lastEnd) {
            val plain = text.substring(lastEnd, m.range.first).trim()
            if (plain.isNotEmpty()) result.add(false to plain)
        }
        result.add(true to m.groupValues[1].trimEnd())
        lastEnd = m.range.last + 1
    }
    if (lastEnd < text.length) {
        val tail = text.substring(lastEnd).trim()
        if (tail.isNotEmpty()) result.add(false to tail)
    }
    if (result.isEmpty()) result.add(false to text)
    return result
}
