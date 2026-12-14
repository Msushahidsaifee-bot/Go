package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        EditorDraftEntity::class,
        AiProviderConfigEntity::class,
        ChatMessageEntity::class,
        AgentActivityLogEntity::class,
        FileHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WebforgeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun draftDao(): DraftDao
    abstract fun aiProviderDao(): AiProviderDao
    abstract fun chatDao(): ChatDao
    abstract fun agentLogDao(): AgentLogDao
    abstract fun fileHistoryDao(): FileHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: WebforgeDatabase? = null

        fun getInstance(context: Context): WebforgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WebforgeDatabase::class.java,
                    "webforge.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
