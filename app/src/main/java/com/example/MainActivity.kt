package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.i18n.LocalAppStrings
import com.example.i18n.getStrings
import com.example.model.AppLanguage
import com.example.model.FileCategory
import com.example.model.FileItem
import com.example.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.Routes
import com.example.ui.components.AppNavigationDrawerContent
import com.example.ui.screens.AppInfoScreen
import com.example.ui.screens.FileBrowserScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.SafeCleanerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageAnalyzerScreen
import com.example.ui.theme.NarsingdiFileManagerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NarsingdiFileManagerApp(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}

@Composable
fun NarsingdiFileManagerApp(viewModel: MainViewModel) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val socialLinks by viewModel.socialLinks.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val recentPreview by viewModel.recentPreview.collectAsStateWithLifecycle()
    val hasAllFilesAccess by viewModel.hasAllFilesAccess.collectAsStateWithLifecycle()
    val safFolders by viewModel.safFolders.collectAsStateWithLifecycle()
    val browserState by viewModel.browserState.collectAsStateWithLifecycle()
    val displayedBrowserItems by viewModel.displayedBrowserItems.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val isGridView by viewModel.isGridView.collectAsStateWithLifecycle()
    val showHidden by viewModel.showHidden.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val analyzerState by viewModel.analyzerState.collectAsStateWithLifecycle()
    val cleanerState by viewModel.cleanerState.collectAsStateWithLifecycle()
    val recycleEntries by viewModel.recycleEntries.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    val isDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val strings = getStrings(language)

    val context = androidx.compose.ui.platform.LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val allFilesSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions()
    }

    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions()
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.registerSafFolder(uri)
        }
    }

    fun requestAllFilesPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            runCatching {
                allFilesSettingsLauncher.launch(intent)
            }.onFailure {
                val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                runCatching { allFilesSettingsLauncher.launch(fallback) }
            }
        } else {
            mediaPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    fun requestMediaPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mediaPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
                )
            )
        } else {
            mediaPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    fun openFileExternally(item: FileItem) {
        val intent = viewModel.storageRepo.buildOpenIntent(item)
        if (intent != null) {
            runCatching {
                context.startActivity(intent)
            }.onFailure {
                viewModel.openFileDetails(item)
                Toast.makeText(context, strings.cannotOpenFile, Toast.LENGTH_SHORT).show()
            }
        } else {
            viewModel.openFileDetails(item)
        }
    }

    fun shareItemsExternally(items: List<FileItem>) {
        val intent = viewModel.storageRepo.buildShareIntent(items)
        if (intent != null) {
            runCatching {
                context.startActivity(Intent.createChooser(intent, strings.share))
            }.onFailure {
                Toast.makeText(context, strings.actionFailed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        NarsingdiFileManagerTheme(
            darkTheme = isDarkTheme,
            isBengali = language == AppLanguage.BENGALI
        ) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = currentRoute == Routes.HOME,
                drawerContent = {
                    AppNavigationDrawerContent(
                        currentRoute = currentRoute,
                        storageStats = storageStats,
                        isDarkTheme = isDarkTheme,
                        language = language,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenInternalStorage = {
                            viewModel.openCategory(FileCategory.INTERNAL)
                            navController.navigate(Routes.BROWSER) { launchSingleTop = true }
                        },
                        onOpenRecentFiles = {
                            viewModel.openCategory(FileCategory.RECENT)
                            navController.navigate(Routes.BROWSER) { launchSingleTop = true }
                        },
                        onToggleDarkTheme = { viewModel.toggleDarkLight() },
                        onToggleLanguage = { viewModel.toggleLanguage() },
                        onCloseDrawer = { scope.launch { drawerState.close() } }
                    )
                }
            ) {
                Scaffold(
                    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                storageStats = storageStats,
                                recentFiles = recentPreview,
                                safFolders = safFolders,
                                socialLinks = socialLinks,
                                hasAllFilesAccess = hasAllFilesAccess,
                                isDarkTheme = isDarkTheme,
                                language = language,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onSearchClick = {
                                    viewModel.openGlobalSearch()
                                    navController.navigate(Routes.BROWSER)
                                },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onToggleTheme = { viewModel.toggleDarkLight() },
                                onCategoryClick = { category ->
                                    viewModel.openCategory(category)
                                    navController.navigate(Routes.BROWSER)
                                },
                                onNavigate = { route ->
                                    navController.navigate(route) { launchSingleTop = true }
                                },
                                onOpenRecentFile = { item -> openFileExternally(item) },
                                onRequestAllFilesAccess = { requestAllFilesPermission() },
                                onRequestMediaAccess = { requestMediaPermissions() },
                                onPickSafFolder = { safFolderLauncher.launch(null) },
                                onOpenSafFolder = { uri, name ->
                                    viewModel.openSafRoot(uri, name)
                                    navController.navigate(Routes.BROWSER)
                                },
                                onRemoveSafFolder = { uri -> viewModel.removeSafFolder(uri) }
                            )
                        }

                        composable(Routes.BROWSER) {
                            FileBrowserScreen(
                                state = browserState,
                                items = displayedBrowserItems,
                                internalRootPath = viewModel.storageRepo.getInternalRootPath(),
                                sortOption = sortOption,
                                isGridView = isGridView,
                                showHidden = showHidden,
                                detailState = detailState,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateUpInFolder = { viewModel.navigateUpInBrowser() },
                                onOpenDirectory = { path -> viewModel.openDirectory(path) },
                                onOpenSafSubfolder = { docId, label ->
                                    viewModel.openSafSubfolder(docId, label)
                                },
                                onOpenFile = { item -> openFileExternally(item) },
                                onSearchQueryChange = { q -> viewModel.updateBrowserSearchQuery(q) },
                                onSortOptionChange = { opt -> viewModel.setSortOption(opt) },
                                onToggleGridView = { viewModel.toggleGridView() },
                                onToggleShowHidden = { viewModel.toggleShowHidden() },
                                onRefresh = { viewModel.refreshCurrentBrowser() },
                                onToggleSelect = { id -> viewModel.toggleSelection(id) },
                                onSelectAll = { viewModel.selectAllVisible() },
                                onClearSelection = { viewModel.clearSelection() },
                                onCopySelected = { items ->
                                    viewModel.copyToClipboard(items, com.example.model.ClipboardAction.COPY)
                                },
                                onCutSelected = { items ->
                                    viewModel.copyToClipboard(items, com.example.model.ClipboardAction.CUT)
                                },
                                onPasteHere = { viewModel.pasteClipboardHere() },
                                onClearClipboard = { viewModel.clearClipboard() },
                                onCreateFolder = { name -> viewModel.createFolder(name) },
                                onRenameItem = { item, newName -> viewModel.renameItem(item, newName) },
                                onDeleteItems = { items, permanent ->
                                    viewModel.deleteItems(items, permanent)
                                },
                                onShareItems = { items -> shareItemsExternally(items) },
                                onShowDetails = { item -> viewModel.openFileDetails(item) },
                                onDismissDetails = { viewModel.dismissFileDetails() }
                            )
                        }

                        composable(Routes.ANALYZER) {
                            StorageAnalyzerScreen(
                                state = analyzerState,
                                onBack = { navController.popBackStack() },
                                onRescan = { viewModel.loadStorageAnalysis() },
                                onOpenFile = { item -> openFileExternally(item) }
                            )
                        }

                        composable(Routes.CLEANER) {
                            SafeCleanerScreen(
                                state = cleanerState,
                                onBack = { navController.popBackStack() },
                                onScan = { viewModel.scanCleaner() },
                                onToggleGroup = { type -> viewModel.toggleCleanerGroup(type) },
                                onCleanConfirmed = { viewModel.executeClean() }
                            )
                        }

                        composable(Routes.RECYCLE_BIN) {
                            RecycleBinScreen(
                                entries = recycleEntries,
                                onBack = { navController.popBackStack() },
                                onRestore = { entry -> viewModel.restoreRecycleEntry(entry) },
                                onDeletePermanently = { entry ->
                                    viewModel.deleteRecycleEntryPermanently(entry)
                                },
                                onEmptyAll = { viewModel.emptyRecycleBin() }
                            )
                        }

                        composable(Routes.NOTES) {
                            NotesScreen(
                                notes = notes,
                                onBack = { navController.popBackStack() },
                                onSaveNote = { id, title, content, colorIndex ->
                                    viewModel.saveNote(id, title, content, colorIndex)
                                },
                                onDeleteNote = { id -> viewModel.deleteNote(id) },
                                onExportNote = { note -> viewModel.exportNoteToDownloads(note) },
                                onCopiedToast = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(strings.copiedToClipboard)
                                    }
                                }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                language = language,
                                themeMode = themeMode,
                                socialLinks = socialLinks,
                                hasAllFilesAccess = hasAllFilesAccess,
                                onBack = { navController.popBackStack() },
                                onSelectLanguage = { viewModel.setLanguage(it) },
                                onSelectTheme = { viewModel.setThemeMode(it) },
                                onSaveSocialLinks = { viewModel.saveSocialLinks(it) },
                                onResetSocialLinks = { viewModel.resetSocialLinks() },
                                onRequestStorageAccess = { requestAllFilesPermission() },
                                onAddSafFolder = { safFolderLauncher.launch(null) },
                                onOpenAppInfo = { navController.navigate(Routes.APP_INFO) },
                                onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY_POLICY) }
                            )
                        }

                        composable(Routes.APP_INFO) {
                            AppInfoScreen(
                                socialLinks = socialLinks,
                                onBack = { navController.popBackStack() },
                                onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY_POLICY) }
                            )
                        }

                        composable(Routes.PRIVACY_POLICY) {
                            PrivacyPolicyScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
