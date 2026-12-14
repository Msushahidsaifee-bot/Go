package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyOff
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ai.AiProviderType
import com.example.core.ai.AiProviderUiItem
import com.example.core.datastore.WebforgeSettings
import com.example.ui.components.WebforgeBadge
import com.example.ui.components.WebforgeCard
import com.example.ui.theme.WebforgeThemeExtras
import kotlin.math.roundToInt

@Composable
fun AiProvidersScreen(
    providers: List<AiProviderUiItem>,
    discoveredModels: List<String>,
    settings: WebforgeSettings,
    onBack: () -> Unit,
    onSaveProvider: (id: String?, name: String, type: AiProviderType, baseUrl: String, model: String, rawKey: String?, makeDefault: Boolean) -> Unit,
    onTestProvider: (String, (String) -> Unit) -> Unit,
    onDiscoverModels: (String, (String) -> Unit) -> Unit,
    onSetDefault: (String) -> Unit,
    onClearKey: (String) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onUpdateSettings: ((WebforgeSettings) -> WebforgeSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingItem by remember { mutableStateOf<AiProviderUiItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("AI Providers & Models", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Button(
                    onClick = { editingItem = null; showAddDialog = true },
                    modifier = Modifier.padding(end = 8.dp).testTag("add_ai_provider_btn")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                WebforgeCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.ai_provider_billing_notice),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (feedbackMessage != null) {
                item {
                    WebforgeCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)) {
                        Text(feedbackMessage.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (providers.isEmpty()) {
                item {
                    WebforgeCard {
                        Text("No AI Providers Configured", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap Add to configure OpenRouter, Google Gemini, Anthropic Claude, OpenAI, or any OpenAI-compatible API endpoint.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(providers, key = { it.id }) { item ->
                WebforgeCard(
                    containerColor = if (item.isDefault) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (item.isDefault) WebforgeBadge("Default")
                            }
                            Text("${item.type.displayName} • ${item.model}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = if (item.hasKey) "Key: ${item.maskedKey}" else "Key: Not set",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.hasKey) WebforgeThemeExtras.colors.success else MaterialTheme.colorScheme.error
                            )
                            Text(
                                "Status: ${item.lastTestedStatus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                feedbackMessage = "Testing ${item.displayName}..."
                                onTestProvider(item.id) { res -> feedbackMessage = "${item.displayName}: $res" }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NetworkCheck, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test")
                        }
                        if (!item.isDefault) {
                            OutlinedButton(
                                onClick = { onSetDefault(item.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Default")
                            }
                        }
                        IconButton(onClick = { editingItem = item; showAddDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Provider")
                        }
                        if (item.hasKey) {
                            IconButton(onClick = { onClearKey(item.id) }) {
                                Icon(Icons.Rounded.KeyOff, contentDescription = "Delete API Key")
                            }
                        }
                        IconButton(onClick = { onDeleteProvider(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove Provider")
                        }
                    }
                    if (item.type.supportsModelDiscovery && item.hasKey) {
                        TextButton(onClick = {
                            onDiscoverModels(item.id) { msg -> feedbackMessage = msg }
                        }) {
                            Text("Discover Live Models")
                        }
                    }
                }
            }

            if (discoveredModels.isNotEmpty()) {
                item {
                    WebforgeCard {
                        Text("Discovered Models (${discoveredModels.size})", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            discoveredModels.take(15).joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Global AI Behaviour Controls
            item {
                WebforgeCard {
                    Text("AI Generation Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Temperature: ${String.format("%.2f", settings.aiTemperature)}")
                    Slider(
                        value = settings.aiTemperature,
                        onValueChange = { v -> onUpdateSettings { it.copy(aiTemperature = v) } },
                        valueRange = 0f..1f
                    )
                    Text("Max Context Files: ${settings.maxContextFiles}")
                    Slider(
                        value = settings.maxContextFiles.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(maxContextFiles = v.roundToInt()) } },
                        valueRange = 2f..16f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stream Responses", style = MaterialTheme.typography.titleSmall)
                            Text("Token-by-token streaming output", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.streamResponses,
                            onCheckedChange = { checked -> onUpdateSettings { it.copy(streamResponses = checked) } }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Deep Thinking Mode (High)", style = MaterialTheme.typography.titleSmall)
                            Text("Uses gemini-4-carbon with HIGH thinking for complex architecture & debugging", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.deepThinkingEnabled,
                            onCheckedChange = { checked -> onUpdateSettings { it.copy(deepThinkingEnabled = checked) } }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ProviderEditorDialog(
            existing = editingItem,
            discoveredModels = discoveredModels,
            onDismiss = { showAddDialog = false },
            onSave = { name, type, baseUrl, model, rawKey, makeDefault ->
                onSaveProvider(editingItem?.id, name, type, baseUrl, model, rawKey, makeDefault)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderEditorDialog(
    existing: AiProviderUiItem?,
    discoveredModels: List<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, type: AiProviderType, baseUrl: String, model: String, rawKey: String?, makeDefault: Boolean) -> Unit
) {
    var selectedType by remember { mutableStateOf(existing?.type ?: AiProviderType.GEMINI) }
    var displayName by remember { mutableStateOf(existing?.displayName ?: selectedType.displayName) }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: selectedType.defaultBaseUrl) }
    var model by remember { mutableStateOf(existing?.model ?: selectedType.defaultModel) }
    var apiKey by remember { mutableStateOf("") }
    var makeDefault by remember { mutableStateOf(existing?.isDefault ?: true) }

    val modelSuggestions = remember(selectedType, discoveredModels) {
        (selectedType.recommendedModels + discoveredModels).distinct().take(10)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add AI Provider" else "Edit AI Provider") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Provider", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AiProviderType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = {
                                selectedType = t
                                if (existing == null) {
                                    displayName = t.displayName
                                    baseUrl = t.defaultBaseUrl
                                    model = t.defaultModel
                                }
                            },
                            label = { Text(t.displayName, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Configuration Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(if (existing?.hasKey == true) "API Key (leave blank to keep existing)" else "API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("provider_api_key_input")
                )
                if (selectedType.supportsCustomEndpoint || existing != null) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Endpoint Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model ID (manual or select below)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("provider_model_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    modelSuggestions.forEach { m ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (model == m) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { model = m }
                        ) {
                            Text(m, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = makeDefault, onCheckedChange = { makeDefault = it })
                    Text("Set as default provider")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, selectedType, baseUrl, model, apiKey.takeIf { it.isNotBlank() }, makeDefault) },
                modifier = Modifier.testTag("save_provider_btn")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
