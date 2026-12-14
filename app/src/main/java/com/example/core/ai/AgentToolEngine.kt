package com.example.core.ai

import com.example.core.database.AgentLogDao
import com.example.core.database.AgentActivityLogEntity
import com.example.core.datastore.PermissionMode
import com.example.core.datastore.WebforgeSettings
import com.example.core.diagnostics.CodeDiagnosticsAndFormatter
import com.example.core.storage.FileRepository
import com.example.core.storage.ProjectRepository
import com.example.feature.preview.PreviewConsoleEntry
import java.io.File
import java.util.UUID

enum class AgentActionType(val label: String, val isMutating: Boolean, val isDestructive: Boolean) {
    READ_FILE("Read File", isMutating = false, isDestructive = false),
    SEARCH_FILES("Search Files", isMutating = false, isDestructive = false),
    PREVIEW_DIAGNOSTICS("Inspect Diagnostics", isMutating = false, isDestructive = false),
    CREATE_FILE("Create File", isMutating = true, isDestructive = false),
    EDIT_FILE("Edit File", isMutating = true, isDestructive = false),
    RENAME_FILE("Rename File", isMutating = true, isDestructive = true),
    DELETE_FILE("Delete File", isMutating = true, isDestructive = true)
}

sealed interface PermissionDecision {
    data object Allowed : PermissionDecision
    data class RequiresApproval(val reason: String) : PermissionDecision
    data class Denied(val reason: String) : PermissionDecision
}

data class ProposedFileChange(
    val id: String = UUID.randomUUID().toString(),
    val actionType: AgentActionType,
    val targetPath: String,
    val renameToPath: String? = null,
    val originalContent: String,
    val proposedContent: String,
    val diffLines: List<DiffLine>,
    val hunks: List<DiffHunk>,
    val addedCount: Int,
    val removedCount: Int,
    val status: String = "PENDING" // PENDING, APPLIED, REJECTED
)

data class AgentToolCall(
    val action: AgentActionType,
    val path: String = "",
    val toPath: String = "",
    val query: String = "",
    val content: String = ""
)

