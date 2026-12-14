package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.FileEntry
import com.example.data.FormatUtils
import com.example.data.FrostPreferences
import com.example.ui.analyzer.AnalyzerScreen
import com.example.ui.analyzer.AnalyzerViewModel
import com.example.ui.cleaner.CleanerScreen
import com.example.ui.cleaner.CleanerViewModel
import com.example.ui.components.FrostAmbientBackground
import com.example.ui.components.FrostTab
import com.example.ui.components.JellySurface
import com.example.ui.components.PillNavBar
import com.example.ui.components.StoragePermissionScreen
import com.example.ui.files.FilesScreen
import com.example.ui.files.FilesViewModel
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.FrostTheme
import com.example.ui.theme.LocalFrostColors
import com.example.ui.theme.LocalFrostConfig
import com.example.ui.vault.VaultScreen
import com.example.ui.vault.VaultViewModel
import com.example.ui.viewer.FrostFileViewerOverlay
import com.example.ui.viewer.FrostViewerRequest
import com.example.ui.viewer.ViewerClassifier
import kotlinx.coroutines.launch
import java.io.File

private const val ROUTE_ANALYZER = "analyzer"

private fun tabOrder(route: String?): Int = when (route) {
    FrostTab.HOME.route -> 0
    FrostTab.FILES.route -> 1
    FrostTab.CLEAN.route -> 2
    FrostTab.VAULT.route -> 3
    FrostTab.SETTINGS.route -> 4
    ROUTE_ANALYZER -> 5
    else -> 0
}

class MainActivity : FragmentActivity() {

    private var pendingTab by mutableStateOf<String?>(null)
    private var pendingIncomingMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val container = (application as FrostApp).container
        handleIncomingIntent(intent, container)

        setContent {
            val prefs by container.prefs.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = FrostPreferences()
            )

            FrostTheme(
                preset = prefs.theme,
                appearanceMode = prefs.appearanceMode,
                glassBlurEnabled = prefs.glassBlurEnabled,
                hapticsEnabled = prefs.hapticsEnabled
            ) {
                val isDark = LocalFrostColors.current.isDark
                SideEffect {
                    if (isDark) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(
                                AndroidColor.TRANSPARENT,
                                AndroidColor.TRANSPARENT
                            ),
                            navigationBarStyle = SystemBarStyle.light(
                                AndroidColor.TRANSPARENT,
                                AndroidColor.TRANSPARENT
                            )
                        )
                    }
                }

                FrostFilesRoot(
                    container = container,
                    pendingTab = pendingTab,
                    onConsumePendingTab = { pendingTab = null },
                    pendingIncomingMessage = pendingIncomingMessage,
                    onConsumeIncomingMessage = { pendingIncomingMessage = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val container = (application as FrostApp).container
        handleIncomingIntent(intent, container)
    }

    @Suppress("DEPRECATION")
    private fun handleIncomingIntent(intent: Intent?, container: AppContainer) {
        if (intent == null) return
        intent.getStringExtra("open_tab")?.let { tab ->
            pendingTab = tab
        }

        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    lifecycleScope.launch {
                        container.fileRepository.importSharedUris(listOf(uri)).fold(
                            onSuccess = {
                                pendingTab = FrostTab.FILES.route
                                pendingIncomingMessage = "Saved shared file to Downloads"
                            },
                            onFailure = {
                                pendingIncomingMessage = it.message ?: "Could not save shared file"
                            }
                        )
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                if (!uris.isNullOrEmpty()) {
                    lifecycleScope.launch {
                        container.fileRepository.importSharedUris(uris).fold(
                            onSuccess = { count ->
                                pendingTab = FrostTab.FILES.route
                                pendingIncomingMessage = "Saved $count shared files to Downloads"
                            },
                            onFailure = {
                                pendingIncomingMessage = it.message ?: "Could not save shared files"
                            }
                        )
                    }
                }
            }
            Intent.ACTION_VIEW -> {
                if (intent.type == "resource/folder") {
                    pendingTab = FrostTab.FILES.route
                }
            }
        }
    }
}

