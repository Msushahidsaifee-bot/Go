package com.example.feature.preview

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.storage.FileRepository
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

data class PreviewConsoleEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val level: String, // LOG, INFO, WARN, ERROR
    val message: String,
    val source: String = "",
    val line: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

enum class PreviewViewportMode(val label: String, val maxWidthDp: Int?) {
    MOBILE("Mobile", 390),
    TABLET("Tablet", 768),
    DESKTOP("Desktop", null)
}

class PreviewJsConsoleBridge(
    private val onEntry: (PreviewConsoleEntry) -> Unit
) {
    @JavascriptInterface
    fun reportError(message: String, source: String, line: Int) {
        onEntry(
            PreviewConsoleEntry(
                level = "ERROR",
                message = message,
                source = source,
                line = line
            )
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun IsolatedPreviewWebView(
    projectRoot: File,
    entryFile: String,
    reloadToken: Int,
    fileRepository: FileRepository,
    onConsoleEntry: (PreviewConsoleEntry) -> Unit,
    onPageLoaded: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val origin = "https://webforge.local"
    val normalizedEntry = entryFile.trimStart('/')
    val targetUrl = "$origin/$normalizedEntry"

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    // Strictly isolate project preview from app/device filesystem
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    builtInZoomControls = true
                    displayZoomControls = false
                }
                addJavascriptInterface(PreviewJsConsoleBridge(onConsoleEntry), "WebforgePreviewBridge")

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        consoleMessage ?: return false
                        val lvl = when (consoleMessage.messageLevel()) {
                            ConsoleMessage.MessageLevel.ERROR -> "ERROR"
                            ConsoleMessage.MessageLevel.WARNING -> "WARN"
                            ConsoleMessage.MessageLevel.TIP,
                            ConsoleMessage.MessageLevel.LOG -> "LOG"
                            else -> "INFO"
                        }
                        onConsoleEntry(
                            PreviewConsoleEntry(
                                level = lvl,
                                message = consoleMessage.message().orEmpty(),
                                source = consoleMessage.sourceId().orEmpty().removePrefix("$origin/"),
                                line = consoleMessage.lineNumber()
                            )
                        )
                        return true
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url ?: return null
                        if (url.host != "webforge.local") {
                            return null
                        }
                        val rel = url.path?.trimStart('/')?.ifEmpty { normalizedEntry } ?: normalizedEntry
                        val file = runCatching {
                            fileRepository.resolveSafePath(projectRoot, rel)
                        }.getOrNull()

                        if (file == null || !file.exists() || file.isDirectory) {
                            return WebResourceResponse(
                                "text/plain",
                                "utf-8",
                                404,
                                "Not Found",
                                emptyMap(),
                                ByteArrayInputStream("Not found: $rel".toByteArray())
                            )
                        }
                        val mime = mimeTypeFor(file.name)
                        return if (mime == "text/html") {
                            val html = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
                            val injected = injectErrorCaptureScript(html)
                            WebResourceResponse(
                                "text/html",
                                "utf-8",
                                200,
                                "OK",
                                mapOf("Content-Security-Policy" to "default-src 'self' 'unsafe-inline' 'unsafe-eval' data: blob: https://webforge.local;"),
                                ByteArrayInputStream(injected.toByteArray(Charsets.UTF_8))
                            )
                        } else {
                            WebResourceResponse(
                                mime,
                                "utf-8",
                                FileInputStream(file)
                            )
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        onPageLoaded(url ?: targetUrl)
                    }
                }

                tag = Pair(projectRoot.absolutePath, reloadToken)
                loadUrl(targetUrl)
            }
        },
        update = { webView ->
            val currentTag = webView.tag as? Pair<*, *>
            val desiredTag = Pair(projectRoot.absolutePath, reloadToken)
            if (currentTag != desiredTag) {
                webView.tag = desiredTag
                webView.loadUrl(targetUrl)
            }
        }
    )
}

private fun injectErrorCaptureScript(html: String): String {
    val hook = """
        <script>
        (function(){
          window.addEventListener('error', function(e){
            if (window.WebforgePreviewBridge) {
              window.WebforgePreviewBridge.reportError(String(e.message || 'Script error'), String(e.filename || ''), Number(e.lineno || 0));
            }
          });
          window.addEventListener('unhandledrejection', function(e){
            if (window.WebforgePreviewBridge) {
              window.WebforgePreviewBridge.reportError('Unhandled Promise Rejection: ' + String(e.reason || ''), '', 0);
            }
          });
        })();
        </script>
    """.trimIndent()
    return if (html.contains("<head>", ignoreCase = true)) {
        html.replaceFirst(Regex("<head>", RegexOption.IGNORE_CASE), "<head>\n$hook")
    } else {
        "$hook\n$html"
    }
}

private fun mimeTypeFor(fileName: String): String {
    return when (fileName.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js", "mjs" -> "application/javascript"
        "json" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "woff2" -> "font/woff2"
        "woff" -> "font/woff"
        "ttf" -> "font/ttf"
        "xml" -> "application/xml"
        else -> "text/plain"
    }
}
