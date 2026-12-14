package com.example.core.tools

import android.util.Base64
import java.net.URLDecoder
import java.net.URLEncoder

data class RegexTestResult(
    val isValid: Boolean,
    val error: String? = null,
    val matches: List<String> = emptyList()
)

object DeveloperToolsLogic {

    fun encodeBase64(input: String): String =
        Base64.encodeToString(input.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun decodeBase64(input: String): Result<String> = runCatching {
        String(Base64.decode(input.trim(), Base64.DEFAULT), Charsets.UTF_8)
    }

    fun encodeUrl(input: String): String =
        URLEncoder.encode(input, Charsets.UTF_8.name())

    fun decodeUrl(input: String): Result<String> = runCatching {
        URLDecoder.decode(input, Charsets.UTF_8.name())
    }

    fun encodeHtmlEntities(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun decodeHtmlEntities(input: String): String =
        input.replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&")

    fun testRegex(pattern: String, sampleText: String, ignoreCase: Boolean): RegexTestResult {
        if (pattern.isEmpty()) return RegexTestResult(isValid = true, matches = emptyList())
        return try {
            val options = if (ignoreCase) setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE) else setOf(RegexOption.MULTILINE)
            val regex = Regex(pattern, options)
            val found = regex.findAll(sampleText).map { m ->
                "Match [${m.range.first}..${m.range.last}]: ${m.value}"
            }.toList()
            RegexTestResult(isValid = true, matches = found)
        } catch (e: Exception) {
            RegexTestResult(isValid = false, error = e.message ?: "Invalid regex")
        }
    }
}
