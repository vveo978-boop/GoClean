package com.marghich.goclean

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.marghich.goclean.ui.components.GoCleanBottomBar
import com.marghich.goclean.ui.components.GoCleanFooterBar
import com.marghich.goclean.ui.components.PermissionRationaleDialog
import com.marghich.goclean.ui.components.SafeDeleteConfirmationDialog
import com.marghich.goclean.ui.components.SmartCleanProgressDialog
import com.marghich.goclean.ui.components.SwipeSummaryDialog
import com.marghich.goclean.ui.components.VideoCompressionResultDialog
import com.marghich.goclean.ui.navigation.NavRoutes
import com.marghich.goclean.ui.screens.ApkAndFoldersScreen
import com.marghich.goclean.ui.screens.DashboardScreen
import com.marghich.goclean.ui.screens.DuplicatePhotosScreen
import com.marghich.goclean.ui.screens.MessagingMediaScreen
import com.marghich.goclean.ui.screens.QuickCleanScreen
import com.marghich.goclean.ui.screens.RamAndVideoScreen
import com.marghich.goclean.ui.screens.ScreenshotsScreen
import com.marghich.goclean.ui.screens.SecurityScannerScreen
import com.marghich.goclean.ui.screens.SettingsScreen
import com.marghich.goclean.ui.screens.UnusedAppsScreen
import com.marghich.goclean.ui.theme.ChampagneText
import com.marghich.goclean.ui.theme.GoCleanTheme
import com.marghich.goclean.ui.theme.GoldBorder
import com.marghich.goclean.ui.theme.GraphiteCardElevated
import com.marghich.goclean.ui.theme.ObsidianBlack
import com.marghich.goclean.ui.viewmodel.GoCleanViewModel
import com.marghich.goclean.ui.viewmodel.PermissionRationaleType
import com.marghich.goclean.ui.viewmodel.UiEvent

class MainActivity : ComponentActivity() {

    private val viewModel: GoCleanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            GoCleanTheme {
                GoCleanAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndMetrics()
    }
}

