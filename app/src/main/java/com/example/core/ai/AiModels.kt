package com.example.core.ai

import kotlinx.coroutines.flow.Flow

enum class AiProviderType(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val recommendedModels: List<String>,
    val supportsModelDiscovery: Boolean,
    val supportsCustomEndpoint: Boolean
) {
    GEMINI(
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultModel = "gemini-4-carbon",
        recommendedModels = listOf(
            "gemini-4-carbon",
            "gemini-4-hydrogen",
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite"
        ),
        supportsModelDiscovery = true,
        supportsCustomEndpoint = false
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "anthropic/claude-3.5-sonnet",
        recommendedModels = listOf(
            "anthropic/claude-3.5-sonnet",
            "openai/gpt-4o",
            "google/gemini-2.5-pro-preview",
            "deepseek/deepseek-r1"
        ),
        supportsModelDiscovery = true,
        supportsCustomEndpoint = false
    ),
    ANTHROPIC(
        displayName = "Anthropic Claude",
        defaultBaseUrl = "https://api.anthropic.com",
        defaultModel = "claude-3-7-sonnet-20250219",
        recommendedModels = listOf(
            "claude-3-7-sonnet-20250219",
            "claude-3-5-sonnet-20241022",
            "claude-3-5-haiku-20241022"
        ),
        supportsModelDiscovery = false,
        supportsCustomEndpoint = true
    ),
    OPENAI(
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o",
        recommendedModels = listOf(
            "gpt-4o",
            "gpt-4o-mini",
            "o3-mini"
        ),
        supportsModelDiscovery = true,
        supportsCustomEndpoint = true
    ),
    CUSTOM(
        displayName = "Custom OpenAI-Compatible",
        defaultBaseUrl = "https://api.together.xyz/v1",
        defaultModel = "Qwen/Qwen2.5-Coder-32B-Instruct",
        recommendedModels = listOf(
            "Qwen/Qwen2.5-Coder-32B-Instruct",
            "llama-3.3-70b-versatile"
        ),
        supportsModelDiscovery = true,
        supportsCustomEndpoint = true
    )
}

data class AiProviderRuntimeConfig(
    val id: String,
    val displayName: String,
    val type: AiProviderType,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val isDefault: Boolean,
    val lastTestedStatus: String
)

data class AiChatTurn(
    val role: String, // "user" or "assistant"
    val content: String
)

sealed interface AiStreamEvent {
    data class ThinkingDelta(val text: String) : AiStreamEvent
    data class TextDelta(val text: String) : AiStreamEvent
    data class Completed(val fullText: String, val thinkingText: String) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

interface AiProviderClient {
    suspend fun testConnection(config: AiProviderRuntimeConfig): Result<String>
    suspend fun listModels(config: AiProviderRuntimeConfig): Result<List<String>>
    fun streamChat(
        config: AiProviderRuntimeConfig,
        systemPrompt: String,
        messages: List<AiChatTurn>,
        temperature: Float,
        deepThinking: Boolean
    ): Flow<AiStreamEvent>
}
