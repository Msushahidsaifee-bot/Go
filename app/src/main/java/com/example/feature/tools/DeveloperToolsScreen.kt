package com.example.feature.tools

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.diagnostics.CodeDiagnosticsAndFormatter
import com.example.core.tools.DeveloperToolsLogic
import com.example.ui.components.WebforgeCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WebforgeThemeExtras
import kotlin.math.roundToInt

@Composable
fun DeveloperToolsScreen(
    initialTab: Int = 0,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toolTabs = listOf(
        "HTML Playground",
        "CSS Playground",
        "JS Playground",
        "JSON Formatter",
        "Code Beautifier",
        "Color Picker",
        "Encoders",
        "Regex Tester"
    )
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, toolTabs.lastIndex)) }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Developer Toolkit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(toolTabs) { idx, label ->
                        FilterChip(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                when (selectedTab) {
                    0 -> PlaygroundToolCard(mode = "html")
                    1 -> PlaygroundToolCard(mode = "css")
                    2 -> PlaygroundToolCard(mode = "js")
                    3 -> JsonFormatterCard()
                    4 -> CodeBeautifierCard()
                    5 -> ColorPickerCard()
                    6 -> EncodersCard()
                    7 -> RegexTesterCard()
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PlaygroundToolCard(mode: String) {
    var code by remember(mode) {
        mutableStateOf(
            when (mode) {
                "html" -> "<div class='box'>\n  <h2>HTML5 Sandbox</h2>\n  <p>Edit markup and run live!</p>\n</div>"
                "css" -> "body { background: #0b1020; color: #f8fafc; font-family: sans-serif; padding: 20px; }\n.card { background: #18243a; border: 1px solid #8b5cf6; border-radius: 14px; padding: 18px; }"
                else -> "const out = document.getElementById('out');\nout.textContent = '2 + 2 = ' + (2 + 2) + ' @ ' + new Date().toLocaleTimeString();"
            }
        )
    }
    var runCount by remember { mutableIntStateOf(1) }

    val fullHtml = remember(code, runCount, mode) {
        when (mode) {
            "html" -> "<!DOCTYPE html><html><body style='font-family:sans-serif;padding:16px;'>$code</body></html>"
            "css" -> "<!DOCTYPE html><html><head><style>$code</style></head><body><div class='card'><h3>CSS3 Preview</h3><p>Live styled element</p></div></body></html>"
            else -> "<!DOCTYPE html><html><body style='font-family:monospace;padding:16px;'><pre id='out'>Running...</pre><script>try{ $code }catch(e){ document.getElementById('out').textContent='Error: '+e.message; }</script></body></html>"
        }
    }

    WebforgeCard {
        Text("${mode.uppercase()} Playground", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            modifier = Modifier.fillMaxWidth().height(180.dp),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { runCount++ }) {
            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
            Text(" Run Sandbox")
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(200.dp)
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.allowFileAccess = false
                    }
                },
                update = { wv ->
                    wv.loadDataWithBaseURL("https://sandbox.webforge.local/", fullHtml, "text/html", "utf-8", null)
                }
            )
        }
    }
}

@Composable
private fun JsonFormatterCard() {
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("{\"app\":\"Webforge\",\"features\":[\"IDE\",\"Preview\",\"AI\"]}") }
    var status by remember { mutableStateOf("Ready") }
    var isError by remember { mutableStateOf(false) }

    WebforgeCard {
        Text("JSON Formatter & Validator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth().height(200.dp),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                runCatching { CodeDiagnosticsAndFormatter.formatJson(input, 2) }
                    .onSuccess { input = it; status = "Valid JSON (formatted)"; isError = false }
                    .onFailure { status = it.message ?: "Invalid JSON"; isError = true }
            }) { Text("Format & Validate") }
            FilledTonalButton(onClick = {
                runCatching { CodeDiagnosticsAndFormatter.formatJson(input, 0) }
                    .onSuccess { input = it; status = "Minified"; isError = false }
                    .onFailure { status = it.message ?: "Invalid JSON"; isError = true }
            }) { Text("Minify") }
            IconButton(onClick = { clipboard.setText(AnnotatedString(input)) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy JSON")
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            status,
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else WebforgeThemeExtras.colors.success
        )
    }
}

