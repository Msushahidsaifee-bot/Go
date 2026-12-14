package com.example.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Css
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Html
import androidx.compose.material.icons.rounded.Javascript
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.ProjectEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.InputPromptDialog
import com.example.ui.components.WebforgeBadge
import com.example.ui.components.WebforgeCard
import com.example.ui.components.formatRelativeDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    onCreateNewProject: () -> Unit,
    onOpenProjects: () -> Unit,
    onImportProject: () -> Unit,
    onStartWithAi: () -> Unit,
    onOpenEditor: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenProjectById: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onShareProject: (String) -> Unit,
    onOpenDevTool: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectEntity?>(null) }

    val totalFiles = remember(projects) { projects.sumOf { it.fileCount } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Welcome Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hero_webforge_banner_1797215100714),
                    contentDescription = "Webforge developer studio banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xAA0B1020),
                                    Color(0xEE0B1020)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WebforgeBadge(
                                text = "WEBFORGE IDE",
                                color = Color(0xFF22D3EE),
                                containerColor = Color(0x3322D3EE)
                            )
                            WebforgeBadge(
                                text = "LOCAL-FIRST",
                                color = Color(0xFFC4B5FD),
                                containerColor = Color(0x338B5CF6)
                            )
                        }

                        Column {
                            Text(
                                "Build & Ship Web Apps on Mobile",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${projects.size} projects • $totalFiles files • Isolated live preview",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onCreateNewProject,
                                modifier = Modifier.testTag("home_create_project_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("New Project")
                            }
                            FilledTonalButton(
                                onClick = onStartWithAi,
                                modifier = Modifier.testTag("home_start_ai_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Agent")
                            }
                        }
                    }
                }
            }
        }

        // Active / Recently Opened Project
        if (activeProject != null) {
            item {
                WebforgeCard(
                    onClick = onOpenEditor,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Code,
                                    contentDescription = "Active project",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "ACTIVE WORKSPACE",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                activeProject.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${activeProject.projectType} • ${activeProject.fileCount} files",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenPreview,
                            modifier = Modifier.testTag("home_active_preview_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preview")
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            Text("Quick Actions", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                maxItemsInEachRow = 3,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTile(
                    title = "New Project",
                    icon = Icons.Rounded.Add,
                    tint = MaterialTheme.colorScheme.primary,
                    testTag = "qa_new_project",
                    modifier = Modifier.weight(1f),
                    onClick = onCreateNewProject
                )
                QuickActionTile(
                    title = "Open Existing",
                    icon = Icons.Rounded.FolderOpen,
                    tint = MaterialTheme.colorScheme.secondary,
                    testTag = "qa_open_existing",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenProjects
                )
                QuickActionTile(
                    title = "Import",
                    icon = Icons.Rounded.UploadFile,
                    tint = MaterialTheme.colorScheme.tertiary,
                    testTag = "qa_import",
                    modifier = Modifier.weight(1f),
                    onClick = onImportProject
                )
                QuickActionTile(
                    title = "Start with AI",
                    icon = Icons.Rounded.AutoAwesome,
                    tint = MaterialTheme.colorScheme.primary,
                    testTag = "qa_start_ai",
                    modifier = Modifier.weight(1f),
                    onClick = onStartWithAi
                )
                QuickActionTile(
                    title = "Code Editor",
                    icon = Icons.Rounded.Code,
                    tint = MaterialTheme.colorScheme.secondary,
                    testTag = "qa_code_editor",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenEditor
                )
                QuickActionTile(
                    title = "Preview Site",
                    icon = Icons.Rounded.Web,
                    tint = MaterialTheme.colorScheme.tertiary,
                    testTag = "qa_preview_site",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPreview
                )
            }
        }

        // Developer Tools Strip
        item {
            Text("Developer Tools", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            val tools = listOf(
                Triple("HTML Playground", Icons.Rounded.Html, 0),
                Triple("CSS Playground", Icons.Rounded.Css, 1),
                Triple("JS Playground", Icons.Rounded.Javascript, 2),
                Triple("JSON Formatter", Icons.Rounded.DataObject, 3),
                Triple("Code Beautifier", Icons.Rounded.AutoFixHigh, 4),
                Triple("Color Picker", Icons.Rounded.ColorLens, 5),
                Triple("Website Preview", Icons.Rounded.Web, -1)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tools) { (title, icon, tabIndex) ->
                    WebforgeCard(
                        onClick = {
                            if (tabIndex == -1) onOpenPreview() else onOpenDevTool(tabIndex)
                        },
                        modifier = Modifier.width(148.dp)
                    ) {
                        Icon(
                            icon,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(
                            "Open tool",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Recent Projects
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Projects", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${projects.size} local",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(projects.take(6), key = { it.id }) { project ->
            var menuExpanded by remember { mutableStateOf(false) }
            WebforgeCard(
                onClick = {
                    onOpenProjectById(project.id)
                    onOpenEditor()
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Web,
                                contentDescription = project.name,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            project.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${project.projectType} • ${project.fileCount} files • ${formatRelativeDate(project.lastOpenedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Project actions")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open in Editor") },
                                leadingIcon = { Icon(Icons.Rounded.Code, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenProjectById(project.id)
                                    onOpenEditor()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                                onClick = {
                                    menuExpanded = false
                                    renameTarget = project
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicateProject(project.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share ZIP") },
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                onClick = {
                                    menuExpanded = false
                                    onShareProject(project.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete") },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                onClick = {
                                    menuExpanded = false
                                    deleteTarget = project
                                }
                            )
                        }
                    }
                }
            }
        }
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
            message = "This permanently removes the project directory and local files.",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteProject(target.id)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    WebforgeCard(
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
