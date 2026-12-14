package com.example.feature.projects

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.ProjectEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.InputPromptDialog
import com.example.ui.components.WebforgeBadge
import com.example.ui.components.WebforgeCard
import com.example.ui.components.formatRelativeDate

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    activeProjectId: String?,
    onCreateNewProject: () -> Unit,
    onOpenProjectInEditor: (String) -> Unit,
    onPreviewProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onImportZip: (String, Uri) -> Unit,
    onImportSafFolder: (String, Uri) -> Unit,
    onExportZipSaf: (String, Uri) -> Unit,
    onShareZip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var exportProjectId by remember { mutableStateOf<String?>(null) }
    var pendingZipUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFolderUri by remember { mutableStateOf<Uri?>(null) }

    val zipImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingZipUri = uri
    }

    val folderImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            pendingFolderUri = uri
        }
    }

    val zipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val pid = exportProjectId
        if (uri != null && pid != null) {
            onExportZipSaf(pid, uri)
        }
        exportProjectId = null
    }

    val filtered = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) projects
        else projects.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.projectType.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Projects", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Create from templates, import local folders via SAF, or package ZIP archives.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateNewProject,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("projects_create_btn")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Template")
                }
                FilledTonalButton(
                    onClick = { zipImportLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed")) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("projects_import_zip_btn")
                ) {
                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import ZIP")
                }
                OutlinedButton(
                    onClick = { folderImportLauncher.launch(null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("projects_import_folder_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Folder")
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search projects by name or type...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                WebforgeCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.Web,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No matching projects", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Create a new website from a template or import an existing ZIP/folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { project ->
                var menuOpen by remember { mutableStateOf(false) }
                val isActive = project.id == activeProjectId
                WebforgeCard(
                    onClick = { onOpenProjectInEditor(project.id) },
                    containerColor = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Code,
                                    contentDescription = project.name,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    project.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isActive) {
                                    WebforgeBadge("Active")
                                }
                            }
                            Text(
                                "${project.projectType} • ${project.fileCount} files • Entry: ${project.entryFile}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Updated ${formatRelativeDate(project.updatedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onPreviewProject(project.id) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview ${project.name}")
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "More project options")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Open in Editor") },
                                    leadingIcon = { Icon(Icons.Rounded.Code, null) },
                                    onClick = { menuOpen = false; onOpenProjectInEditor(project.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                                    onClick = { menuOpen = false; renameTarget = project }
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplicate") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = { menuOpen = false; onDuplicateProject(project.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export ZIP (Save As)") },
                                    leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                                    onClick = {
                                        menuOpen = false
                                        exportProjectId = project.id
                                        zipExportLauncher.launch("${project.name}.zip")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share ZIP") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    onClick = { menuOpen = false; onShareZip(project.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                    onClick = { menuOpen = false; deleteTarget = project }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingZipUri?.let { uri ->
        InputPromptDialog(
            title = "Import ZIP Project",
            label = "Project Name",
            initialValue = "Imported Site",
            confirmLabel = "Import",
            onDismiss = { pendingZipUri = null },
            onConfirm = { name ->
                onImportZip(name, uri)
                pendingZipUri = null
            }
        )
    }

    pendingFolderUri?.let { uri ->
        InputPromptDialog(
            title = "Import Folder via SAF",
            label = "Project Name",
            initialValue = "Local Folder Project",
            confirmLabel = "Import",
            onDismiss = { pendingFolderUri = null },
            onConfirm = { name ->
                onImportSafFolder(name, uri)
                pendingFolderUri = null
            }
        )
    }

    renameTarget?.let { target ->
        InputPromptDialog(
            title = "Rename Project",
            label = "Project Name",
            initialValue = target.name,
            confirmLabel = "Save",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRenameProject(target.id, newName)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete '${target.name}'?",
            message = "This will permanently remove all local project files from Webforge.",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteProject(target.id)
                deleteTarget = null
            }
        )
    }
}
