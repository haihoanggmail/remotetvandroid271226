package com.hch.remote

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hch.remote.data.AppLang
import com.hch.remote.data.LanUtils
import com.hch.remote.data.Strings
import com.hch.remote.ui.components.HchTopBar
import com.hch.remote.ui.components.PairingPinDialog
import com.hch.remote.ui.components.ToastOverlay
import com.hch.remote.ui.screens.AutomationScreen
import com.hch.remote.ui.screens.DevicesScreen
import com.hch.remote.ui.screens.MediaScreen
import com.hch.remote.ui.screens.RemoteScreen
import com.hch.remote.ui.screens.SettingsHelpScreen
import com.hch.remote.ui.theme.HchCyan
import com.hch.remote.ui.theme.HchTheme
import com.hch.remote.ui.theme.LocalAppPalette
import com.hch.remote.ui.theme.LocalChromeColor
import com.hch.remote.ui.theme.LocalIsDarkTheme
import com.hch.remote.ui.theme.NavInactiveSlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private enum class MainTab(
    val tag: String,
    val icon: ImageVector,
    val labelVi: String,
    val labelEn: String
) {
    REMOTE("tab_remote", Icons.Rounded.SettingsRemote, "Remote", "Remote"),
    DEVICES("tab_devices", Icons.Rounded.Devices, "Thiết bị", "Devices"),
    MEDIA("tab_media", Icons.Rounded.Cast, "Media", "Media"),
    AUTOMATION("tab_automation", Icons.Rounded.Schedule, "Lịch hẹn", "Schedule"),
    SETTINGS("tab_settings", Icons.Rounded.Settings, "Cài đặt", "Settings");

    fun label(lang: AppLang): String = Strings.t(lang, labelVi, labelEn)
}

class MainActivity : ComponentActivity() {
    private val vm: RemoteViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        vm.refreshMirrorStatus()
        vm.onAppResumed()
    }

    /** Phím âm lượng cứng của điện thoại điều khiển TV khi người dùng bật tùy chọn và đã chọn TV. */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val code = event.keyCode
        val isVolume = code == android.view.KeyEvent.KEYCODE_VOLUME_UP || code == android.view.KeyEvent.KEYCODE_VOLUME_DOWN
        if (isVolume && com.hch.remote.data.QuickPrefs.volumeKeysControlTv(this) &&
            vm.uiState.value.prefs.selectedIds.isNotEmpty()
        ) {
            if (event.action == android.view.KeyEvent.ACTION_DOWN && (event.repeatCount == 0 || event.repeatCount % 3 == 0)) {
                vm.sendKey(if (code == android.view.KeyEvent.KEYCODE_VOLUME_UP) "VOLUME_UP" else "VOLUME_DOWN")
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    /** Nhận "Chia sẻ" từ app khác (YouTube, Chrome...) rồi gửi lên TV đang chọn. */
    private fun handleShare(i: Intent?) {
        if (i == null || i.action != Intent.ACTION_SEND) return
        if (i.type?.startsWith("text/") != true) return
        val text = i.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isEmpty()) return
        i.action = null // tránh xử lý lại khi xoay màn hình
        vm.shareToTv(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.hch.remote.diagnostics.CrashReporter.install(this)
        enableEdgeToEdge()
        handleShare(intent)

        setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            HchTheme(themeMode = state.prefs.themeMode) {
                val isDark = LocalIsDarkTheme.current
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !isDark
                        controller.isAppearanceLightNavigationBars = !isDark
                    }
                }
                HchApp(state = state, vm = vm)
                com.hch.remote.ui.components.CrashReportDialog(lang = state.prefs.lang)
                com.hch.remote.ui.components.OnboardingGate(lang = state.prefs.lang)
            }
        }
    }
}

