package com.example.core.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

class AiClientRouter(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) : AiProviderClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun testConnection(config: AiProviderRuntimeConfig): Result<String> {
        if (config.apiKey.isBlank()) {
            return Result.failure(IllegalArgumentException("API key is empty."))
        }
        return when (config.type) {
            AiProviderType.GEMINI -> {
                val modelsResult = listModels(config)
                modelsResult.map { list ->
                    "Connected (${list.size} Gemini models available)"
                }
            }
            AiProviderType.OPENROUTER, AiProviderType.OPENAI, AiProviderType.CUSTOM -> {
                val modelsResult = listModels(config)
                if (modelsResult.isSuccess) {
                    val count = modelsResult.getOrDefault(emptyList()).size
                    Result.success("Connected ($count models discovered)")
                } else {
                    probeChatCompletion(config)
                }
            }
            AiProviderType.ANTHROPIC -> probeAnthropic(config)
        }
    }

    override suspend fun listModels(config: AiProviderRuntimeConfig): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.baseUrl.trimEnd('/')
                when (config.type) {
                    AiProviderType.GEMINI -> {
                        val req = Request.Builder()
                            .url("$base/v1beta/models")
                            .header("x-goog-api-key", config.apiKey)
                            .get()
                            .build()
                        httpClient.newCall(req).execute().use { resp ->
                            val body = resp.body?.string().orEmpty()
                            if (!resp.isSuccessful) {
                                error("HTTP ${resp.code}: ${extractErrorMessage(body)}")
                            }
                            val arr = JSONObject(body).optJSONArray("models") ?: JSONArray()
                            (0 until arr.length())
                                .mapNotNull { i ->
                                    arr.optJSONObject(i)?.optString("name")?.removePrefix("models/")
                                }
                                .filter { it.contains("gemini", ignoreCase = true) }
                                .distinct()
                        }
                    }
                    AiProviderType.ANTHROPIC -> config.type.recommendedModels
                    AiProviderType.OPENROUTER, AiProviderType.OPENAI, AiProviderType.CUSTOM -> {
                        val reqBuilder = Request.Builder()
                            .url("$base/models")
                            .header("Authorization", "Bearer ${config.apiKey}")
                            .get()
                        if (config.type == AiProviderType.OPENROUTER) {
                            reqBuilder.header("HTTP-Referer", "https://webforge.local")
                            reqBuilder.header("X-Title", "Webforge IDE")
                        }
                        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                            val body = resp.body?.string().orEmpty()
                            if (!resp.isSuccessful) {
                                error("HTTP ${resp.code}: ${extractErrorMessage(body)}")
                            }
                            val arr = JSONObject(body).optJSONArray("data") ?: JSONArray()
                            (0 until arr.length())
                                .mapNotNull { i -> arr.optJSONObject(i)?.optString("id") }
                                .take(80)
                        }
                    }
                }
            }
        }

    private suspend fun probeChatCompletion(config: AiProviderRuntimeConfig): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.baseUrl.trimEnd('/')
                val payload = JSONObject().apply {
                    put("model", config.model)
                    put("max_tokens", 8)
                    put("messages", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("content", "ping")
                    }))
                }
                val req = Request.Builder()
                    .url("$base/chat/completions")
                    .header("Authorization", "Bearer ${config.apiKey}")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractErrorMessage(body)}")
                    "Connected to ${config.model}"
                }
            }
        }

    private suspend fun probeAnthropic(config: AiProviderRuntimeConfig): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = config.baseUrl.trimEnd('/')
                val payload = JSONObject().apply {
                    put("model", config.model)
                    put("max_tokens", 8)
                    put("messages", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("content", "ping")
                    }))
                }
                val req = Request.Builder()
                    .url("$base/v1/messages")
                    .header("x-api-key", config.apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: ${extractErrorMessage(body)}")
                    "Connected to Anthropic (${config.model})"
                }
            }
        }

    override fun streamChat(
        config: AiProviderRuntimeConfig,
        systemPrompt: String,
        messages: List<AiChatTurn>,
        temperature: Float,
        deepThinking: Boolean
    ): Flow<AiStreamEvent> = flow {
        if (config.apiKey.isBlank()) {
            emit(AiStreamEvent.Error("No API key configured for ${config.displayName}."))
            return@flow
        }
        try {
            when (config.type) {
                AiProviderType.GEMINI -> streamGemini(config, systemPrompt, messages, temperature, deepThinking) { emit(it) }
                AiProviderType.ANTHROPIC -> streamAnthropic(config, systemPrompt, messages, temperature) { emit(it) }
                AiProviderType.OPENROUTER, AiProviderType.OPENAI, AiProviderType.CUSTOM ->
                    streamOpenAiCompatible(config, systemPrompt, messages, temperature) { emit(it) }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(AiStreamEvent.Error(e.localizedMessage ?: "AI request failed."))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun streamGemini(
        config: AiProviderRuntimeConfig,
        systemPrompt: String,
        messages: List<AiChatTurn>,
        temperature: Float,
        deepThinking: Boolean,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val base = config.baseUrl.trimEnd('/')
        val activeModel = if (deepThinking && config.model.contains("gemini-4", ignoreCase = true)) {
            "gemini-4-carbon"
        } else {
            config.model
        }
        val contents = JSONArray()
        for (turn in messages) {
            contents.put(JSONObject().apply {
                put("role", if (turn.role == "assistant") "model" else "user")
                put("parts", JSONArray().put(JSONObject().put("text", turn.content)))
            })
        }
        val genConfig = JSONObject().apply {
            put("temperature", temperature.toDouble())
            if (deepThinking || activeModel == "gemini-4-carbon") {
                // High thinking mode on gemini-4-carbon without setting maxOutputTokens
                put("thinkingConfig", JSONObject().apply {
                    put("thinkingLevel", "HIGH")
                    put("includeThoughts", true)
                })
            } else if (activeModel.contains("gemini-4") || activeModel.contains("gemini-3.8")) {
                put("thinkingConfig", JSONObject().apply {
                    put("thinkingLevel", "LOW")
                })
            }
        }
        val payload = JSONObject().apply {
            if (systemPrompt.isNotBlank()) {
                put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            }
            put("contents", contents)
            put("generationConfig", genConfig)
        }
        val req = Request.Builder()
            .url("$base/v1beta/models/$activeModel:streamGenerateContent?alt=sse")
            .header("x-goog-api-key", config.apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val textBuf = StringBuilder()
        val thinkBuf = StringBuilder()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                emitEvent(AiStreamEvent.Error("Gemini HTTP ${resp.code}: ${extractErrorMessage(errBody)}"))
                return
            }
            val stream = resp.body?.byteStream() ?: run {
                emitEvent(AiStreamEvent.Error("Empty response stream."))
                return
            }
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val raw = line?.trim() ?: continue
                    if (!raw.startsWith("data:")) continue
                    val data = raw.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue
                    val obj = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    val candidates = obj.optJSONArray("candidates") ?: continue
                    val parts = candidates.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts") ?: continue
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        val txt = part.optString("text", "")
                        if (txt.isEmpty()) continue
                        if (part.optBoolean("thought", false)) {
                            thinkBuf.append(txt)
                            emitEvent(AiStreamEvent.ThinkingDelta(txt))
                        } else {
                            textBuf.append(txt)
                            emitEvent(AiStreamEvent.TextDelta(txt))
                        }
                    }
                }
            }
        }
        emitEvent(AiStreamEvent.Completed(textBuf.toString(), thinkBuf.toString()))
    }

    private suspend fun streamOpenAiCompatible(
        config: AiProviderRuntimeConfig,
        systemPrompt: String,
        messages: List<AiChatTurn>,
        temperature: Float,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val base = config.baseUrl.trimEnd('/')
        val msgArr = JSONArray()
        if (systemPrompt.isNotBlank()) {
            msgArr.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        for (turn in messages) {
            msgArr.put(JSONObject().put("role", turn.role).put("content", turn.content))
        }
        val payload = JSONObject().apply {
            put("model", config.model)
            put("messages", msgArr)
            put("temperature", temperature.toDouble())
            put("stream", true)
        }
        val reqBuilder = Request.Builder()
            .url("$base/chat/completions")
            .header("Authorization", "Bearer ${config.apiKey}")
            .post(payload.toString().toRequestBody(jsonMediaType))
        if (config.type == AiProviderType.OPENROUTER) {
            reqBuilder.header("HTTP-Referer", "https://webforge.local")
            reqBuilder.header("X-Title", "Webforge IDE")
        }

        val textBuf = StringBuilder()
        val thinkBuf = StringBuilder()
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                emitEvent(AiStreamEvent.Error("${config.type.displayName} HTTP ${resp.code}: ${extractErrorMessage(errBody)}"))
                return
            }
            val stream = resp.body?.byteStream() ?: run {
                emitEvent(AiStreamEvent.Error("Empty response stream."))
                return
            }
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val raw = line?.trim() ?: continue
                    if (!raw.startsWith("data:")) continue
                    val data = raw.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue
                    val obj = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    val delta = obj.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("delta") ?: continue
                    val reasoning = delta.optString("reasoning_content", "")
                    if (reasoning.isNotEmpty()) {
                        thinkBuf.append(reasoning)
                        emitEvent(AiStreamEvent.ThinkingDelta(reasoning))
                    }
                    val content = delta.optString("content", "")
                    if (content.isNotEmpty()) {
                        textBuf.append(content)
                        emitEvent(AiStreamEvent.TextDelta(content))
                    }
                }
            }
        }
        emitEvent(AiStreamEvent.Completed(textBuf.toString(), thinkBuf.toString()))
    }

    private suspend fun streamAnthropic(
        config: AiProviderRuntimeConfig,
        systemPrompt: String,
        messages: List<AiChatTurn>,
        temperature: Float,
        emitEvent: suspend (AiStreamEvent) -> Unit
    ) {
        val base = config.baseUrl.trimEnd('/')
        val msgArr = JSONArray()
        for (turn in messages) {
            msgArr.put(JSONObject().put("role", turn.role).put("content", turn.content))
        }
        val payload = JSONObject().apply {
            put("model", config.model)
            if (systemPrompt.isNotBlank()) put("system", systemPrompt)
            put("messages", msgArr)
            put("max_tokens", 4096)
            put("temperature", temperature.toDouble())
            put("stream", true)
        }
        val req = Request.Builder()
            .url("$base/v1/messages")
            .header("x-api-key", config.apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val textBuf = StringBuilder()
        val thinkBuf = StringBuilder()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                emitEvent(AiStreamEvent.Error("Anthropic HTTP ${resp.code}: ${extractErrorMessage(errBody)}"))
                return
            }
            val stream = resp.body?.byteStream() ?: run {
                emitEvent(AiStreamEvent.Error("Empty response stream."))
                return
            }
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val raw = line?.trim() ?: continue
                    if (!raw.startsWith("data:")) continue
                    val data = raw.removePrefix("data:").trim()
                    if (data.isEmpty()) continue
                    val obj = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    if (obj.optString("type") == "content_block_delta") {
                        val delta = obj.optJSONObject("delta") ?: continue
                        val dType = delta.optString("type")
                        if (dType == "thinking_delta") {
                            val t = delta.optString("thinking", "")
                            if (t.isNotEmpty()) {
                                thinkBuf.append(t)
                                emitEvent(AiStreamEvent.ThinkingDelta(t))
                            }
                        } else if (dType == "text_delta") {
                            val t = delta.optString("text", "")
                            if (t.isNotEmpty()) {
                                textBuf.append(t)
                                emitEvent(AiStreamEvent.TextDelta(t))
                            }
                        }
                    }
                }
            }
        }
        emitEvent(AiStreamEvent.Completed(textBuf.toString(), thinkBuf.toString()))
    }

    private fun extractErrorMessage(body: String): String {
        if (body.isBlank()) return "Unknown error"
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return body.take(180)
        return json.optJSONObject("error")?.optString("message")
            ?: json.optString("message").takeIf { it.isNotBlank() }
            ?: body.take(180)
    }
}
