package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY lastOpenedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun countProjects(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("UPDATE projects SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun updateLastOpened(id: String, timestamp: Long)

    @Query("UPDATE projects SET fileCount = :count, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFileStats(id: String, count: Int, updatedAt: Long)

    @Query("UPDATE projects SET name = :newName, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameProject(id: String, newName: String, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)
}

@Dao
interface DraftDao {
    @Query("SELECT * FROM editor_drafts WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeDraftsForProject(projectId: String): Flow<List<EditorDraftEntity>>

    @Query("SELECT * FROM editor_drafts WHERE projectId = :projectId")
    suspend fun getDraftsForProject(projectId: String): List<EditorDraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: EditorDraftEntity)

    @Query("DELETE FROM editor_drafts WHERE projectId = :projectId AND relativePath = :relativePath")
    suspend fun deleteDraft(projectId: String, relativePath: String)

    @Query("DELETE FROM editor_drafts WHERE projectId = :projectId")
    suspend fun deleteAllForProject(projectId: String)
}

@Dao
interface AiProviderDao {
    @Query("SELECT * FROM ai_providers ORDER BY isDefault DESC, createdAt ASC")
    fun observeProviders(): Flow<List<AiProviderConfigEntity>>

    @Query("SELECT * FROM ai_providers ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllProviders(): List<AiProviderConfigEntity>

    @Query("SELECT * FROM ai_providers WHERE id = :id")
    suspend fun getProviderById(id: String): AiProviderConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProvider(provider: AiProviderConfigEntity)

    @Query("UPDATE ai_providers SET isDefault = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setDefaultProvider(id: String)

    @Query("UPDATE ai_providers SET lastTestedStatus = :status WHERE id = :id")
    suspend fun updateTestStatus(id: String, status: String)

    @Query("DELETE FROM ai_providers WHERE id = :id")
    suspend fun deleteProvider(id: String)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages WHERE projectId = :projectId ORDER BY timestamp ASC")
    fun observeMessagesForProject(projectId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE projectId = :projectId")
    suspend fun clearMessagesForProject(projectId: String)
}

@Dao
interface AgentLogDao {
    @Query("SELECT * FROM agent_activity_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentLogs(): Flow<List<AgentActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AgentActivityLogEntity)

    @Query("DELETE FROM agent_activity_logs")
    suspend fun clearLogs()
}

@Dao
interface FileHistoryDao {
    @Query("SELECT * FROM file_history WHERE projectId = :projectId AND relativePath = :relativePath ORDER BY timestamp DESC LIMIT 20")
    fun observeHistoryForFile(projectId: String, relativePath: String): Flow<List<FileHistoryEntity>>

    @Query("SELECT * FROM file_history WHERE projectId = :projectId ORDER BY timestamp DESC LIMIT 30")
    fun observeRecentHistory(projectId: String): Flow<List<FileHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: FileHistoryEntity)
}