@Composable
private fun FrostFilesRoot(
    container: AppContainer,
    pendingTab: String?,
    onConsumePendingTab: () -> Unit,
    pendingIncomingMessage: String?,
    onConsumeIncomingMessage: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun checkStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val read = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val write = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            } else true
            read && write
        }
    }

    var hasStoragePermission by remember { mutableStateOf(checkStoragePermission()) }
    var dismissedExplainer by remember { mutableStateOf(false) }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasStoragePermission = checkStoragePermission()
        if (!hasStoragePermission) {
            scope.launch {
                snackbarHostState.showSnackbar("Storage permission denied — showing limited view")
            }
        }
    }

    fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } else {
            val perms = buildList {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }.toTypedArray()
            legacyPermissionLauncher.launch(perms)
        }
    }

    // Re-check All Files Access when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasStoragePermission = checkStoragePermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sendPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val shareIntent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = context.contentResolver.getType(uris.first()) ?: "*/*"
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
            try {
                context.startActivity(Intent.createChooser(shareIntent, "Send files"))
            } catch (_: Exception) {
                scope.launch { snackbarHostState.showSnackbar("No app available to share files") }
            }
        }
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun openFileExternally(file: File) {
        if (!file.exists()) {
            showMessage("File no longer exists")
            return
        }
        // Handle APK install permission check on Android 8+
        if (file.extension.equals("apk", ignoreCase = true) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                showMessage("Allow installing APKs from Frost Files in Settings")
                try {
                    val installSettings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(installSettings)
                } catch (_: Exception) {
                    // Ignored
                }
                return
            }
        }
        try {
            val intent = container.fileRepository.buildOpenIntent(file)
            context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
        } catch (_: ActivityNotFoundException) {
            showMessage("No app installed to open ${file.extension.uppercase()} files")
        } catch (e: Exception) {
            showMessage(e.message ?: "Unable to open file")
        }
    }

    fun shareRawFilesSafely(files: List<File>) {
        val valid = files.filter { it.exists() && it.isFile }
        if (valid.isEmpty()) {
            showMessage("Select at least one file to share")
            return
        }
        try {
            val intent = container.fileRepository.buildShareIntent(valid)
            context.startActivity(Intent.createChooser(intent, "Share files"))
        } catch (e: Exception) {
            showMessage(e.message ?: "Unable to share selected files")
        }
    }

    fun shareEntriesSafely(entries: List<FileEntry>) {
        val files = entries.filter { !it.isDirectory }.map { File(it.path) }.filter { it.exists() }
        shareRawFilesSafely(files)
    }

    fun openCloudDrive() {
        val driveIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.docs")
        if (driveIntent != null) {
            context.startActivity(driveIntent)
        } else {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://drive.google.com")))
            } catch (_: Exception) {
                showMessage("Install Google Drive to connect cloud storage")
            }
        }
    }

    FrostAmbientBackground {
        if (!hasStoragePermission && !dismissedExplainer) {
            StoragePermissionScreen(
                onGrantAccess = { requestStoragePermission() },
                onContinueLimited = { dismissedExplainer = true }
            )
        } else {
            val navController = rememberNavController()
            val homeVm: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
            val filesVm: FilesViewModel = viewModel(factory = FilesViewModel.factory(container))
            val cleanerVm: CleanerViewModel = viewModel(factory = CleanerViewModel.factory(container))
            val vaultVm: VaultViewModel = viewModel(factory = VaultViewModel.factory(container))
            val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container, context.applicationContext))
            val analyzerVm: AnalyzerViewModel = viewModel(factory = AnalyzerViewModel.factory(container))

            var autoFocusFilesSearch by remember { mutableStateOf(false) }
            var activeViewer by remember { mutableStateOf<FrostViewerRequest?>(null) }

            fun openFileInApp(
                file: File,
                siblingEntries: List<FileEntry> = emptyList(),
                allowDelete: Boolean = true
            ) {
                if (!file.exists()) {
                    showMessage("File no longer exists")
                    return
                }
                // APKs launch the Android package installer directly
                if (file.extension.equals("apk", ignoreCase = true)) {
                    openFileExternally(file)
                    return
                }

                val candidateFiles: List<File> = if (siblingEntries.isNotEmpty()) {
                    siblingEntries.filter { !it.isDirectory }.map { File(it.path) }
                } else {
                    file.parentFile
                        ?.listFiles()
                        ?.filter { it.isFile }
                        ?.sortedBy { it.name.lowercase() }
                        ?: listOf(file)
                }

                val siblingImages = if (ViewerClassifier.isImage(file)) {
                    candidateFiles.filter { ViewerClassifier.isImage(it) && it.exists() }
                        .ifEmpty { listOf(file) }
                } else emptyList()

                val siblingVideos = if (ViewerClassifier.isVideo(file)) {
                    candidateFiles.filter { ViewerClassifier.isVideo(it) && it.exists() }
                        .ifEmpty { listOf(file) }
                } else emptyList()

                activeViewer = FrostViewerRequest(
                    file = file,
                    siblingImages = siblingImages,
                    siblingVideos = siblingVideos,
                    allowDelete = allowDelete
                )
            }

            val backStack by navController.currentBackStackEntryAsState()
            val currentRoute = backStack?.destination?.route ?: FrostTab.HOME.route
            val currentTab = when (currentRoute) {
                FrostTab.FILES.route -> FrostTab.FILES
                FrostTab.CLEAN.route -> FrostTab.CLEAN
                FrostTab.VAULT.route -> FrostTab.VAULT
                FrostTab.SETTINGS.route -> FrostTab.SETTINGS
                else -> FrostTab.HOME
            }

            fun navigateTab(tab: FrostTab) {
                navController.navigate(tab.route) {
                    popUpTo(FrostTab.HOME.route) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            LaunchedEffect(pendingTab) {
                if (pendingTab != null) {
                    val target = FrostTab.entries.firstOrNull { it.route == pendingTab }
                    if (target != null) {
                        if (target == FrostTab.FILES) {
                            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
                            filesVm.openDirectory(downloads, sortByNewest = true)
                        }
                        navigateTab(target)
                    }
                    onConsumePendingTab()
                }
            }

            LaunchedEffect(pendingIncomingMessage) {
                if (pendingIncomingMessage != null) {
                    showMessage(pendingIncomingMessage)
                    homeVm.refresh()
                    onConsumeIncomingMessage()
                }
            }

            val reducedMotion = LocalFrostConfig.current.reducedMotion

            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = FrostTab.HOME.route,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = {
                        if (reducedMotion) {
                            fadeIn(tween(0))
                        } else {
                            val forward = tabOrder(targetState.destination.route) >= tabOrder(initialState.destination.route)
                            fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { width ->
                                    if (forward) width / 12 else -width / 12
                                }
                        }
                    },
                    exitTransition = {
                        if (reducedMotion) {
                            fadeOut(tween(0))
                        } else {
                            val forward = tabOrder(targetState.destination.route) >= tabOrder(initialState.destination.route)
                            fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { width ->
                                    if (forward) -width / 16 else width / 16
                                }
                        }
                    },
                    popEnterTransition = {
                        if (reducedMotion) {
                            fadeIn(tween(0))
                        } else {
                            fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 12 }
                        }
                    },
                    popExitTransition = {
                        if (reducedMotion) {
                            fadeOut(tween(0))
                        } else {
                            fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { it / 16 }
                        }
                    }
                ) {
                    composable(FrostTab.HOME.route) {
                        HomeScreen(
                            viewModel = homeVm,
                            hasStoragePermission = hasStoragePermission,
                            onRequestPermission = { requestStoragePermission() },
                            onOpenSearch = {
                                autoFocusFilesSearch = true
                                navigateTab(FrostTab.FILES)
                            },
                            onOpenAnalyzer = {
                                analyzerVm.refresh(force = false)
                                navController.navigate(ROUTE_ANALYZER) { launchSingleTop = true }
                            },
                            onOpenFolder = { path, sortByNewest ->
                                filesVm.openDirectory(path, sortByNewest = sortByNewest)
                                navigateTab(FrostTab.FILES)
                            },
                            onOpenDocs = {
                                filesVm.openDocumentsFilter()
                                navigateTab(FrostTab.FILES)
                            },
                            onOpenCleaner = { navigateTab(FrostTab.CLEAN) },
                            onSendFiles = { sendPickerLauncher.launch(arrayOf("*/*")) },
                            onOpenCloudDrive = { openCloudDrive() },
                            onOpenFile = { entry -> openFileInApp(File(entry.path)) },
                            onShowMessage = ::showMessage
                        )
                    }

                    composable(FrostTab.FILES.route) {
                        FilesScreen(
                            viewModel = filesVm,
                            autoFocusSearch = autoFocusFilesSearch,
                            onConsumeAutoFocus = { autoFocusFilesSearch = false },
                            onOpenFile = { entry, siblings ->
                                openFileInApp(File(entry.path), siblingEntries = siblings)
                            },
                            onShareFiles = ::shareEntriesSafely,
                            onFilesChanged = {
                                homeVm.refresh()
                                vaultVm.refreshCount()
                            },
                            onShowMessage = ::showMessage
                        )
                    }

                    composable(FrostTab.CLEAN.route) {
                        CleanerScreen(
                            viewModel = cleanerVm,
                            onCleaned = {
                                homeVm.refresh()
                                filesVm.reload()
                            },
                            onShowMessage = ::showMessage
                        )
                    }

                    composable(FrostTab.VAULT.route) {
                        VaultScreen(
                            viewModel = vaultVm,
                            onOpenDecryptedFile = { file ->
                                openFileInApp(file, allowDelete = false)
                            },
                            onShowMessage = ::showMessage
                        )
                    }

                    composable(FrostTab.SETTINGS.route) {
                        SettingsScreen(
                            viewModel = settingsVm,
                            onShowMessage = ::showMessage
                        )
                    }

                    composable(ROUTE_ANALYZER) {
                        AnalyzerScreen(
                            viewModel = analyzerVm,
                            onBack = { navController.popBackStack() },
                            onOpenFile = { entry -> openFileInApp(File(entry.path)) }
                        )
                    }
                }

                // Floating Pill Bottom Navigation Bar
                PillNavBar(
                    currentTab = currentTab,
                    onSelectTab = ::navigateTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Built-in Full-Screen Media & Document Viewer Overlay
                AnimatedVisibility(
                    visible = activeViewer != null,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(150))
                ) {
                    activeViewer?.let { req ->
                        FrostFileViewerOverlay(
                            request = req,
                            onClose = { activeViewer = null },
                            onShareFile = { file -> shareRawFilesSafely(listOf(file)) },
                            onDeleteFile = { file ->
                                scope.launch {
                                    container.fileRepository.deleteFiles(listOf(file.absolutePath)).fold(
                                        onSuccess = { (_, bytes) ->
                                            filesVm.reload()
                                            homeVm.refresh()
                                            analyzerVm.refresh(force = true)
                                            showMessage("Deleted \"${file.name}\" (${FormatUtils.formatSize(bytes)})")
                                        },
                                        onFailure = {
                                            showMessage(it.message ?: "Delete failed")
                                        }
                                    )
                                }
                            },
                            onOpenExternal = ::openFileExternally,
                            onExtracted = { extractedPath ->
                                activeViewer = null
                                filesVm.openDirectory(extractedPath, sortByNewest = false)
                                homeVm.refresh()
                                navigateTab(FrostTab.FILES)
                            },
                            onShowMessage = ::showMessage
                        )
                    }
                }

                // Themed Liquid Jelly Snackbar Host
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
                ) { data ->
                    val colors = LocalFrostColors.current
                    JellySurface(
                        shape = FrostRadii.Pill,
                        useBlur = true,
                        elevation = 16.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }
}
