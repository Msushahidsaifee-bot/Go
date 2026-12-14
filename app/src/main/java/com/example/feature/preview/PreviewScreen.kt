package com.example.feature.preview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.ProjectEntity
import com.example.core.storage.FileRepository
import com.example.core.storage.ProjectFileNode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WebforgeThemeExtras
import java.io.File

@Composable
fun PreviewScreen(
    activeProject: ProjectEntity?,
    projectFiles: List<ProjectFileNode>,
    fileRepository: FileRepository,
    viewportMode: PreviewViewportMode,
    isLandscape: Boolean,
    reloadToken: Int,
    consoleEntries: List<PreviewConsoleEntry>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSetViewport: (PreviewViewportMode) -> Unit,
    onToggleOrientation: () -> Unit,
    onAddConsoleEntry: (PreviewConsoleEntry) -> Unit,
    onClearConsole: () -> Unit,
    onAskAiToFixErrors: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFullscreen by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(true) }
    var selectedEntryFile by remember(activeProject?.id) {
        mutableStateOf(activeProject?.entryFile ?: "index.html")
    }
    var entryPickerOpen by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf("") }

    if (activeProject == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Select a project first to preview it.")
        }
        return
    }

    val htmlFiles = remember(projectFiles) {
        projectFiles.filter { !it.isDirectory && (it.name.endsWith(".html", true) || it.name.endsWith(".htm", true)) }
    }
    val errorCount = consoleEntries.count { it.level == "ERROR" }

    Column(modifier = modifier.fillMaxSize()) {
        if (!isFullscreen) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Box(modifier = Modifier.weight(1f).clickable { entryPickerOpen = true }) {
                        Column {
                            Text(activeProject.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = currentUrl.ifEmpty { "https://webforge.local/$selectedEntryFile" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        DropdownMenu(expanded = entryPickerOpen, onDismissRequest = { entryPickerOpen = false }) {
                            htmlFiles.forEach { file ->
                                DropdownMenuItem(
                                    text = { Text(file.relativePath) },
                                    onClick = {
                                        selectedEntryFile = file.relativePath
                                        entryPickerOpen = false
                                        onRefresh()
                                    }
                                )
                            }
                        }
                    }

                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("preview_refresh_btn")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Preview")
                    }
                    IconButton(onClick = onToggleOrientation, modifier = Modifier.testTag("preview_orientation_btn")) {
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = "Toggle Orientation")
                    }
                    IconButton(onClick = { showConsole = !showConsole }, modifier = Modifier.testTag("preview_console_btn")) {
                        Icon(
                            Icons.Rounded.Terminal,
                            contentDescription = "Toggle Console",
                            tint = if (errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { isFullscreen = true }, modifier = Modifier.testTag("preview_fullscreen_btn")) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen Preview")
                    }
                }
            }

            // Viewport mode selector bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewViewportMode.entries.forEach { mode ->
                    val selected = mode == viewportMode
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.clickable { onSetViewport(mode) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                when (mode) {
                                    PreviewViewportMode.MOBILE -> Icons.Rounded.PhoneAndroid
                                    PreviewViewportMode.TABLET -> Icons.Rounded.TabletAndroid
                                    PreviewViewportMode.DESKTOP -> Icons.Rounded.DesktopWindows
                                },
                                contentDescription = mode.label,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(mode.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    if (isLandscape) "Landscape" else "Portrait",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Isolated Preview Viewport Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF060913)),
            contentAlignment = Alignment.Center
        ) {
            val targetWidthDp = when (viewportMode) {
                PreviewViewportMode.MOBILE -> if (isLandscape) 680.dp else 390.dp
                PreviewViewportMode.TABLET -> if (isLandscape) 960.dp else 720.dp
                PreviewViewportMode.DESKTOP -> 1280.dp
            }
            val heightModifier = if (isLandscape && viewportMode == PreviewViewportMode.MOBILE) {
                Modifier.height(360.dp)
            } else {
                Modifier.fillMaxHeight()
            }

            Surface(
                shape = if (isFullscreen || viewportMode == PreviewViewportMode.DESKTOP) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp),
                border = if (isFullscreen) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .widthIn(max = targetWidthDp)
                    .fillMaxWidth()
                    .then(heightModifier)
                    .padding(if (isFullscreen) 0.dp else 6.dp)
            ) {
                IsolatedPreviewWebView(
                    projectRoot = File(activeProject.rootPath),
                    entryFile = selectedEntryFile,
                    reloadToken = reloadToken,
                    fileRepository = fileRepository,
                    onConsoleEntry = onAddConsoleEntry,
                    onPageLoaded = { url -> currentUrl = url },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isFullscreen) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(onClick = { isFullscreen = false }) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit Fullscreen")
                    }
                }
            }
        }

        // Live Console & Error Reporting Drawer
        AnimatedVisibility(visible = showConsole && !isFullscreen) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 210.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Console (${consoleEntries.size}) • $errorCount errors",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (errorCount > 0) {
                                FilledTonalButton(onClick = onAskAiToFixErrors) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Fix with AI")
                                }
                            }
                            IconButton(onClick = onClearConsole, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.ClearAll, contentDescription = "Clear Console", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (consoleEntries.isEmpty()) {
                        Text(
                            "Console output and JavaScript errors from your isolated preview will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(consoleEntries, key = { it.id }) { entry ->
                                val color = when (entry.level) {
                                    "ERROR" -> MaterialTheme.colorScheme.error
                                    "WARN" -> WebforgeThemeExtras.colors.warning
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                                Text(
                                    text = "[${entry.level}] ${if (entry.source.isNotEmpty()) "${entry.source}:${entry.line} " else ""}${entry.message}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
