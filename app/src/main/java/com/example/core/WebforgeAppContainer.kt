package com.example.core

import android.content.Context
import com.example.core.ai.AgentToolEngine
import com.example.core.ai.AiClientRouter
import com.example.core.ai.AiProviderRepository
import com.example.core.database.WebforgeDatabase
import com.example.core.datastore.SettingsRepository
import com.example.core.security.KeystoreSecretVault
import com.example.core.storage.FileRepository
import com.example.core.storage.ProjectRepository

class WebforgeAppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: WebforgeDatabase by lazy { WebforgeDatabase.getInstance(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val fileRepository: FileRepository by lazy { FileRepository(appContext) }
    val projectRepository: ProjectRepository by lazy {
        ProjectRepository(
            context = appContext,
            projectDao = database.projectDao(),
            draftDao = database.draftDao(),
            fileHistoryDao = database.fileHistoryDao(),
            fileRepository = fileRepository,
            settingsRepository = settingsRepository
        )
    }
    val secretVault: KeystoreSecretVault by lazy { KeystoreSecretVault() }
    val aiClientRouter: AiClientRouter by lazy { AiClientRouter() }
    val aiProviderRepository: AiProviderRepository by lazy {
        AiProviderRepository(
            dao = database.aiProviderDao(),
            vault = secretVault,
            clientRouter = aiClientRouter
        )
    }
    val agentToolEngine: AgentToolEngine by lazy {
        AgentToolEngine(
            fileRepository = fileRepository,
            projectRepository = projectRepository,
            agentLogDao = database.agentLogDao()
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: WebforgeAppContainer? = null

        fun get(context: Context): WebforgeAppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WebforgeAppContainer(context).also { INSTANCE = it }
            }
        }
    }
}
