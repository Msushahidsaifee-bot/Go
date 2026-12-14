package com.example.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val projectType: String,
    val rootPath: String,
    val safTreeUri: String? = null,
    val entryFile: String = "index.html",
    val fileCount: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long
)

@Entity(
    tableName = "editor_drafts",
    primaryKeys = ["projectId", "relativePath"]
)
data class EditorDraftEntity(
    val projectId: String,
    val relativePath: String,
    val content: String,
    val cursorLine: Int = 1,
    val cursorCol: Int = 1,
    val isDirty: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_providers")
data class AiProviderConfigEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val providerType: String, // GEMINI, OPENROUTER, ANTHROPIC, OPENAI, CUSTOM
    val baseUrl: String,
    val selectedModel: String,
    val encryptedApiKey: String,
    val isDefault: Boolean = false,
    val lastTestedStatus: String = "Not tested",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["projectId", "timestamp"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val projectId: String,
    val role: String, // USER, ASSISTANT, SYSTEM
    val content: String,
    val thinkingContent: String = "",
    val toolTimelineSummary: String = "",
    val modelUsed: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "agent_activity_logs",
    indices = [Index(value = ["projectId", "timestamp"])]
)
data class AgentActivityLogEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val actionType: String,
    val targetPath: String,
    val status: String, // ALLOWED, DENIED, PENDING, COMPLETED, FAILED
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "file_history",
    indices = [Index(value = ["projectId", "relativePath", "timestamp"])]
)
data class FileHistoryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val relativePath: String,
    val previousContent: String,
    val source: String, // USER_SAVE, AI_AGENT_BACKUP
    val timestamp: Long = System.currentTimeMillis()
)
