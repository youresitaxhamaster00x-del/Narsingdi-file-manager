package com.example.model

import android.net.Uri

enum class FileCategory {
    INTERNAL,
    IMAGES,
    VIDEOS,
    MUSIC,
    DOCUMENTS,
    APKS,
    ARCHIVES,
    DOWNLOADS,
    RECENT
}

enum class SortOption {
    NAME_ASC,
    NAME_DESC,
    DATE_DESC,
    DATE_ASC,
    SIZE_DESC,
    SIZE_ASC,
    TYPE
}

enum class ClipboardAction {
    COPY,
    CUT
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    BENGALI("bn")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class FileItem(
    val id: String,
    val name: String,
    val path: String,
    val contentUri: Uri? = null,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val mimeType: String,
    val extension: String = "",
    val childCount: Int = 0,
    val isSafItem: Boolean = false,
    val safTreeUri: Uri? = null,
    val safDocumentId: String? = null
)

data class StorageStats(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val imagesBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val documentsBytes: Long = 0L,
    val apksBytes: Long = 0L,
    val archivesBytes: Long = 0L,
    val otherBytes: Long = 0L,
    val imagesCount: Int = 0,
    val videosCount: Int = 0,
    val audioCount: Int = 0,
    val documentsCount: Int = 0,
    val apksCount: Int = 0,
    val archivesCount: Int = 0,
    val downloadsCount: Int = 0,
    val recentCount: Int = 0
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class ClipboardState(
    val items: List<FileItem> = emptyList(),
    val action: ClipboardAction = ClipboardAction.COPY
)

enum class CleanableType {
    APP_CACHE,
    TEMP_FILES,
    EMPTY_FOLDERS,
    OLD_APKS
}

data class CleanableGroup(
    val type: CleanableType,
    val sizeBytes: Long,
    val itemCount: Int,
    val paths: List<String>,
    val isSelected: Boolean
)

data class StorageAnalysisResult(
    val stats: StorageStats,
    val largestFiles: List<FileItem>,
    val emptyFolders: List<FileItem>
)

data class SocialLinks(
    val youtubeUrl: String = DEFAULT_YOUTUBE_URL,
    val telegramUrl: String = DEFAULT_TELEGRAM_URL,
    val whatsappUrl: String = DEFAULT_WHATSAPP_URL,
    val tiktokUrl: String = DEFAULT_TIKTOK_URL
) {
    companion object {
        const val DEFAULT_YOUTUBE_URL = "https://www.youtube.com/@PixellabMamunNarsingdi"
        const val DEFAULT_TELEGRAM_URL = "https://t.me/nntelecom790"
        const val DEFAULT_WHATSAPP_URL = "https://wa.me/8801846111528"
        const val DEFAULT_TIKTOK_URL = "https://www.tiktok.com/@jk.mamun.narsingdi?_r=1&_t=ZS-9CCGa6OxRe4"
    }
}

data class ApkMetadata(
    val appLabel: String,
    val packageName: String,
    val versionName: String
)
