package com.example.data.storage

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.local.RecycleBinDao
import com.example.data.local.RecycleBinEntity
import com.example.model.ApkMetadata
import com.example.model.CleanableGroup
import com.example.model.CleanableType
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.StorageAnalysisResult
import com.example.model.StorageStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

class StorageRepository(private val context: Context) {

    private val trashRoot: File
        get() = File(context.filesDir, "recycle_bin").apply { mkdirs() }

    fun getInternalRootPath(): String = Environment.getExternalStorageDirectory().absolutePath

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasMediaOrLegacyAccess(): Boolean {
        if (hasAllFilesAccess()) return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun getStorageOverview(): StorageStats = withContext(Dispatchers.IO) {
        val rootPath = getInternalRootPath()
        val statFs = runCatching { StatFs(rootPath) }.getOrNull()
        val totalBytes = statFs?.totalBytes ?: 0L
        val freeBytes = statFs?.availableBytes ?: 0L
        val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

        val images = queryMediaStoreCategory(FileCategory.IMAGES)
        val videos = queryMediaStoreCategory(FileCategory.VIDEOS)
        val audio = queryMediaStoreCategory(FileCategory.MUSIC)
        val docs = queryCategoryFiles(FileCategory.DOCUMENTS)
        val apks = queryCategoryFiles(FileCategory.APKS)
        val archives = queryCategoryFiles(FileCategory.ARCHIVES)
        val downloads = queryCategoryFiles(FileCategory.DOWNLOADS)
        val recent = queryCategoryFiles(FileCategory.RECENT)

        val imgBytes = images.sumOf { it.sizeBytes }
        val vidBytes = videos.sumOf { it.sizeBytes }
        val audBytes = audio.sumOf { it.sizeBytes }
        val docBytes = docs.sumOf { it.sizeBytes }
        val apkBytes = apks.sumOf { it.sizeBytes }
        val arcBytes = archives.sumOf { it.sizeBytes }
        val categorizedSum = imgBytes + vidBytes + audBytes + docBytes + apkBytes + arcBytes
        val otherBytes = (usedBytes - categorizedSum).coerceAtLeast(0L)

        StorageStats(
            totalBytes = totalBytes,
            usedBytes = usedBytes,
            freeBytes = freeBytes,
            imagesBytes = imgBytes,
            videosBytes = vidBytes,
            audioBytes = audBytes,
            documentsBytes = docBytes,
            apksBytes = apkBytes,
            archivesBytes = arcBytes,
            otherBytes = otherBytes,
            imagesCount = images.size,
            videosCount = videos.size,
            audioCount = audio.size,
            documentsCount = docs.size,
            apksCount = apks.size,
            archivesCount = archives.size,
            downloadsCount = downloads.size,
            recentCount = recent.size
        )
    }

    suspend fun listDirectory(path: String, showHidden: Boolean = false): List<FileItem> =
        withContext(Dispatchers.IO) {
            val dir = File(path)
            if (!dir.exists() || !dir.isDirectory || !dir.canRead()) {
                return@withContext emptyList()
            }
            val files = dir.listFiles() ?: return@withContext emptyList()
            files.filter { file -> showHidden || !file.name.startsWith(".") }
                .map { file -> file.toFileItem() }
        }

    suspend fun listSafDirectory(treeUri: Uri, parentDocumentId: String?): List<FileItem> =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val docId = parentDocumentId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val result = mutableListOf<FileItem>()
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE
            )
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val modIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                    while (cursor.moveToNext()) {
                        val childId = cursor.getString(idIdx)
                        val name = cursor.getString(nameIdx) ?: "Unknown"
                        val mime = cursor.getString(mimeIdx) ?: "application/octet-stream"
                        val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                        val modified = cursor.getLong(modIdx)
                        val size = cursor.getLong(sizeIdx)
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        result.add(
                            FileItem(
                                id = childId,
                                name = name,
                                path = docUri.toString(),
                                contentUri = docUri,
                                isDirectory = isDir,
                                sizeBytes = size,
                                lastModifiedMillis = modified,
                                mimeType = mime,
                                extension = if (isDir) "" else FormatUtils.getExtension(name),
                                isSafItem = true,
                                safTreeUri = treeUri,
                                safDocumentId = childId
                            )
                        )
                    }
                }
            }
            result
        }

    suspend fun getSafFolderName(treeUri: Uri): String = withContext(Dispatchers.IO) {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (docId != null) {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            runCatching {
                context.contentResolver.query(
                    docUri,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst()) return@withContext c.getString(0) ?: docId
                }
            }
            return@withContext docId.substringAfterLast(':').ifBlank { "SAF Folder" }
        }
        treeUri.lastPathSegment ?: "SAF Folder"
    }

    suspend fun queryCategoryFiles(category: FileCategory): List<FileItem> =
        withContext(Dispatchers.IO) {
            when (category) {
                FileCategory.INTERNAL -> listDirectory(getInternalRootPath())
                FileCategory.IMAGES, FileCategory.VIDEOS, FileCategory.MUSIC ->
                    queryMediaStoreCategory(category)
                FileCategory.DOWNLOADS -> queryDownloads()
                FileCategory.DOCUMENTS -> queryFilesByPredicate { FormatUtils.isDocumentExt(it) }
                FileCategory.APKS -> queryFilesByPredicate { FormatUtils.isApkExt(it) }
                FileCategory.ARCHIVES -> queryFilesByPredicate { FormatUtils.isArchiveExt(it) }
                FileCategory.RECENT -> queryRecentFiles()
            }
        }

    private fun queryMediaStoreCategory(category: FileCategory): List<FileItem> {
        val collectionUri = when (category) {
            FileCategory.IMAGES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            FileCategory.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            FileCategory.MUSIC -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            else -> return emptyList()
        }
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        val items = mutableListOf<FileItem>()
        runCatching {
            context.contentResolver.query(
                collectionUri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "File"
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val size = cursor.getLong(sizeCol)
                    val modified = cursor.getLong(modCol) * 1000L
                    val mime = cursor.getString(mimeCol) ?: FormatUtils.guessMimeType(name)
                    val uri = ContentUris.withAppendedId(collectionUri, id)
                    items.add(
                        FileItem(
                            id = uri.toString(),
                            name = name,
                            path = path.ifBlank { uri.toString() },
                            contentUri = uri,
                            isDirectory = false,
                            sizeBytes = size,
                            lastModifiedMillis = modified,
                            mimeType = mime,
                            extension = FormatUtils.getExtension(name)
                        )
                    )
                }
            }
        }
        return items
    }

    private fun queryDownloads(): List<FileItem> {
        val results = LinkedHashMap<String, FileItem>()
        val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (downloadDir.exists() && downloadDir.canRead()) {
            downloadDir.listFiles()?.forEach { f ->
                val item = f.toFileItem()
                results[item.path] = item
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.DATA,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.MIME_TYPE
            )
            runCatching {
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                    val modCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: "Download"
                        val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                        val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
                        val key = path.ifBlank { uri.toString() }
                        if (!results.containsKey(key)) {
                            results[key] = FileItem(
                                id = uri.toString(),
                                name = name,
                                path = key,
                                contentUri = uri,
                                isDirectory = false,
                                sizeBytes = cursor.getLong(sizeCol),
                                lastModifiedMillis = cursor.getLong(modCol) * 1000L,
                                mimeType = cursor.getString(mimeCol) ?: FormatUtils.guessMimeType(name),
                                extension = FormatUtils.getExtension(name)
                            )
                        }
                    }
                }
            }
        }
        return results.values.sortedByDescending { it.lastModifiedMillis }
    }

    private fun queryFilesByPredicate(extPredicate: (String) -> Boolean): List<FileItem> {
        val map = LinkedHashMap<String, FileItem>()
        // 1) Query MediaStore.Files
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                projection,
                null,
                null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                while (cursor.moveToNext()) {
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val rawName = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val name = rawName ?: File(path).name
                    val ext = FormatUtils.getExtension(name)
                    if (name.isNotBlank() && extPredicate(ext)) {
                        val id = cursor.getLong(idCol)
                        val uri = ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), id)
                        val key = path.ifBlank { uri.toString() }
                        map[key] = FileItem(
                            id = key,
                            name = name,
                            path = key,
                            contentUri = uri,
                            isDirectory = false,
                            sizeBytes = cursor.getLong(sizeCol),
                            lastModifiedMillis = cursor.getLong(modCol) * 1000L,
                            mimeType = cursor.getString(mimeCol) ?: FormatUtils.guessMimeType(name),
                            extension = ext
                        )
                    }
                }
            }
        }
        // 2) Complement with direct filesystem walk if readable
        if (hasAllFilesAccess()) {
            walkInternalStorage(
                root = Environment.getExternalStorageDirectory(),
                maxDepth = 5
            ) { file ->
                if (!file.isDirectory && !file.name.startsWith(".")) {
                    val ext = FormatUtils.getExtension(file.name)
                    if (extPredicate(ext) && !map.containsKey(file.absolutePath)) {
                        map[file.absolutePath] = file.toFileItem()
                    }
                }
            }
        }
        return map.values.sortedByDescending { it.lastModifiedMillis }
    }

    private fun queryRecentFiles(): List<FileItem> {
        val map = LinkedHashMap<String, FileItem>()
        val cutoffMillis = System.currentTimeMillis() - 14L * 24L * 60L * 60L * 1000L
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                projection,
                "${MediaStore.Files.FileColumns.SIZE} > 0",
                null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                var count = 0
                while (cursor.moveToNext() && count < 60) {
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val rawName = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val name = rawName ?: File(path).name
                    val modMillis = cursor.getLong(modCol) * 1000L
                    if (name.isNotBlank() && !name.startsWith(".") && modMillis >= cutoffMillis) {
                        val id = cursor.getLong(idCol)
                        val uri = ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), id)
                        val key = path.ifBlank { uri.toString() }
                        map[key] = FileItem(
                            id = key,
                            name = name,
                            path = key,
                            contentUri = uri,
                            isDirectory = false,
                            sizeBytes = cursor.getLong(sizeCol),
                            lastModifiedMillis = modMillis,
                            mimeType = cursor.getString(mimeCol) ?: FormatUtils.guessMimeType(name),
                            extension = FormatUtils.getExtension(name)
                        )
                        count++
                    }
                }
            }
        }
        if (map.isEmpty() && hasAllFilesAccess()) {
            val collected = mutableListOf<FileItem>()
            walkInternalStorage(Environment.getExternalStorageDirectory(), maxDepth = 4) { file ->
                if (!file.isDirectory && !file.name.startsWith(".") && file.length() > 0L) {
                    collected.add(file.toFileItem())
                }
            }
            return collected.sortedByDescending { it.lastModifiedMillis }.take(50)
        }
        return map.values.sortedByDescending { it.lastModifiedMillis }.take(50)
    }

    suspend fun searchFiles(query: String, directoryPath: String?): List<FileItem> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return@withContext emptyList()
            val results = LinkedHashMap<String, FileItem>()

            if (directoryPath != null && File(directoryPath).exists()) {
                walkInternalStorage(File(directoryPath), maxDepth = 6) { file ->
                    if (file.name.contains(trimmed, ignoreCase = true)) {
                        results[file.absolutePath] = file.toFileItem()
                    }
                }
            } else {
                // Global search across MediaStore + Internal Storage
                val projection = arrayOf(
                    MediaStore.Files.FileColumns._ID,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.DATA,
                    MediaStore.Files.FileColumns.SIZE,
                    MediaStore.Files.FileColumns.DATE_MODIFIED,
                    MediaStore.Files.FileColumns.MIME_TYPE
                )
                runCatching {
                    context.contentResolver.query(
                        MediaStore.Files.getContentUri("external"),
                        projection,
                        "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                        arrayOf("%$trimmed%"),
                        "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                        val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                        val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                        val modCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                        var count = 0
                        while (cursor.moveToNext() && count < 120) {
                            val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                            val name = (if (nameCol >= 0) cursor.getString(nameCol) else null) ?: File(path).name
                            val id = cursor.getLong(idCol)
                            val uri = ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), id)
                            val key = path.ifBlank { uri.toString() }
                            results[key] = FileItem(
                                id = key,
                                name = name,
                                path = key,
                                contentUri = uri,
                                isDirectory = false,
                                sizeBytes = cursor.getLong(sizeCol),
                                lastModifiedMillis = cursor.getLong(modCol) * 1000L,
                                mimeType = cursor.getString(mimeCol) ?: FormatUtils.guessMimeType(name),
                                extension = FormatUtils.getExtension(name)
                            )
                            count++
                        }
                    }
                }
                if (hasAllFilesAccess()) {
                    walkInternalStorage(Environment.getExternalStorageDirectory(), maxDepth = 5) { file ->
                        if (file.name.contains(trimmed, ignoreCase = true) && !results.containsKey(file.absolutePath)) {
                            results[file.absolutePath] = file.toFileItem()
                        }
                    }
                }
            }
            results.values.toList()
        }

    suspend fun createFolder(parentPath: String, folderName: String): Boolean =
        withContext(Dispatchers.IO) {
            val cleanName = folderName.trim().replace("/", "_")
            if (cleanName.isBlank()) return@withContext false
            val target = File(parentPath, cleanName)
            if (target.exists()) return@withContext false
            target.mkdirs()
        }

    suspend fun createSafFolder(treeUri: Uri, parentDocId: String?, folderName: String): Boolean =
        withContext(Dispatchers.IO) {
            val cleanName = folderName.trim().replace("/", "_")
            if (cleanName.isBlank()) return@withContext false
            val docId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            runCatching {
                DocumentsContract.createDocument(
                    context.contentResolver,
                    parentUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    cleanName
                ) != null
            }.getOrDefault(false)
        }

    suspend fun renameFile(item: FileItem, newName: String): Boolean = withContext(Dispatchers.IO) {
        val cleanName = newName.trim().replace("/", "_")
        if (cleanName.isBlank()) return@withContext false
        if (item.isSafItem && item.contentUri != null) {
            return@withContext runCatching {
                DocumentsContract.renameDocument(context.contentResolver, item.contentUri, cleanName) != null
            }.getOrDefault(false)
        }
        val file = File(item.path)
        if (!file.exists()) return@withContext false
        val dest = File(file.parentFile, cleanName)
        if (dest.exists()) return@withContext false
        val ok = file.renameTo(dest)
        if (ok) scanPaths(listOf(file.absolutePath, dest.absolutePath))
        ok
    }

    suspend fun copyOrMoveFiles(
        items: List<FileItem>,
        destDirPath: String,
        isCut: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val destDir = File(destDirPath)
        if (!destDir.exists() || !destDir.isDirectory) return@withContext false
        var allSuccess = true
        val pathsToScan = mutableListOf<String>()

        for (item in items) {
            val sourceFile = File(item.path)
            if (sourceFile.exists()) {
                val targetFile = resolveCollision(File(destDir, sourceFile.name))
                val copied = if (isCut) {
                    if (sourceFile.renameTo(targetFile)) {
                        true
                    } else {
                        copyRecursivelySafe(sourceFile, targetFile) && sourceFile.deleteRecursively()
                    }
                } else {
                    copyRecursivelySafe(sourceFile, targetFile)
                }
                if (copied) {
                    pathsToScan.add(targetFile.absolutePath)
                    if (isCut) pathsToScan.add(sourceFile.absolutePath)
                } else {
                    allSuccess = false
                }
            } else if (item.contentUri != null && !item.isDirectory) {
                val targetFile = resolveCollision(File(destDir, item.name))
                val copied = runCatching {
                    context.contentResolver.openInputStream(item.contentUri)?.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    true
                }.getOrDefault(false)
                if (copied) {
                    pathsToScan.add(targetFile.absolutePath)
                    if (isCut) {
                        runCatching { context.contentResolver.delete(item.contentUri, null, null) }
                    }
                } else {
                    allSuccess = false
                }
            } else {
                allSuccess = false
            }
        }
        if (pathsToScan.isNotEmpty()) scanPaths(pathsToScan)
        allSuccess
    }

    suspend fun moveToRecycleBin(
        items: List<FileItem>,
        recycleDao: RecycleBinDao
    ): Boolean = withContext(Dispatchers.IO) {
        var allSuccess = true
        val scanList = mutableListOf<String>()
        for (item in items) {
            if (item.isSafItem && item.contentUri != null) {
                val deleted = runCatching {
                    DocumentsContract.deleteDocument(context.contentResolver, item.contentUri)
                }.getOrDefault(false)
                if (!deleted) allSuccess = false
                continue
            }
            val source = File(item.path)
            if (source.exists()) {
                val trashFile = File(trashRoot, "${UUID.randomUUID()}_${source.name}")
                val size = if (source.isDirectory) calculateDirSize(source) else source.length()
                val moved = if (source.renameTo(trashFile)) {
                    true
                } else {
                    copyRecursivelySafe(source, trashFile) && source.deleteRecursively()
                }
                if (moved) {
                    recycleDao.insertEntry(
                        RecycleBinEntity(
                            originalName = item.name,
                            originalPath = source.absolutePath,
                            trashFilePath = trashFile.absolutePath,
                            sizeBytes = size,
                            mimeType = item.mimeType,
                            isDirectory = item.isDirectory
                        )
                    )
                    scanList.add(source.absolutePath)
                } else {
                    allSuccess = false
                }
            } else if (item.contentUri != null) {
                // MediaStore URI fallback when file path is scoped
                val trashFile = File(trashRoot, "${UUID.randomUUID()}_${item.name}")
                val copied = runCatching {
                    context.contentResolver.openInputStream(item.contentUri)?.use { input ->
                        FileOutputStream(trashFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    true
                }.getOrDefault(false)
                if (copied) {
                    val deletedFromStore = runCatching {
                        context.contentResolver.delete(item.contentUri, null, null) > 0
                    }.getOrDefault(false)
                    if (deletedFromStore) {
                        recycleDao.insertEntry(
                            RecycleBinEntity(
                                originalName = item.name,
                                originalPath = item.path,
                                trashFilePath = trashFile.absolutePath,
                                sizeBytes = item.sizeBytes,
                                mimeType = item.mimeType,
                                isDirectory = false
                            )
                        )
                    } else {
                        trashFile.delete()
                        allSuccess = false
                    }
                } else {
                    allSuccess = false
                }
            }
        }
        if (scanList.isNotEmpty()) scanPaths(scanList)
        allSuccess
    }

    suspend fun permanentlyDeleteFiles(items: List<FileItem>): Boolean = withContext(Dispatchers.IO) {
        var allSuccess = true
        val scanList = mutableListOf<String>()
        for (item in items) {
            if (item.isSafItem && item.contentUri != null) {
                val ok = runCatching {
                    DocumentsContract.deleteDocument(context.contentResolver, item.contentUri)
                }.getOrDefault(false)
                if (!ok) allSuccess = false
                continue
            }
            val file = File(item.path)
            if (file.exists()) {
                val ok = file.deleteRecursively()
                if (ok) scanList.add(file.absolutePath) else allSuccess = false
            } else if (item.contentUri != null) {
                val ok = runCatching {
                    context.contentResolver.delete(item.contentUri, null, null) > 0
                }.getOrDefault(false)
                if (!ok) allSuccess = false
            }
        }
        if (scanList.isNotEmpty()) scanPaths(scanList)
        allSuccess
    }

    suspend fun restoreFromRecycleBin(
        entry: RecycleBinEntity,
        recycleDao: RecycleBinDao
    ): Boolean = withContext(Dispatchers.IO) {
        val trashFile = File(entry.trashFilePath)
        if (!trashFile.exists()) {
            recycleDao.deleteEntryById(entry.id)
            return@withContext false
        }
        val preferredTarget = File(entry.originalPath)
        val fallbackDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val targetParent = preferredTarget.parentFile?.takeIf { it.exists() || it.mkdirs() }
            ?: fallbackDir.apply { mkdirs() }
        val targetFile = resolveCollision(File(targetParent, entry.originalName))

        val restored = if (trashFile.renameTo(targetFile)) {
            true
        } else {
            copyRecursivelySafe(trashFile, targetFile) && trashFile.deleteRecursively()
        }
        if (restored) {
            recycleDao.deleteEntryById(entry.id)
            scanPaths(listOf(targetFile.absolutePath))
        }
        restored
    }

    suspend fun permanentlyDeleteRecycleEntry(
        entry: RecycleBinEntity,
        recycleDao: RecycleBinDao
    ) = withContext(Dispatchers.IO) {
        File(entry.trashFilePath).deleteRecursively()
        recycleDao.deleteEntryById(entry.id)
    }

    suspend fun emptyRecycleBin(entries: List<RecycleBinEntity>, recycleDao: RecycleBinDao) =
        withContext(Dispatchers.IO) {
            entries.forEach { File(it.trashFilePath).deleteRecursively() }
            recycleDao.clearAll()
        }

    suspend fun analyzeStorage(): StorageAnalysisResult = withContext(Dispatchers.IO) {
        val stats = getStorageOverview()
        val largeFiles = mutableListOf<FileItem>()
        val emptyDirs = mutableListOf<FileItem>()

        if (hasAllFilesAccess()) {
            walkInternalStorage(Environment.getExternalStorageDirectory(), maxDepth = 6) { file ->
                if (file.isDirectory) {
                    if (!isProtectedAndroidFolder(file) && (file.listFiles()?.isEmpty() == true)) {
                        emptyDirs.add(file.toFileItem())
                    }
                } else if (file.length() > 1024 * 1024L) {
                    largeFiles.add(file.toFileItem())
                }
            }
        } else {
            // Collect largest files from MediaStore if All Files Access is not granted
            largeFiles.addAll(queryMediaStoreCategory(FileCategory.VIDEOS))
            largeFiles.addAll(queryMediaStoreCategory(FileCategory.IMAGES))
            largeFiles.addAll(queryCategoryFiles(FileCategory.APKS))
            largeFiles.addAll(queryCategoryFiles(FileCategory.ARCHIVES))
        }

        StorageAnalysisResult(
            stats = stats,
            largestFiles = largeFiles.sortedByDescending { it.sizeBytes }.take(20),
            emptyFolders = emptyDirs.take(50)
        )
    }

    suspend fun scanCleanableItems(): List<CleanableGroup> = withContext(Dispatchers.IO) {
        val groups = mutableListOf<CleanableGroup>()

        // 1. App internal & external cache
        val cachePaths = mutableListOf<String>()
        var cacheBytes = 0L
        listOfNotNull(context.cacheDir, context.externalCacheDir).forEach { dir ->
            dir.listFiles()?.forEach { child ->
                val size = if (child.isDirectory) calculateDirSize(child) else child.length()
                if (size > 0L) {
                    cacheBytes += size
                    cachePaths.add(child.absolutePath)
                }
            }
        }
        groups.add(
            CleanableGroup(
                type = CleanableType.APP_CACHE,
                sizeBytes = cacheBytes,
                itemCount = cachePaths.size,
                paths = cachePaths,
                isSelected = cacheBytes > 0L
            )
        )

        // 2. Temporary / log / bak files and Empty folders
        val tempPaths = mutableListOf<String>()
        var tempBytes = 0L
        val emptyPaths = mutableListOf<String>()
        val apkPaths = mutableListOf<String>()
        var apkBytes = 0L

        if (hasAllFilesAccess()) {
            walkInternalStorage(Environment.getExternalStorageDirectory(), maxDepth = 6) { file ->
                if (file.isDirectory) {
                    if (!isProtectedAndroidFolder(file) && (file.listFiles()?.isEmpty() == true)) {
                        emptyPaths.add(file.absolutePath)
                    }
                } else {
                    val ext = FormatUtils.getExtension(file.name)
                    if (ext in setOf("tmp", "temp", "log", "bak")) {
                        tempBytes += file.length()
                        tempPaths.add(file.absolutePath)
                    } else if (ext == "apk") {
                        apkBytes += file.length()
                        apkPaths.add(file.absolutePath)
                    }
                }
            }
        }

        groups.add(
            CleanableGroup(
                type = CleanableType.TEMP_FILES,
                sizeBytes = tempBytes,
                itemCount = tempPaths.size,
                paths = tempPaths,
                isSelected = tempPaths.isNotEmpty()
            )
        )

        groups.add(
            CleanableGroup(
                type = CleanableType.EMPTY_FOLDERS,
                sizeBytes = 0L,
                itemCount = emptyPaths.size,
                paths = emptyPaths,
                isSelected = emptyPaths.isNotEmpty()
            )
        )

        groups.add(
            CleanableGroup(
                type = CleanableType.OLD_APKS,
                sizeBytes = apkBytes,
                itemCount = apkPaths.size,
                paths = apkPaths,
                isSelected = false // Unchecked by default for user safety
            )
        )

        groups
    }

    suspend fun cleanSelectedGroups(groups: List<CleanableGroup>): Long = withContext(Dispatchers.IO) {
        var freedBytes = 0L
        val scanned = mutableListOf<String>()
        for (group in groups) {
            if (!group.isSelected) continue
            for (path in group.paths) {
                val file = File(path)
                if (file.exists()) {
                    val size = if (file.isDirectory) calculateDirSize(file) else file.length()
                    if (file.deleteRecursively()) {
                        freedBytes += size
                        scanned.add(path)
                    }
                }
            }
        }
        if (scanned.isNotEmpty()) scanPaths(scanned)
        freedBytes
    }

    suspend fun readTextPreview(item: FileItem, maxBytes: Int = 65536): String =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = when {
                    File(item.path).exists() -> FileInputStream(File(item.path))
                    item.contentUri != null -> context.contentResolver.openInputStream(item.contentUri)
                    else -> null
                } ?: return@withContext ""
                input.use { stream ->
                    val buffer = ByteArray(maxBytes)
                    val read = stream.read(buffer)
                    if (read <= 0) "" else String(buffer, 0, read, Charsets.UTF_8)
                }
            }.getOrDefault("")
        }

    suspend fun readZipEntries(item: FileItem): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = when {
                File(item.path).exists() -> FileInputStream(File(item.path))
                item.contentUri != null -> context.contentResolver.openInputStream(item.contentUri)
                else -> null
            } ?: return@withContext emptyList()
            val names = mutableListOf<String>()
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                var count = 0
                while (entry != null && count < 100) {
                    names.add(entry.name)
                    zis.closeEntry()
                    entry = zis.nextEntry
                    count++
                }
            }
            names
        }.getOrDefault(emptyList())
    }

    suspend fun getApkMetadata(item: FileItem): ApkMetadata? = withContext(Dispatchers.IO) {
        val file = File(item.path)
        if (!file.exists()) return@withContext null
        runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.absolutePath, 0)
            } ?: return@withContext null
            info.applicationInfo?.sourceDir = file.absolutePath
            info.applicationInfo?.publicSourceDir = file.absolutePath
            val label = info.applicationInfo?.let { pm.getApplicationLabel(it).toString() } ?: item.name
            ApkMetadata(
                appLabel = label,
                packageName = info.packageName ?: "unknown",
                versionName = info.versionName ?: "1.0"
            )
        }.getOrNull()
    }

    suspend fun exportTextFileToDownloads(fileName: String, content: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val target = resolveCollision(File(downloadsDir, "$safeName.txt"))
                target.writeText(content, Charsets.UTF_8)
                scanPaths(listOf(target.absolutePath))
                target.absolutePath
            }.getOrNull()
        }

    fun getShareUri(item: FileItem): Uri? {
        val file = File(item.path)
        if (file.exists()) {
            return runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }
        return item.contentUri
    }

    fun buildOpenIntent(item: FileItem): Intent? {
        val uri = getShareUri(item) ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareIntent(items: List<FileItem>): Intent? {
        val uris = items.mapNotNull { getShareUri(it) }
        if (uris.isEmpty()) return null
        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = items.first().mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun File.toFileItem(): FileItem {
        val isDir = isDirectory
        val children = if (isDir) (list()?.size ?: 0) else 0
        return FileItem(
            id = absolutePath,
            name = name,
            path = absolutePath,
            contentUri = null,
            isDirectory = isDir,
            sizeBytes = if (isDir) 0L else length(),
            lastModifiedMillis = lastModified(),
            mimeType = FormatUtils.guessMimeType(name, isDir),
            extension = if (isDir) "" else FormatUtils.getExtension(name),
            childCount = children
        )
    }

    private fun walkInternalStorage(
        root: File,
        maxDepth: Int,
        depth: Int = 0,
        onVisit: (File) -> Unit
    ) {
        if (depth > maxDepth || !root.exists() || !root.canRead()) return
        val children = root.listFiles() ?: return
        for (child in children) {
            if (child.name.startsWith(".")) continue
            onVisit(child)
            if (child.isDirectory && !isRestrictedAndroidDataDir(child)) {
                walkInternalStorage(child, maxDepth, depth + 1, onVisit)
            }
        }
    }

    private fun isRestrictedAndroidDataDir(dir: File): Boolean {
        val p = dir.absolutePath
        return p.endsWith("/Android/data") || p.endsWith("/Android/obb")
    }

    private fun isProtectedAndroidFolder(dir: File): Boolean {
        val p = dir.absolutePath
        return p.contains("/Android/") || dir.name == "Android" || dir.name.startsWith(".")
    }

    private fun calculateDirSize(dir: File): Long {
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += if (child.isDirectory) calculateDirSize(child) else child.length()
        }
        return total
    }

    private fun copyRecursivelySafe(src: File, dst: File): Boolean {
        return runCatching {
            if (src.isDirectory) {
                if (!dst.exists()) dst.mkdirs()
                src.listFiles()?.forEach { child ->
                    copyRecursivelySafe(child, File(dst, child.name))
                }
            } else {
                src.inputStream().use { input ->
                    dst.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun resolveCollision(target: File): File {
        if (!target.exists()) return target
        val parent = target.parentFile
        val base = target.nameWithoutExtension
        val ext = target.extension
        var counter = 1
        while (true) {
            val candidateName = if (ext.isBlank()) "$base ($counter)" else "$base ($counter).$ext"
            val candidate = File(parent, candidateName)
            if (!candidate.exists()) return candidate
            counter++
        }
    }

    private fun scanPaths(paths: List<String>) {
        if (paths.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
        }
    }
}
