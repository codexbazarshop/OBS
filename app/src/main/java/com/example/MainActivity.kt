package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.provider.Telephony
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppIconVariant
import com.example.data.model.AppThemeColor
import com.example.data.model.BackgroundAnimStyle
import com.example.data.model.GatewayConfig
import com.example.data.model.HistoryFilter
import com.example.ui.components.AnimatedNetworkBackground
import com.example.ui.components.ManualSmsBottomSheet
import com.example.ui.components.ObsBrandEmblem
import com.example.ui.components.ObsSplashOverlay
import com.example.ui.components.SmsDetailBottomSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PermissionGateScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VerifyScreen
import com.example.ui.screens.WelcomeConnectScreen
import com.example.ui.theme.LocalObsColors
import com.example.ui.theme.ObsTheme
import com.example.ui.viewmodel.ObsUiState
import com.example.ui.viewmodel.ObsViewModel
import com.example.util.CustomMediaManager
import com.example.util.LauncherIconManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SMS_PERMISSIONS = arrayOf(
    Manifest.permission.READ_SMS,
    Manifest.permission.RECEIVE_SMS
)

const val ROUTE_HOME = "home"
const val ROUTE_HISTORY = "history"
const val ROUTE_VERIFY = "verify"
const val ROUTE_SETTINGS = "settings"

enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_tab_home"),
    HISTORY(ROUTE_HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_tab_history"),
    VERIFY(ROUTE_VERIFY, R.string.nav_verify, Icons.Rounded.VerifiedUser, Icons.Outlined.VerifiedUser, "nav_tab_verify"),
    SETTINGS(ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_tab_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as ObsApplication

        // Read lightweight DataStore flags before first frame so the app enters directly with ZERO loading screen
        val (initialConfig, initialManualBypass) = runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(450L) {
                app.repository.getConfigSnapshot() to app.repository.getManualModeBypassSnapshot()
            } ?: (GatewayConfig() to false)
        }

        val initialIsLight = if (initialConfig.useCustomColors) {
            initialConfig.customIsLight
        } else {
            initialConfig.themeColor == AppThemeColor.WHITE
        }
        applySystemBarStyle(isLight = initialIsLight)

        setContent {
            val obsViewModel: ObsViewModel = viewModel(
                factory = ObsViewModel.Factory(
                    repository = app.repository,
                    initialConfig = initialConfig,
                    initialManualBypass = initialManualBypass
                )
            )
            val state by obsViewModel.uiState.collectAsStateWithLifecycle()
            val isLight = if (state.config.useCustomColors) {
                state.config.customIsLight
            } else {
                state.config.themeColor == AppThemeColor.WHITE
            }

            SideEffect {
                applySystemBarStyle(isLight = isLight)
            }

            ObsTheme(config = state.config) {
                ObsRootApp(
                    activity = this,
                    viewModel = obsViewModel,
                    state = state
                )
            }
        }
    }

    private fun applySystemBarStyle(isLight: Boolean) {
        val barStyle = if (isLight) {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
    }
}

