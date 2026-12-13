package com.example.data.storage

import android.webkit.MimeTypeMap
import com.example.model.FileItem
import com.example.model.SortOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FormatUtils {

    private val imageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp", "m4v")
    private val audioExtensions = setOf("mp3", "wav", "aac", "ogg", "flac", "m4a", "opus", "wma", "amr")
    private val documentExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf", "odt", "md", "json", "xml", "html"
    )
    private val archiveExtensions = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso")
    private val textPreviewExtensions = setOf(
        "txt", "md", "json", "xml", "csv", "log", "ini", "conf", "kt", "java", "py", "js", "html", "css", "yaml", "yml"
    )

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups == 0) {
            "$bytes B"
        } else {
            String.format(Locale.US, "%.2f %s", value, units[digitGroups])
        }
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "—"
        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun getExtension(name: String): String {
        val dot = name.lastIndexOf('.')
        return if (dot > 0 && dot < name.length - 1) {
            name.substring(dot + 1).lowercase(Locale.ROOT)
        } else {
            ""
        }
    }

    fun guessMimeType(name: String, isDirectory: Boolean = false): String {
        if (isDirectory) return "inode/directory"
        val ext = getExtension(name)
        if (ext == "apk") return "application/vnd.android.package-archive"
        if (ext == "zip") return "application/zip"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    fun isImageExt(ext: String): Boolean = ext.lowercase(Locale.ROOT) in imageExtensions
    fun isVideoExt(ext: String): Boolean = ext.lowercase(Locale.ROOT) in videoExtensions
    fun isAudioExt(ext: String): Boolean = ext.lowercase(Locale.ROOT) in audioExtensions
    fun isDocumentExt(ext: String): Boolean = ext.lowercase(Locale.ROOT) in documentExtensions
    fun isArchiveExt(ext: String): Boolean = ext.lowercase(Locale.ROOT) in archiveExtensions
    fun isApkExt(ext: String): Boolean = ext.equals("apk", ignoreCase = true)
    fun isTextPreviewable(ext: String): Boolean = ext.lowercase(Locale.ROOT) in textPreviewExtensions

    fun sortFileItems(items: List<FileItem>, sortOption: SortOption): List<FileItem> {
        val comparator: Comparator<FileItem> = when (sortOption) {
            SortOption.NAME_ASC -> compareBy<FileItem> { !it.isDirectory }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

            SortOption.NAME_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }

            SortOption.DATE_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending { it.lastModifiedMillis }

            SortOption.DATE_ASC -> compareBy<FileItem> { !it.isDirectory }
                .thenBy { it.lastModifiedMillis }

            SortOption.SIZE_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending { it.sizeBytes }

            SortOption.SIZE_ASC -> compareBy<FileItem> { !it.isDirectory }
                .thenBy { it.sizeBytes }

            SortOption.TYPE -> compareBy<FileItem> { !it.isDirectory }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.extension }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        return items.sortedWith(comparator)
    }
}