class AgentToolEngine(
    private val fileRepository: FileRepository,
    private val projectRepository: ProjectRepository,
    private val agentLogDao: AgentLogDao
) {
    fun evaluatePermission(action: AgentActionType, settings: WebforgeSettings): PermissionDecision {
        if (!settings.allowNetworkAccess && action == AgentActionType.PREVIEW_DIAGNOSTICS) {
            // Diagnostics are local; network access is checked at provider call time.
        }
        val switchEnabled = when (action) {
            AgentActionType.READ_FILE -> settings.allowReadFiles
            AgentActionType.SEARCH_FILES -> settings.allowSearchFiles
            AgentActionType.PREVIEW_DIAGNOSTICS -> settings.allowPreviewDiagnostics
            AgentActionType.CREATE_FILE -> settings.allowCreateFiles
            AgentActionType.EDIT_FILE -> settings.allowEditFiles
            AgentActionType.RENAME_FILE -> settings.allowRenameFiles
            AgentActionType.DELETE_FILE -> settings.allowDeleteFiles
        }
        if (!switchEnabled) {
            return PermissionDecision.Denied("${action.label} is disabled in AI Agent Permissions.")
        }

        return when (settings.permissionMode) {
            PermissionMode.RESTRICTED -> {
                if (action.isMutating) {
                    PermissionDecision.Denied("Restricted Mode blocks mutating action: ${action.label}.")
                } else {
                    PermissionDecision.Allowed
                }
            }
            PermissionMode.ASK_EVERY_TIME -> {
                PermissionDecision.RequiresApproval("Ask Every Time mode requires your approval for ${action.label}.")
            }
            PermissionMode.CONTROLLED_AUTONOMY -> {
                if (action.isMutating) {
                    PermissionDecision.RequiresApproval(
                        if (action.isDestructive) {
                            "${action.label} is irreversible and always requires explicit confirmation."
                        } else {
                            "Review diff before applying ${action.label}."
                        }
                    )
                } else {
                    PermissionDecision.Allowed
                }
            }
        }
    }

    suspend fun logAction(
        projectId: String,
        action: AgentActionType,
        targetPath: String,
        status: String,
        detail: String
    ) {
        agentLogDao.insertLog(
            AgentActivityLogEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                actionType = action.label,
                targetPath = targetPath,
                status = status,
                detail = detail
            )
        )
    }

    suspend fun executeReadOnlyTool(
        projectId: String,
        projectRoot: File,
        call: AgentToolCall,
        recentConsole: List<PreviewConsoleEntry>
    ): String {
        return when (call.action) {
            AgentActionType.READ_FILE -> {
                val text = runCatching { fileRepository.readFile(projectRoot, call.path) }
                    .getOrElse { return "Error reading ${call.path}: ${it.message}" }
                logAction(projectId, call.action, call.path, "COMPLETED", "Read ${text.length} chars")
                "File ${call.path}:\n```\n${text.take(12_000)}\n```"
            }
            AgentActionType.SEARCH_FILES -> {
                val hits = fileRepository.searchInProject(projectRoot, call.query)
                logAction(projectId, call.action, call.query, "COMPLETED", "Found ${hits.size} matches")
                if (hits.isEmpty()) "No matches for '${call.query}'."
                else hits.take(30).joinToString("\n") { "${it.relativePath}:${it.lineNumber}: ${it.linePreview}" }
            }
            AgentActionType.PREVIEW_DIAGNOSTICS -> {
                val errors = recentConsole.filter { it.level == "ERROR" || it.level == "WARN" }
                val indexHtml = runCatching { fileRepository.readFile(projectRoot, "index.html") }.getOrDefault("")
                val staticDiags = CodeDiagnosticsAndFormatter.analyze(indexHtml, "html")
                logAction(projectId, call.action, "preview", "COMPLETED", "${errors.size} runtime, ${staticDiags.size} static")
                buildString {
                    appendLine("Preview Console Errors/Warnings (${errors.size}):")
                    errors.takeLast(15).forEach { appendLine("- [${it.level}] ${it.source}:${it.line} ${it.message}") }
                    appendLine("Static index.html Diagnostics (${staticDiags.size}):")
                    staticDiags.forEach { appendLine("- [${it.severity}] Line ${it.line}: ${it.message}") }
                }
            }
            else -> "Not a read-only tool."
        }
    }

    suspend fun buildProposal(
        projectRoot: File,
        call: AgentToolCall
    ): ProposedFileChange {
        val original = if (call.action == AgentActionType.EDIT_FILE || call.action == AgentActionType.DELETE_FILE) {
            runCatching { fileRepository.readFile(projectRoot, call.path) }.getOrDefault("")
        } else ""

        val proposed = if (call.action == AgentActionType.DELETE_FILE) "" else call.content
        val diff = LineDiffGenerator.computeDiff(original, proposed)
        val hunks = LineDiffGenerator.groupIntoHunks(diff)
        val added = diff.count { it.type == DiffLineType.ADDED }
        val removed = diff.count { it.type == DiffLineType.REMOVED }

        return ProposedFileChange(
            actionType = call.action,
            targetPath = call.path,
            renameToPath = call.toPath.takeIf { it.isNotBlank() },
            originalContent = original,
            proposedContent = proposed,
            diffLines = diff,
            hunks = hunks,
            addedCount = added,
            removedCount = removed
        )
    }

    suspend fun applyProposal(
        projectId: String,
        projectRoot: File,
        proposal: ProposedFileChange
    ): Result<String> = runCatching {
        when (proposal.actionType) {
            AgentActionType.CREATE_FILE, AgentActionType.EDIT_FILE -> {
                val finalContent = if (proposal.hunks.isNotEmpty() && proposal.actionType == AgentActionType.EDIT_FILE) {
                    LineDiffGenerator.applyHunkChoices(proposal.diffLines, proposal.hunks)
                } else {
                    proposal.proposedContent
                }
                projectRepository.saveFileWithHistory(
                    projectId = projectId,
                    relativePath = proposal.targetPath,
                    newContent = finalContent,
                    source = "AI_AGENT_BACKUP"
                )
                logAction(projectId, proposal.actionType, proposal.targetPath, "COMPLETED", "+${proposal.addedCount} / -${proposal.removedCount} lines")
                "Applied changes to ${proposal.targetPath}"
            }
            AgentActionType.DELETE_FILE -> {
                val ok = fileRepository.deletePath(projectRoot, proposal.targetPath)
                if (!ok) error("Could not delete ${proposal.targetPath}")
                projectRepository.refreshStats(projectId)
                logAction(projectId, proposal.actionType, proposal.targetPath, "COMPLETED", "Deleted file")
                "Deleted ${proposal.targetPath}"
            }
            AgentActionType.RENAME_FILE -> {
                val dst = proposal.renameToPath ?: error("Missing target name")
                val ok = fileRepository.renameOrMove(projectRoot, proposal.targetPath, dst)
                if (!ok) error("Could not rename ${proposal.targetPath} to $dst")
                projectRepository.refreshStats(projectId)
                logAction(projectId, proposal.actionType, "${proposal.targetPath} -> $dst", "COMPLETED", "Renamed file")
                "Renamed ${proposal.targetPath} to $dst"
            }
            else -> "Unsupported proposal action"
        }
    }

    fun parseToolCalls(responseText: String): List<AgentToolCall> {
        val calls = mutableListOf<AgentToolCall>()

        val readRegex = Regex("""<webforge_read\s+path="([^"]+)"\s*/>""")
        readRegex.findAll(responseText).forEach { m ->
            calls.add(AgentToolCall(AgentActionType.READ_FILE, path = m.groupValues[1]))
        }

        val searchRegex = Regex("""<webforge_search\s+query="([^"]+)"\s*/>""")
        searchRegex.findAll(responseText).forEach { m ->
            calls.add(AgentToolCall(AgentActionType.SEARCH_FILES, query = m.groupValues[1]))
        }

        if (responseText.contains("<webforge_diagnostics")) {
            calls.add(AgentToolCall(AgentActionType.PREVIEW_DIAGNOSTICS))
        }

        val writeRegex = Regex("""<webforge_write\s+path="([^"]+)"(?:\s+action="(create|edit)")?\s*>([\s\S]*?)</webforge_write>""")
        writeRegex.findAll(responseText).forEach { m ->
            val path = m.groupValues[1]
            val act = if (m.groupValues[2] == "create") AgentActionType.CREATE_FILE else AgentActionType.EDIT_FILE
            val content = m.groupValues[3].trimStart('\n', '\r')
            calls.add(AgentToolCall(act, path = path, content = content))
        }

        val deleteRegex = Regex("""<webforge_delete\s+path="([^"]+)"\s*/>""")
        deleteRegex.findAll(responseText).forEach { m ->
            calls.add(AgentToolCall(AgentActionType.DELETE_FILE, path = m.groupValues[1]))
        }

        val renameRegex = Regex("""<webforge_rename\s+from="([^"]+)"\s+to="([^"]+)"\s*/>""")
        renameRegex.findAll(responseText).forEach { m ->
            calls.add(AgentToolCall(AgentActionType.RENAME_FILE, path = m.groupValues[1], toPath = m.groupValues[2]))
        }

        return calls
    }
}
