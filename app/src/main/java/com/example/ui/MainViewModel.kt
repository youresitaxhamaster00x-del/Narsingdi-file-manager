package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RecycleBinEntity
import com.example.data.storage.FormatUtils
import com.example.data.storage.StorageRepository
import com.example.i18n.getStrings
import com.example.model.ApkMetadata
import com.example.model.AppLanguage
import com.example.model.CleanableGroup
import com.example.model.CleanableType
import com.example.model.ClipboardAction
import com.example.model.ClipboardState
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.SocialLinks
import com.example.model.SortOption
import com.example.model.StorageAnalysisResult
import com.example.model.StorageStats
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class BrowserMode {
    DIRECTORY,
    CATEGORY,
    SAF,
    SEARCH
}

data class BrowserUiState(
    val isLoading: Boolean = false,
    val mode: BrowserMode = BrowserMode.DIRECTORY,
    val category: FileCategory = FileCategory.INTERNAL,
    val currentPath: String = "",
    val safTreeUri: Uri? = null,
    val safStack: List<Pair<String, String>> = emptyList(), // (docId, label)
    val rawItems: List<FileItem> = emptyList(),
    val searchQuery: String = "",
    val selectedIds: Set<String> = emptySet(),
    val clipboard: ClipboardState? = null
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
    val canCreateOrPaste: Boolean
        get() = (mode == BrowserMode.DIRECTORY && currentPath.isNotBlank()) ||
            (mode == BrowserMode.SAF && safTreeUri != null)
}

data class FileDetailUiState(
    val item: FileItem,
    val apkMetadata: ApkMetadata? = null,
    val zipEntries: List<String> = emptyList(),
    val textPreview: String = "",
    val isLoadingExtra: Boolean = false
)

data class AnalyzerUiState(
    val isLoading: Boolean = false,
    val result: StorageAnalysisResult? = null
)

