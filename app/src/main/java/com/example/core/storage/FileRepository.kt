package com.example.core.storage

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ProjectFileNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val depth: Int
)

data class SearchMatch(
    val relativePath: String,
    val lineNumber: Int,
    val linePreview: String
)

class FileRepository(private val context: Context) {

    val projectsBaseDir: File
        get() = File(context.filesDir, "webforge_projects").apply { mkdirs() }

    /**
     * Strictly confines path resolution inside [projectRoot] to prevent path traversal.
     */
    fun resolveSafePath(projectRoot: File, relativePath: String): File {
        val cleaned = relativePath.trim().trimStart('/', '\\')
        val rootCanonical = projectRoot.canonicalFile
        if (cleaned.isEmpty()) return rootCanonical
        val target = File(rootCanonical, cleaned).canonicalFile
        val rootPrefix = rootCanonical.path.let { if (it.endsWith(File.separator)) it else it + File.separator }
        require(target.path == rootCanonical.path || target.path.startsWith(rootPrefix)) {
            "Access denied: path '$relativePath' escapes project root."
        }
        return target
    }

    suspend fun listFileTree(projectRoot: File): List<ProjectFileNode> = withContext(Dispatchers.IO) {
        if (!projectRoot.exists()) return@withContext emptyList()
        val result = mutableListOf<ProjectFileNode>()
        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles()
                ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                ?: return
            for (child in children) {
                val rel = child.relativeTo(projectRoot).path.replace(File.separatorChar, '/')
                result.add(
                    ProjectFileNode(
                        relativePath = rel,
                        name = child.name,
                        isDirectory = child.isDirectory,
                        sizeBytes = if (child.isDirectory) 0L else child.length(),
                        lastModified = child.lastModified(),
                        depth = depth
                    )
                )
                if (child.isDirectory) {
                    walk(child, depth + 1)
                }
            }
        }
        walk(projectRoot, 0)
        result
    }

    suspend fun countFiles(projectRoot: File): Int = withContext(Dispatchers.IO) {
        if (!projectRoot.exists()) return@withContext 0
        projectRoot.walkTopDown().count { it.isFile }
    }

    suspend fun readFile(projectRoot: File, relativePath: String): String = withContext(Dispatchers.IO) {
        val file = resolveSafePath(projectRoot, relativePath)
        if (!file.exists() || file.isDirectory) return@withContext ""
        file.readText(Charsets.UTF_8)
    }

    suspend fun writeFile(projectRoot: File, relativePath: String, content: String): Boolean =
        withContext(Dispatchers.IO) {
            val file = resolveSafePath(projectRoot, relativePath)
            file.parentFile?.mkdirs()
            file.writeText(content, Charsets.UTF_8)
            true
        }

    suspend fun createFolder(projectRoot: File, relativePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val dir = resolveSafePath(projectRoot, relativePath)
            dir.mkdirs()
        }

    suspend fun renameOrMove(projectRoot: File, fromRelativePath: String, toRelativePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val src = resolveSafePath(projectRoot, fromRelativePath)
            val dst = resolveSafePath(projectRoot, toRelativePath)
            if (!src.exists()) return@withContext false
            dst.parentFile?.mkdirs()
            src.renameTo(dst)
        }

    suspend fun copyFile(projectRoot: File, fromRelativePath: String, toRelativePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val src = resolveSafePath(projectRoot, fromRelativePath)
            val dst = resolveSafePath(projectRoot, toRelativePath)
            if (!src.exists() || src.isDirectory) return@withContext false
            dst.parentFile?.mkdirs()
            src.copyTo(dst, overwrite = true)
            true
        }

    suspend fun deletePath(projectRoot: File, relativePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val target = resolveSafePath(projectRoot, relativePath)
            if (target.canonicalPath == projectRoot.canonicalPath) return@withContext false
            if (!target.exists()) return@withContext false
            target.deleteRecursively()
        }

    suspend fun searchInProject(
        projectRoot: File,
        query: String,
        useRegex: Boolean = false,
        ignoreCase: Boolean = true
    ): List<SearchMatch> = withContext(Dispatchers.IO) {
        if (query.isBlank() || !projectRoot.exists()) return@withContext emptyList()
        val regex = if (useRegex) {
            runCatching {
                Regex(query, if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet())
            }.getOrNull() ?: return@withContext emptyList()
        } else null

        val matches = mutableListOf<SearchMatch>()
        val textExtensions = setOf("html", "htm", "css", "js", "mjs", "json", "xml", "svg", "md", "txt")
        projectRoot.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in textExtensions && it.length() <= 512_000L }
            .forEach { file ->
                val rel = file.relativeTo(projectRoot).path.replace(File.separatorChar, '/')
                val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
                lines.forEachIndexed { idx, line ->
                    val hit = if (regex != null) {
                        regex.containsMatchIn(line)
                    } else {
                        line.contains(query, ignoreCase = ignoreCase)
                    }
                    if (hit) {
                        matches.add(
                            SearchMatch(
                                relativePath = rel,
                                lineNumber = idx + 1,
                                linePreview = line.trim().take(120)
                            )
                        )
                    }
                }
            }
        matches.take(200)
    }

    suspend fun exportProjectToZip(projectRoot: File, outputFile: File): File = withContext(Dispatchers.IO) {
        outputFile.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
            writeZipEntries(projectRoot, zos)
        }
        outputFile
    }

    suspend fun exportProjectToUri(projectRoot: File, destUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val os: OutputStream = context.contentResolver.openOutputStream(destUri) ?: return@withContext false
        ZipOutputStream(BufferedOutputStream(os)).use { zos ->
            writeZipEntries(projectRoot, zos)
        }
        true
    }

    private fun writeZipEntries(projectRoot: File, zos: ZipOutputStream) {
        val files = projectRoot.walkTopDown().filter { it.isFile }.toList()
        for (file in files) {
            val rel = file.relativeTo(projectRoot).path.replace(File.separatorChar, '/')
            val entry = ZipEntry(rel)
            zos.putNextEntry(entry)
            FileInputStream(file).use { fis ->
                fis.copyTo(zos)
            }
            zos.closeEntry()
        }
    }

    /**
     * Imports a ZIP stream into [targetRoot] with strict Zip-Slip path traversal validation.
     */
    suspend fun importZipStream(inputStream: InputStream, targetRoot: File): Int = withContext(Dispatchers.IO) {
        targetRoot.mkdirs()
        var importedCount = 0
        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name.replace('\\', '/').trimStart('/')
                if (entryName.isNotEmpty() && !entryName.startsWith("__MACOSX/")) {
                    val outFile = resolveSafePath(targetRoot, entryName)
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                        importedCount++
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        importedCount
    }

    /**
     * Imports an authorized SAF document tree URI into [targetRoot].
     */
    suspend fun importSafTree(treeUri: Uri, targetRoot: File): Int = withContext(Dispatchers.IO) {
        targetRoot.mkdirs()
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        var count = 0

        fun copyDir(parentDocId: String, currentRel: String) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx)
                    val name = cursor.getString(nameIdx) ?: continue
                    val mime = cursor.getString(mimeIdx) ?: ""
                    val rel = if (currentRel.isEmpty()) name else "$currentRel/$name"
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        resolveSafePath(targetRoot, rel).mkdirs()
                        copyDir(docId, rel)
                    } else {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val destFile = resolveSafePath(targetRoot, rel)
                        destFile.parentFile?.mkdirs()
                        resolver.openInputStream(docUri)?.use { input ->
                            FileOutputStream(destFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        count++
                    }
                }
            }
        }

        copyDir(rootDocId, "")
        count
    }

    fun copyDirectory(srcDir: File, dstDir: File) {
        dstDir.mkdirs()
        srcDir.walkTopDown().forEach { src ->
            val rel = src.relativeTo(srcDir).path
            if (rel.isEmpty()) return@forEach
            val dst = resolveSafePath(dstDir, rel)
            if (src.isDirectory) {
                dst.mkdirs()
            } else {
                dst.parentFile?.mkdirs()
                src.copyTo(dst, overwrite = true)
            }
        }
    }
}
