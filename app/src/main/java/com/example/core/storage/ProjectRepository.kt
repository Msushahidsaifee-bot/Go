package com.example.core.storage

import android.content.Context
import android.net.Uri
import com.example.core.database.DraftDao
import com.example.core.database.FileHistoryDao
import com.example.core.database.FileHistoryEntity
import com.example.core.database.ProjectDao
import com.example.core.database.ProjectEntity
import com.example.core.datastore.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ProjectRepository(
    private val context: Context,
    private val projectDao: ProjectDao,
    private val draftDao: DraftDao,
    private val fileHistoryDao: FileHistoryDao,
    private val fileRepository: FileRepository,
    private val settingsRepository: SettingsRepository
) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()

    suspend fun ensureDefaultProjectSeeded() = withContext(Dispatchers.IO) {
        if (projectDao.countProjects() == 0) {
            val starter = createProjectFromTemplate(
                name = "Webforge Showcase",
                template = ProjectTemplates.allTemplates.first()
            )
            settingsRepository.setActiveProjectId(starter.id)
        }
    }

    suspend fun getProject(projectId: String): ProjectEntity? = projectDao.getProjectById(projectId)

    suspend fun createProjectFromTemplate(
        name: String,
        template: ProjectTemplate
    ): ProjectEntity = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val projectRoot = File(fileRepository.projectsBaseDir, id).apply { mkdirs() }
        template.files.forEach { (relPath, content) ->
            fileRepository.writeFile(projectRoot, relPath, content)
        }
        val entryFile = if (template.files.containsKey("index.html")) "index.html"
        else template.files.keys.firstOrNull() ?: "index.html"

        val entity = ProjectEntity(
            id = id,
            name = name.trim().ifEmpty { template.title },
            projectType = template.category,
            rootPath = projectRoot.absolutePath,
            entryFile = entryFile,
            fileCount = fileRepository.countFiles(projectRoot),
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now
        )
        projectDao.upsertProject(entity)
        entity
    }

    suspend fun importZipProject(name: String, zipUri: Uri): ProjectEntity = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val projectRoot = File(fileRepository.projectsBaseDir, id).apply { mkdirs() }
        context.contentResolver.openInputStream(zipUri)?.use { stream ->
            fileRepository.importZipStream(stream, projectRoot)
        } ?: throw IllegalStateException("Unable to open selected ZIP archive.")

        val tree = fileRepository.listFileTree(projectRoot)
        val entryFile = tree.firstOrNull { !it.isDirectory && it.name.equals("index.html", ignoreCase = true) }
            ?.relativePath
            ?: tree.firstOrNull { !it.isDirectory }?.relativePath
            ?: "index.html"

        val entity = ProjectEntity(
            id = id,
            name = name.trim().ifEmpty { "Imported Project" },
            projectType = "ZIP Import",
            rootPath = projectRoot.absolutePath,
            entryFile = entryFile,
            fileCount = fileRepository.countFiles(projectRoot),
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now
        )
        projectDao.upsertProject(entity)
        entity
    }

    suspend fun importSafFolderProject(name: String, treeUri: Uri): ProjectEntity = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val projectRoot = File(fileRepository.projectsBaseDir, id).apply { mkdirs() }
        fileRepository.importSafTree(treeUri, projectRoot)
        val tree = fileRepository.listFileTree(projectRoot)
        val entryFile = tree.firstOrNull { !it.isDirectory && it.name.equals("index.html", ignoreCase = true) }
            ?.relativePath
            ?: tree.firstOrNull { !it.isDirectory }?.relativePath
            ?: "index.html"

        val entity = ProjectEntity(
            id = id,
            name = name.trim().ifEmpty { "Folder Import" },
            projectType = "Folder Import",
            rootPath = projectRoot.absolutePath,
            safTreeUri = treeUri.toString(),
            entryFile = entryFile,
            fileCount = fileRepository.countFiles(projectRoot),
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now
        )
        projectDao.upsertProject(entity)
        entity
    }

    suspend fun openProject(projectId: String) {
        projectDao.updateLastOpened(projectId, System.currentTimeMillis())
        settingsRepository.setActiveProjectId(projectId)
    }

    suspend fun renameProject(projectId: String, newName: String) {
        if (newName.isBlank()) return
        projectDao.renameProject(projectId, newName.trim(), System.currentTimeMillis())
    }

    suspend fun duplicateProject(projectId: String): ProjectEntity? = withContext(Dispatchers.IO) {
        val original = projectDao.getProjectById(projectId) ?: return@withContext null
        val newId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val srcRoot = File(original.rootPath)
        val dstRoot = File(fileRepository.projectsBaseDir, newId)
        if (srcRoot.exists()) {
            fileRepository.copyDirectory(srcRoot, dstRoot)
        } else {
            dstRoot.mkdirs()
        }
        val copy = original.copy(
            id = newId,
            name = "${original.name} Copy",
            rootPath = dstRoot.absolutePath,
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now
        )
        projectDao.upsertProject(copy)
        copy
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        val project = projectDao.getProjectById(projectId) ?: return@withContext
        File(project.rootPath).deleteRecursively()
        draftDao.deleteAllForProject(projectId)
        projectDao.deleteProjectById(projectId)
    }

    suspend fun refreshStats(projectId: String) = withContext(Dispatchers.IO) {
        val project = projectDao.getProjectById(projectId) ?: return@withContext
        val count = fileRepository.countFiles(File(project.rootPath))
        projectDao.updateFileStats(projectId, count, System.currentTimeMillis())
    }

    suspend fun saveFileWithHistory(
        projectId: String,
        relativePath: String,
        newContent: String,
        source: String = "USER_SAVE"
    ) = withContext(Dispatchers.IO) {
        val project = projectDao.getProjectById(projectId) ?: return@withContext
        val root = File(project.rootPath)
        val previous = fileRepository.readFile(root, relativePath)
        if (previous.isNotEmpty() && previous != newContent) {
            fileHistoryDao.insertHistory(
                FileHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projectId,
                    relativePath = relativePath,
                    previousContent = previous,
                    source = source
                )
            )
        }
        fileRepository.writeFile(root, relativePath, newContent)
        draftDao.deleteDraft(projectId, relativePath)
        refreshStats(projectId)
    }

    suspend fun exportProjectForShare(projectId: String): File? = withContext(Dispatchers.IO) {
        val project = projectDao.getProjectById(projectId) ?: return@withContext null
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifEmpty { "webforge_project" }
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "$safeName.zip")
        fileRepository.exportProjectToZip(File(project.rootPath), outFile)
        outFile
    }
}