data class CleanerUiState(
    val isScanning: Boolean = false,
    val isCleaning: Boolean = false,
    val groups: List<CleanableGroup> = emptyList(),
    val hasScanned: Boolean = false
) {
    val selectedBytes: Long get() = groups.filter { it.isSelected }.sumOf { it.sizeBytes }
    val selectedCount: Int get() = groups.filter { it.isSelected }.sumOf { it.itemCount }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val prefs = PreferencesRepository(context)
    private val db = AppDatabase.getInstance(context)
    private val noteDao = db.noteDao()
    private val recycleDao = db.recycleBinDao()
    val storageRepo = StorageRepository(context)

    val language: StateFlow<AppLanguage> = prefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.ENGLISH)

    val themeMode: StateFlow<ThemeMode> = prefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.LIGHT)

    val sortOption: StateFlow<SortOption> = prefs.sortOptionFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SortOption.TYPE)

    val isGridView: StateFlow<Boolean> = prefs.isGridViewFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val showHidden: StateFlow<Boolean> = prefs.showHiddenFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val socialLinks: StateFlow<SocialLinks> = prefs.socialLinksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SocialLinks())

    val notes: StateFlow<List<NoteEntity>> = noteDao.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recycleEntries: StateFlow<List<RecycleBinEntity>> = recycleDao.observeRecycleBin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _recentPreview = MutableStateFlow<List<FileItem>>(emptyList())
    val recentPreview: StateFlow<List<FileItem>> = _recentPreview.asStateFlow()

    private val _hasAllFilesAccess = MutableStateFlow(storageRepo.hasAllFilesAccess())
    val hasAllFilesAccess: StateFlow<Boolean> = _hasAllFilesAccess.asStateFlow()

    private val _hasMediaAccess = MutableStateFlow(storageRepo.hasMediaOrLegacyAccess())
    val hasMediaAccess: StateFlow<Boolean> = _hasMediaAccess.asStateFlow()

    private val _safFolders = MutableStateFlow<List<Pair<Uri, String>>>(emptyList())
    val safFolders: StateFlow<List<Pair<Uri, String>>> = _safFolders.asStateFlow()

    private val _browserState = MutableStateFlow(
        BrowserUiState(currentPath = storageRepo.getInternalRootPath())
    )
    val browserState: StateFlow<BrowserUiState> = _browserState.asStateFlow()

    val displayedBrowserItems: StateFlow<List<FileItem>> = combine(
        _browserState,
        sortOption
    ) { state, sort ->
        val filtered = if (state.searchQuery.isBlank() || state.mode == BrowserMode.SEARCH) {
            state.rawItems
        } else {
            state.rawItems.filter { it.name.contains(state.searchQuery, ignoreCase = true) }
        }
        FormatUtils.sortFileItems(filtered, sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _analyzerState = MutableStateFlow(AnalyzerUiState())
    val analyzerState: StateFlow<AnalyzerUiState> = _analyzerState.asStateFlow()

    private val _cleanerState = MutableStateFlow(CleanerUiState())
    val cleanerState: StateFlow<CleanerUiState> = _cleanerState.asStateFlow()

    private val _detailState = MutableStateFlow<FileDetailUiState?>(null)
    val detailState: StateFlow<FileDetailUiState?> = _detailState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    init {
        refreshDashboard()
        observeSafFolders()
    }

    private fun observeSafFolders() {
        viewModelScope.launch {
            prefs.safTreeUrisFlow.collect { uriStrings ->
                val resolved = uriStrings.mapNotNull { str ->
                    runCatching {
                        val uri = Uri.parse(str)
                        uri to storageRepo.getSafFolderName(uri)
                    }.getOrNull()
                }
                _safFolders.value = resolved
            }
        }
    }

    fun refreshPermissions() {
        _hasAllFilesAccess.value = storageRepo.hasAllFilesAccess()
        _hasMediaAccess.value = storageRepo.hasMediaOrLegacyAccess()
        refreshDashboard()
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            _hasAllFilesAccess.value = storageRepo.hasAllFilesAccess()
            _hasMediaAccess.value = storageRepo.hasMediaOrLegacyAccess()
            _storageStats.value = storageRepo.getStorageOverview()
            _recentPreview.value = storageRepo.queryCategoryFiles(FileCategory.RECENT).take(8)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(lang) }
    }

    fun toggleLanguage() {
        val next = if (language.value == AppLanguage.ENGLISH) AppLanguage.BENGALI else AppLanguage.ENGLISH
        setLanguage(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun toggleDarkLight() {
        val next = if (themeMode.value == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch { prefs.setSortOption(option) }
    }

    fun toggleGridView() {
        viewModelScope.launch { prefs.setGridView(!isGridView.value) }
    }

    fun toggleShowHidden() {
        viewModelScope.launch {
            val next = !showHidden.value
            prefs.setShowHidden(next)
            if (_browserState.value.mode == BrowserMode.DIRECTORY) {
                openDirectory(_browserState.value.currentPath)
            }
        }
    }

    fun registerSafFolder(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            prefs.addSafTreeUri(uri.toString())
        }
    }

    fun removeSafFolder(uri: Uri) {
        viewModelScope.launch {
            prefs.removeSafTreeUri(uri.toString())
        }
    }

    fun openCategory(category: FileCategory) {
        if (category == FileCategory.INTERNAL) {
            openDirectory(storageRepo.getInternalRootPath())
            return
        }
        viewModelScope.launch {
            _browserState.update {
                it.copy(
                    isLoading = true,
                    mode = BrowserMode.CATEGORY,
                    category = category,
                    searchQuery = "",
                    selectedIds = emptySet()
                )
            }
            val items = storageRepo.queryCategoryFiles(category)
            _browserState.update { it.copy(isLoading = false, rawItems = items) }
        }
    }

    fun openDirectory(path: String) {
        viewModelScope.launch {
            _browserState.update {
                it.copy(
                    isLoading = true,
                    mode = BrowserMode.DIRECTORY,
                    category = FileCategory.INTERNAL,
                    currentPath = path,
                    searchQuery = "",
                    selectedIds = emptySet()
                )
            }
            val items = storageRepo.listDirectory(path, showHidden.value)
            _browserState.update { it.copy(isLoading = false, rawItems = items) }
        }
    }

    fun openSafRoot(treeUri: Uri, label: String) {
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
        openSafFolder(treeUri, listOf(rootDocId to label))
    }

    fun openSafSubfolder(docId: String, label: String) {
        val state = _browserState.value
        val uri = state.safTreeUri ?: return
        openSafFolder(uri, state.safStack + (docId to label))
    }

    private fun openSafFolder(treeUri: Uri, stack: List<Pair<String, String>>) {
        viewModelScope.launch {
            _browserState.update {
                it.copy(
                    isLoading = true,
                    mode = BrowserMode.SAF,
                    safTreeUri = treeUri,
                    safStack = stack,
                    searchQuery = "",
                    selectedIds = emptySet()
                )
            }
            val docId = stack.lastOrNull()?.first
            val items = storageRepo.listSafDirectory(treeUri, docId)
            _browserState.update { it.copy(isLoading = false, rawItems = items) }
        }
    }

    fun openGlobalSearch(initialQuery: String = "") {
        viewModelScope.launch {
            _browserState.update {
                it.copy(
                    isLoading = initialQuery.isNotBlank(),
                    mode = BrowserMode.SEARCH,
                    searchQuery = initialQuery,
                    selectedIds = emptySet(),
                    rawItems = emptyList()
                )
            }
            if (initialQuery.isNotBlank()) {
                val results = storageRepo.searchFiles(initialQuery, null)
                _browserState.update { it.copy(isLoading = false, rawItems = results) }
            }
        }
    }

    fun updateBrowserSearchQuery(query: String) {
        val state = _browserState.value
        _browserState.update { it.copy(searchQuery = query) }
        if (state.mode == BrowserMode.SEARCH) {
            viewModelScope.launch {
                if (query.isBlank()) {
                    _browserState.update { it.copy(isLoading = false, rawItems = emptyList()) }
                } else {
                    _browserState.update { it.copy(isLoading = true) }
                    val results = storageRepo.searchFiles(query, null)
                    _browserState.update { it.copy(isLoading = false, rawItems = results) }
                }
            }
        }
    }

    fun navigateUpInBrowser(): Boolean {
        val state = _browserState.value
        if (state.isSelectionMode) {
            clearSelection()
            return true
        }
        if (state.mode == BrowserMode.DIRECTORY) {
            val rootPath = storageRepo.getInternalRootPath()
            if (state.currentPath != rootPath) {
                val parent = File(state.currentPath).parentFile?.absolutePath
                if (parent != null && parent.length >= rootPath.length) {
                    openDirectory(parent)
                    return true
                }
            }
        } else if (state.mode == BrowserMode.SAF && state.safStack.size > 1) {
            val uri = state.safTreeUri ?: return false
            openSafFolder(uri, state.safStack.dropLast(1))
            return true
        }
        return false
    }

    fun refreshCurrentBrowser() {
        val state = _browserState.value
        when (state.mode) {
            BrowserMode.DIRECTORY -> openDirectory(state.currentPath)
            BrowserMode.CATEGORY -> openCategory(state.category)
            BrowserMode.SAF -> {
                val uri = state.safTreeUri
                if (uri != null) openSafFolder(uri, state.safStack)
            }
            BrowserMode.SEARCH -> updateBrowserSearchQuery(state.searchQuery)
        }
    }

    fun toggleSelection(itemId: String) {
        _browserState.update { state ->
            val updated = if (itemId in state.selectedIds) {
                state.selectedIds - itemId
            } else {
                state.selectedIds + itemId
            }
            state.copy(selectedIds = updated)
        }
    }

    fun selectAllVisible() {
        val allIds = displayedBrowserItems.value.map { it.id }.toSet()
        _browserState.update { it.copy(selectedIds = allIds) }
    }

    fun clearSelection() {
        _browserState.update { it.copy(selectedIds = emptySet()) }
    }

    fun getSelectedItems(): List<FileItem> {
        val ids = _browserState.value.selectedIds
        return _browserState.value.rawItems.filter { it.id in ids }
    }

    fun copyToClipboard(items: List<FileItem>, action: ClipboardAction) {
        if (items.isEmpty()) return
        _browserState.update {
            it.copy(
                clipboard = ClipboardState(items = items, action = action),
                selectedIds = emptySet()
            )
        }
    }

    fun clearClipboard() {
        _browserState.update { it.copy(clipboard = null) }
    }

    fun pasteClipboardHere() {
        val state = _browserState.value
        val clip = state.clipboard ?: return
        if (state.mode != BrowserMode.DIRECTORY) return
        val strings = getStrings(language.value)
        viewModelScope.launch {
            val ok = storageRepo.copyOrMoveFiles(
                items = clip.items,
                destDirPath = state.currentPath,
                isCut = clip.action == ClipboardAction.CUT
            )
            _browserState.update { it.copy(clipboard = null) }
            refreshCurrentBrowser()
            refreshDashboard()
            _events.tryEmit(if (ok) strings.actionSuccess else strings.actionFailed)
        }
    }

    fun createFolder(name: String) {
        val state = _browserState.value
        val strings = getStrings(language.value)
        viewModelScope.launch {
            val ok = when (state.mode) {
                BrowserMode.DIRECTORY -> storageRepo.createFolder(state.currentPath, name)
                BrowserMode.SAF -> {
                    val uri = state.safTreeUri
                    if (uri != null) {
                        storageRepo.createSafFolder(uri, state.safStack.lastOrNull()?.first, name)
                    } else {
                        false
                    }
                }
                else -> false
            }
            refreshCurrentBrowser()
            _events.tryEmit(if (ok) strings.actionSuccess else strings.actionFailed)
        }
    }

    fun renameItem(item: FileItem, newName: String) {
        val strings = getStrings(language.value)
        viewModelScope.launch {
            val ok = storageRepo.renameFile(item, newName)
            clearSelection()
            refreshCurrentBrowser()
            refreshDashboard()
            _events.tryEmit(if (ok) strings.actionSuccess else strings.actionFailed)
        }
    }

    fun deleteItems(items: List<FileItem>, permanent: Boolean) {
        val strings = getStrings(language.value)
        viewModelScope.launch {
            val ok = if (permanent) {
                storageRepo.permanentlyDeleteFiles(items)
            } else {
                storageRepo.moveToRecycleBin(items, recycleDao)
            }
            clearSelection()
            refreshCurrentBrowser()
            refreshDashboard()
            _events.tryEmit(if (ok) strings.actionSuccess else strings.actionFailed)
        }
    }

    fun openFileDetails(item: FileItem) {
        _detailState.value = FileDetailUiState(item = item, isLoadingExtra = true)
        viewModelScope.launch {
            val apkMeta = if (FormatUtils.isApkExt(item.extension)) {
                storageRepo.getApkMetadata(item)
            } else null
            val zipEntries = if (item.extension.equals("zip", ignoreCase = true)) {
                storageRepo.readZipEntries(item)
            } else emptyList()
            val textPreview = if (!item.isDirectory && FormatUtils.isTextPreviewable(item.extension)) {
                storageRepo.readTextPreview(item)
            } else ""
            _detailState.value = FileDetailUiState(
                item = item,
                apkMetadata = apkMeta,
                zipEntries = zipEntries,
                textPreview = textPreview,
                isLoadingExtra = false
            )
        }
    }

    fun dismissFileDetails() {
        _detailState.value = null
    }

    // Storage Analyzer
    fun loadStorageAnalysis() {
        viewModelScope.launch {
            _analyzerState.update { it.copy(isLoading = true) }
            val result = storageRepo.analyzeStorage()
            _analyzerState.value = AnalyzerUiState(isLoading = false, result = result)
            _storageStats.value = result.stats
        }
    }

    // Safe Cleaner
    fun scanCleaner() {
        viewModelScope.launch {
            _cleanerState.update { it.copy(isScanning = true) }
            val groups = storageRepo.scanCleanableItems()
            _cleanerState.value = CleanerUiState(
                isScanning = false,
                groups = groups,
                hasScanned = true
            )
        }
    }

    fun toggleCleanerGroup(type: CleanableType) {
        _cleanerState.update { state ->
            state.copy(
                groups = state.groups.map { group ->
                    if (group.type == type) group.copy(isSelected = !group.isSelected) else group
                }
            )
        }
    }

    fun executeClean() {
        val strings = getStrings(language.value)
        viewModelScope.launch {
            _cleanerState.update { it.copy(isCleaning = true) }
            val freed = storageRepo.cleanSelectedGroups(_cleanerState.value.groups)
            val updated = storageRepo.scanCleanableItems()
            _cleanerState.value = CleanerUiState(
                isScanning = false,
                isCleaning = false,
                groups = updated,
                hasScanned = true
            )
            refreshDashboard()
            _events.tryEmit(String.format(strings.cleanedMessage, FormatUtils.formatFileSize(freed)))
        }
    }

    // Recycle Bin
    fun restoreRecycleEntry(entry: RecycleBinEntity) {
        val strings = getStrings(language.value)
        viewModelScope.launch {
            val ok = storageRepo.restoreFromRecycleBin(entry, recycleDao)
            refreshDashboard()
            _events.tryEmit(if (ok) strings.restoredSuccess else strings.actionFailed)
        }
    }

    fun deleteRecycleEntryPermanently(entry: RecycleBinEntity) {
        viewModelScope.launch {
            storageRepo.permanentlyDeleteRecycleEntry(entry, recycleDao)
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            storageRepo.emptyRecycleBin(recycleEntries.value, recycleDao)
        }
    }

    // Notes
    fun saveNote(id: Long?, title: String, content: String, colorIndex: Int) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (id == null || id == 0L) {
                noteDao.insertNote(
                    NoteEntity(
                        title = title.trim(),
                        content = content.trim(),
                        colorIndex = colorIndex,
                        updatedAt = now
                    )
                )
            } else {
                noteDao.updateNote(
                    NoteEntity(
                        id = id,
                        title = title.trim(),
                        content = content.trim(),
                        colorIndex = colorIndex,
                        updatedAt = now
                    )
                )
            }
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            noteDao.deleteNoteById(id)
        }
    }

    fun exportNoteToDownloads(note: NoteEntity) {
        val strings = getStrings(language.value)
        viewModelScope.launch {
            val title = note.title.ifBlank { "note_${note.id}" }
            val text = "${note.title}\n\n${note.content}"
            val savedPath = storageRepo.exportTextFileToDownloads(title, text)
            refreshDashboard()
            _events.tryEmit(
                if (savedPath != null) strings.exportedToDownloads else strings.actionFailed
            )
        }
    }

    // Social links
    fun saveSocialLinks(links: SocialLinks) {
        val strings = getStrings(language.value)
        viewModelScope.launch {
            prefs.saveSocialLinks(links)
            _events.tryEmit(strings.socialLinksSaved)
        }
    }

    fun resetSocialLinks() {
        val strings = getStrings(language.value)
        viewModelScope.launch {
            prefs.resetSocialLinks()
            _events.tryEmit(strings.socialLinksSaved)
        }
    }
}
