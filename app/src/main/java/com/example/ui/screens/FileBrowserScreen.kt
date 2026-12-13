package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.storage.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.model.ClipboardAction
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.SortOption
import com.example.ui.BrowserMode
import com.example.ui.BrowserUiState
import com.example.ui.FileDetailUiState
import com.example.ui.components.FileThumbnailBadge
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileBrowserScreen(
    state: BrowserUiState,
    items: List<FileItem>,
    internalRootPath: String,
    sortOption: SortOption,
    isGridView: Boolean,
    showHidden: Boolean,
    detailState: FileDetailUiState?,
    onNavigateBack: () -> Unit,
    onNavigateUpInFolder: () -> Boolean,
    onOpenDirectory: (String) -> Unit,
    onOpenSafSubfolder: (String, String) -> Unit,
    onOpenFile: (FileItem) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (SortOption) -> Unit,
    onToggleGridView: () -> Unit,
    onToggleShowHidden: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCopySelected: (List<FileItem>) -> Unit,
    onCutSelected: (List<FileItem>) -> Unit,
    onPasteHere: () -> Unit,
    onClearClipboard: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameItem: (FileItem, String) -> Unit,
    onDeleteItems: (List<FileItem>, Boolean) -> Unit,
    onShareItems: (List<FileItem>) -> Unit,
    onShowDetails: (FileItem) -> Unit,
    onDismissDetails: () -> Unit
) {
    val strings = LocalAppStrings.current

    var showSearchField by remember(state.mode) {
        mutableStateOf(state.mode == BrowserMode.SEARCH)
    }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItem?>(null) }
    var deleteTargets by remember { mutableStateOf<List<FileItem>?>(null) }

    BackHandler {
        if (!onNavigateUpInFolder()) {
            onNavigateBack()
        }
    }

    val titleText = when (state.mode) {
        BrowserMode.DIRECTORY -> {
            if (state.currentPath == internalRootPath) {
                strings.internalStorage
            } else {
                File(state.currentPath).name.ifBlank { strings.internalStorage }
            }
        }
        BrowserMode.SAF -> state.safStack.lastOrNull()?.second ?: strings.safFolders
        BrowserMode.SEARCH -> strings.search
        BrowserMode.CATEGORY -> when (state.category) {
            FileCategory.INTERNAL -> strings.internalStorage
            FileCategory.IMAGES -> strings.images
            FileCategory.VIDEOS -> strings.videos
            FileCategory.MUSIC -> strings.music
            FileCategory.DOCUMENTS -> strings.documents
            FileCategory.APKS -> strings.apkFiles
            FileCategory.ARCHIVES -> strings.zipArchives
            FileCategory.DOWNLOADS -> strings.downloads
            FileCategory.RECENT -> strings.recentFiles
        }
    }

    val selectedItems = remember(state.selectedIds, items) {
        items.filter { it.id in state.selectedIds }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (state.isSelectionMode) {
                        Text(
                            text = "${state.selectedIds.size} ${strings.selectedCount}",
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = titleText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (state.isSelectionMode) {
                                onClearSelection()
                            } else if (!onNavigateUpInFolder()) {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier.testTag("browser_back_button")
                    ) {
                        Icon(
                            imageVector = if (state.isSelectionMode) {
                                Icons.Rounded.Close
                            } else {
                                Icons.AutoMirrored.Rounded.ArrowBack
                            },
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (state.isSelectionMode) {
                        IconButton(
                            onClick = onSelectAll,
                            modifier = Modifier.testTag("browser_select_all")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = strings.selectAll
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { showSearchField = !showSearchField },
                            modifier = Modifier.testTag("browser_search_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = strings.search
                            )
                        }
                        IconButton(
                            onClick = onToggleGridView,
                            modifier = Modifier.testTag("browser_view_toggle")
                        ) {
                            Icon(
                                imageVector = if (isGridView) {
                                    Icons.AutoMirrored.Rounded.ViewList
                                } else {
                                    Icons.Rounded.GridView
                                },
                                contentDescription = if (isGridView) strings.viewModeList else strings.viewModeGrid
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier.testTag("browser_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = strings.sortBy
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                val sortEntries = listOf(
                                    SortOption.TYPE to strings.sortType,
                                    SortOption.NAME_ASC to strings.sortNameAsc,
                                    SortOption.NAME_DESC to strings.sortNameDesc,
                                    SortOption.DATE_DESC to strings.sortDateDesc,
                                    SortOption.DATE_ASC to strings.sortDateAsc,
                                    SortOption.SIZE_DESC to strings.sortSizeDesc,
                                    SortOption.SIZE_ASC to strings.sortSizeAsc
                                )
                                sortEntries.forEach { (opt, label) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                fontWeight = if (opt == sortOption) FontWeight.Bold else FontWeight.Normal,
                                                color = if (opt == sortOption) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        },
                                        onClick = {
                                            showSortMenu = false
                                            onSortOptionChange(opt)
                                        }
                                    )
                                }
                                if (state.mode == BrowserMode.DIRECTORY) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (showHidden) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = null
                                            )
                                        },
                                        text = { Text(strings.showHiddenFiles) },
                                        onClick = {
                                            showSortMenu = false
                                            onToggleShowHidden()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    },
                                    text = { Text(strings.rescan) },
                                    onClick = {
                                        showSortMenu = false
                                        onRefresh()
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            if (state.canCreateOrPaste && !state.isSelectionMode) {
                FloatingActionButton(
                    onClick = { showCreateFolderDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("create_folder_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = strings.createFolder
                    )
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.navigationBarsPadding()) {
                // Clipboard Paste Bar
                AnimatedVisibility(
                    visible = state.clipboard != null && state.mode == BrowserMode.DIRECTORY && !state.isSelectionMode
                ) {
                    val clip = state.clipboard
                    if (clip != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${clip.items.size} ${strings.clipboardReady} (${
                                        if (clip.action == ClipboardAction.COPY) strings.copy else strings.cut
                                    })",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearClipboard) {
                                    Text(strings.cancel)
                                }
                                Button(
                                    onClick = onPasteHere,
                                    modifier = Modifier.testTag("paste_here_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = strings.pasteHere,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.pasteHere)
                                }
                            }
                        }
                    }
                }

                // Multi-select Contextual Action Bar
                AnimatedVisibility(visible = state.isSelectionMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 8.dp,
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val canCopyCut = selectedItems.none { it.isSafItem }
                            if (canCopyCut) {
                                SelectionBarAction(
                                    icon = Icons.Rounded.ContentCopy,
                                    label = strings.copy,
                                    tag = "action_copy",
                                    onClick = { onCopySelected(selectedItems) }
                                )
                                SelectionBarAction(
                                    icon = Icons.Rounded.ContentCut,
                                    label = strings.cut,
                                    tag = "action_cut",
                                    onClick = { onCutSelected(selectedItems) }
                                )
                            }
                            if (selectedItems.size == 1) {
                                SelectionBarAction(
                                    icon = Icons.Rounded.DriveFileRenameOutline,
                                    label = strings.rename,
                                    tag = "action_rename",
                                    onClick = { renameTarget = selectedItems.first() }
                                )
                                SelectionBarAction(
                                    icon = Icons.Rounded.Info,
                                    label = strings.details,
                                    tag = "action_details",
                                    onClick = { onShowDetails(selectedItems.first()) }
                                )
                            }
                            if (selectedItems.any { !it.isDirectory }) {
                                SelectionBarAction(
                                    icon = Icons.Rounded.Share,
                                    label = strings.share,
                                    tag = "action_share",
                                    onClick = {
                                        onShareItems(selectedItems.filter { !it.isDirectory })
                                    }
                                )
                            }
                            SelectionBarAction(
                                icon = Icons.Rounded.DeleteOutline,
                                label = strings.delete,
                                tint = MaterialTheme.colorScheme.error,
                                tag = "action_delete",
                                onClick = { deleteTargets = selectedItems }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar when active
            AnimatedVisibility(visible = showSearchField) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.clearSelection)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("browser_search_input")
                )
            }

            // Directory Breadcrumbs
            if (state.mode == BrowserMode.DIRECTORY) {
                DirectoryBreadcrumbs(
                    currentPath = state.currentPath,
                    rootPath = internalRootPath,
                    rootLabel = strings.internalStorage,
                    onNavigatePath = onOpenDirectory
                )
            }

            // Content Area
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    items.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = strings.noFilesFound,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.noFilesTip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    isGridView -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 112.dp),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items, key = { it.id }) { item ->
                                val selected = item.id in state.selectedIds
                                FileGridCard(
                                    item = item,
                                    selected = selected,
                                    selectionMode = state.isSelectionMode,
                                    onClick = {
                                        if (state.isSelectionMode) {
                                            onToggleSelect(item.id)
                                        } else {
                                            handleItemTap(
                                                item = item,
                                                onOpenDirectory = onOpenDirectory,
                                                onOpenSafSubfolder = onOpenSafSubfolder,
                                                onOpenFile = onOpenFile
                                            )
                                        }
                                    },
                                    onLongClick = { onToggleSelect(item.id) },
                                    onShowDetails = { onShowDetails(item) }
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items, key = { it.id }) { item ->
                                val selected = item.id in state.selectedIds
                                FileListRow(
                                    item = item,
                                    selected = selected,
                                    selectionMode = state.isSelectionMode,
                                    onClick = {
                                        if (state.isSelectionMode) {
                                            onToggleSelect(item.id)
                                        } else {
                                            handleItemTap(
                                                item = item,
                                                onOpenDirectory = onOpenDirectory,
                                                onOpenSafSubfolder = onOpenSafSubfolder,
                                                onOpenFile = onOpenFile
                                            )
                                        }
                                    },
                                    onLongClick = { onToggleSelect(item.id) },
                                    onCopy = { onCopySelected(listOf(item)) },
                                    onCut = { onCutSelected(listOf(item)) },
                                    onRename = { renameTarget = item },
                                    onShare = { onShareItems(listOf(item)) },
                                    onDetails = { onShowDetails(item) },
                                    onDelete = { deleteTargets = listOf(item) }
                                )
                            }
                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name ->
                showCreateFolderDialog = false
                onCreateFolder(name)
            }
        )
    }

    renameTarget?.let { target ->
        RenameItemDialog(
            item = target,
            onDismiss = { renameTarget = null },
            onRename = { newName ->
                renameTarget = null
                onRenameItem(target, newName)
            }
        )
    }

    deleteTargets?.let { targets ->
        DeleteConfirmDialog(
            items = targets,
            onDismiss = { deleteTargets = null },
            onConfirm = { permanent ->
                deleteTargets = null
                onDeleteItems(targets, permanent)
            }
        )
    }

    detailState?.let { detail ->
        FileDetailsSheet(
            detail = detail,
            onDismiss = onDismissDetails,
            onOpen = {
                onDismissDetails()
                onOpenFile(it)
            },
            onShare = {
                onDismissDetails()
                onShareItems(listOf(it))
            }
        )
    }
}

private fun handleItemTap(
    item: FileItem,
    onOpenDirectory: (String) -> Unit,
    onOpenSafSubfolder: (String, String) -> Unit,
    onOpenFile: (FileItem) -> Unit
) {
    if (item.isDirectory) {
        if (item.isSafItem && item.safDocumentId != null) {
            onOpenSafSubfolder(item.safDocumentId, item.name)
        } else {
            onOpenDirectory(item.path)
        }
    } else {
        onOpenFile(item)
    }
}

@Composable
private fun DirectoryBreadcrumbs(
    currentPath: String,
    rootPath: String,
    rootLabel: String,
    onNavigatePath: (String) -> Unit
) {
    val segments = remember(currentPath, rootPath, rootLabel) {
        val list = mutableListOf(rootLabel to rootPath)
        if (currentPath.startsWith(rootPath) && currentPath.length > rootPath.length) {
            val relative = currentPath.removePrefix(rootPath).trimStart('/')
            var running = rootPath
            relative.split('/').filter { it.isNotBlank() }.forEach { part ->
                running = "$running/$part"
                list.add(part to running)
            }
        }
        list
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(segments.size) { index ->
            val (label, path) = segments[index]
            val isLast = index == segments.lastIndex
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isLast) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onNavigatePath(path) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                    color = if (isLast) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            if (!isLast) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
    item: FileItem,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FileThumbnailBadge(item = item, size = 46.dp)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = if (item.isDirectory) {
                    "${item.childCount} ${strings.itemsLabel} • ${FormatUtils.formatDateTime(item.lastModifiedMillis)}"
                } else {
                    "${FormatUtils.formatFileSize(item.sizeBytes)} • ${FormatUtils.formatDateTime(item.lastModifiedMillis)}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (selectionMode) {
                Icon(
                    imageVector = if (selected) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            } else {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options"
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (!item.isSafItem) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                text = { Text(strings.copy) },
                                onClick = {
                                    showMenu = false
                                    onCopy()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ContentCut, null) },
                                text = { Text(strings.cut) },
                                onClick = {
                                    showMenu = false
                                    onCut()
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                            text = { Text(strings.rename) },
                            onClick = {
                                showMenu = false
                                onRename()
                            }
                        )
                        if (!item.isDirectory) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                text = { Text(strings.share) },
                                onClick = {
                                    showMenu = false
                                    onShare()
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Info, null) },
                            text = { Text(strings.details) },
                            onClick = {
                                showMenu = false
                                onDetails()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            text = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
    item: FileItem,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onShowDetails: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = 1.dp
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FileThumbnailBadge(item = item, size = 60.dp)
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (item.isDirectory) {
                        "${item.childCount} ${strings.itemsLabel}"
                    } else {
                        FormatUtils.formatFileSize(item.sizeBytes)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (selectionMode) {
                Icon(
                    imageVector = if (selected) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                )
            } else {
                IconButton(
                    onClick = onShowDetails,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = strings.details,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionBarAction(
    icon: ImageVector,
    label: String,
    tag: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
