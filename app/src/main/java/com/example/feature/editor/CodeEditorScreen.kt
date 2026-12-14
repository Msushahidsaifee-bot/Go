package com.example.feature.editor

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.FileHistoryEntity
import com.example.core.database.ProjectEntity
import com.example.core.datastore.WebforgeSettings
import com.example.core.storage.ProjectFileNode
import com.example.core.storage.SearchMatch
import com.example.feature.EditorTabState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.InputPromptDialog
import com.example.ui.components.fileIconFor
import com.example.ui.components.formatRelativeDate
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WebforgeThemeExtras
import kotlinx.coroutines.launch

@Composable
fun CodeEditorScreen(
    activeProject: ProjectEntity?,
    projectFiles: List<ProjectFileNode>,
    openTabs: List<EditorTabState>,
    activeTabPath: String?,
    recentFiles: List<String>,
    searchMatches: List<SearchMatch>,
    fileHistory: List<FileHistoryEntity>,
    settings: WebforgeSettings,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onContentChanged: (String, Int, Int) -> Unit,
    onSaveActiveTab: () -> Unit,
    onFormatActiveTab: () -> Unit,
    onCreateFile: (String, String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFile: (String, String) -> Unit,
    onDuplicateFile: (String) -> Unit,
    onDeleteFileOrFolder: (String) -> Unit,
    onSearchProject: (String, Boolean) -> Unit,
    onRestoreHistory: (FileHistoryEntity) -> Unit,
    onUpdateSettings: ((WebforgeSettings) -> WebforgeSettings) -> Unit,
    onRunPreview: () -> Unit,
    onOpenAiAgent: () -> Unit,
    onOpenProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val commandHandle = remember { EditorCommandHandle() }

    var showFindReplace by remember { mutableStateOf(false) }
    var showDiagnosticsPanel by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showCreateFileDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showGoToLineDialog by remember { mutableStateOf(false) }
    var showProjectSearchDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var renameTargetNode by remember { mutableStateOf<ProjectFileNode?>(null) }
    var deleteTargetNode by remember { mutableStateOf<ProjectFileNode?>(null) }

    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }

    val activeTab = openTabs.firstOrNull { it.relativePath == activeTabPath }

    if (activeProject == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("No Project Open", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text("Select or create a web project to start coding.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onOpenProjects) { Text("Browse Projects") }
            }
        }
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                Column(modifier = Modifier.fillMaxHeight().padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EXPLORER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            Text(activeProject.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row {
                            IconButton(
                                onClick = { showCreateFileDialog = true },
                                modifier = Modifier.testTag("explorer_new_file_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "New File")
                            }
                            IconButton(
                                onClick = { showCreateFolderDialog = true },
                                modifier = Modifier.testTag("explorer_new_folder_btn")
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder")
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    if (recentFiles.isNotEmpty()) {
                        Text("Recent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            items(recentFiles.take(4)) { path ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable {
                                        onOpenFile(path)
                                        scope.launch { drawerState.close() }
                                    }
                                ) {
                                    Text(
                                        path.substringAfterLast('/'),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(projectFiles, key = { it.relativePath }) { node ->
                            var nodeMenu by remember { mutableStateOf(false) }
                            val isSelected = node.relativePath == activeTabPath
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!node.isDirectory) {
                                            onOpenFile(node.relativePath)
                                            scope.launch { drawerState.close() }
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = (8 + node.depth * 14).dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = fileIconFor(node.name, node.isDirectory),
                                        contentDescription = node.name,
                                        tint = if (node.isDirectory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        node.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box {
                                        IconButton(onClick = { nodeMenu = true }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = "File actions", modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = nodeMenu, onDismissRequest = { nodeMenu = false }) {
                                            DropdownMenuItem(
                                                text = { Text("Rename / Move") },
                                                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                                                onClick = { nodeMenu = false; renameTargetNode = node }
                                            )
                                            if (!node.isDirectory) {
                                                DropdownMenuItem(
                                                    text = { Text("Duplicate") },
                                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                                    onClick = { nodeMenu = false; onDuplicateFile(node.relativePath) }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("Delete") },
                                                leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                                onClick = { nodeMenu = false; deleteTargetNode = node }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Column(modifier = modifier.fillMaxSize()) {
            // Editor Toolbar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier.testTag("editor_explorer_btn")
                    ) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Project Explorer")
                    }
                    IconButton(
                        onClick = onSaveActiveTab,
                        modifier = Modifier.testTag("editor_save_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Save,
                            contentDescription = "Save File",
                            tint = if (activeTab?.isDirty == true) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { commandHandle.undo() },
                        modifier = Modifier.testTag("editor_undo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { commandHandle.redo() },
                        modifier = Modifier.testTag("editor_redo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = { showFindReplace = !showFindReplace },
                        modifier = Modifier.testTag("editor_find_btn")
                    ) {
                        Icon(Icons.Rounded.FindReplace, contentDescription = "Find and Replace")
                    }
                    IconButton(
                        onClick = onFormatActiveTab,
                        modifier = Modifier.testTag("editor_format_btn")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Format Code")
                    }
                    IconButton(
                        onClick = {
                            onSaveActiveTab()
                            onRunPreview()
                        },
                        modifier = Modifier.testTag("editor_run_preview_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview Website", tint = WebforgeThemeExtras.colors.success)
                    }
                    IconButton(
                        onClick = onOpenAiAgent,
                        modifier = Modifier.testTag("editor_ai_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Assistant", tint = MaterialTheme.colorScheme.primary)
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More Editor Options")
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Search Across Files") },
                                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                onClick = { showMoreMenu = false; showProjectSearchDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Go to Line") },
                                leadingIcon = { Icon(Icons.Rounded.BugReport, null) },
                                onClick = { showMoreMenu = false; showGoToLineDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Select All") },
                                leadingIcon = { Icon(Icons.Rounded.SelectAll, null) },
                                onClick = { showMoreMenu = false; commandHandle.selectAll() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (settings.wordWrap) "Disable Word Wrap" else "Enable Word Wrap") },
                                leadingIcon = { Icon(Icons.Rounded.WrapText, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onUpdateSettings { it.copy(wordWrap = !it.wordWrap) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Increase Font Size (${settings.editorFontSizeSp + 1}sp)") },
                                onClick = {
                                    showMoreMenu = false
                                    onUpdateSettings { it.copy(editorFontSizeSp = (it.editorFontSizeSp + 1).coerceAtMost(24)) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Decrease Font Size (${settings.editorFontSizeSp - 1}sp)") },
                                onClick = {
                                    showMoreMenu = false
                                    onUpdateSettings { it.copy(editorFontSizeSp = (it.editorFontSizeSp - 1).coerceAtLeast(10)) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Local Change History") },
                                leadingIcon = { Icon(Icons.Rounded.History, null) },
                                onClick = { showMoreMenu = false; showHistoryDialog = true }
                            )
                        }
                    }
                }
            }

            // Find & Replace Bar
            AnimatedVisibility(visible = showFindReplace) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = findText,
                                onValueChange = {
                                    findText = it
                                    commandHandle.setSearch(it)
                                },
                                label = { Text("Find") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = replaceText,
                                onValueChange = { replaceText = it },
                                label = { Text("Replace") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = {
                                commandHandle.replaceAll(findText, replaceText)
                            }) { Text("Replace All") }
                            TextButton(onClick = {
                                findText = ""
                                commandHandle.setSearch("")
                                showFindReplace = false
                            }) { Text("Close") }
                        }
                    }
                }
            }

            // File Tabs Strip
            if (openTabs.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(openTabs, key = { it.relativePath }) { tab ->
                        val selected = tab.relativePath == activeTabPath
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.clickable { onSelectTab(tab.relativePath) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Icon(
                                    fileIconFor(tab.fileName, false),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    tab.fileName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                if (tab.isDirty) {
                                    Spacer(Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                    )
                                }
                                IconButton(
                                    onClick = { onCloseTab(tab.relativePath) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close ${tab.fileName}", modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Main Editor Canvas
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (activeTab != null) {
                    WebViewCodeEditor(
                        fileKey = "${activeProject.id}:${activeTab.relativePath}",
                        content = activeTab.content,
                        language = activeTab.language,
                        settings = settings,
                        errorLines = activeTab.diagnostics.map { it.line },
                        commandHandle = commandHandle,
                        onContentChanged = onContentChanged,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No File Tab Open", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { scope.launch { drawerState.open() } }) {
                            Text("Open File Explorer")
                        }
                    }
                }
            }

            // Quick Coding Symbol Accessory Strip
            if (activeTab != null) {
                val quickSymbols = listOf("  " to "TAB", "<" to "<", ">" to ">", "/" to "/", "{" to "{", "}" to "}", "(" to "(", ")" to ")", ";" to ";", ":" to ":", "=" to "=", "\"" to "\"", "'" to "'")
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(quickSymbols) { (snippet, label) ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.clickable { commandHandle.insertSnippet(snippet) }
                        ) {
                            Text(
                                text = label,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Collapsible Diagnostics Panel
            AnimatedVisibility(visible = showDiagnosticsPanel && activeTab != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Diagnostics (${activeTab?.diagnostics?.size ?: 0})", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { showDiagnosticsPanel = false }) { Text("Hide") }
                        }
                        val diags = activeTab?.diagnostics.orEmpty()
                        if (diags.isEmpty()) {
                            Text("No syntax diagnostics detected.", style = MaterialTheme.typography.bodySmall, color = WebforgeThemeExtras.colors.success)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(diags) { d ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { commandHandle.goToLine(d.line) }
                                            .padding(vertical = 3.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ErrorOutline,
                                            contentDescription = d.severity,
                                            tint = if (d.severity == "ERROR") MaterialTheme.colorScheme.error else WebforgeThemeExtras.colors.warning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Ln ${d.line}: ${d.message}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom IDE Status Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeTab != null) "Ln ${activeTab.cursorLine}, Col ${activeTab.cursorCol} • ${activeTab.language.uppercase()}" else "Idle",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.clickable { showDiagnosticsPanel = !showDiagnosticsPanel }
                    ) {
                        val diagCount = activeTab?.diagnostics?.size ?: 0
                        Text(
                            text = "$diagCount issues",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (diagCount > 0) WebforgeThemeExtras.colors.warning else WebforgeThemeExtras.colors.success
                        )
                        Text("Tab ${settings.tabSize}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (showCreateFileDialog) {
        InputPromptDialog(
            title = "New File",
            label = "Relative Path (e.g. components/card.html)",
            initialValue = "new_file.html",
            confirmLabel = "Create",
            onDismiss = { showCreateFileDialog = false },
            onConfirm = { path ->
                onCreateFile(path, "")
                showCreateFileDialog = false
            }
        )
    }

    if (showCreateFolderDialog) {
        InputPromptDialog(
            title = "New Folder",
            label = "Folder Path (e.g. assets/images)",
            initialValue = "assets",
            confirmLabel = "Create",
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { path ->
                onCreateFolder(path)
                showCreateFolderDialog = false
            }
        )
    }

    if (showGoToLineDialog) {
        InputPromptDialog(
            title = "Go to Line",
            label = "Line Number",
            initialValue = "1",
            confirmLabel = "Jump",
            onDismiss = { showGoToLineDialog = false },
            onConfirm = { raw ->
                raw.toIntOrNull()?.let { commandHandle.goToLine(it) }
                showGoToLineDialog = false
            }
        )
    }

    renameTargetNode?.let { node ->
        InputPromptDialog(
            title = "Rename / Move",
            label = "New Relative Path",
            initialValue = node.relativePath,
            confirmLabel = "Rename",
            onDismiss = { renameTargetNode = null },
            onConfirm = { newPath ->
                onRenameFile(node.relativePath, newPath)
                renameTargetNode = null
            }
        )
    }

    deleteTargetNode?.let { node ->
        ConfirmDeleteDialog(
            title = "Delete '${node.name}'?",
            message = "This removes '${node.relativePath}' from the local project.",
            onDismiss = { deleteTargetNode = null },
            onConfirm = {
                onDeleteFileOrFolder(node.relativePath)
                deleteTargetNode = null
            }
        )
    }

    if (showProjectSearchDialog) {
        var query by remember { mutableStateOf("") }
        var regex by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showProjectSearchDialog = false },
            title = { Text("Search Across Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            onSearchProject(it, regex)
                        },
                        label = { Text("Search query") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = regex, onCheckedChange = {
                            regex = it
                            onSearchProject(query, it)
                        })
                        Text("Use Regular Expression", style = MaterialTheme.typography.bodySmall)
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(searchMatches) { m ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenFile(m.relativePath)
                                        showProjectSearchDialog = false
                                    }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("${m.relativePath}:${m.lineNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(m.linePreview, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectSearchDialog = false }) { Text("Close") }
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Local Change History") },
            text = {
                if (fileHistory.isEmpty()) {
                    Text("No saved backups yet. Backups are automatically created before saves and AI edits.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(fileHistory, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.relativePath, style = MaterialTheme.typography.labelLarge)
                                        Text("${item.source} • ${formatRelativeDate(item.timestamp)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = {
                                        onRestoreHistory(item)
                                        showHistoryDialog = false
                                    }) { Text("Restore") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
            }
        )
    }
}