@Composable
private fun ObsRootApp(
    activity: ComponentActivity,
    viewModel: ObsViewModel,
    state: ObsUiState
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val obs = LocalObsColors.current

    var hasSmsPermission by remember { mutableStateOf(checkSmsPermissions(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(checkBatteryUnrestricted(context)) }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var wasDenied by rememberSaveable { mutableStateOf(false) }
    var isPermanentlyDenied by rememberSaveable { mutableStateOf(false) }

    var activeTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showLaunchSplash by rememberSaveable { mutableStateOf(true) }
    var showManualSmsSheet by rememberSaveable { mutableStateOf(false) }
    var isProcessingMedia by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = SMS_PERMISSIONS.all { perm ->
            results[perm] == true || ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
        hasSmsPermission = granted
        if (granted) {
            wasDenied = false
            isPermanentlyDenied = false
            viewModel.setManualModeBypass(false)
            viewModel.emitMessage("SMS permission granted — auto-reader ready")
            viewModel.autoDetectFromSimInbox(silent = true, limit = 80, forwardRecentMinutes = 30L)
        } else {
            wasDenied = true
            val canShowRationale = SMS_PERMISSIONS.any { perm ->
                ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
            }
            isPermanentlyDenied = !canShowRationale
        }
    }

    // SAF CreateDocument for real JSON log export (zero storage permissions needed!)
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = viewModel.buildExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open output stream")
                }
            }
            viewModel.emitMessage(
                if (result.isSuccess) "Exported JSON payment logs successfully"
                else "Export failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
            )
        }
    }

    // Zero-permission Android Photo Picker launchers (Play Policy compliant!)
    val pickCustomLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isProcessingMedia = true
            val res = CustomMediaManager.saveCustomLogo(context, uri)
            isProcessingMedia = false
            if (res.success) {
                viewModel.applyCustomLogoPath(res.path)
            }
            viewModel.emitMessage(res.message)
        }
    }

    val pickCustomBgImageGifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isProcessingMedia = true
            val res = CustomMediaManager.saveCustomBackground(context, uri, preferVideo = false)
            isProcessingMedia = false
            if (res.success) {
                viewModel.applyCustomBackgroundMedia(res.path, res.type)
            }
            viewModel.emitMessage(res.message)
        }
    }

    val pickCustomBgVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isProcessingMedia = true
            val res = CustomMediaManager.saveCustomBackground(context, uri, preferVideo = true)
            isProcessingMedia = false
            if (res.success) {
                viewModel.applyCustomBackgroundMedia(res.path, res.type)
            }
            viewModel.emitMessage(res.message)
        }
    }

    // Re-check permissions, battery optimization, & midnight clock whenever returning from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = checkSmsPermissions(context)
                hasSmsPermission = granted
                isBatteryUnrestricted = checkBatteryUnrestricted(context)
                viewModel.refreshDayClock()
                viewModel.syncUsedStatusNow(silent = true)
                if (granted) {
                    viewModel.autoDetectFromSimInbox(silent = true, limit = 50, forwardRecentMinutes = 30L)
                    if (viewModel.uiState.value.hasLoadedDeviceSms) {
                        viewModel.refreshDeviceSmsInbox()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live ContentObserver on the device SIM SMS database: immediately detects incoming
    // bKash, Nagad, Rocket & bank payment SMS and refreshes History -> SMS in real time!
    DisposableEffect(hasSmsPermission) {
        if (!hasSmsPermission) {
            onDispose { }
        } else {
            var debounceJob: Job? = null
            val smsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    debounceJob?.cancel()
                    debounceJob = coroutineScope.launch {
                        delay(900L)
                        viewModel.autoDetectFromSimInbox(
                            silent = true,
                            limit = 25,
                            forwardRecentMinutes = 30L
                        )
                        if (viewModel.uiState.value.hasLoadedDeviceSms) {
                            viewModel.refreshDeviceSmsInbox()
                        }
                    }
                }
            }
            val registered = runCatching {
                context.contentResolver.registerContentObserver(
                    Telephony.Sms.CONTENT_URI,
                    true,
                    smsObserver
                )
            }.isSuccess
            onDispose {
                debounceJob?.cancel()
                if (registered) {
                    runCatching { context.contentResolver.unregisterContentObserver(smsObserver) }
                }
            }
        }
    }

    // Request READ_SMS and RECEIVE_SMS right after the brief logo splash finishes
    LaunchedEffect(showLaunchSplash) {
        if (!showLaunchSplash && !hasSmsPermission && !state.manualModeBypass && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            smsPermissionLauncher.launch(SMS_PERMISSIONS)
        }
    }

    // Snackbar messages collector (supports 1-tap UNDO after deleting an SMS record)
    LaunchedEffect(Unit) {
        val undoLabel = context.getString(R.string.action_undo)
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoDeletedRecord != null) undoLabel else null,
                duration = if (event.undoDeletedRecord != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.undoDeletedRecord != null) {
                viewModel.restoreDeletedSms(event.undoDeletedRecord)
            }
        }
    }

    val handleThemeSelected: (AppThemeColor) -> Unit = { color ->
        viewModel.selectThemeColor(color)
        viewModel.emitMessage("${color.label} app theme applied (app icon unchanged)")
    }

    val handleIconSelected: (AppIconVariant) -> Unit = { icon ->
        viewModel.selectIconColor(icon)
        coroutineScope.launch { CustomMediaManager.clearCustomLogo(context) }
        val iconChanged = LauncherIconManager.applyLauncherIcon(context, icon)
        viewModel.emitMessage(
            if (iconChanged) "${icon.label} (${icon.logoTitle}) app icon applied"
            else "${icon.label} (${icon.logoTitle}) in-app logo updated"
        )
    }

    val handleSelectBackgroundAnim: (BackgroundAnimStyle) -> Unit = { style ->
        coroutineScope.launch { CustomMediaManager.clearCustomBackground(context) }
        viewModel.selectBackgroundAnim(style)
    }

    val handleUploadCustomLogo: () -> Unit = {
        pickCustomLogoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val handlePinCustomLogo: () -> Unit = {
        val pinned = CustomMediaManager.pinCustomLogoShortcut(
            context = context,
            logoPath = state.config.customLogoPath,
            label = "OBS"
        )
        viewModel.emitMessage(
            if (pinned) "Shortcut request sent — confirm on your Home Screen"
            else "Your phone launcher doesn't support pinned photo shortcuts"
        )
    }

    val handleClearCustomLogo: () -> Unit = {
        coroutineScope.launch { CustomMediaManager.clearCustomLogo(context) }
        viewModel.clearCustomLogo()
    }

    val handleUploadCustomBgImageGif: () -> Unit = {
        pickCustomBgImageGifLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val handleUploadCustomBgVideo: () -> Unit = {
        pickCustomBgVideoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val handleClearCustomBg: () -> Unit = {
        coroutineScope.launch { CustomMediaManager.clearCustomBackground(context) }
        viewModel.clearCustomBackgroundMedia()
    }

    val handleCustomPalette: (Boolean, Boolean, List<Long>) -> Unit = { enabled, isLightBase, colorsHex ->
        viewModel.updateCustomPalette(enabled, isLightBase, colorsHex)
        val modeLabel = if (isLightBase) "Light" else "Dark"
        viewModel.emitMessage("Custom ${colorsHex.size}-color $modeLabel theme applied")
    }

    val passedPermissionGate = hasSmsPermission || state.manualModeBypass

    AnimatedNetworkBackground {
        when {
            !passedPermissionGate -> {
                PermissionGateScreen(
                    wasDenied = wasDenied,
                    isPermanentlyDenied = isPermanentlyDenied,
                    onRequestPermission = {
                        permissionRequestedOnce = true
                        smsPermissionLauncher.launch(SMS_PERMISSIONS)
                    },
                    onOpenAppSettings = { openAppInfoSettings(context) },
                    onOpenBatterySettings = { openBatteryOptimizationSettings(context) },
                    onContinueManualMode = { viewModel.setManualModeBypass(true) }
                )
            }

            !state.config.isConfigured -> {
                WelcomeConnectScreen(
                    initialConfig = state.config,
                    isTestingConnection = state.isTestingConnection,
                    lastPingResult = state.lastPingResult,
                    isValidUrl = viewModel::isValidWebhookUrl,
                    onTestConnection = viewModel::testConnection,
                    onClearPing = viewModel::clearPingResult,
                    onSaveAndConnect = { name, url, key, sim, bk, ng, rk, all ->
                        viewModel.saveGatewayConnection(
                            projectName = name,
                            webhookUrl = url,
                            secretApiKey = key,
                            simSlot = sim,
                            enableBkash = bk,
                            enableNagad = ng,
                            enableRocket = rk,
                            enableAllSms = all
                        ) {
                            activeTab = MainTab.HOME
                        }
                    }
                )
            }

            else -> {
                BackHandler(enabled = activeTab != MainTab.HOME) {
                    activeTab = MainTab.HOME
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp

                    val triggerExport: () -> Unit = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportJsonLauncher.launch("obs_payment_logs_$stamp.json")
                    }

                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .safeDrawingPadding()
                        ) {
                            NavigationRail(
                                containerColor = obs.navBarBg.copy(alpha = 0.94f),
                                header = {
                                    ObsBrandEmblem(
                                        size = 44.dp,
                                        showOuterGlow = true,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                },
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = obs.cyanGlow,
                                            selectedTextColor = obs.cyanGlow,
                                            indicatorColor = obs.cyanBg,
                                            unselectedIconColor = obs.textMuted,
                                            unselectedTextColor = obs.textMuted
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Scaffold(
                                    containerColor = Color.Transparent,
                                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                    snackbarHost = { ObsSnackbarHost(snackbarHostState) },
                                    modifier = Modifier
                                        .widthIn(max = 780.dp)
                                        .fillMaxSize()
                                ) { innerPadding ->
                                    MainTabContent(
                                        activeTab = activeTab,
                                        state = state,
                                        hasSmsPermission = hasSmsPermission,
                                        isBatteryUnrestricted = isBatteryUnrestricted,
                                        viewModel = viewModel,
                                        context = context,
                                        onSelectThemeColor = handleThemeSelected,
                                        onSelectIconColor = handleIconSelected,
                                        onUpdateCustomPalette = handleCustomPalette,
                                        onSelectBackgroundAnim = handleSelectBackgroundAnim,
                                        isProcessingMedia = isProcessingMedia,
                                        onUploadCustomLogo = handleUploadCustomLogo,
                                        onPinCustomLogoShortcut = handlePinCustomLogo,
                                        onClearCustomLogo = handleClearCustomLogo,
                                        onUploadCustomBgImageGif = handleUploadCustomBgImageGif,
                                        onUploadCustomBgVideo = handleUploadCustomBgVideo,
                                        onClearCustomBg = handleClearCustomBg,
                                        onOpenManualSms = { showManualSmsSheet = true },
                                        onRequestSmsPermission = {
                                            if (isPermanentlyDenied) openAppInfoSettings(context)
                                            else smsPermissionLauncher.launch(SMS_PERMISSIONS)
                                        },
                                        onOpenHistoryWithFilter = { filter ->
                                            viewModel.setHistoryFilter(filter)
                                            activeTab = MainTab.HISTORY
                                        },
                                        onExportJson = triggerExport,
                                        modifier = Modifier.padding(innerPadding)
                                    )
                                }
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = { ObsSnackbarHost(snackbarHostState) },
                            bottomBar = {
                                ObsBottomNavBar(
                                    activeTab = activeTab,
                                    onSelectTab = { activeTab = it }
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .padding(innerPadding)
                            ) {
                                MainTabContent(
                                    activeTab = activeTab,
                                    state = state,
                                    hasSmsPermission = hasSmsPermission,
                                    isBatteryUnrestricted = isBatteryUnrestricted,
                                    viewModel = viewModel,
                                    context = context,
                                    onSelectThemeColor = handleThemeSelected,
                                    onSelectIconColor = handleIconSelected,
                                    onUpdateCustomPalette = handleCustomPalette,
                                    onSelectBackgroundAnim = handleSelectBackgroundAnim,
                                    isProcessingMedia = isProcessingMedia,
                                    onUploadCustomLogo = handleUploadCustomLogo,
                                    onPinCustomLogoShortcut = handlePinCustomLogo,
                                    onClearCustomLogo = handleClearCustomLogo,
                                    onUploadCustomBgImageGif = handleUploadCustomBgImageGif,
                                    onUploadCustomBgVideo = handleUploadCustomBgVideo,
                                    onClearCustomBg = handleClearCustomBg,
                                    onOpenManualSms = { showManualSmsSheet = true },
                                    onRequestSmsPermission = {
                                        if (isPermanentlyDenied) openAppInfoSettings(context)
                                        else smsPermissionLauncher.launch(SMS_PERMISSIONS)
                                    },
                                    onOpenHistoryWithFilter = { filter ->
                                        viewModel.setHistoryFilter(filter)
                                        activeTab = MainTab.HISTORY
                                    },
                                    onExportJson = triggerExport
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Snackbar host for Permission Gate & Welcome screens
        if (!passedPermissionGate || !state.config.isConfigured) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                ObsSnackbarHost(snackbarHostState)
            }
        }

        // Clean branded logo splash overlay with large bouncing dots (no circular spinner)
        ObsSplashOverlay(
            visible = showLaunchSplash,
            onFinished = { showLaunchSplash = false }
        )
    }

    if (showManualSmsSheet) {
        ManualSmsBottomSheet(
            isGatewayOnline = state.config.isOnline,
            onDismiss = { showManualSmsSheet = false },
            onSubmitRaw = { sender, raw, forward ->
                showManualSmsSheet = false
                viewModel.addRawManualSms(sender, raw, forward)
            },
            onSubmitStructured = { provider, amount, trx, sender, forward ->
                showManualSmsSheet = false
                viewModel.addStructuredManualSms(provider, amount, trx, sender, forward)
            }
        )
    }

    state.selectedDetailRecord?.let { record ->
        SmsDetailBottomSheet(
            record = record,
            isRetrying = state.isRetryingSync,
            onDismiss = viewModel::closeDetail,
            onRetrySync = viewModel::retrySingleSync,
            onMarkUsed = viewModel::markRecordUsedById,
            onDeleteConfirmed = viewModel::deleteSms,
            onCopiedMessage = viewModel::emitMessage
        )
    }
}

@Composable
private fun MainTabContent(
    activeTab: MainTab,
    state: ObsUiState,
    hasSmsPermission: Boolean,
    isBatteryUnrestricted: Boolean,
    viewModel: ObsViewModel,
    context: Context,
    onSelectThemeColor: (AppThemeColor) -> Unit,
    onSelectIconColor: (AppIconVariant) -> Unit,
    onUpdateCustomPalette: (Boolean, Boolean, List<Long>) -> Unit,
    onSelectBackgroundAnim: (BackgroundAnimStyle) -> Unit,
    isProcessingMedia: Boolean,
    onUploadCustomLogo: () -> Unit,
    onPinCustomLogoShortcut: () -> Unit,
    onClearCustomLogo: () -> Unit,
    onUploadCustomBgImageGif: () -> Unit,
    onUploadCustomBgVideo: () -> Unit,
    onClearCustomBg: () -> Unit,
    onOpenManualSms: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onOpenHistoryWithFilter: (HistoryFilter) -> Unit,
    onExportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (activeTab) {
        MainTab.HOME -> HomeScreen(
            state = state,
            onToggleOnline = viewModel::toggleOnline,
            onAddManualSms = onOpenManualSms,
            onSelectTimeFilter = viewModel::selectTimeFilter,
            onToggleCumulative = viewModel::setCumulativeMode,
            onToggleWeekDay = viewModel::toggleWeekDay,
            onOpenRecordDetail = viewModel::openDetail,
            onRetryFailed = viewModel::retryFailedQueue,
            onSyncUsedStatus = { viewModel.syncUsedStatusNow(silent = false) },
            onToggleVideoSound = viewModel::setCustomBgVideoSoundEnabled,
            onOpenUnclaimedHistory = { onOpenHistoryWithFilter(HistoryFilter.UNUSED) },
            onOpenUsedHistory = { onOpenHistoryWithFilter(HistoryFilter.USED) },
            onInjectSample = { viewModel.injectSampleSms(null) },
            modifier = modifier
        )

        MainTab.HISTORY -> HistoryScreen(
            state = state,
            hasSmsPermission = hasSmsPermission,
            onQueryChange = viewModel::setHistoryQuery,
            onFilterChange = viewModel::setHistoryFilter,
            onSelectSmsBoxFilter = viewModel::selectSmsBoxFilter,
            onRefreshDeviceSms = viewModel::refreshDeviceSmsInbox,
            onRequestSmsPermission = onRequestSmsPermission,
            onImportDeviceSms = viewModel::importDeviceSmsMessage,
            onCopiedMessage = viewModel::emitMessage,
            onAddManualSms = onOpenManualSms,
            onScanSimInbox = viewModel::scanSimInbox,
            onOpenRecordDetail = viewModel::openDetail,
            onDeleteRecord = viewModel::deleteSms,
            onClearUsedRecords = viewModel::clearUsedHistory,
            modifier = modifier
        )

        MainTab.VERIFY -> VerifyScreen(
            state = state,
            onVerify = viewModel::verifyTrxId,
            onClearOutcome = viewModel::clearVerifyOutcome,
            onOpenRecordDetail = viewModel::openDetail,
            modifier = modifier
        )

        MainTab.SETTINGS -> SettingsScreen(
            state = state,
            hasSmsPermission = hasSmsPermission,
            isBatteryUnrestricted = isBatteryUnrestricted,
            onAddManualSms = onOpenManualSms,
            onSaveApiConfig = viewModel::updateApiCredentials,
            onTestPing = viewModel::testConnection,
            onSelectThemeColor = onSelectThemeColor,
            onSelectIconColor = onSelectIconColor,
            onUpdateCustomPalette = onUpdateCustomPalette,
            onSelectBackgroundAnim = onSelectBackgroundAnim,
            isProcessingMedia = isProcessingMedia,
            onUploadCustomLogo = onUploadCustomLogo,
            onPinCustomLogoShortcut = onPinCustomLogoShortcut,
            onClearCustomLogo = onClearCustomLogo,
            onUploadCustomBgImageGif = onUploadCustomBgImageGif,
            onUploadCustomBgVideo = onUploadCustomBgVideo,
            onChangeCustomBgDim = viewModel::setCustomBgDim,
            onToggleVideoSound = viewModel::setCustomBgVideoSoundEnabled,
            onChangeVideoVolume = viewModel::setCustomBgVideoVolume,
            onChangeVideoSpeed = viewModel::setCustomBgVideoSpeed,
            onToggleVideoPaused = viewModel::setCustomBgVideoPaused,
            onClearCustomBg = onClearCustomBg,
            onToggleBkash = { viewModel.setProviderEnabled(bkash = it) },
            onToggleNagad = { viewModel.setProviderEnabled(nagad = it) },
            onToggleRocket = { viewModel.setProviderEnabled(rocket = it) },
            onToggleAllSms = { viewModel.setProviderEnabled(allSms = it) },
            onToggleAutoDetectSim = viewModel::setAutoDetectSimPayments,
            onToggleAutoForward = viewModel::setAutoForward,
            onToggleAutoSyncUsed = viewModel::setAutoSyncUsedStatus,
            onSelectSimSlot = viewModel::setSimSlot,
            onToggleDuplicateLock = viewModel::setDuplicateTrxLock,
            onRetryFailedSync = viewModel::retryFailedQueue,
            onSyncUsedStatus = { viewModel.syncUsedStatusNow(silent = false) },
            onScanSimInbox = viewModel::scanSimInbox,
            onRequestSmsPermission = onRequestSmsPermission,
            onInjectSampleSms = viewModel::injectSampleSms,
            onExportJsonLogs = onExportJson,
            onOpenAppInfo = { openAppInfoSettings(context) },
            onOpenBatteryOpt = { openBatteryOptimizationSettings(context) },
            onResetDismissedBlocklist = viewModel::resetDismissedBlocklist,
            onClearHistoryConfirmed = viewModel::clearAllHistory,
            onDisconnectConfirmed = {
                viewModel.disconnectGateway(onDisconnected = {})
            },
            modifier = modifier
        )
    }
}

@Composable
private fun ObsBottomNavBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val obs = LocalObsColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(obs.navBarBg.copy(alpha = if (obs.isLightTheme) 0.98f else 0.96f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = obs.borderSubtle.copy(alpha = 0.7f), thickness = 0.9.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (selected) {
                                Modifier.drawBehind {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                obs.cyanGlow.copy(alpha = if (obs.isLightTheme) 0.14f else 0.20f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                }
                            } else Modifier
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag(tab.testTag)
                ) {
                    if (selected) {
                        val barModifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(44.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                        Box(
                            modifier = if (obs.accentStops.size >= 2) {
                                barModifier.background(Brush.horizontalGradient(obs.accentStops))
                            } else {
                                barModifier.background(obs.cyanGlow)
                            }
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (selected) obs.cyanGlow else obs.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) obs.cyanGlow else obs.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsSnackbarHost(hostState: SnackbarHostState) {
    val obs = LocalObsColors.current
    SnackbarHost(hostState = hostState) { data ->
        Snackbar(
            containerColor = obs.cardElevated,
            contentColor = obs.textPrimary,
            shape = RoundedCornerShape(14.dp),
            action = data.visuals.actionLabel?.let { label ->
                {
                    TextButton(
                        onClick = { data.performAction() },
                        modifier = Modifier.testTag("snackbar_undo_button")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = obs.cyanGlow
                        )
                    }
                }
            },
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .border(1.dp, obs.cyanSoft.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private fun checkSmsPermissions(context: Context): Boolean =
    SMS_PERMISSIONS.all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

private fun checkBatteryUnrestricted(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
}

private fun openAppInfoSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { context.startActivity(batteryIntent) }.isSuccess
    if (!opened) {
        openAppInfoSettings(context)
    }
}
