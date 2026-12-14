package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.AgentActivityLogEntity
import com.example.core.datastore.PermissionMode
import com.example.core.datastore.WebforgeSettings
import com.example.ui.components.WebforgeBadge
import com.example.ui.components.WebforgeCard
import com.example.ui.components.formatRelativeDate
import com.example.ui.theme.WebforgeThemeExtras

@Composable
fun AgentPermissionsScreen(
    settings: WebforgeSettings,
    activityLogs: List<AgentActivityLogEntity>,
    onBack: () -> Unit,
    onUpdateSettings: ((WebforgeSettings) -> WebforgeSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("AI Agent Permissions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                WebforgeCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Permissions are strictly enforced by Webforge before any tool runs. No file is ever silently deleted or overwritten without your configured approval.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                WebforgeCard {
                    Text("Permission Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    val modes = listOf(
                        Triple(PermissionMode.ASK_EVERY_TIME, "Ask Every Time", "Agent asks approval before every read, edit, create, rename, or delete tool."),
                        Triple(PermissionMode.CONTROLLED_AUTONOMY, "Controlled Autonomy", "Permitted read & diagnostics run automatically; all file edits present a diff review first."),
                        Triple(PermissionMode.RESTRICTED, "Restricted Mode", "Read & explain only. All mutating actions and preview tasks are blocked.")
                    )
                    modes.forEach { (mode, title, desc) ->
                        val selected = settings.permissionMode == mode
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    onUpdateSettings { current ->
                                        if (mode == PermissionMode.RESTRICTED) {
                                            current.copy(
                                                permissionMode = mode,
                                                allowCreateFiles = false,
                                                allowEditFiles = false,
                                                allowDeleteFiles = false,
                                                allowRenameFiles = false,
                                                allowRunPreviewTasks = false
                                            )
                                        } else {
                                            current.copy(permissionMode = mode)
                                        }
                                    }
                                }
                                .testTag("perm_mode_${mode.name.lowercase()}")
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selected, onClick = null)
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                WebforgeCard {
                    Text("Granular Tool Switches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    PermissionSwitchRow("Read project files", settings.allowReadFiles) { v ->
                        onUpdateSettings { it.copy(allowReadFiles = v) }
                    }
                    PermissionSwitchRow("Create new files", settings.allowCreateFiles) { v ->
                        onUpdateSettings { it.copy(allowCreateFiles = v) }
                    }
                    PermissionSwitchRow("Edit existing files (with diff review)", settings.allowEditFiles) { v ->
                        onUpdateSettings { it.copy(allowEditFiles = v) }
                    }
                    PermissionSwitchRow("Delete files (always confirms)", settings.allowDeleteFiles) { v ->
                        onUpdateSettings { it.copy(allowDeleteFiles = v) }
                    }
                    PermissionSwitchRow("Rename or move files", settings.allowRenameFiles) { v ->
                        onUpdateSettings { it.copy(allowRenameFiles = v) }
                    }
                    PermissionSwitchRow("Search project files", settings.allowSearchFiles) { v ->
                        onUpdateSettings { it.copy(allowSearchFiles = v) }
                    }
                    PermissionSwitchRow("Access preview console diagnostics", settings.allowPreviewDiagnostics) { v ->
                        onUpdateSettings { it.copy(allowPreviewDiagnostics = v) }
                    }
                    PermissionSwitchRow("Allow network API calls", settings.allowNetworkAccess) { v ->
                        onUpdateSettings { it.copy(allowNetworkAccess = v) }
                    }
                    PermissionSwitchRow("Run supported preview tasks", settings.allowRunPreviewTasks) { v ->
                        onUpdateSettings { it.copy(allowRunPreviewTasks = v) }
                    }
                }
            }

            item {
                Text("Agent Activity Log", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (activityLogs.isEmpty()) {
                item {
                    WebforgeCard {
                        Text("No agent tool activity recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(activityLogs.take(25), key = { it.id }) { log ->
                    WebforgeCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${log.actionType}: ${log.targetPath}", style = MaterialTheme.typography.titleSmall)
                                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRelativeDate(log.timestamp), style = MaterialTheme.typography.labelSmall)
                            }
                            WebforgeBadge(
                                text = log.status,
                                color = if (log.status == "DENIED") MaterialTheme.colorScheme.error else WebforgeThemeExtras.colors.success
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