@Composable
private fun GoCleanAppRoot(viewModel: GoCleanViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingConsentTag by remember { mutableStateOf("generic") }

    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndMetrics()
    }

    val mediaDeleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onMediaDeleteConsentResult(result.resultCode == Activity.RESULT_OK, pendingConsentTag)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.LaunchUninstall -> {
                    val intent = Intent(Intent.ACTION_DELETE).apply {
                        data = Uri.parse("package:${event.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        snackbarHostState.showSnackbar("تعذّر فتح شاشة إزالة التطبيق")
                    }
                }
                is UiEvent.LaunchMediaDeleteConsent -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && event.uris.isNotEmpty()) {
                        try {
                            pendingConsentTag = event.requestTag
                            val pi = MediaStore.createDeleteRequest(context.contentResolver, event.uris)
                            mediaDeleteConsentLauncher.launch(
                                IntentSenderRequest.Builder(pi.intentSender).build()
                            )
                        } catch (_: Exception) {
                            snackbarHostState.showSnackbar("يرجى منح صلاحية حذف الوسائط")
                        }
                    }
                }
            }
        }
    }

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: NavRoutes.DASHBOARD

    val mainTabs = setOf(
        NavRoutes.DASHBOARD,
        NavRoutes.SECURITY,
        NavRoutes.QUICK_CLEAN,
        NavRoutes.SETTINGS
    )

    val navigateTo: (String) -> Unit = { route ->
        if (route != currentRoute) {
            navController.navigate(route) {
                if (route in mainTabs) {
                    popUpTo(NavRoutes.DASHBOARD) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                } else {
                    launchSingleTop = true
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        containerColor = ObsidianBlack,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = GraphiteCardElevated,
                    contentColor = ChampagneText,
                    actionColor = GoldBorder
                )
            }
        },
        bottomBar = {
            if (currentRoute in mainTabs) {
                GoCleanBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = navigateTo
                )
            } else {
                GoCleanFooterBar()
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = NavRoutes.DASHBOARD,
                enterTransition = {
                    fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 8 }
                },
                exitTransition = {
                    fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 10 }
                },
                popEnterTransition = {
                    fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 8 }
                },
                popExitTransition = {
                    fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 10 }
                }
            ) {
                composable(NavRoutes.DASHBOARD) {
                    DashboardScreen(
                        uiState = uiState,
                        onSmartClean = { viewModel.runSmartClean() },
                        onNavigate = navigateTo
                    )
                }

                composable(NavRoutes.SECURITY) {
                    SecurityScannerScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onRescan = { viewModel.runSecurityScan() },
                        onUninstallApp = { viewModel.requestUninstall(it) },
                        onOpenAppSettings = { pkg ->
                            context.startActivity(viewModel.buildAppDetailsIntent(pkg))
                        },
                        onCleanAllThreats = { viewModel.cleanAllSecurityThreats() }
                    )
                }

                composable(NavRoutes.QUICK_CLEAN) {
                    QuickCleanScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onScanPhotos = { viewModel.scanDuplicatePhotos() },
                        onSwipe = { viewModel.performSwipe(it) },
                        onUndo = { viewModel.undoLastSwipe() },
                        onConfirmSwipeDeletes = { viewModel.requestConfirmSwipeDeletes() },
                        onToggleWhatsApp = { viewModel.toggleWhatsAppQuick(it) },
                        onToggleScreenshots = { viewModel.toggleScreenshotsQuick(it) },
                        onToggleEmptyFolders = { viewModel.toggleEmptyFoldersQuick(it) },
                        onToggleRamBoost = { viewModel.toggleRamBoostQuick(it) },
                        onNavigate = navigateTo
                    )
                }

                composable(NavRoutes.SETTINGS) {
                    SettingsScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onRequestPermission = { viewModel.showPermissionRationale(it) }
                    )
                }

                composable(NavRoutes.DUPLICATES) {
                    DuplicatePhotosScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onScan = { viewModel.scanDuplicatePhotos() },
                        onToggleItem = { gId, mId -> viewModel.toggleDuplicateItem(gId, mId) },
                        onDeleteSelected = { viewModel.requestDeleteSelectedDuplicates() }
                    )
                }

                composable(NavRoutes.UNUSED_APPS) {
                    UnusedAppsScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onFilterChange = { viewModel.setUnusedFilter(it) },
                        onScan = { viewModel.scanUnusedApps() },
                        onRequestUsagePermission = {
                            viewModel.showPermissionRationale(PermissionRationaleType.USAGE_STATS)
                        },
                        onToggleApp = { viewModel.toggleUnusedAppSelection(it) },
                        onUninstallSingle = { viewModel.requestUninstall(it) },
                        onBulkUninstall = { viewModel.bulkUninstallSelectedApps() }
                    )
                }

                composable(NavRoutes.MESSAGING_MEDIA) {
                    MessagingMediaScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onSourceChange = { viewModel.setMessagingSource(it) },
                        onScan = { viewModel.scanMessagingMedia() },
                        onToggleItem = { viewModel.toggleMessagingItem(it) },
                        onDeleteSelected = { viewModel.requestDeleteSelectedMessaging() }
                    )
                }

                composable(NavRoutes.SCREENSHOTS) {
                    ScreenshotsScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onFilterChange = { viewModel.setScreenshotFilter(it) },
                        onScan = { viewModel.scanScreenshots() },
                        onToggle = { viewModel.toggleScreenshot(it) },
                        onDeleteSelected = { viewModel.requestDeleteSelectedScreenshots() }
                    )
                }

                composable(NavRoutes.APK_GHOSTS) {
                    ApkAndFoldersScreen(
                        initialTab = 0,
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onScan = { viewModel.scanApkAndEmptyFolders() },
                        onToggleApk = { viewModel.toggleApkItem(it) },
                        onToggleFolder = { viewModel.toggleEmptyFolder(it) },
                        onDeleteApks = { viewModel.requestDeleteSelectedApks() },
                        onDeleteFolders = { viewModel.requestDeleteSelectedEmptyFolders() }
                    )
                }

                composable(NavRoutes.EMPTY_FOLDERS) {
                    ApkAndFoldersScreen(
                        initialTab = 1,
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onScan = { viewModel.scanApkAndEmptyFolders() },
                        onToggleApk = { viewModel.toggleApkItem(it) },
                        onToggleFolder = { viewModel.toggleEmptyFolder(it) },
                        onDeleteApks = { viewModel.requestDeleteSelectedApks() },
                        onDeleteFolders = { viewModel.requestDeleteSelectedEmptyFolders() }
                    )
                }

                composable(NavRoutes.RAM_VIDEO) {
                    RamAndVideoScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onBoostRam = { viewModel.boostRamNow() },
                        onScanVideos = { viewModel.scanVideos() },
                        onCompressVideo = { video, preset -> viewModel.compressVideo(video, preset) }
                    )
                }
            }
        }
    }

    // ---- Global Luxury Modals ----
    if (uiState.isSmartCleaning) {
        SmartCleanProgressDialog(
            progress = uiState.smartCleanProgress,
            statusText = uiState.smartCleanStatusAr
        )
    }

    uiState.pendingSafeDelete?.let { req ->
        SafeDeleteConfirmationDialog(
            request = req,
            onConfirm = { viewModel.confirmSafeDelete() },
            onDismiss = { viewModel.cancelSafeDelete() }
        )
    }

    uiState.pendingPermissionRationale?.let { type ->
        PermissionRationaleDialog(
            type = type,
            onGrant = {
                viewModel.showPermissionRationale(null)
                when (type) {
                    PermissionRationaleType.ALL_FILES -> {
                        try {
                            context.startActivity(viewModel.buildAllFilesSettingsIntent())
                        } catch (_: Exception) {
                        }
                    }
                    PermissionRationaleType.USAGE_STATS -> {
                        try {
                            context.startActivity(viewModel.buildUsageStatsSettingsIntent())
                        } catch (_: Exception) {
                        }
                    }
                    PermissionRationaleType.MEDIA -> {
                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                                Manifest.permission.READ_MEDIA_VIDEO,
                                Manifest.permission.READ_MEDIA_AUDIO
                            )
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        mediaPermissionsLauncher.launch(perms)
                    }
                }
            },
            onDismiss = { viewModel.showPermissionRationale(null) }
        )
    }

    if (uiState.showSwipeSummary) {
        SwipeSummaryDialog(
            summary = uiState.swipeSummary,
            onConfirmDelete = { viewModel.requestConfirmSwipeDeletes() },
            onUndo = { viewModel.undoLastSwipe() },
            onDismiss = { viewModel.dismissSwipeSummary() }
        )
    }

    uiState.videoCompressionResult?.let { result ->
        VideoCompressionResultDialog(
            result = result,
            onDeleteOriginal = { viewModel.requestDeleteOriginalVideo(result.sourceVideo) },
            onKeepBoth = { viewModel.dismissCompressionResult() }
        )
    }
}
