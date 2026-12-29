package dev.vira.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.vira.app.data.api.ApiResult
import dev.vira.app.data.preferences.UserSettings
import dev.vira.app.domain.model.ScanStage
import dev.vira.app.ui.history.HistoryScreen
import dev.vira.app.ui.home.HomeScreen
import dev.vira.app.ui.onboarding.OnboardingScreen
import dev.vira.app.ui.results.ResultsScreen
import dev.vira.app.ui.scan.ScanScreen
import dev.vira.app.ui.settings.SettingsScreen
import dev.vira.app.ui.theme.ViraTheme
import dev.vira.app.utils.ScanNotificationHelper
import dev.vira.app.utils.ShareIntentParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SCAN = "scan"
    const val RESULTS = "results"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class RouteRequest(val route: String, val id: Long)

private const val EICAR_SHA256 = "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f"
private const val EXTRA_SHARE_INTENT_HANDLED = "dev.vira.app.EXTRA_SHARE_INTENT_HANDLED"

class MainActivity : ComponentActivity() {

    private val app by lazy { application as ViraApp }
    private var routeRequestSeq = 0L
    private val pendingRouteEvent = MutableStateFlow<RouteRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleIncomingIntent(intent)

        setContent {
            val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
            val hasApiKey by app.apiKeyStore.hasApiKey.collectAsStateWithLifecycle()
            val scanState by app.scanManager.state.collectAsStateWithLifecycle()
            val rateLimitState by app.rateLimiter.state.collectAsStateWithLifecycle()
            val recentHistory by app.scanRepository.observeRecentHistory(5)
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val allHistory by app.scanRepository.observeHistory()
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val pendingRoute by pendingRouteEvent.collectAsStateWithLifecycle()

            ViraTheme(
                themeMode = settings.themeMode,
                oledMode = settings.oledMode,
                dynamicColors = settings.dynamicColors
            ) {
                ViraRoot(
                    app = app,
                    settings = settings,
                    hasApiKey = hasApiKey,
                    scanState = scanState,
                    rateLimitState = rateLimitState,
                    recentHistory = recentHistory,
                    allHistory = allHistory,
                    pendingRoute = pendingRoute,
                    onConsumePendingRoute = { consumedId ->
                        if (pendingRouteEvent.value?.id == consumedId) {
                            pendingRouteEvent.value = null
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        app.isAppInForeground = true
        app.scanManager.resumeIfPausedByNetwork()
        lifecycleScope.launch {
            app.rateLimiter.refreshState()
        }
    }

    override fun onStop() {
        super.onStop()
        app.isAppInForeground = false
    }

    private val handledShareIntents = mutableSetOf<String>()

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        // Handle tap on a background scan completion notification
        val reportSha = runCatching {
            intent.getStringExtra(ScanNotificationHelper.EXTRA_OPEN_REPORT_SHA256)
        }.getOrNull()
        if (!reportSha.isNullOrBlank()) {
            runCatching { intent.removeExtra(ScanNotificationHelper.EXTRA_OPEN_REPORT_SHA256) }
            lifecycleScope.launch {
                val cached = app.scanRepository.getCachedReportBySha256(reportSha)
                if (cached != null) {
                    app.scanManager.openCachedReport(cached)
                    pendingRouteEvent.value = RouteRequest(Routes.RESULTS, ++routeRequestSeq)
                }
            }
            return
        }

        // Handle tap on an ongoing scan progress or upload-confirmation notification
        val openScan = runCatching {
            intent.getBooleanExtra(ScanNotificationHelper.EXTRA_OPEN_SCAN_SCREEN, false)
        }.getOrDefault(false)
        if (openScan) {
            runCatching { intent.removeExtra(ScanNotificationHelper.EXTRA_OPEN_SCAN_SCREEN) }
            val targetRoute = if (app.scanManager.state.value.stage == ScanStage.COMPLETED &&
                app.scanManager.state.value.completedReport != null
            ) {
                Routes.RESULTS
            } else {
                Routes.SCAN
            }
            pendingRouteEvent.value = RouteRequest(targetRoute, ++routeRequestSeq)
            return
        }

        // Prevent re-processing the same share intent across configuration changes
        val alreadyHandled = runCatching {
            intent.getBooleanExtra(EXTRA_SHARE_INTENT_HANDLED, false)
        }.getOrDefault(false)
        if (alreadyHandled) {
            return
        }

        // Handle ACTION_SEND / ACTION_SEND_MULTIPLE file share directly to ScanScreen
        val sharedUris = ShareIntentParser.extractUris(intent)
        if (sharedUris.isNotEmpty()) {
            val fingerprint = "${intent.action}|${sharedUris.joinToString(",")}|${System.identityHashCode(intent)}"
            if (!handledShareIntents.add(fingerprint)) {
                return
            }
            runCatching { intent.putExtra(EXTRA_SHARE_INTENT_HANDLED, true) }
            sharedUris.forEach { uri -> tryKeepReadPermission(uri) }
            app.scanManager.startFilesScan(sharedUris)
            pendingRouteEvent.value = RouteRequest(Routes.SCAN, ++routeRequestSeq)
        }
    }

    private fun tryKeepReadPermission(uri: Uri) {
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}

@Composable
private fun ViraRoot(
    app: ViraApp,
    settings: UserSettings,
    hasApiKey: Boolean,
    scanState: dev.vira.app.domain.usecase.ScanSessionState,
    rateLimitState: dev.vira.app.domain.model.RateLimitState,
    recentHistory: List<dev.vira.app.data.repository.HistorySummary>,
    allHistory: List<dev.vira.app.data.repository.HistorySummary>,
    pendingRoute: RouteRequest?,
    onConsumePendingRoute: (Long) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val scope = rememberCoroutineScope()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* User decision respected gracefully */ }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                settings.completionNotifications &&
                !ScanNotificationHelper.canPostNotifications(app)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            app.scanManager.startFilesScan(uris)
            navController.navigate(Routes.SCAN) { launchSingleTop = true }
        }
    }

    val startDestination = remember {
        when {
            pendingRoute?.route == Routes.SCAN -> Routes.SCAN
            pendingRoute?.route == Routes.RESULTS -> Routes.RESULTS
            !settings.onboardingCompleted && !hasApiKey -> Routes.ONBOARDING
            else -> Routes.HOME
        }
    }

    LaunchedEffect(pendingRoute?.id, currentRoute) {
        val req = pendingRoute ?: return@LaunchedEffect
        val activeRoute = currentRoute ?: return@LaunchedEffect
        if (activeRoute != req.route) {
            navController.navigate(req.route) {
                launchSingleTop = true
                if (req.route == Routes.SCAN || req.route == Routes.RESULTS) {
                    popUpTo(navController.graph.startDestinationId) {
                        inclusive = false
                    }
                }
            }
        }
        onConsumePendingRoute(req.id)
    }

    // Automatically transition from ScanScreen to ResultsScreen when scan completes.
    // Including currentRoute ensures fast cached hits never get stuck on ScanScreen.
    LaunchedEffect(scanState.stage, scanState.completedReport, currentRoute) {
        if (scanState.stage == ScanStage.COMPLETED &&
            scanState.completedReport != null &&
            currentRoute == Routes.SCAN
        ) {
            navController.navigate(Routes.RESULTS) {
                popUpTo(Routes.SCAN) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            if (settings.animationsEnabled) {
                androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(dev.vira.app.ui.theme.ViraMotion.ScreenTransitionDurationMs)
                ) + androidx.compose.animation.slideInHorizontally(
                    androidx.compose.animation.core.tween(dev.vira.app.ui.theme.ViraMotion.ScreenTransitionDurationMs)
                ) { it / 16 }
            } else {
                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(0))
            }
        },
        exitTransition = {
            if (settings.animationsEnabled) {
                androidx.compose.animation.fadeOut(
                    androidx.compose.animation.core.tween(dev.vira.app.ui.theme.ViraMotion.SmallStateDurationMs)
                )
            } else {
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(0))
            }
        },
        popEnterTransition = {
            if (settings.animationsEnabled) {
                androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(dev.vira.app.ui.theme.ViraMotion.ScreenTransitionDurationMs)
                )
            } else {
                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(0))
            }
        },
        popExitTransition = {
            if (settings.animationsEnabled) {
                androidx.compose.animation.fadeOut(
                    androidx.compose.animation.core.tween(dev.vira.app.ui.theme.ViraMotion.SmallStateDurationMs)
                ) + androidx.compose.animation.slideOutHorizontally(
                    androidx.compose.animation.core.tween(dev.vira.app.ui.theme.ViraMotion.ScreenTransitionDurationMs)
                ) { it / 16 }
            } else {
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(0))
            }
        }
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onValidateAndSaveKey = { candidate ->
                    val previousKey = app.apiKeyStore.getApiKey()
                    if (!app.apiKeyStore.saveApiKey(candidate)) {
                        return@OnboardingScreen "Could not store the API key securely on this device."
                    }
                    when (val res = app.apiClient.getFileReport(EICAR_SHA256)) {
                        is ApiResult.Success, ApiResult.NotFound -> {
                            app.preferences.setOnboardingCompleted(true)
                            null
                        }
                        is ApiResult.Failure -> {
                            if (previousKey != null) app.apiKeyStore.saveApiKey(previousKey)
                            else app.apiKeyStore.clearApiKey()
                            res.error.message
                        }
                    }
                },
                onCompleted = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
                onSkipForNow = {
                    scope.launch { app.preferences.setOnboardingCompleted(true) }
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                hasApiKey = hasApiKey,
                recentHistory = recentHistory,
                activeScanState = scanState,
                rateLimitState = rateLimitState,
                hapticsEnabled = settings.hapticFeedback,
                animationsEnabled = settings.animationsEnabled,
                onSelectFileClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                onCheckHashSubmit = { hash ->
                    app.scanManager.startHashLookup(hash)
                    navController.navigate(Routes.SCAN) { launchSingleTop = true }
                },
                onOpenActiveScan = {
                    navController.navigate(Routes.SCAN) { launchSingleTop = true }
                },
                onHistoryItemClick = { summary ->
                    scope.launch {
                        val cached = app.scanRepository.getCachedReportById(summary.id)
                        if (cached != null) {
                            app.scanManager.openCachedReport(cached)
                            navController.navigate(Routes.RESULTS) { launchSingleTop = true }
                        }
                    }
                },
                onViewAllHistoryClick = {
                    navController.navigate(Routes.HISTORY) { launchSingleTop = true }
                },
                onOpenSettingsClick = {
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                }
            )
        }

        composable(Routes.SCAN) {
            ScanScreen(
                state = scanState,
                rateLimitState = rateLimitState,
                animationsEnabled = settings.animationsEnabled,
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onConfirmUpload = { app.scanManager.confirmUpload() },
                onCancel = {
                    app.scanManager.cancelScan()
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onRetry = { app.scanManager.retry() },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                }
            )
        }

        composable(Routes.RESULTS) {
            val report = scanState.completedReport
            if (report != null) {
                ResultsScreen(
                    report = report,
                    isFromCache = scanState.isFromCache,
                    pendingQueueCount = scanState.pendingQueueCount,
                    animationsEnabled = settings.animationsEnabled,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(Routes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onReanalyse = { target ->
                        app.scanManager.requestReanalysis(target)
                        navController.navigate(Routes.SCAN) {
                            popUpTo(Routes.RESULTS) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onScanAnother = {
                        filePickerLauncher.launch(arrayOf("*/*"))
                    },
                    onScanNextQueued = {
                        if (app.scanManager.advanceQueueIfAny()) {
                            navController.navigate(Routes.SCAN) {
                                popUpTo(Routes.RESULTS) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }

        composable(Routes.HISTORY) {
            HistoryScreen(
                items = allHistory,
                animationsEnabled = settings.animationsEnabled,
                onBack = { navController.popBackStack() },
                onItemClick = { summary ->
                    scope.launch {
                        val cached = app.scanRepository.getCachedReportById(summary.id)
                        if (cached != null) {
                            app.scanManager.openCachedReport(cached)
                            navController.navigate(Routes.RESULTS) { launchSingleTop = true }
                        }
                    }
                },
                onDeleteItem = { id ->
                    scope.launch { app.scanRepository.deleteHistoryItem(id) }
                },
                onClearAll = {
                    scope.launch { app.scanRepository.clearAllHistory() }
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                maskedApiKey = app.apiKeyStore.getMaskedKeyHint(),
                rateLimitState = rateLimitState,
                onBack = { navController.popBackStack() },
                onThemeModeChange = { scope.launch { app.preferences.setThemeMode(it) } },
                onOledModeChange = { scope.launch { app.preferences.setOledMode(it) } },
                onDynamicColorsChange = { scope.launch { app.preferences.setDynamicColors(it) } },
                onHapticsChange = { scope.launch { app.preferences.setHapticFeedback(it) } },
                onAnimationsChange = { scope.launch { app.preferences.setAnimationsEnabled(it) } },
                onHashOnlyChange = { scope.launch { app.preferences.setHashLookupOnly(it) } },
                onWifiOnlyChange = { scope.launch { app.preferences.setWifiOnlyUploads(it) } },
                onNotificationsChange = { scope.launch { app.preferences.setCompletionNotifications(it) } },
                onCacheFreshnessChange = { scope.launch { app.preferences.setCacheFreshness(it) } },
                onHistoryEnabledChange = { scope.launch { app.preferences.setHistoryEnabled(it) } },
                onAutoDeleteChange = {
                    scope.launch {
                        app.preferences.setAutoDeleteHistory(it)
                        app.scanRepository.pruneExpiredHistory()
                    }
                },
                onClearHistory = { scope.launch { app.scanRepository.clearAllHistory() } },
                onClearTempFiles = { app.clearTemporaryFiles() },
                onSaveApiKey = { key -> app.apiKeyStore.saveApiKey(key) },
                onRemoveApiKey = { app.apiKeyStore.clearApiKey() },
                onTestConnection = {
                    if (!hasApiKey) {
                        "Add an API key first."
                    } else {
                        when (val res = app.apiClient.getFileReport(EICAR_SHA256)) {
                            is ApiResult.Success, ApiResult.NotFound -> "Connected to VirusTotal API v3 successfully."
                            is ApiResult.Failure -> res.error.message
                        }
                    }
                }
            )
        }
    }
}