@Composable
private fun HchApp(
    state: MainUiState,
    vm: RemoteViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = state.prefs.lang
    var currentTab by rememberSaveable { mutableStateOf(MainTab.REMOTE) }
    var pendingExportText by remember { mutableStateOf<String?>(null) }
    var showDevicePicker by remember { mutableStateOf(false) }
    var showExitCastDialog by remember { mutableStateOf(false) }

    // Exit fullscreen remote-only mode, return to Remote tab, or prompt before exiting while casting
    BackHandler(enabled = state.remoteOnlyMode || currentTab != MainTab.REMOTE || state.isAnyCasting) {
        when {
            state.remoteOnlyMode -> vm.toggleRemoteOnly(false)
            currentTab != MainTab.REMOTE -> currentTab = MainTab.REMOTE
            else -> showExitCastDialog = true
        }
    }

    // Media picker (zero-permission document picker)
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            vm.addMediaUris(uris)
        }
    }

    // Export file creator (CSV / JSON / TXT)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val content = pendingExportText
        pendingExportText = null
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                vm.showToast(Strings.t(lang, "✓ Đã xuất báo cáo", "✓ Report exported"))
            }.onFailure { err ->
                vm.showToast("✗ ${err.message}")
            }
        }
    }

    // Backup restore picker (JSON)
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.onSuccess { raw ->
                if (!raw.isNullOrBlank()) vm.importBackupJson(raw)
            }.onFailure { err ->
                vm.showToast("✗ ${err.message}")
            }
        }
    }

    // APK export launcher (copies the real installed APK via zero-permission SAF)
    val apkExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val splits = context.applicationInfo.splitSourceDirs
                    require(splits.isNullOrEmpty()) {
                        Strings.t(
                            lang,
                            "Bản cài hiện tại là Split APK (nhiều tệp). Hãy tải APK gốc từ menu Xuất/APK của AI Studio.",
                            "Current install uses split APKs. Export a universal APK from AI Studio's menu."
                        )
                    }
                    val apkFile = File(context.applicationInfo.sourceDir)
                    require(apkFile.exists() && apkFile.canRead()) {
                        Strings.t(lang, "Không đọc được file APK hiện tại", "Cannot read installed APK file")
                    }
                    val out = context.contentResolver.openOutputStream(uri)
                        ?: error(Strings.t(lang, "Không mở được vị trí lưu", "Cannot open destination file"))
                    out.use { output ->
                        apkFile.inputStream().use { input ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    }
                    apkFile.length()
                }
            }
            result.onSuccess { bytes ->
                val mb = "%.1f".format(Locale.US, bytes / (1024.0 * 1024.0))
                vm.showToast(
                    Strings.t(
                        lang,
                        "✓ Đã lưu file APK (${mb} MB). Bạn có thể cài hoặc chép sang máy khác.",
                        "✓ Saved APK (${mb} MB). You can copy it to another device."
                    )
                )
            }.onFailure { err ->
                vm.showToast("✗ ${err.message}")
            }
        }
    }

    // Notification permission launcher (Android 13+ for foreground cast notification)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* best-effort; foreground service still functions */ }

    // Speech recognizer for voice commands
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val transcript = matches?.firstOrNull()
        if (!transcript.isNullOrBlank()) {
            vm.handleVoiceTranscript(transcript)
        }
    }

    fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                if (lang == AppLang.EN) "en-US" else "vi-VN"
            )
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                Strings.t(lang, "Nói lệnh điều khiển TV…", "Speak a TV command…")
            )
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            vm.showToast(
                Strings.t(
                    lang,
                    "Thiết bị không có dịch vụ nhận diện giọng nói",
                    "Speech recognition service unavailable on this device"
                )
            )
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechRecognizer()
        } else {
            vm.showToast(
                Strings.t(
                    lang,
                    "Cần quyền micro để dùng lệnh giọng nói",
                    "Microphone permission is required for voice commands"
                )
            )
        }
    }

    fun onVoiceClick() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchSpeechRecognizer()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val selectedDevices = state.devices.filter { it.id in state.prefs.selectedIds }
    val palette = LocalAppPalette.current
    val chromeColor = palette.chrome
    val navInactiveColor = palette.navInactive
    val navActiveColor = palette.accent

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp && !state.remoteOnlyMode

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (!state.remoteOnlyMode) {
                    HchTopBar(
                        lang = lang,
                        themeMode = state.prefs.themeMode,
                        selectedDevices = selectedDevices,
                        isRemoteScreen = currentTab == MainTab.REMOTE,
                        remoteOnlyMode = state.remoteOnlyMode,
                        isCasting = state.isAnyCasting,
                        onStopCasting = { vm.stopAllCasting() },
                        onSelectTheme = vm::updateTheme,
                        onToggleRemoteOnly = { vm.toggleRemoteOnly(!state.remoteOnlyMode) },
                        onTapDeviceChip = {
                            if (state.devices.isEmpty()) {
                                currentTab = MainTab.DEVICES
                            } else {
                                showDevicePicker = true
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && !state.remoteOnlyMode) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(palette.chromeDivider)
                        )
                        NavigationBar(
                            containerColor = chromeColor,
                            contentColor = navInactiveColor,
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label(lang)) },
                                    label = { Text(tab.label(lang)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = navActiveColor,
                                        selectedTextColor = navActiveColor,
                                        indicatorColor = navActiveColor.copy(alpha = 0.14f),
                                        unselectedIconColor = navInactiveColor,
                                        unselectedTextColor = navInactiveColor
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = chromeColor,
                            contentColor = navInactiveColor,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            MainTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label(lang)) },
                                    label = { Text(tab.label(lang)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = navActiveColor,
                                        selectedTextColor = navActiveColor,
                                        indicatorColor = navActiveColor.copy(alpha = 0.14f),
                                        unselectedIconColor = navInactiveColor,
                                        unselectedTextColor = navInactiveColor
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentTab) {
                            MainTab.REMOTE -> RemoteScreen(
                                state = state,
                                showDevicePicker = showDevicePicker,
                                onDismissDevicePicker = { showDevicePicker = false },
                                onSelectDevice = vm::selectDevice,
                                onSelectIds = vm::selectIds,
                                onSetGroupMode = vm::setGroupMode,
                                onToggleFavorite = vm::toggleFavoriteDevice,
                                onSaveGroup = vm::saveGroup,
                                onDeleteGroup = vm::deleteGroup,
                                onConnectDevices = { ids -> vm.connectDevices(ids, force = true) },
                                onPressKey = vm::sendKey,
                                onPerformAction = { act -> vm.performAction(act) },
                                onSendText = vm::sendText,
                                onSearchYouTube = vm::searchYouTube,
                                onSendUrl = vm::sendUrlOrCast,
                                onPinCurrentApp = vm::addShortcut,
                                onDeleteShortcut = vm::deleteShortcut,
                                onSetSleepTimer = vm::setSleepTimer,
                                onToggleTouchpad = vm::toggleTouchpad,
                                onMovePointer = vm::movePointer,
                                onClickPointer = vm::clickPointer,
                                onToggleRemoteOnly = vm::toggleRemoteOnly,
                                onVoiceClick = ::onVoiceClick,
                                onNavigateToDevices = { currentTab = MainTab.DEVICES },
                                onQuickScan = {
                                    currentTab = MainTab.DEVICES
                                    vm.scanNetwork(includeExtra = false)
                                },
                                onNavigateToMedia = { currentTab = MainTab.MEDIA },
                                onStopCasting = { vm.stopAllCasting() }
                            )

                            MainTab.DEVICES -> DevicesScreen(
                                state = state,
                                onScanNetwork = vm::scanNetwork,
                                onStopScan = vm::stopScan,
                                onSaveExtraRanges = vm::saveExtraRanges,
                                onAddDiscovered = { d -> vm.addMultipleDiscovered(listOf(d)) },
                                onAddAllDiscovered = vm::addMultipleDiscovered,
                                onIdentifyIp = vm::identifyIp,
                                onTestTcpPort = vm::testTcpPort,
                                onTestTclVolDown = vm::sendTclTestVolumeDown,
                                onSaveDevice = vm::addOrUpdateDevice,
                                onDeleteDevices = vm::deleteSelectedDevices,
                                onConnectDevices = { ids -> vm.connectDevices(ids, force = true) },
                                onPairDevice = vm::startPairing,
                                onExportScanCsv = {
                                    val report = state.lastScanReport ?: return@DevicesScreen
                                    pendingExportText = LanUtils.buildScanReportCsv(report)
                                    exportLauncher.launch("hch_scan_report.csv")
                                },
                                onExportScanJson = {
                                    val report = state.lastScanReport ?: return@DevicesScreen
                                    pendingExportText = LanUtils.buildScanReportJson(report)
                                    exportLauncher.launch("hch_scan_report.json")
                                },
                                onRefreshLogs = vm::refreshLogs,
                                onSelectTclDevice = vm::selectTclLabDevice,
                                onSendTclKey = vm::sendTclLabKey,
                                onMarkTclKey = vm::markTclLabKey,
                                onRunTclDiag = vm::runTclDiagnostics,
                                onRunTclDial = vm::runTclDial,
                                onExportTclReport = { asJson ->
                                    val content = vm.buildTclReportText(asJson)
                                    if (content.isNotBlank()) {
                                        pendingExportText = content
                                        val ext = if (asJson) "json" else "txt"
                                        exportLauncher.launch("hch_tcl_report.$ext")
                                    }
                                }
                            )

                            MainTab.MEDIA -> MediaScreen(
                                state = state,
                                onPickFiles = {
                                    mediaPicker.launch(arrayOf("image/*", "video/*", "audio/*"))
                                },
                                onPlayQueue = { startId ->
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    vm.playCastQueue(startId)
                                },
                                onControlCast = vm::controlCast,
                                onMoveItem = vm::moveCastItem,
                                onRemoveItem = vm::removeCastItem,
                                onClearQueue = vm::clearCastQueue,
                                onUpdateSlideSeconds = vm::updateSlideSeconds,
                                onToggleRepeat = vm::toggleRepeatQueue,
                                onCastDirectUrl = vm::castDirectUrl,
                                onSendUrlOrCast = vm::sendUrlOrCast,
                                onNavigateToDevices = { currentTab = MainTab.DEVICES },
                                onStopCasting = { vm.stopAllCasting() }
                            )

                            MainTab.AUTOMATION -> AutomationScreen(
                                state = state,
                                onAddSchedule = vm::addSchedule,
                                onDeleteSchedule = vm::deleteSchedule,
                                onAddChannel = vm::addChannel,
                                onDeleteChannel = vm::deleteChannel,
                                onTuneChannel = vm::tuneChannel,
                                onAddScene = vm::addScene,
                                onDeleteScene = vm::deleteScene,
                                onRunScene = vm::runScene,
                                onSaveParentalLock = vm::saveParentalLock
                            )

                            MainTab.SETTINGS -> SettingsHelpScreen(
                                state = state,
                                onSelectLanguage = vm::updateLanguage,
                                onSelectTheme = vm::updateTheme,
                                onSelectSkin = vm::updateSkin,
                                onSelectLayout = vm::updateLayout,
                                onBackupConfig = {
                                    pendingExportText = vm.exportBackupJson()
                                    exportLauncher.launch("hch_remote_backup.json")
                                },
                                onRestoreConfig = {
                                    restoreLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onExportApk = {
                                    apkExportLauncher.launch("HCH-Remote-v${BuildConfig.VERSION_NAME}.apk")
                                },
                                onShareApk = {
                                    scope.launch {
                                        val shareResult = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val splits = context.applicationInfo.splitSourceDirs
                                                require(splits.isNullOrEmpty()) {
                                                    Strings.t(
                                                        lang,
                                                        "Bản cài hiện tại là Split APK. Hãy xuất APK gốc từ menu Cài đặt của AI Studio.",
                                                        "Current install uses split APKs. Export a universal APK from AI Studio."
                                                    )
                                                }
                                                val src = File(context.applicationInfo.sourceDir)
                                                require(src.exists() && src.canRead()) {
                                                    Strings.t(lang, "Không đọc được file APK hiện tại", "Cannot read installed APK")
                                                }
                                                val dir = File(context.cacheDir, "apk_share").apply { mkdirs() }
                                                val dest = File(dir, "HCH-Remote-v${BuildConfig.VERSION_NAME}.apk")
                                                src.inputStream().use { input ->
                                                    dest.outputStream().use { output ->
                                                        input.copyTo(output, bufferSize = 64 * 1024)
                                                    }
                                                }
                                                FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    dest
                                                )
                                            }
                                        }
                                        shareResult.onSuccess { uri ->
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/vnd.android.package-archive"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(
                                                    sendIntent,
                                                    Strings.t(lang, "Chia sẻ file APK", "Share APK file")
                                                )
                                            )
                                        }.onFailure { err ->
                                            vm.showToast("✗ ${err.message}")
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Floating toast feedback overlay
                ToastOverlay(
                    message = state.toastMessage,
                    onDismiss = vm::clearToast,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // Pairing PIN dialog
    val pairingDevId = state.pairingDeviceId
    if (pairingDevId != null) {
        val devName = state.devices.firstOrNull { it.id == pairingDevId }?.name ?: "TV"
        PairingPinDialog(
            lang = lang,
            deviceName = devName,
            secondsLeft = state.pairingSecondsLeft,
            error = state.pairingError,
            onSubmit = vm::submitPairingPin,
            onCancel = { vm.cancelPairing(pairingDevId) }
        )
    }

    // Confirm stop vs. keep casting before exiting app
    if (showExitCastDialog) {
        val targetLabel = state.activeCastLabel.ifBlank {
            Strings.t(lang, "màn hình điện thoại", "phone screen")
        }
        AlertDialog(
            onDismissRequest = { showExitCastDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Cast,
                    contentDescription = null,
                    tint = palette.accent
                )
            },
            title = {
                Text(Strings.t(lang, "Đang trình chiếu lên TV", "Casting to TV"))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        Strings.t(
                            lang,
                            "TV đang chiếu ($targetLabel). Bạn muốn ngưng chiếu trước khi thoát hay tiếp tục chiếu?",
                            "TV is still casting ($targetLabel). Do you want to stop casting before exiting or keep casting?"
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            showExitCastDialog = false
                            vm.stopAllCasting {
                                (context as? android.app.Activity)?.finish()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = com.hch.remote.ui.theme.StatusError,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exit_stop_cast_btn")
                    ) {
                        Text(Strings.t(lang, "Ngưng chiếu & Thoát", "Stop casting & Exit"))
                    }
                    OutlinedButton(
                        onClick = {
                            showExitCastDialog = false
                            (context as? android.app.Activity)?.finish()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exit_keep_cast_btn")
                    ) {
                        Text(Strings.t(lang, "Tiếp tục chiếu & Thoát", "Keep casting & Exit"))
                    }
                    TextButton(
                        onClick = { showExitCastDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exit_cancel_btn")
                    ) {
                        Text(Strings.t(lang, "Ở lại ứng dụng", "Stay in app"))
                    }
                }
            },
            confirmButton = {}
        )
    }
}
