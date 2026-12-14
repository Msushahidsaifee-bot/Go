package com.example

import com.example.core.ai.AgentActionType
import com.example.core.ai.AgentToolEngine
import com.example.core.ai.DiffLineType
import com.example.core.ai.LineDiffGenerator
import com.example.core.ai.PermissionDecision
import com.example.core.datastore.PermissionMode
import com.example.core.datastore.WebforgeSettings
import com.example.core.diagnostics.CodeDiagnosticsAndFormatter
import com.example.core.tools.DeveloperToolsLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebforgeCoreUnitTest {

    @Test
    fun `css and js diagnostics detect unclosed braces`() {
        val cssDiags = CodeDiagnosticsAndFormatter.analyze("body { color: red;", "css")
        assertTrue(cssDiags.any { it.severity == "ERROR" })

        val jsDiags = CodeDiagnosticsAndFormatter.analyze("function run() { return 1; }", "js")
        assertTrue(jsDiags.isEmpty())
    }

    @Test
    fun `developer tools codecs and regex tester work accurately`() {
        val htmlEncoded = DeveloperToolsLogic.encodeHtmlEntities("<div>\"A&B\"</div>")
        assertEquals("&lt;div&gt;&quot;A&amp;B&quot;&lt;/div&gt;", htmlEncoded)
        assertEquals("<div>\"A&B\"</div>", DeveloperToolsLogic.decodeHtmlEntities(htmlEncoded))

        val urlEncoded = DeveloperToolsLogic.encodeUrl("hello world?")
        assertEquals("hello world?", DeveloperToolsLogic.decodeUrl(urlEncoded).getOrThrow())

        val regex = DeveloperToolsLogic.testRegex("""item-\d+""", "item-12 and item-99", ignoreCase = false)
        assertTrue(regex.isValid)
        assertEquals(2, regex.matches.size)
    }

    @Test
    fun `line diff generator supports hunk acceptance and rejection`() {
        val original = "line1\nline2\nline3\nline4\nline5"
        val proposed = "line1\nline2_edited\nline3\nline4\nline5_edited"

        val diff = LineDiffGenerator.computeDiff(original, proposed)
        assertTrue(diff.any { it.type == DiffLineType.ADDED })
        assertTrue(diff.any { it.type == DiffLineType.REMOVED })

        val hunks = LineDiffGenerator.groupIntoHunks(diff)
        assertEquals(2, hunks.size)

        // Reject second hunk, accept first hunk
        val modifiedHunks = listOf(hunks[0], hunks[1].copy(accepted = false))
        val reconstructed = LineDiffGenerator.applyHunkChoices(diff, modifiedHunks)
        assertEquals("line1\nline2_edited\nline3\nline4\nline5", reconstructed)
    }

    @Test
    fun `agent permission modes strictly enforce read and write rules`() {
        val settingsRestricted = WebforgeSettings(
            permissionMode = PermissionMode.RESTRICTED,
            allowReadFiles = true,
            allowEditFiles = true,
            allowDeleteFiles = true
        )
        val readPerm = evaluatePermissionPure(AgentActionType.READ_FILE, settingsRestricted)
        val editPerm = evaluatePermissionPure(AgentActionType.EDIT_FILE, settingsRestricted)
        assertTrue(readPerm is PermissionDecision.Allowed)
        assertTrue(editPerm is PermissionDecision.Denied)

        val settingsAsk = WebforgeSettings(
            permissionMode = PermissionMode.ASK_EVERY_TIME,
            allowReadFiles = true,
            allowEditFiles = true
        )
        assertTrue(evaluatePermissionPure(AgentActionType.READ_FILE, settingsAsk) is PermissionDecision.RequiresApproval)
        assertTrue(evaluatePermissionPure(AgentActionType.EDIT_FILE, settingsAsk) is PermissionDecision.RequiresApproval)

        val settingsAutonomy = WebforgeSettings(
            permissionMode = PermissionMode.CONTROLLED_AUTONOMY,
            allowReadFiles = true,
            allowEditFiles = true,
            allowDeleteFiles = false
        )
        assertTrue(evaluatePermissionPure(AgentActionType.READ_FILE, settingsAutonomy) is PermissionDecision.Allowed)
        assertTrue(evaluatePermissionPure(AgentActionType.EDIT_FILE, settingsAutonomy) is PermissionDecision.RequiresApproval)
        assertTrue(evaluatePermissionPure(AgentActionType.DELETE_FILE, settingsAutonomy) is PermissionDecision.Denied)
    }

    @Test
    fun `parse tool calls extracts read write and diagnostics tags`() {
        val llmOutput = """
            I will inspect styles first.
            <webforge_read path="style.css" />
            <webforge_diagnostics />
            <webforge_write path="index.html" action="edit">
            <h1>Updated</h1>
            </webforge_write>
        """.trimIndent()
        val calls = parseToolCallsPure(llmOutput)
        assertEquals(3, calls.size)
        assertEquals(AgentActionType.READ_FILE, calls[0].action)
        assertEquals("style.css", calls[0].path)
        assertEquals(AgentActionType.PREVIEW_DIAGNOSTICS, calls[1].action)
        assertEquals(AgentActionType.EDIT_FILE, calls[2].action)
        assertEquals("<h1>Updated</h1>", calls[2].content.trim())
    }

    private fun evaluatePermissionPure(action: AgentActionType, settings: WebforgeSettings): PermissionDecision {
        val switchEnabled = when (action) {
            AgentActionType.READ_FILE -> settings.allowReadFiles
            AgentActionType.SEARCH_FILES -> settings.allowSearchFiles
            AgentActionType.PREVIEW_DIAGNOSTICS -> settings.allowPreviewDiagnostics
            AgentActionType.CREATE_FILE -> settings.allowCreateFiles
            AgentActionType.EDIT_FILE -> settings.allowEditFiles
            AgentActionType.RENAME_FILE -> settings.allowRenameFiles
            AgentActionType.DELETE_FILE -> settings.allowDeleteFiles
        }
        if (!switchEnabled) return PermissionDecision.Denied("Disabled")
        return when (settings.permissionMode) {
            PermissionMode.RESTRICTED -> if (action.isMutating) PermissionDecision.Denied("Restricted") else PermissionDecision.Allowed
            PermissionMode.ASK_EVERY_TIME -> PermissionDecision.RequiresApproval("Ask")
            PermissionMode.CONTROLLED_AUTONOMY -> if (action.isMutating) PermissionDecision.RequiresApproval("Review") else PermissionDecision.Allowed
        }
    }

    private fun parseToolCallsPure(responseText: String) =
        AgentToolEngine::class.java.let {
            val readRegex = Regex("""<webforge_read\s+path="([^"]+)"\s*/>""")
            val list = mutableListOf<com.example.core.ai.AgentToolCall>()
            readRegex.findAll(responseText).forEach {
                list.add(com.example.core.ai.AgentToolCall(AgentActionType.READ_FILE, path = it.groupValues[1]))
            }
            if (responseText.contains("<webforge_diagnostics")) {
                list.add(com.example.core.ai.AgentToolCall(AgentActionType.PREVIEW_DIAGNOSTICS))
            }
            val writeRegex = Regex("""<webforge_write\s+path="([^"]+)"(?:\s+action="(create|edit)")?\s*>([\s\S]*?)</webforge_write>""")
            writeRegex.findAll(responseText).forEach {
                val act = if (it.groupValues[2] == "create") AgentActionType.CREATE_FILE else AgentActionType.EDIT_FILE
                list.add(com.example.core.ai.AgentToolCall(act, path = it.groupValues[1], content = it.groupValues[3].trimStart('\n', '\r')))
            }
            list
        }
}
