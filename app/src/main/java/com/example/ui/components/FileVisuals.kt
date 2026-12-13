package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.storage.FormatUtils
import com.example.model.FileItem
import com.example.ui.theme.CategoryApkColor
import com.example.ui.theme.CategoryArchivesColor
import com.example.ui.theme.CategoryDocumentsColor
import com.example.ui.theme.CategoryImagesColor
import com.example.ui.theme.CategoryInternalColor
import com.example.ui.theme.CategoryMusicColor
import com.example.ui.theme.CategoryVideosColor
import java.io.File

fun resolveFileIconAndColor(item: FileItem): Pair<ImageVector, Color> {
    if (item.isDirectory) return Icons.Rounded.Folder to CategoryInternalColor
    val ext = item.extension
    return when {
        FormatUtils.isImageExt(ext) -> Icons.Rounded.Image to CategoryImagesColor
        FormatUtils.isVideoExt(ext) -> Icons.Rounded.VideoFile to CategoryVideosColor
        FormatUtils.isAudioExt(ext) -> Icons.Rounded.AudioFile to CategoryMusicColor
        ext.equals("pdf", ignoreCase = true) -> Icons.Rounded.PictureAsPdf to Color(0xFFD32F2F)
        FormatUtils.isDocumentExt(ext) -> Icons.Rounded.Description to CategoryDocumentsColor
        FormatUtils.isApkExt(ext) -> Icons.Rounded.Android to CategoryApkColor
        FormatUtils.isArchiveExt(ext) -> Icons.Rounded.FolderZip to CategoryArchivesColor
        else -> Icons.Rounded.InsertDriveFile to Color(0xFF78909C)
    }
}

@Composable
fun FileThumbnailBadge(
    item: FileItem,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val (icon, tint) = resolveFileIconAndColor(item)
    val isImage = !item.isDirectory && FormatUtils.isImageExt(item.extension)
    val imageModel = when {
        !isImage -> null
        item.contentUri != null -> item.contentUri
        File(item.path).exists() -> File(item.path)
        else -> null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageModel)
                    .crossfade(true)
                    .size(160)
                    .build(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = item.name,
                tint = tint,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}
