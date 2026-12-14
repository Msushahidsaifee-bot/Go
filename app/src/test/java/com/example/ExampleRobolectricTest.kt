package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.diagnostics.CodeDiagnosticsAndFormatter
import com.example.core.storage.FileRepository
import com.example.core.storage.ProjectTemplates
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Webforge`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Webforge", context.getString(R.string.app_name))
    }

    @Test
    fun `json formatter validates and pretty prints`() {
        val formatted = CodeDiagnosticsAndFormatter.formatJson("{\"a\":1,\"b\":[true]}", 2)
        assertTrue(formatted.contains("\n"))
        assertTrue(formatted.contains("\"a\": 1"))

        val errors = CodeDiagnosticsAndFormatter.analyze("{ bad json", "json")
        assertTrue(errors.isNotEmpty())
        assertEquals("ERROR", errors.first().severity)
    }

    @Test
    fun `file repository creates searches zips and blocks path traversal`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repo = FileRepository(context)
            val projectRoot = File(repo.projectsBaseDir, "test_proj_${System.currentTimeMillis()}").apply { mkdirs() }

            val tpl = ProjectTemplates.allTemplates.first()
            tpl.files.forEach { (rel, content) ->
                repo.writeFile(projectRoot, rel, content)
            }

            val tree = repo.listFileTree(projectRoot)
            assertTrue(tree.any { it.relativePath == "index.html" })

            val matches = repo.searchInProject(projectRoot, "Webforge")
            assertTrue(matches.isNotEmpty())

            // Path traversal must throw IllegalArgumentException
            var blocked = false
            try {
                repo.resolveSafePath(projectRoot, "../../etc/passwd")
            } catch (_: IllegalArgumentException) {
                blocked = true
            }
            assertTrue(blocked)

            // ZIP Export & Import round-trip
            val zipOut = File(context.cacheDir, "test_export.zip")
            repo.exportProjectToZip(projectRoot, zipOut)
            assertTrue(zipOut.exists())

            val importRoot = File(repo.projectsBaseDir, "test_import_${System.currentTimeMillis()}")
            val count = repo.importZipStream(zipOut.inputStream(), importRoot)
            assertTrue(count >= 3)
            assertTrue(File(importRoot, "index.html").exists())

            // Zip-Slip entry must be rejected
            val maliciousZip = ByteArrayOutputStream().apply {
                ZipOutputStream(this).use { zos ->
                    zos.putNextEntry(ZipEntry("../evil.txt"))
                    zos.write("bad".toByteArray())
                    zos.closeEntry()
                }
            }.toByteArray()

            var zipSlipBlocked = false
            try {
                repo.importZipStream(ByteArrayInputStream(maliciousZip), importRoot)
            } catch (_: IllegalArgumentException) {
                zipSlipBlocked = true
            }
            assertTrue(zipSlipBlocked)
            assertFalse(File(importRoot.parentFile, "evil.txt").exists())

            projectRoot.deleteRecursively()
            importRoot.deleteRecursively()
            zipOut.delete()
        }
    }

    @Test
    fun `navigation across Webforge tabs works smoothly`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Build & Ship Web Apps on Mobile").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_projects").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("projects_create_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_agent").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Webforge Coding Agent").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_ai_providers_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_agent_permissions_card").assertIsDisplayed()
    }
}
