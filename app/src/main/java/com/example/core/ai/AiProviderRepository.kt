package com.example.core.ai

import com.example.core.database.AiProviderConfigEntity
import com.example.core.database.AiProviderDao
import com.example.core.security.SecretVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class AiProviderUiItem(
    val id: String,
    val displayName: String,
    val type: AiProviderType,
    val baseUrl: String,
    val model: String,
    val maskedKey: String,
    val hasKey: Boolean,
    val isDefault: Boolean,
    val lastTestedStatus: String
)

class AiProviderRepository(
    private val dao: AiProviderDao,
    private val vault: SecretVault,
    private val clientRouter: AiProviderClient
) {
    val providersFlow: Flow<List<AiProviderUiItem>> = dao.observeProviders().map { entities ->
        entities.map { entity ->
            val type = runCatching { AiProviderType.valueOf(entity.providerType) }.getOrDefault(AiProviderType.GEMINI)
            val decrypted = runCatching { vault.decrypt(entity.encryptedApiKey) }.getOrDefault("")
            AiProviderUiItem(
                id = entity.id,
                displayName = entity.displayName,
                type = type,
                baseUrl = entity.baseUrl,
                model = entity.selectedModel,
                maskedKey = vault.maskKey(decrypted),
                hasKey = decrypted.isNotBlank(),
                isDefault = entity.isDefault,
                lastTestedStatus = entity.lastTestedStatus
            )
        }
    }

    suspend fun getRuntimeConfig(providerId: String? = null): AiProviderRuntimeConfig? {
        val all = dao.getAllProviders()
        val entity = if (providerId != null) {
            all.firstOrNull { it.id == providerId }
        } else {
            all.firstOrNull { it.isDefault } ?: all.firstOrNull()
        } ?: return null

        val type = runCatching { AiProviderType.valueOf(entity.providerType) }.getOrDefault(AiProviderType.GEMINI)
        val decrypted = runCatching { vault.decrypt(entity.encryptedApiKey) }.getOrDefault("")
        return AiProviderRuntimeConfig(
            id = entity.id,
            displayName = entity.displayName,
            type = type,
            baseUrl = entity.baseUrl,
            model = entity.selectedModel,
            apiKey = decrypted,
            isDefault = entity.isDefault,
            lastTestedStatus = entity.lastTestedStatus
        )
    }

    suspend fun saveProvider(
        id: String? = null,
        displayName: String,
        type: AiProviderType,
        baseUrl: String,
        model: String,
        rawApiKey: String?,
        makeDefault: Boolean
    ): String {
        val existing = id?.let { dao.getProviderById(it) }
        val finalId = id ?: UUID.randomUUID().toString()
        val encrypted = when {
            !rawApiKey.isNullOrBlank() -> vault.encrypt(rawApiKey.trim())
            existing != null -> existing.encryptedApiKey
            else -> ""
        }
        val entity = AiProviderConfigEntity(
            id = finalId,
            displayName = displayName.trim().ifEmpty { type.displayName },
            providerType = type.name,
            baseUrl = baseUrl.trim().ifEmpty { type.defaultBaseUrl },
            selectedModel = model.trim().ifEmpty { type.defaultModel },
            encryptedApiKey = encrypted,
            isDefault = makeDefault || (existing?.isDefault == true) || dao.getAllProviders().isEmpty(),
            lastTestedStatus = if (!rawApiKey.isNullOrBlank()) "Key updated (untested)" else existing?.lastTestedStatus ?: "Not tested",
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        dao.upsertProvider(entity)
        if (entity.isDefault) {
            dao.setDefaultProvider(finalId)
        }
        return finalId
    }

    suspend fun clearApiKey(id: String) {
        val existing = dao.getProviderById(id) ?: return
        dao.upsertProvider(
            existing.copy(
                encryptedApiKey = "",
                lastTestedStatus = "Key deleted"
            )
        )
    }

    suspend fun setDefault(id: String) = dao.setDefaultProvider(id)

    suspend fun deleteProvider(id: String) = dao.deleteProvider(id)

    suspend fun testConnection(id: String): Result<String> {
        val config = getRuntimeConfig(id) ?: return Result.failure(IllegalStateException("Provider not found"))
        val res = clientRouter.testConnection(config)
        val statusMsg = res.fold(
            onSuccess = { it },
            onFailure = { "Error: ${it.message ?: "Connection failed"}" }
        )
        dao.updateTestStatus(id, statusMsg)
        return res
    }

    suspend fun discoverModels(id: String): Result<List<String>> {
        val config = getRuntimeConfig(id) ?: return Result.failure(IllegalStateException("Provider not found"))
        return clientRouter.listModels(config)
    }
}