@Composable
private fun CodeBeautifierCard() {
    var lang by remember { mutableStateOf("html") }
    var input by remember { mutableStateOf("<div><h1>Hello</h1><p>World</p></div>") }
    WebforgeCard {
        Text("Code Beautifier", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("html", "css", "js").forEach { l ->
                FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l.uppercase()) })
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth().height(200.dp),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            CodeDiagnosticsAndFormatter.formatCode(input, lang, 2).onSuccess { input = it }
        }) { Text("Beautify ${lang.uppercase()}") }
    }
}

@Composable
private fun ColorPickerCard() {
    val clipboard = LocalClipboardManager.current
    var r by remember { mutableFloatStateOf(139f) }
    var g by remember { mutableFloatStateOf(92f) }
    var b by remember { mutableFloatStateOf(246f) }

    val color = Color(r.roundToInt(), g.roundToInt(), b.roundToInt())
    val hex = String.format("#%02X%02X%02X", r.roundToInt(), g.roundToInt(), b.roundToInt())
    val rgb = "rgb(${r.roundToInt()}, ${g.roundToInt()}, ${b.roundToInt()})"

    WebforgeCard {
        Text("Color Picker", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .background(color, RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(hex, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Text("Red: ${r.roundToInt()}")
        Slider(value = r, onValueChange = { r = it }, valueRange = 0f..255f)
        Text("Green: ${g.roundToInt()}")
        Slider(value = g, onValueChange = { g = it }, valueRange = 0f..255f)
        Text("Blue: ${b.roundToInt()}")
        Slider(value = b, onValueChange = { b = it }, valueRange = 0f..255f)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { clipboard.setText(AnnotatedString(hex)) }) { Text("Copy $hex") }
            FilledTonalButton(onClick = { clipboard.setText(AnnotatedString(rgb)) }) { Text("Copy RGB") }
        }
    }
}

@Composable
private fun EncodersCard() {
    var input by remember { mutableStateOf("Hello <Webforge> & AI!") }
    var output by remember { mutableStateOf("") }
    WebforgeCard {
        Text("Base64 / URL / HTML Entity Codec", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Input") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { output = DeveloperToolsLogic.encodeBase64(input) }, modifier = Modifier.weight(1f)) { Text("B64 Enc") }
            OutlinedButton(onClick = {
                output = DeveloperToolsLogic.decodeBase64(input).getOrElse { "Invalid Base64" }
            }, modifier = Modifier.weight(1f)) { Text("B64 Dec") }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { output = DeveloperToolsLogic.encodeUrl(input) }, modifier = Modifier.weight(1f)) { Text("URL Enc") }
            OutlinedButton(onClick = {
                output = DeveloperToolsLogic.decodeUrl(input).getOrElse { "Invalid URL" }
            }, modifier = Modifier.weight(1f)) { Text("URL Dec") }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { output = DeveloperToolsLogic.encodeHtmlEntities(input) }, modifier = Modifier.weight(1f)) { Text("HTML Enc") }
            OutlinedButton(onClick = { output = DeveloperToolsLogic.decodeHtmlEntities(input) }, modifier = Modifier.weight(1f)) { Text("HTML Dec") }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = output, onValueChange = {}, readOnly = true, label = { Text("Result") }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun RegexTesterCard() {
    var pattern by remember { mutableStateOf("""\b[a-z]+-[a-z]+\b""") }
    var sample by remember { mutableStateOf("class=\"btn-primary nav-item\" id=\"hero\"") }
    var ignoreCase by remember { mutableStateOf(true) }
    val result = remember(pattern, sample, ignoreCase) {
        DeveloperToolsLogic.testRegex(pattern, sample, ignoreCase)
    }

    WebforgeCard {
        Text("Regex Tester", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text("Regex Pattern") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = ignoreCase, onCheckedChange = { ignoreCase = it })
            Text("Case-insensitive")
        }
        OutlinedTextField(value = sample, onValueChange = { sample = it }, label = { Text("Sample Text") }, modifier = Modifier.fillMaxWidth().height(110.dp))
        Spacer(Modifier.height(8.dp))
        if (!result.isValid) {
            Text("Regex Error: ${result.error}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } else {
            Text("${result.matches.size} match(es):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            result.matches.forEach { m ->
                Text(m, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
