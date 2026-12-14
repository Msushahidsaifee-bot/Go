package com.example.core.diagnostics

import org.json.JSONArray
import org.json.JSONObject

data class CodeDiagnostic(
    val line: Int,
    val severity: String, // ERROR, WARNING, INFO
    val message: String
)

object CodeDiagnosticsAndFormatter {

    fun detectLanguage(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "html", "htm" -> "html"
            "css" -> "css"
            "js", "mjs", "jsx" -> "js"
            "json" -> "json"
            "xml", "svg" -> "xml"
            "md", "markdown" -> "md"
            else -> "txt"
        }
    }

    fun formatCode(content: String, language: String, tabSize: Int = 2): Result<String> = runCatching {
        when (language.lowercase()) {
            "json" -> formatJson(content, tabSize)
            "html", "xml" -> formatHtml(content, tabSize)
            "css" -> formatCss(content, tabSize)
            "js" -> formatJs(content, tabSize)
            else -> content
        }
    }

    fun formatJson(content: String, indentSpaces: Int = 2): String {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("[")) {
            JSONArray(trimmed).toString(indentSpaces)
        } else {
            JSONObject(trimmed).toString(indentSpaces)
        }
    }

    fun formatHtml(content: String, indentSpaces: Int = 2): String {
        val normalized = content
            .replace(Regex(">\\s+<"), ">\n<")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val voidTags = setOf("meta", "link", "img", "br", "hr", "input", "!doctype", "source", "area", "base", "col", "embed", "param", "track", "wbr")
        val sb = StringBuilder()
        var depth = 0
        val indentUnit = " ".repeat(indentSpaces)

        for (line in normalized) {
            val isClosing = line.startsWith("</")
            if (isClosing) depth = (depth - 1).coerceAtLeast(0)
            sb.append(indentUnit.repeat(depth)).append(line).append("\n")
            val tagMatch = Regex("^<([!a-zA-Z0-9-]+)").find(line)
            val tagName = tagMatch?.groupValues?.getOrNull(1)?.lowercase()
            val isSelfClosing = line.endsWith("/>") || (tagName != null && tagName in voidTags)
            val closesOnSameLine = tagName != null && line.contains("</$tagName>")
            if (!isClosing && tagName != null && !isSelfClosing && !closesOnSameLine && !line.startsWith("<!--")) {
                depth++
            }
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun formatCss(content: String, indentSpaces: Int = 2): String {
        val indentUnit = " ".repeat(indentSpaces)
        val cleaned = content
            .replace(Regex("\\s*\\{\\s*"), " {\n")
            .replace(Regex(";\\s*"), ";\n")
            .replace(Regex("\\s*\\}\\s*"), "\n}\n\n")
        val sb = StringBuilder()
        var depth = 0
        for (rawLine in cleaned.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("}")) depth = (depth - 1).coerceAtLeast(0)
            sb.append(indentUnit.repeat(depth)).append(line).append("\n")
            if (line.endsWith("{")) depth++
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun formatJs(content: String, indentSpaces: Int = 2): String {
        val indentUnit = " ".repeat(indentSpaces)
        val sb = StringBuilder()
        var depth = 0
        for (rawLine in content.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                sb.append("\n")
                continue
            }
            if (line.startsWith("}") || line.startsWith("]") || line.startsWith(")")) {
                depth = (depth - 1).coerceAtLeast(0)
            }
            sb.append(indentUnit.repeat(depth)).append(line).append("\n")
            if (line.endsWith("{") || line.endsWith("[") || line.endsWith("(")) {
                depth++
            }
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun analyze(content: String, language: String): List<CodeDiagnostic> {
        val diags = mutableListOf<CodeDiagnostic>()
        when (language.lowercase()) {
            "json" -> {
                try {
                    val trimmed = content.trim()
                    if (trimmed.isNotEmpty()) {
                        if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
                    }
                } catch (e: Exception) {
                    val msg = e.message ?: "Invalid JSON syntax"
                    val lineMatch = Regex("line (\\d+)").find(msg)
                    val line = lineMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
                    diags.add(CodeDiagnostic(line = line, severity = "ERROR", message = msg))
                }
            }
            "html" -> {
                if (!content.contains("<!DOCTYPE", ignoreCase = true) && content.contains("<html", ignoreCase = true)) {
                    diags.add(CodeDiagnostic(1, "WARNING", "Missing <!DOCTYPE html> declaration."))
                }
                if (content.contains("<head", ignoreCase = true) && !content.contains("viewport", ignoreCase = true)) {
                    diags.add(CodeDiagnostic(1, "INFO", "Add <meta name=\"viewport\" ...> for responsive mobile rendering."))
                }
                val openCount = Regex("<(div|section|main|header|footer|ul|ol|table|form|script|style)\\b", RegexOption.IGNORE_CASE).findAll(content).count()
                val closeCount = Regex("</(div|section|main|header|footer|ul|ol|table|form|script|style)>", RegexOption.IGNORE_CASE).findAll(content).count()
                if (openCount != closeCount) {
                    diags.add(CodeDiagnostic(1, "WARNING", "Possible mismatched container tags ($openCount opened vs $closeCount closed)."))
                }
            }
            "css", "js" -> {
                var depth = 0
                var lastOpenLine = 1
                content.lines().forEachIndexed { idx, line ->
                    for (ch in line) {
                        if (ch == '{') {
                            if (depth == 0) lastOpenLine = idx + 1
                            depth++
                        } else if (ch == '}') {
                            depth--
                            if (depth < 0) {
                                diags.add(CodeDiagnostic(idx + 1, "ERROR", "Unexpected closing brace '}'."))
                                depth = 0
                            }
                        }
                    }
                }
                if (depth > 0) {
                    diags.add(CodeDiagnostic(lastOpenLine, "ERROR", "Unclosed opening brace '{'."))
                }
            }
        }
        return diags
    }
}
