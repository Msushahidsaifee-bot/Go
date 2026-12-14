package com.example.feature.editor

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.datastore.WebforgeSettings
import org.json.JSONArray
import org.json.JSONObject

class EditorCommandHandle {
    internal var webView: WebView? = null

    fun insertSnippet(snippet: String) {
        evaluate("window.webforgeApi && window.webforgeApi.insertText(${JSONObject.quote(snippet)})")
    }

    fun undo() {
        evaluate("window.webforgeApi && window.webforgeApi.undo()")
    }

    fun redo() {
        evaluate("window.webforgeApi && window.webforgeApi.redo()")
    }

    fun selectAll() {
        evaluate("window.webforgeApi && window.webforgeApi.selectAll()")
    }

    fun goToLine(line: Int) {
        evaluate("window.webforgeApi && window.webforgeApi.goToLine($line)")
    }

    fun setSearch(query: String) {
        evaluate("window.webforgeApi && window.webforgeApi.setSearch(${JSONObject.quote(query)})")
    }

    fun replaceAll(query: String, replacement: String) {
        evaluate("window.webforgeApi && window.webforgeApi.replaceAll(${JSONObject.quote(query)}, ${JSONObject.quote(replacement)})")
    }

    private fun evaluate(js: String) {
        webView?.post {
            webView?.evaluateJavascript(js, null)
        }
    }
}

private class EditorJsBridge(
    private val onContentChanged: (String, Int, Int) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onContentChanged(content: String, line: Int, col: Int) {
        mainHandler.post {
            onContentChanged.invoke(content, line, col)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewCodeEditor(
    fileKey: String,
    content: String,
    language: String,
    settings: WebforgeSettings,
    errorLines: List<Int>,
    commandHandle: EditorCommandHandle,
    onContentChanged: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnChange by rememberUpdatedState(onContentChanged)
    var isPageReady by remember { mutableStateOf(false) }
    var loadedFileKey by remember { mutableStateOf("") }
    var lastPushedContent by remember { mutableStateOf("") }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.let { _ -> }
                this.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    allowFileAccess = false
                }
                isFocusable = true
                isFocusableInTouchMode = true
                addJavascriptInterface(
                    EditorJsBridge { text, line, col ->
                        lastPushedContent = text
                        latestOnChange(text, line, col)
                    },
                    "WebforgeEditor"
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        isPageReady = true
                        loadedFileKey = fileKey
                        lastPushedContent = content
                        val applySettingsJs =
                            "window.webforgeApi.applySettings(${settings.editorFontSizeSp}, ${settings.tabSize}, ${settings.lineNumbers}, ${settings.wordWrap}, ${JSONObject.quote(settings.syntaxTheme.name)});" +
                                "window.webforgeApi.setContent(${JSONObject.quote(content)}, ${JSONObject.quote(language)});" +
                                "window.webforgeApi.setErrorLines(${JSONArray(errorLines)});"
                        view?.evaluateJavascript(applySettingsJs, null)
                    }
                }
                commandHandle.webView = this
                loadUrl("file:///android_asset/editor/index.html")
            }
        },
        update = { webView ->
            commandHandle.webView = webView
            if (isPageReady) {
                val settingsJs =
                    "window.webforgeApi.applySettings(${settings.editorFontSizeSp}, ${settings.tabSize}, ${settings.lineNumbers}, ${settings.wordWrap}, ${JSONObject.quote(settings.syntaxTheme.name)});" +
                        "window.webforgeApi.setErrorLines(${JSONArray(errorLines)});"
                webView.evaluateJavascript(settingsJs, null)

                if (loadedFileKey != fileKey || content != lastPushedContent) {
                    loadedFileKey = fileKey
                    lastPushedContent = content
                    webView.evaluateJavascript(
                        "window.webforgeApi.setContent(${JSONObject.quote(content)}, ${JSONObject.quote(language)});",
                        null
                    )
                }
            }
        }
    )
}
