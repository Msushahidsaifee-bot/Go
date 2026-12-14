package com.example.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.datastore.EditorFontOption
import com.example.core.datastore.StartupScreen
import com.example.core.datastore.SyntaxThemeOption
import com.example.core.datastore.WebforgeSettings
import com.example.ui.components.WebforgeCard
import com.example.ui.theme.ThemeMode
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: WebforgeSettings,
    projectCount: Int,
    onUpdateSettings: ((WebforgeSettings) -> WebforgeSettings) -> Unit,
    onOpenAiProviders: () -> Unit,
    onOpenAgentPermissions: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var aboutDialogType by remember { mutableStateOf<String?>(null) }

    val cacheBytes = remember(context) {
        runCatching {
            File(context.cacheDir, "exports").walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Customize Webforge IDE, editor preferences, AI providers, and agent safety.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // AI Settings & Permissions Navigation Cards
        item {
            WebforgeCard(
                onClick = onOpenAiProviders,
                modifier = Modifier.testTag("settings_ai_providers_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Providers & API Keys", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("OpenRouter, Gemini, Claude, OpenAI, Custom endpoints", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        item {
            WebforgeCard(
                onClick = onOpenAgentPermissions,
                modifier = Modifier.testTag("settings_agent_permissions_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Agent Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Mode: ${settings.permissionMode.name.replace('_', ' ')} • Activity log", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        // General Category
        item {
            WebforgeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("General", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Text("App Theme", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Startup Screen", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StartupScreen.entries.forEach { scr ->
                        FilterChip(
                            selected = settings.startupScreen == scr,
                            onClick = { onUpdateSettings { it.copy(startupScreen = scr) } },
                            label = { Text(scr.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                SettingToggle("Haptic Feedback", settings.hapticFeedback) { v ->
                    onUpdateSettings { it.copy(hapticFeedback = v) }
                }
                SettingToggle("Smooth Animations", settings.animationsEnabled) { v ->
                    onUpdateSettings { it.copy(animationsEnabled = v) }
                }
            }
        }

        // Editor Category
        item {
            WebforgeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Code Editor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Text("Font Size: ${settings.editorFontSizeSp}sp")
                Slider(
                    value = settings.editorFontSizeSp.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(editorFontSizeSp = v.roundToInt()) } },
                    valueRange = 10f..22f
                )
                Text("Font Family", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorFontOption.entries.forEach { opt ->
                        FilterChip(
                            selected = settings.editorFont == opt,
                            onClick = { onUpdateSettings { it.copy(editorFont = opt) } },
                            label = { Text(if (opt == EditorFontOption.JETBRAINS_MONO) "JetBrains Mono" else "System Mono") }
                        )
                    }
                }
                Text("Tab Size", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4).forEach { sz ->
                        FilterChip(
                            selected = settings.tabSize == sz,
                            onClick = { onUpdateSettings { it.copy(tabSize = sz) } },
                            label = { Text("$sz spaces") }
                        )
                    }
                }
                Text("Syntax Theme", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SyntaxThemeOption.entries.forEach { st ->
                        FilterChip(
                            selected = settings.syntaxTheme == st,
                            onClick = { onUpdateSettings { it.copy(syntaxTheme = st) } },
                            label = { Text(st.name.substringBefore('_').lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                SettingToggle("Line Numbers", settings.lineNumbers) { v ->
                    onUpdateSettings { it.copy(lineNumbers = v) }
                }
                SettingToggle("Word Wrapping", settings.wordWrap) { v ->
                    onUpdateSettings { it.copy(wordWrap = v) }
                }
                SettingToggle("Auto-save Draft Recovery", settings.autoSave) { v ->
                    onUpdateSettings { it.copy(autoSave = v) }
                }
            }
        }

        // Storage Category
        item {
            WebforgeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text("Storage & Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Local Projects: $projectCount", style = MaterialTheme.typography.bodySmall)
                Text("Workspace Path: ${File(context.filesDir, "webforge_projects").absolutePath}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Export Cache: ${cacheBytes / 1024} KB", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        File(context.cacheDir, "exports").deleteRecursively()
                        onShowMessage("Cleared export cache")
                    }) {
                        Icon(Icons.Rounded.DeleteSweep, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Cache")
                    }
                    OutlinedButton(onClick = {
                        val json = JSONObject().apply {
                            put("theme", settings.themeMode.name)
                            put("editorFontSizeSp", settings.editorFontSizeSp)
                            put("tabSize", settings.tabSize)
                            put("permissionMode", settings.permissionMode.name)
                            put("deepThinkingEnabled", settings.deepThinkingEnabled)
                        }.toString(2)
                        clipboard.setText(AnnotatedString(json))
                        onShowMessage("Settings JSON copied to clipboard")
                    }) {
                        Text("Export Settings")
                    }
                }
            }
        }

        // About Category
        item {
            WebforgeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("About Webforge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Webforge Mobile Web IDE • v1.0.0", style = MaterialTheme.typography.bodyMedium)
                Text("Local-first architecture with encrypted AI provider support.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Privacy", color = MaterialTheme.colorScheme.secondary, modifier = Modifier.clickable { aboutDialogType = "Privacy" })
                    Text("Licenses", color = MaterialTheme.colorScheme.secondary, modifier = Modifier.clickable { aboutDialogType = "Licenses" })
                    Text("Terms", color = MaterialTheme.colorScheme.secondary, modifier = Modifier.clickable { aboutDialogType = "Terms" })
                }
            }
        }
    }

    aboutDialogType?.let { type ->
        val content = when (type) {
            "Privacy" -> "Webforge operates 100% locally on your device. Project files, drafts, and settings are stored on-device. API keys are encrypted via Android Keystore and transmitted only to the AI provider endpoint you configure."
            "Licenses" -> "Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, OkHttp, Moshi, and Navigation Compose (Apache 2.0). Inter & JetBrains Mono fonts (SIL Open Font License)."
            else -> "You retain full ownership of all websites and code built in Webforge. AI API usage and charges are governed solely by your selected AI provider."
        }
        AlertDialog(
            onDismissRequest = { aboutDialogType = null },
            title = { Text(type) },
            text = { Text(content) },
            confirmButton = {
                TextButton(onClick = { aboutDialogType = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
