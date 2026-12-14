package com.example.feature

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.WebforgeAppContainer
import com.example.core.database.EditorDraftEntity
import com.example.core.database.FileHistoryEntity
import com.example.core.database.ProjectEntity
import com.example.core.datastore.WebforgeSettings
import com.example.core.diagnostics.CodeDiagnostic
import com.example.core.diagnostics.CodeDiagnosticsAndFormatter
import com.example.core.storage.ProjectFileNode
import com.example.core.storage.ProjectTemplate
import com.example.core.storage.SearchMatch
import com.example.feature.preview.PreviewConsoleEntry
import com.example.feature.preview.PreviewViewportMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class EditorTabState(
    val relativePath: String,
    val content: String,
    val savedContent: String,
    val language: String,
    val cursorLine: Int = 1,
    val cursorCol: Int = 1,
    val diagnostics: List<CodeDiagnostic> = emptyList(),
    val recoveredFromDraft: Boolean = false
) {
    val isDirty: Boolean get() = content != savedContent
    val fileName: String get() = relativePath.substringAfterLast('/')
}

class IdeWorkspaceViewModel(
    private val container: WebforgeAppContainer
) : ViewModel() {

    val projects: StateFlow<List<ProjectEntity>> = container.projectRepository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<WebforgeSettings> = container.settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WebforgeSettings())

    private val _activeProject = MutableStateFlow<ProjectEntity?>(null)
    val activeProject: StateFlow<ProjectEntity?> = _activeProject.asStateFlow()

    private val _projectFiles = MutableStateFlow<List<ProjectFileNode>>(emptyList())
    val projectFiles: StateFlow<List<ProjectFileNode>> = _projectFiles.asStateFlow()

    private val _openTabs = MutableStateFlow<List<EditorTabState>>(emptyList())
    val openTabs: StateFlow<List<EditorTabState>> = _openTabs.asStateFlow()

    private val _activeTabPath = MutableStateFlow<String?>(null)
    val activeTabPath: StateFlow<String?> = _activeTabPath.asStateFlow()

    private val _searchMatches = MutableStateFlow<List<SearchMatch>>(emptyList())
    val searchMatches: StateFlow<List<SearchMatch>> = _searchMatches.asStateFlow()

    private val _consoleEntries = MutableStateFlow<List<PreviewConsoleEntry>>(emptyList())
    val consoleEntries: StateFlow<List<PreviewConsoleEntry>> = _consoleEntries.asStateFlow()

    private val _previewViewportMode = MutableStateFlow(PreviewViewportMode.MOBILE)
    val previewViewportMode: StateFlow<PreviewViewportMode> = _previewViewportMode.asStateFlow()

    private val _previewLandscape = MutableStateFlow(false)
    val previewLandscape: StateFlow<Boolean> = _previewLandscape.asStateFlow()

    private val _previewReloadToken = MutableStateFlow(0)
    val previewReloadToken: StateFlow<Int> = _previewReloadToken.asStateFlow()

    private val _recentFiles = MutableStateFlow<List<String>>(emptyList())
    val recentFiles: StateFlow<List<String>> = _recentFiles.asStateFlow()

    private val _fileHistory = MutableStateFlow<List<FileHistoryEntity>>(emptyList())
    val fileHistory: StateFlow<List<FileHistoryEntity>> = _fileHistory.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            container.projectRepository.ensureDefaultProjectSeeded()
            val all = container.projectRepository.allProjects.first()
            val savedActiveId = container.settingsRepository.settingsFlow.first().activeProjectId
            val target = all.firstOrNull { it.id == savedActiveId } ?: all.firstOrNull()
            if (target != null) {
                openProject(target.id)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun openProject(projectId: String) {
        viewModelScope.launch {
            val project = container.projectRepository.getProject(projectId) ?: return@launch
            container.projectRepository.openProject(projectId)
            _activeProject.value = project
            _consoleEntries.value = emptyList()
            _searchMatches.value = emptyList()
            _openTabs.value = emptyList()
            _activeTabPath.value = null

            val root = File(project.rootPath)
            val tree = container.fileRepository.listFileTree(root)
            _projectFiles.value = tree

            // Recover any unsaved drafts from previous session
            val drafts = container.database.draftDao().getDraftsForProject(projectId)
            if (drafts.isNotEmpty()) {
                val recoveredTabs = drafts.map { draft ->
                    val diskContent = container.fileRepository.readFile(root, draft.relativePath)
                    val lang = CodeDiagnosticsAndFormatter.detectLanguage(draft.relativePath)
                    EditorTabState(
                        relativePath = draft.relativePath,
                        content = draft.content,
                        savedContent = diskContent,
                        language = lang,
                        cursorLine = draft.cursorLine,
                        cursorCol = draft.cursorCol,
                        diagnostics = CodeDiagnosticsAndFormatter.analyze(draft.content, lang),
                        recoveredFromDraft = draft.content != diskContent
                    )
                }
                _openTabs.value = recoveredTabs
                _activeTabPath.value = recoveredTabs.first().relativePath
                if (recoveredTabs.any { it.recoveredFromDraft }) {
                    _statusMessage.value = "Recovered unsaved editor drafts."
                }
            } else {
                val entry = tree.firstOrNull { !it.isDirectory && it.relativePath == project.entryFile }
                    ?: tree.firstOrNull { !it.isDirectory }
                if (entry != null) {
                    openFile(entry.relativePath)
                }
            }
            refreshHistory(projectId)
            _previewReloadToken.update { it + 1 }
        }
    }

    fun refreshProjectFiles() {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            val root = File(project.rootPath)
            _projectFiles.value = container.fileRepository.listFileTree(root)
            container.projectRepository.refreshStats(project.id)
            _activeProject.value = container.projectRepository.getProject(project.id)
        }
    }

    private fun refreshHistory(projectId: String) {
        viewModelScope.launch {
            container.database.fileHistoryDao().observeRecentHistory(projectId).collect { list ->
                _fileHistory.value = list
            }
        }
    }

    fun openFile(relativePath: String) {
        val project = _activeProject.value ?: return
        val existing = _openTabs.value.firstOrNull { it.relativePath == relativePath }
        if (existing != null) {
            _activeTabPath.value = relativePath
            recordRecent(relativePath)
            return
        }
        viewModelScope.launch {
            val root = File(project.rootPath)
            val diskContent = runCatching { container.fileRepository.readFile(root, relativePath) }.getOrDefault("")
            val draft = container.database.draftDao().getDraftsForProject(project.id)
                .firstOrNull { it.relativePath == relativePath }
            val content = draft?.content ?: diskContent
            val lang = CodeDiagnosticsAndFormatter.detectLanguage(relativePath)
            val tab = EditorTabState(
                relativePath = relativePath,
                content = content,
                savedContent = diskContent,
                language = lang,
                cursorLine = draft?.cursorLine ?: 1,
                cursorCol = draft?.cursorCol ?: 1,
                diagnostics = CodeDiagnosticsAndFormatter.analyze(content, lang),
                recoveredFromDraft = draft != null && draft.content != diskContent
            )
            _openTabs.update { it + tab }
            _activeTabPath.value = relativePath
            recordRecent(relativePath)
        }
    }

    private fun recordRecent(path: String) {
        _recentFiles.update { list -> (listOf(path) + list.filterNot { it == path }).take(8) }
    }

    fun selectTab(relativePath: String) {
        _activeTabPath.value = relativePath
    }

    fun closeTab(relativePath: String) {
        _openTabs.update { list -> list.filterNot { it.relativePath == relativePath } }
        if (_activeTabPath.value == relativePath) {
            _activeTabPath.value = _openTabs.value.lastOrNull()?.relativePath
        }
    }

    fun updateActiveTabContent(newContent: String, line: Int, col: Int) {
        val path = _activeTabPath.value ?: return
        val project = _activeProject.value ?: return
        _openTabs.update { tabs ->
            tabs.map { tab ->
                if (tab.relativePath == path) {
                    tab.copy(
                        content = newContent,
                        cursorLine = line,
                        cursorCol = col,
                        diagnostics = CodeDiagnosticsAndFormatter.analyze(newContent, tab.language)
                    )
                } else tab
            }
        }
        viewModelScope.launch {
            container.database.draftDao().upsertDraft(
                EditorDraftEntity(
                    projectId = project.id,
                    relativePath = path,
                    content = newContent,
                    cursorLine = line,
                    cursorCol = col,
                    isDirty = true
                )
            )
        }
    }

    fun saveActiveTab(onSaved: () -> Unit = {}) {
        val path = _activeTabPath.value ?: return
        saveTab(path, onSaved)
    }

    fun saveTab(relativePath: String, onSaved: () -> Unit = {}) {
        val project = _activeProject.value ?: return
        val tab = _openTabs.value.firstOrNull { it.relativePath == relativePath } ?: return
        viewModelScope.launch {
            container.projectRepository.saveFileWithHistory(
                projectId = project.id,
                relativePath = relativePath,
                newContent = tab.content,
                source = "USER_SAVE"
            )
            _openTabs.update { tabs ->
                tabs.map {
                    if (it.relativePath == relativePath) it.copy(savedContent = tab.content, recoveredFromDraft = false)
                    else it
                }
            }
            refreshProjectFiles()
            _previewReloadToken.update { it + 1 }
            _statusMessage.value = "Saved $relativePath"
            onSaved()
        }
    }

    fun formatActiveTab() {
        val path = _activeTabPath.value ?: return
        val tab = _openTabs.value.firstOrNull { it.relativePath == path } ?: return
        val formatted = CodeDiagnosticsAndFormatter.formatCode(
            tab.content,
            tab.language,
            settings.value.tabSize
        )
        formatted.onSuccess { code ->
            updateActiveTabContent(code, tab.cursorLine, tab.cursorCol)
            _statusMessage.value = "Formatted ${tab.fileName}"
        }.onFailure { err ->
            _statusMessage.value = "Format error: ${err.message}"
        }
    }

    fun reloadOpenTabsFromDisk() {
        val project = _activeProject.value ?: return
        val root = File(project.rootPath)
        viewModelScope.launch {
            _openTabs.update { tabs ->
                tabs.map { tab ->
                    val disk = runCatching { container.fileRepository.readFile(root, tab.relativePath) }.getOrDefault(tab.content)
                    tab.copy(
                        content = disk,
                        savedContent = disk,
                        diagnostics = CodeDiagnosticsAndFormatter.analyze(disk, tab.language),
                        recoveredFromDraft = false
                    )
                }
            }
            refreshProjectFiles()
            _previewReloadToken.update { it + 1 }
        }
    }

    fun restoreFromHistory(history: FileHistoryEntity) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            container.projectRepository.saveFileWithHistory(
                projectId = project.id,
                relativePath = history.relativePath,
                newContent = history.previousContent,
                source = "RESTORE_BACKUP"
            )
            reloadOpenTabsFromDisk()
            _statusMessage.value = "Restored ${history.relativePath}"
        }
    }

    fun createFile(relativePath: String, initialContent: String = "") {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            runCatching {
                container.fileRepository.writeFile(File(project.rootPath), relativePath, initialContent)
            }.onSuccess {
                refreshProjectFiles()
                openFile(relativePath)
                _statusMessage.value = "Created $relativePath"
            }.onFailure {
                _statusMessage.value = it.message ?: "Failed to create file"
            }
        }
    }

    fun createFolder(relativePath: String) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            runCatching {
                container.fileRepository.createFolder(File(project.rootPath), relativePath)
            }.onSuccess {
                refreshProjectFiles()
                _statusMessage.value = "Created folder $relativePath"
            }.onFailure {
                _statusMessage.value = it.message ?: "Failed to create folder"
            }
        }
    }

    fun renameFile(fromPath: String, toPath: String) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            runCatching {
                container.fileRepository.renameOrMove(File(project.rootPath), fromPath, toPath)
            }.onSuccess { ok ->
                if (ok) {
                    _openTabs.update { tabs ->
                        tabs.map { if (it.relativePath == fromPath) it.copy(relativePath = toPath) else it }
                    }
                    if (_activeTabPath.value == fromPath) _activeTabPath.value = toPath
                    refreshProjectFiles()
                    _statusMessage.value = "Renamed to $toPath"
                } else {
                    _statusMessage.value = "Could not rename $fromPath"
                }
            }.onFailure {
                _statusMessage.value = it.message ?: "Rename failed"
            }
        }
    }

    fun duplicateFile(fromPath: String) {
        val project = _activeProject.value ?: return
        val ext = fromPath.substringAfterLast('.', "")
        val base = if (ext.isNotEmpty()) fromPath.removeSuffix(".$ext") else fromPath
        val dest = if (ext.isNotEmpty()) "${base}_copy.$ext" else "${base}_copy"
        viewModelScope.launch {
            runCatching {
                container.fileRepository.copyFile(File(project.rootPath), fromPath, dest)
            }.onSuccess {
                refreshProjectFiles()
                openFile(dest)
                _statusMessage.value = "Duplicated as $dest"
            }
        }
    }

    fun deleteFileOrFolder(relativePath: String) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            container.fileRepository.deletePath(File(project.rootPath), relativePath)
            closeTab(relativePath)
            refreshProjectFiles()
            _statusMessage.value = "Deleted $relativePath"
        }
    }

    fun searchInProject(query: String, useRegex: Boolean) {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            _searchMatches.value = container.fileRepository.searchInProject(
                File(project.rootPath),
                query = query,
                useRegex = useRegex
            )
        }
    }

    fun createProjectFromTemplate(name: String, template: ProjectTemplate, onCreated: (ProjectEntity) -> Unit = {}) {
        viewModelScope.launch {
            val created = container.projectRepository.createProjectFromTemplate(name, template)
            openProject(created.id)
            _statusMessage.value = "Created project '${created.name}'"
            onCreated(created)
        }
    }

    fun importZipProject(name: String, uri: Uri, onImported: (ProjectEntity) -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                container.projectRepository.importZipProject(name, uri)
            }.onSuccess { project ->
                openProject(project.id)
                _statusMessage.value = "Imported '${project.name}'"
                onImported(project)
            }.onFailure {
                _statusMessage.value = "ZIP import failed: ${it.message}"
            }
        }
    }

    fun importSafFolder(name: String, treeUri: Uri, onImported: (ProjectEntity) -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                container.projectRepository.importSafFolderProject(name, treeUri)
            }.onSuccess { project ->
                openProject(project.id)
                _statusMessage.value = "Imported folder '${project.name}'"
                onImported(project)
            }.onFailure {
                _statusMessage.value = "Folder import failed: ${it.message}"
            }
        }
    }

    fun renameProject(projectId: String, newName: String) {
        viewModelScope.launch {
            container.projectRepository.renameProject(projectId, newName)
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = container.projectRepository.getProject(projectId)
            }
            _statusMessage.value = "Project renamed"
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            val copy = container.projectRepository.duplicateProject(projectId)
            if (copy != null) {
                _statusMessage.value = "Duplicated '${copy.name}'"
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            container.projectRepository.deleteProject(projectId)
            if (_activeProject.value?.id == projectId) {
                val remaining = container.projectRepository.allProjects.first()
                if (remaining.isNotEmpty()) {
                    openProject(remaining.first().id)
                } else {
                    _activeProject.value = null
                    _projectFiles.value = emptyList()
                    _openTabs.value = emptyList()
                }
            }
            _statusMessage.value = "Project deleted"
        }
    }

    fun exportProjectToSaf(projectId: String, destUri: Uri) {
        viewModelScope.launch {
            val project = container.projectRepository.getProject(projectId) ?: return@launch
            val ok = runCatching {
                container.fileRepository.exportProjectToUri(File(project.rootPath), destUri)
            }.getOrDefault(false)
            _statusMessage.value = if (ok) "Exported ZIP archive" else "ZIP export failed"
        }
    }

    suspend fun getShareZipFile(projectId: String): File? =
        container.projectRepository.exportProjectForShare(projectId)

    fun setPreviewViewport(mode: PreviewViewportMode) {
        _previewViewportMode.value = mode
    }

    fun togglePreviewOrientation() {
        _previewLandscape.update { !it }
    }

    fun refreshPreview() {
        _previewReloadToken.update { it + 1 }
    }

    fun addConsoleEntry(entry: PreviewConsoleEntry) {
        _consoleEntries.update { (it + entry).takeLast(150) }
    }

    fun clearConsole() {
        _consoleEntries.value = emptyList()
    }

    fun updateSettings(transform: (WebforgeSettings) -> WebforgeSettings) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings(transform)
        }
    }
}

class WebforgeViewModelFactory(
    private val container: WebforgeAppContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(IdeWorkspaceViewModel::class.java) ->
                IdeWorkspaceViewModel(container) as T
            modelClass.isAssignableFrom(AgentViewModel::class.java) ->
                AgentViewModel(container) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
