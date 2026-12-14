package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "webforge_settings")

enum class StartupScreen { HOME, PROJECTS, EDITOR }
enum class EditorFontOption { JETBRAINS_MONO, SYSTEM_MONO }
enum class SyntaxThemeOption { MIDNIGHT_VIOLET, NORD_DEEP, DAYLIGHT_PRO }
enum class PermissionMode { ASK_EVERY_TIME, CONTROLLED_AUTONOMY, RESTRICTED }

data class WebforgeSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: String = "English",
    val startupScreen: StartupScreen = StartupScreen.HOME,
    val hapticFeedback: Boolean = true,
    val animationsEnabled: Boolean = true,
    val editorFont: EditorFontOption = EditorFontOption.JETBRAINS_MONO,
    val editorFontSizeSp: Int = 14,
    val tabSize: Int = 2,
    val lineNumbers: Boolean = true,
    val wordWrap: Boolean = false,
    val syntaxTheme: SyntaxThemeOption = SyntaxThemeOption.MIDNIGHT_VIOLET,
    val autoSave: Boolean = true,
    val aiTemperature: Float = 0.4f,
    val maxContextFiles: Int = 8,
    val streamResponses: Boolean = true,
    val deepThinkingEnabled: Boolean = true,
    val permissionMode: PermissionMode = PermissionMode.ASK_EVERY_TIME,
    val allowReadFiles: Boolean = true,
    val allowCreateFiles: Boolean = true,
    val allowEditFiles: Boolean = true,
    val allowDeleteFiles: Boolean = false,
    val allowRenameFiles: Boolean = false,
    val allowSearchFiles: Boolean = true,
    val allowPreviewDiagnostics: Boolean = true,
    val allowNetworkAccess: Boolean = true,
    val allowRunPreviewTasks: Boolean = true,
    val activeProjectId: String? = null
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val STARTUP_SCREEN = stringPreferencesKey("startup_screen")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val EDITOR_FONT = stringPreferencesKey("editor_font")
        val EDITOR_FONT_SIZE = intPreferencesKey("editor_font_size")
        val TAB_SIZE = intPreferencesKey("tab_size")
        val LINE_NUMBERS = booleanPreferencesKey("line_numbers")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val SYNTAX_THEME = stringPreferencesKey("syntax_theme")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val AI_TEMPERATURE = floatPreferencesKey("ai_temperature")
        val MAX_CONTEXT_FILES = intPreferencesKey("max_context_files")
        val STREAM_RESPONSES = booleanPreferencesKey("stream_responses")
        val DEEP_THINKING = booleanPreferencesKey("deep_thinking")
        val PERMISSION_MODE = stringPreferencesKey("permission_mode")
        val ALLOW_READ = booleanPreferencesKey("allow_read")
        val ALLOW_CREATE = booleanPreferencesKey("allow_create")
        val ALLOW_EDIT = booleanPreferencesKey("allow_edit")
        val ALLOW_DELETE = booleanPreferencesKey("allow_delete")
        val ALLOW_RENAME = booleanPreferencesKey("allow_rename")
        val ALLOW_SEARCH = booleanPreferencesKey("allow_search")
        val ALLOW_PREVIEW_DIAG = booleanPreferencesKey("allow_preview_diag")
        val ALLOW_NETWORK = booleanPreferencesKey("allow_network")
        val ALLOW_RUN_PREVIEW = booleanPreferencesKey("allow_run_preview")
        val ACTIVE_PROJECT_ID = stringPreferencesKey("active_project_id")
    }

    val settingsFlow: Flow<WebforgeSettings> = context.dataStore.data.map { prefs ->
        WebforgeSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            language = prefs[Keys.LANGUAGE] ?: "English",
            startupScreen = prefs[Keys.STARTUP_SCREEN]?.let { runCatching { StartupScreen.valueOf(it) }.getOrNull() } ?: StartupScreen.HOME,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            editorFont = prefs[Keys.EDITOR_FONT]?.let { runCatching { EditorFontOption.valueOf(it) }.getOrNull() } ?: EditorFontOption.JETBRAINS_MONO,
            editorFontSizeSp = prefs[Keys.EDITOR_FONT_SIZE] ?: 14,
            tabSize = prefs[Keys.TAB_SIZE] ?: 2,
            lineNumbers = prefs[Keys.LINE_NUMBERS] ?: true,
            wordWrap = prefs[Keys.WORD_WRAP] ?: false,
            syntaxTheme = prefs[Keys.SYNTAX_THEME]?.let { runCatching { SyntaxThemeOption.valueOf(it) }.getOrNull() } ?: SyntaxThemeOption.MIDNIGHT_VIOLET,
            autoSave = prefs[Keys.AUTO_SAVE] ?: true,
            aiTemperature = prefs[Keys.AI_TEMPERATURE] ?: 0.4f,
            maxContextFiles = prefs[Keys.MAX_CONTEXT_FILES] ?: 8,
            streamResponses = prefs[Keys.STREAM_RESPONSES] ?: true,
            deepThinkingEnabled = prefs[Keys.DEEP_THINKING] ?: true,
            permissionMode = prefs[Keys.PERMISSION_MODE]?.let { runCatching { PermissionMode.valueOf(it) }.getOrNull() } ?: PermissionMode.ASK_EVERY_TIME,
            allowReadFiles = prefs[Keys.ALLOW_READ] ?: true,
            allowCreateFiles = prefs[Keys.ALLOW_CREATE] ?: true,
            allowEditFiles = prefs[Keys.ALLOW_EDIT] ?: true,
            allowDeleteFiles = prefs[Keys.ALLOW_DELETE] ?: false,
            allowRenameFiles = prefs[Keys.ALLOW_RENAME] ?: false,
            allowSearchFiles = prefs[Keys.ALLOW_SEARCH] ?: true,
            allowPreviewDiagnostics = prefs[Keys.ALLOW_PREVIEW_DIAG] ?: true,
            allowNetworkAccess = prefs[Keys.ALLOW_NETWORK] ?: true,
            allowRunPreviewTasks = prefs[Keys.ALLOW_RUN_PREVIEW] ?: true,
            activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID]
        )
    }

    suspend fun updateSettings(transform: (WebforgeSettings) -> WebforgeSettings) {
        context.dataStore.edit { prefs ->
            val current = WebforgeSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
                language = prefs[Keys.LANGUAGE] ?: "English",
                startupScreen = prefs[Keys.STARTUP_SCREEN]?.let { runCatching { StartupScreen.valueOf(it) }.getOrNull() } ?: StartupScreen.HOME,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                editorFont = prefs[Keys.EDITOR_FONT]?.let { runCatching { EditorFontOption.valueOf(it) }.getOrNull() } ?: EditorFontOption.JETBRAINS_MONO,
                editorFontSizeSp = prefs[Keys.EDITOR_FONT_SIZE] ?: 14,
                tabSize = prefs[Keys.TAB_SIZE] ?: 2,
                lineNumbers = prefs[Keys.LINE_NUMBERS] ?: true,
                wordWrap = prefs[Keys.WORD_WRAP] ?: false,
                syntaxTheme = prefs[Keys.SYNTAX_THEME]?.let { runCatching { SyntaxThemeOption.valueOf(it) }.getOrNull() } ?: SyntaxThemeOption.MIDNIGHT_VIOLET,
                autoSave = prefs[Keys.AUTO_SAVE] ?: true,
                aiTemperature = prefs[Keys.AI_TEMPERATURE] ?: 0.4f,
                maxContextFiles = prefs[Keys.MAX_CONTEXT_FILES] ?: 8,
                streamResponses = prefs[Keys.STREAM_RESPONSES] ?: true,
                deepThinkingEnabled = prefs[Keys.DEEP_THINKING] ?: true,
                permissionMode = prefs[Keys.PERMISSION_MODE]?.let { runCatching { PermissionMode.valueOf(it) }.getOrNull() } ?: PermissionMode.ASK_EVERY_TIME,
                allowReadFiles = prefs[Keys.ALLOW_READ] ?: true,
                allowCreateFiles = prefs[Keys.ALLOW_CREATE] ?: true,
                allowEditFiles = prefs[Keys.ALLOW_EDIT] ?: true,
                allowDeleteFiles = prefs[Keys.ALLOW_DELETE] ?: false,
                allowRenameFiles = prefs[Keys.ALLOW_RENAME] ?: false,
                allowSearchFiles = prefs[Keys.ALLOW_SEARCH] ?: true,
                allowPreviewDiagnostics = prefs[Keys.ALLOW_PREVIEW_DIAG] ?: true,
                allowNetworkAccess = prefs[Keys.ALLOW_NETWORK] ?: true,
                allowRunPreviewTasks = prefs[Keys.ALLOW_RUN_PREVIEW] ?: true,
                activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID]
            )
            val updated = transform(current)
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.LANGUAGE] = updated.language
            prefs[Keys.STARTUP_SCREEN] = updated.startupScreen.name
            prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedback
            prefs[Keys.ANIMATIONS_ENABLED] = updated.animationsEnabled
            prefs[Keys.EDITOR_FONT] = updated.editorFont.name
            prefs[Keys.EDITOR_FONT_SIZE] = updated.editorFontSizeSp
            prefs[Keys.TAB_SIZE] = updated.tabSize
            prefs[Keys.LINE_NUMBERS] = updated.lineNumbers
            prefs[Keys.WORD_WRAP] = updated.wordWrap
            prefs[Keys.SYNTAX_THEME] = updated.syntaxTheme.name
            prefs[Keys.AUTO_SAVE] = updated.autoSave
            prefs[Keys.AI_TEMPERATURE] = updated.aiTemperature
            prefs[Keys.MAX_CONTEXT_FILES] = updated.maxContextFiles
            prefs[Keys.STREAM_RESPONSES] = updated.streamResponses
            prefs[Keys.DEEP_THINKING] = updated.deepThinkingEnabled
            prefs[Keys.PERMISSION_MODE] = updated.permissionMode.name
            prefs[Keys.ALLOW_READ] = updated.allowReadFiles
            prefs[Keys.ALLOW_CREATE] = updated.allowCreateFiles
            prefs[Keys.ALLOW_EDIT] = updated.allowEditFiles
            prefs[Keys.ALLOW_DELETE] = updated.allowDeleteFiles
            prefs[Keys.ALLOW_RENAME] = updated.allowRenameFiles
            prefs[Keys.ALLOW_SEARCH] = updated.allowSearchFiles
            prefs[Keys.ALLOW_PREVIEW_DIAG] = updated.allowPreviewDiagnostics
            prefs[Keys.ALLOW_NETWORK] = updated.allowNetworkAccess
            prefs[Keys.ALLOW_RUN_PREVIEW] = updated.allowRunPreviewTasks
            if (updated.activeProjectId != null) {
                prefs[Keys.ACTIVE_PROJECT_ID] = updated.activeProjectId
            } else {
                prefs.remove(Keys.ACTIVE_PROJECT_ID)
            }
        }
    }

    suspend fun setActiveProjectId(projectId: String?) {
        updateSettings { it.copy(activeProjectId = projectId) }
    }
}
