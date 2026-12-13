package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.storage.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.SocialLinks
import com.example.model.StorageStats
import com.example.ui.Routes
import com.example.ui.components.FileThumbnailBadge
import com.example.ui.components.SocialMediaSection
import com.example.ui.theme.CategoryAnalyzerColor
import com.example.ui.theme.CategoryApkColor
import com.example.ui.theme.CategoryArchivesColor
import com.example.ui.theme.CategoryCleanerColor
import com.example.ui.theme.CategoryDocumentsColor
import com.example.ui.theme.CategoryDownloadsColor
import com.example.ui.theme.CategoryImagesColor
import com.example.ui.theme.CategoryInternalColor
import com.example.ui.theme.CategoryMusicColor
import com.example.ui.theme.CategoryNotesColor
import com.example.ui.theme.CategoryRecentColor
import com.example.ui.theme.CategoryTrashColor
import com.example.ui.theme.CategoryVideosColor
import com.example.ui.theme.CrimsonDeepHeader
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonVibrant

private data class CategoryTileData(
    val category: FileCategory,
    val title: String,
    val countLabel: String,
    val icon: ImageVector,
    val color: Color,
    val testTag: String
)

private data class ToolShortcutData(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    storageStats: StorageStats,
    recentFiles: List<FileItem>,
    safFolders: List<Pair<Uri, String>>,
    socialLinks: SocialLinks,
    hasAllFilesAccess: Boolean,
    isDarkTheme: Boolean,
    language: AppLanguage,
    onOpenDrawer: () -> Unit,
    onSearchClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onCategoryClick: (FileCategory) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenRecentFile: (FileItem) -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onPickSafFolder: () -> Unit,
    onOpenSafFolder: (Uri, String) -> Unit,
    onRemoveSafFolder: (Uri) -> Unit
) {
    val strings = LocalAppStrings.current

    val categoryTiles = listOf(
        CategoryTileData(
            category = FileCategory.INTERNAL,
            title = strings.internalStorage,
            countLabel = FormatUtils.formatFileSize(storageStats.usedBytes),
            icon = Icons.Rounded.PhoneAndroid,
            color = CategoryInternalColor,
            testTag = "cat_internal"
        ),
        CategoryTileData(
            category = FileCategory.IMAGES,
            title = strings.images,
            countLabel = "${storageStats.imagesCount} ${strings.itemsLabel}",
            icon = Icons.Rounded.Image,
            color = CategoryImagesColor,
            testTag = "cat_images"
        ),
        CategoryTileData(
            category = FileCategory.VIDEOS,
            title = strings.videos,
            countLabel = "${storageStats.videosCount} ${strings.itemsLabel}",
            icon = Icons.Rounded.VideoLibrary,
            color = CategoryVideosColor,
            testTag = "cat_videos"
        ),
        CategoryTileData(
            category = FileCategory.MUSIC,
            title = strings.music,
            countLabel = "${storageStats.audioCount} ${strings.itemsLabel}",
            icon = Icons.Rounded.MusicNote,
            color = CategoryMusicColor,
            testTag = "cat_music"
        ),
        CategoryTileData(
            category = FileCategory.DOCUMENTS,
            title = strings.documents,
            countLabel = "${storageStats.documentsCount} ${strings.itemsLabel}",
            icon = Icons.Rounded.Description,
            color = CategoryDocumentsColor,
            testTag = "cat_documents"
        ),
        CategoryTileData(
            category = FileCategory.APKS,
            title = strings.apkFiles,
            countLabel = "${storageStats.apksCount} ${strings.itemsLabel}",
            icon = Icons.Rounded.Android,
            color = CategoryApkColor,
            testTag = "cat_apks"
        ),
        CategoryTileData(
            category = FileCategory.ARCHIVES,
            title = strings.zipArchives,
            countLabel = "${storageStats.archivesCount} ${strings.itemsLabel}",
            icon = Icons.Rounded.FolderZip,
            color = CategoryArchivesColor,
            testTag = "cat_archives"
        ),
        CategoryTileData(
            category = FileCategory.DOWNLOADS,
            title = strings.downloads,
            countLabel = "${storageStats.downloadsCount} ${strings.itemsLabel}",
            icon = Icons.Rounded.Download,
            color = CategoryDownloadsColor,
            testTag = "cat_downloads"
        )
    )

    val quickTools = listOf(
        ToolShortcutData(
            title = strings.recentFiles,
            icon = Icons.Rounded.History,
            color = CategoryRecentColor,
            testTag = "tool_recent",
            onClick = { onCategoryClick(FileCategory.RECENT) }
        ),
        ToolShortcutData(
            title = strings.storageAnalyzer,
            icon = Icons.Rounded.Analytics,
            color = CategoryAnalyzerColor,
            testTag = "tool_analyzer",
            onClick = { onNavigate(Routes.ANALYZER) }
        ),
        ToolShortcutData(
            title = strings.safeCleaner,
            icon = Icons.Rounded.CleaningServices,
            color = CategoryCleanerColor,
            testTag = "tool_cleaner",
            onClick = { onNavigate(Routes.CLEANER) }
        ),
        ToolShortcutData(
            title = strings.recycleBin,
            icon = Icons.Rounded.DeleteOutline,
            color = CategoryTrashColor,
            testTag = "tool_recycle",
            onClick = { onNavigate(Routes.RECYCLE_BIN) }
        ),
        ToolShortcutData(
            title = strings.notes,
            icon = Icons.Rounded.EditNote,
            color = CategoryNotesColor,
            testTag = "tool_notes",
            onClick = { onNavigate(Routes.NOTES) }
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("menu_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Menu"
                        )
                    }
                },
                actions = {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleLanguage)
                            .testTag("topbar_language_toggle"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (language == AppLanguage.ENGLISH) "বাংলা" else "EN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("topbar_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = strings.themeSetting
                        )
                    }
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier.testTag("topbar_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = strings.search
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Search Bar Pill
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onSearchClick)
                        .testTag("home_search_bar"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = strings.search,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2. Hero Red Storage Indicator Card
            item {
                StorageHeroCard(
                    stats = storageStats,
                    onAnalyzeClick = { onNavigate(Routes.ANALYZER) },
                    onCleanClick = { onNavigate(Routes.CLEANER) },
                    onBrowseInternal = { onCategoryClick(FileCategory.INTERNAL) }
                )
            }

            // 3. Storage Permissions / SAF Card
            if (!hasAllFilesAccess) {
                item {
                    PermissionBannerCard(
                        onGrantAllFiles = onRequestAllFilesAccess,
                        onGrantMedia = onRequestMediaAccess,
                        onOpenSaf = onPickSafFolder
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.permissionGranted,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            AssistChip(
                                onClick = onPickSafFolder,
                                label = { Text(strings.addSafFolder, style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CreateNewFolder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    }
                }
            }

            // 4. Linked SAF Folders (if any)
            if (safFolders.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.safFolders,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(safFolders, key = { it.first.toString() }) { (uri, name) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenSafFolder(uri, name) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = name,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1
                                        )
                                        IconButton(
                                            onClick = { onRemoveSafFolder(uri) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Rounded Colorful Categories (2 rows x 4 columns)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.categories,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    categoryTiles.chunked(4).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                CategoryGridTile(
                                    tile = tile,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onCategoryClick(tile.category) }
                                )
                            }
                        }
                    }
                }
            }

            // 6. Quick Tools Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.quickTools,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quickTools, key = { it.testTag }) { tool ->
                            Surface(
                                modifier = Modifier
                                    .width(124.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(onClick = tool.onClick)
                                    .testTag(tool.testTag),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                shadowElevation = 1.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(tool.color.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tool.icon,
                                            contentDescription = tool.title,
                                            tint = tool.color,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Recent Files Strip
            if (recentFiles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.recentFiles,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.open,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onCategoryClick(FileCategory.RECENT) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentFiles, key = { it.id }) { item ->
                                Surface(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenRecentFile(item) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    shadowElevation = 1.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FileThumbnailBadge(item = item, size = 44.dp)
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = FormatUtils.formatFileSize(item.sizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Social Media Section (YouTube, Telegram, WhatsApp, TikTok)
            item {
                SocialMediaSection(links = socialLinks)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StorageHeroCard(
    stats: StorageStats,
    onAnalyzeClick: () -> Unit,
    onCleanClick: () -> Unit,
    onBrowseInternal: () -> Unit
) {
    val strings = LocalAppStrings.current
    val animatedFraction by animateFloatAsState(
        targetValue = stats.usedFraction,
        animationSpec = tween(700),
        label = "storage_ring"
    )
    val usedPercent = (animatedFraction * 100).toInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_hero_card"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(CrimsonDeepHeader, CrimsonPrimary, CrimsonVibrant)
                    )
                )
                .clickable(onClick = onBrowseInternal)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.storageOverview,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${FormatUtils.formatFileSize(stats.usedBytes)} / ${FormatUtils.formatFileSize(stats.totalBytes)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${strings.freeLabel}: ${FormatUtils.formatFileSize(stats.freeBytes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    // Circular Storage Usage Ring
                    Box(
                        modifier = Modifier.size(82.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 9.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.22f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = animatedFraction * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$usedPercent%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAnalyzeClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_analyze_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White,
                            contentColor = CrimsonPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.analyzeStorage,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    FilledTonalButton(
                        onClick = onCleanClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_clean_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.2f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.safeCleaner,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBannerCard(
    onGrantAllFiles: () -> Unit,
    onGrantMedia: () -> Unit,
    onOpenSaf: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.permissionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = strings.permissionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onGrantAllFiles,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grant_all_files_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = strings.grantAllFilesAccess,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenSaf,
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("open_saf_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = strings.openSafPicker,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = strings.grantMediaAccess,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onGrantMedia)
                    .padding(vertical = 2.dp, horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun CategoryGridTile(
    tile: CategoryTileData,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tile.testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.5.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(tile.color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.title,
                    tint = tile.color,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = tile.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tile.countLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
