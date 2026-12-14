package com.example

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.WebforgeAppContainer
import com.example.core.datastore.StartupScreen
import com.example.feature.AgentViewModel
import com.example.feature.IdeWorkspaceViewModel
import com.example.feature.agent.AiAgentScreen
import com.example.feature.editor.CodeEditorScreen
import com.example.feature.home.HomeDashboardScreen
import com.example.feature.preview.PreviewScreen
import com.example.feature.projects.ProjectsScreen
import com.example.feature.settings.AgentPermissionsScreen
import com.example.feature.settings.AiProvidersScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.tools.DeveloperToolsScreen
import com.example.ui.components.NewProjectDialog
import com.example.ui.theme.WebforgeTheme
import kotlinx.coroutines.launch

object WebforgeRoutes {
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val EDITOR = "editor"
    const val AGENT = "agent"
    const val SETTINGS = "settings"
    const val PREVIEW = "preview"
    const val TOOLS = "tools/{tabIndex}"
    const val AI_PROVIDERS = "ai_providers"
    const val AGENT_PERMISSIONS = "agent_permissions"

    fun toolsRoute(tabIndex: Int) = "tools/$tabIndex"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topNavItems = listOf(
    TopNavItem(WebforgeRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(WebforgeRoutes.PROJECTS, "Projects", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy, "nav_projects"),
    TopNavItem(WebforgeRoutes.EDITOR, "Editor", Icons.Rounded.Code, Icons.Outlined.Code, "nav_editor"),
    TopNavItem(WebforgeRoutes.AGENT, "AI Agent", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_agent"),
    TopNavItem(WebforgeRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun WebforgeApp(
    container: WebforgeAppContainer,
    workspaceViewModel: IdeWorkspaceViewModel,
    agentViewModel: AgentViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by workspaceViewModel.settings.collectAsStateWithLifecycle()
    val projects by workspaceViewModel.projects.collectAsStateWithLifecycle()
    val activeProject by workspaceViewModel.activeProject.collectAsStateWithLifecycle()
    val projectFiles by workspaceViewModel.projectFiles.collectAsStateWithLifecycle()
    val openTabs by workspaceViewModel.openTabs.collectAsStateWithLifecycle()
    val activeTabPath by workspaceViewModel.activeTabPath.collectAsStateWithLifecycle()
    val recentFiles by workspaceViewModel.recentFiles.collectAsStateWithLifecycle()
    val searchMatches by workspaceViewModel.searchMatches.collectAsStateWithLifecycle()
    val fileHistory by workspaceViewModel.fileHistory.collectAsStateWithLifecycle()
    val consoleEntries by workspaceViewModel.consoleEntries.collectAsStateWithLifecycle()
    val viewportMode by workspaceViewModel.previewViewportMode.collectAsStateWithLifecycle()
    val isLandscape by workspaceViewModel.previewLandscape.collectAsStateWithLifecycle()
    val reloadToken by workspaceViewModel.previewReloadToken.collectAsStateWithLifecycle()
    val statusMessage by workspaceViewModel.statusMessage.collectAsStateWithLifecycle()

    val providers by agentViewModel.providers.collectAsStateWithLifecycle()
    val messages by agentViewModel.messages.collectAsStateWithLifecycle()
    val isStreaming by agentViewModel.isStreaming.collectAsStateWithLifecycle()
    val streamingText by agentViewModel.streamingText.collectAsStateWithLifecycle()
    val streamingThinking by agentViewModel.streamingThinking.collectAsStateWithLifecycle()
    val agentPhase by agentViewModel.agentPhase.collectAsStateWithLifecycle()
    val timeline by agentViewModel.timeline.collectAsStateWithLifecycle()
    val selectedContextFiles by agentViewModel.selectedContextFiles.collectAsStateWithLifecycle()
    val includePreviewErrors by agentViewModel.includePreviewErrors.collectAsStateWithLifecycle()
    val proposedChanges by agentViewModel.proposedChanges.collectAsStateWithLifecycle()
    val pendingApprovals by agentViewModel.pendingToolApprovals.collectAsStateWithLifecycle()
    val errorBanner by agentViewModel.errorBanner.collectAsStateWithLifecycle()
    val discoveredModels by agentViewModel.discoveredModels.collectAsStateWithLifecycle()
    val activityLogs by agentViewModel.activityLogs.collectAsStateWithLifecycle()

    LaunchedEffect(activeProject?.id) {
        agentViewModel.bindProject(activeProject?.id)
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            workspaceViewModel.clearStatusMessage()
        }
    }

    var showNewProjectDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: WebforgeRoutes.HOME
    val showPrimaryNav = currentRoute in topNavItems.map { it.route }

    val navigatePrimary: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Apply startup screen preference once when initialized
    var startupApplied by remember { mutableStateOf(false) }
    LaunchedEffect(settings.startupScreen) {
        if (!startupApplied) {
            startupApplied = true
            when (settings.startupScreen) {
                StartupScreen.PROJECTS -> navigatePrimary(WebforgeRoutes.PROJECTS)
                StartupScreen.EDITOR -> navigatePrimary(WebforgeRoutes.EDITOR)
                StartupScreen.HOME -> Unit
            }
        }
    }

    val shareZip: (String) -> Unit = { pid ->
        scope.launch {
            val zipFile = workspaceViewModel.getShareZipFile(pid)
            if (zipFile != null && zipFile.exists()) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    zipFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Webforge Project ZIP"))
            } else {
                workspaceViewModel.showMessage("Could not package ZIP for sharing.")
            }
        }
    }

    WebforgeTheme(themeMode = settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showPrimaryNav && !isWideScreen) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            topNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigatePrimary(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showPrimaryNav && isWideScreen) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            topNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigatePrimary(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = WebforgeRoutes.HOME
                        ) {
                            composable(WebforgeRoutes.HOME) {
                                HomeDashboardScreen(
                                    projects = projects,
                                    activeProject = activeProject,
                                    onCreateNewProject = { showNewProjectDialog = true },
                                    onOpenProjects = { navigatePrimary(WebforgeRoutes.PROJECTS) },
                                    onImportProject = { navigatePrimary(WebforgeRoutes.PROJECTS) },
                                    onStartWithAi = { navigatePrimary(WebforgeRoutes.AGENT) },
                                    onOpenEditor = { navigatePrimary(WebforgeRoutes.EDITOR) },
                                    onOpenPreview = { navController.navigate(WebforgeRoutes.PREVIEW) },
                                    onOpenProjectById = { id -> workspaceViewModel.openProject(id) },
                                    onRenameProject = workspaceViewModel::renameProject,
                                    onDuplicateProject = workspaceViewModel::duplicateProject,
                                    onDeleteProject = workspaceViewModel::deleteProject,
                                    onShareProject = shareZip,
                                    onOpenDevTool = { idx -> navController.navigate(WebforgeRoutes.toolsRoute(idx)) }
                                )
                            }

                            composable(WebforgeRoutes.PROJECTS) {
                                ProjectsScreen(
                                    projects = projects,
                                    activeProjectId = activeProject?.id,
                                    onCreateNewProject = { showNewProjectDialog = true },
                                    onOpenProjectInEditor = { id ->
                                        workspaceViewModel.openProject(id)
                                        navigatePrimary(WebforgeRoutes.EDITOR)
                                    },
                                    onPreviewProject = { id ->
                                        workspaceViewModel.openProject(id)
                                        navController.navigate(WebforgeRoutes.PREVIEW)
                                    },
                                    onRenameProject = workspaceViewModel::renameProject,
                                    onDuplicateProject = workspaceViewModel::duplicateProject,
                                    onDeleteProject = workspaceViewModel::deleteProject,
                                    onImportZip = { name, uri ->
                                        workspaceViewModel.importZipProject(name, uri) {
                                            navigatePrimary(WebforgeRoutes.EDITOR)
                                        }
                                    },
                                    onImportSafFolder = { name, uri ->
                                        workspaceViewModel.importSafFolder(name, uri) {
                                            navigatePrimary(WebforgeRoutes.EDITOR)
                                        }
                                    },
                                    onExportZipSaf = workspaceViewModel::exportProjectToSaf,
                                    onShareZip = shareZip
                                )
                            }

                            composable(WebforgeRoutes.EDITOR) {
                                CodeEditorScreen(
                                    activeProject = activeProject,
                                    projectFiles = projectFiles,
                                    openTabs = openTabs,
                                    activeTabPath = activeTabPath,
                                    recentFiles = recentFiles,
                                    searchMatches = searchMatches,
                                    fileHistory = fileHistory,
                                    settings = settings,
                                    onSelectTab = workspaceViewModel::selectTab,
                                    onCloseTab = workspaceViewModel::closeTab,
                                    onOpenFile = workspaceViewModel::openFile,
                                    onContentChanged = workspaceViewModel::updateActiveTabContent,
                                    onSaveActiveTab = { workspaceViewModel.saveActiveTab() },
                                    onFormatActiveTab = workspaceViewModel::formatActiveTab,
                                    onCreateFile = workspaceViewModel::createFile,
                                    onCreateFolder = workspaceViewModel::createFolder,
                                    onRenameFile = workspaceViewModel::renameFile,
                                    onDuplicateFile = workspaceViewModel::duplicateFile,
                                    onDeleteFileOrFolder = workspaceViewModel::deleteFileOrFolder,
                                    onSearchProject = workspaceViewModel::searchInProject,
                                    onRestoreHistory = workspaceViewModel::restoreFromHistory,
                                    onUpdateSettings = workspaceViewModel::updateSettings,
                                    onRunPreview = { navController.navigate(WebforgeRoutes.PREVIEW) },
                                    onOpenAiAgent = { navigatePrimary(WebforgeRoutes.AGENT) },
                                    onOpenProjects = { navigatePrimary(WebforgeRoutes.PROJECTS) }
                                )
                            }

                            composable(WebforgeRoutes.AGENT) {
                                val activeTab = openTabs.firstOrNull { it.relativePath == activeTabPath }
                                AiAgentScreen(
                                    activeProject = activeProject,
                                    projectFiles = projectFiles,
                                    activeOpenFile = activeTab,
                                    recentConsole = consoleEntries,
                                    providers = providers,
                                    messages = messages,
                                    isStreaming = isStreaming,
                                    streamingText = streamingText,
                                    streamingThinking = streamingThinking,
                                    agentPhase = agentPhase,
                                    timeline = timeline,
                                    selectedContextFiles = selectedContextFiles,
                                    includePreviewErrors = includePreviewErrors,
                                    proposedChanges = proposedChanges,
                                    pendingToolApprovals = pendingApprovals,
                                    errorBanner = errorBanner,
                                    settings = settings,
                                    onSendPrompt = { prompt, provId ->
                                        agentViewModel.sendUserPrompt(
                                            prompt = prompt,
                                            project = activeProject,
                                            activeOpenFile = activeTab,
                                            recentConsole = consoleEntries,
                                            providerId = provId,
                                            onFilesApplied = workspaceViewModel::reloadOpenTabsFromDisk
                                        )
                                    },
                                    onStopGeneration = agentViewModel::stopGeneration,
                                    onNewConversation = agentViewModel::newConversation,
                                    onToggleContextFile = agentViewModel::toggleContextFile,
                                    onTogglePreviewErrors = agentViewModel::toggleIncludePreviewErrors,
                                    onApproveReadTool = { id ->
                                        agentViewModel.approvePendingReadTool(id, activeProject, consoleEntries)
                                    },
                                    onRejectReadTool = { id ->
                                        agentViewModel.rejectPendingReadTool(id, activeProject)
                                    },
                                    onToggleDiffHunk = agentViewModel::toggleDiffHunk,
                                    onAcceptProposal = { id ->
                                        agentViewModel.acceptProposal(id, activeProject) {
                                            workspaceViewModel.reloadOpenTabsFromDisk()
                                        }
                                    },
                                    onRejectProposal = { id ->
                                        agentViewModel.rejectProposal(id, activeProject)
                                    },
                                    onClearError = agentViewModel::clearError,
                                    onOpenAiProviders = { navController.navigate(WebforgeRoutes.AI_PROVIDERS) },
                                    onOpenAgentPermissions = { navController.navigate(WebforgeRoutes.AGENT_PERMISSIONS) },
                                    onToggleDeepThinking = {
                                        workspaceViewModel.updateSettings { it.copy(deepThinkingEnabled = !it.deepThinkingEnabled) }
                                    }
                                )
                            }

                            composable(WebforgeRoutes.SETTINGS) {
                                SettingsScreen(
                                    settings = settings,
                                    projectCount = projects.size,
                                    onUpdateSettings = workspaceViewModel::updateSettings,
                                    onOpenAiProviders = { navController.navigate(WebforgeRoutes.AI_PROVIDERS) },
                                    onOpenAgentPermissions = { navController.navigate(WebforgeRoutes.AGENT_PERMISSIONS) },
                                    onShowMessage = workspaceViewModel::showMessage
                                )
                            }

                            composable(WebforgeRoutes.PREVIEW) {
                                PreviewScreen(
                                    activeProject = activeProject,
                                    projectFiles = projectFiles,
                                    fileRepository = container.fileRepository,
                                    viewportMode = viewportMode,
                                    isLandscape = isLandscape,
                                    reloadToken = reloadToken,
                                    consoleEntries = consoleEntries,
                                    onBack = { navController.popBackStack() },
                                    onRefresh = workspaceViewModel::refreshPreview,
                                    onSetViewport = workspaceViewModel::setPreviewViewport,
                                    onToggleOrientation = workspaceViewModel::togglePreviewOrientation,
                                    onAddConsoleEntry = workspaceViewModel::addConsoleEntry,
                                    onClearConsole = workspaceViewModel::clearConsole,
                                    onAskAiToFixErrors = {
                                        navController.popBackStack()
                                        navigatePrimary(WebforgeRoutes.AGENT)
                                    }
                                )
                            }

                            composable(
                                route = WebforgeRoutes.TOOLS,
                                arguments = listOf(navArgument("tabIndex") { type = NavType.IntType })
                            ) { entry ->
                                val idx = entry.arguments?.getInt("tabIndex") ?: 0
                                DeveloperToolsScreen(
                                    initialTab = idx,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(WebforgeRoutes.AI_PROVIDERS) {
                                AiProvidersScreen(
                                    providers = providers,
                                    discoveredModels = discoveredModels,
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onSaveProvider = agentViewModel::saveProviderConfig,
                                    onTestProvider = agentViewModel::testProvider,
                                    onDiscoverModels = agentViewModel::discoverModels,
                                    onSetDefault = agentViewModel::setDefaultProvider,
                                    onClearKey = agentViewModel::clearProviderKey,
                                    onDeleteProvider = agentViewModel::deleteProvider,
                                    onUpdateSettings = workspaceViewModel::updateSettings
                                )
                            }

                            composable(WebforgeRoutes.AGENT_PERMISSIONS) {
                                AgentPermissionsScreen(
                                    settings = settings,
                                    activityLogs = activityLogs,
                                    onBack = { navController.popBackStack() },
                                    onUpdateSettings = workspaceViewModel::updateSettings
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreateFromTemplate = { name, tpl, useAiAfter ->
                showNewProjectDialog = false
                workspaceViewModel.createProjectFromTemplate(name, tpl) {
                    if (useAiAfter) {
                        navigatePrimary(WebforgeRoutes.AGENT)
                    } else {
                        navigatePrimary(WebforgeRoutes.EDITOR)
                    }
                }
            }
        )
    }
}
