package com.hch.remote.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hch.remote.MainUiState
import com.hch.remote.data.ConnectionState
import com.hch.remote.data.SendStatus
import com.hch.remote.ui.components.FitToHeight
import com.hch.remote.ui.components.SlimStatusStrip
import com.hch.remote.data.DeviceMode
import com.hch.remote.data.RemoteLayout
import com.hch.remote.data.Strings
import com.hch.remote.data.TvDevice
import com.hch.remote.ui.components.PowerConfirmDialog
import com.hch.remote.ui.components.RemotePad
import com.hch.remote.ui.components.StatusPill
import com.hch.remote.ui.theme.HchCyan
import com.hch.remote.ui.theme.LocalAppPalette
import com.hch.remote.ui.theme.StarGold
import com.hch.remote.ui.theme.StatusBadBg
import com.hch.remote.ui.theme.StatusBadText
import com.hch.remote.ui.theme.StatusGoodBg
import com.hch.remote.ui.theme.StatusGoodText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteScreen(
    state: MainUiState,
    showDevicePicker: Boolean,
    onDismissDevicePicker: () -> Unit,
    onSelectDevice: (Int) -> Unit,
    onSelectIds: (List<Int>, Boolean) -> Unit,
    onSetGroupMode: (Boolean) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onSaveGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onConnectDevices: (List<Int>) -> Unit,
    onPressKey: (String) -> Unit,
    onPerformAction: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSearchYouTube: (String) -> Unit,
    onSendUrl: (String) -> Unit,
    onPinCurrentApp: (String, String) -> Unit,
    onDeleteShortcut: (Int) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onToggleTouchpad: () -> Unit,
    onMovePointer: (Int, Int) -> Unit,
    onClickPointer: () -> Unit,
    onToggleRemoteOnly: (Boolean) -> Unit,
    onVoiceClick: () -> Unit,
    onNavigateToDevices: () -> Unit,
    onQuickScan: () -> Unit,
    onNavigateToMedia: () -> Unit,
    onStopCasting: () -> Unit = {}
) {
    val lang = state.prefs.lang
    val selected = state.devices.filter { it.id in state.prefs.selectedIds }
    val allControl = selected.isNotEmpty() && selected.all { it.mode != DeviceMode.CAST }
    val allRemote = selected.isNotEmpty() && selected.all { it.mode == DeviceMode.REMOTE }
    val supportsPointer = selected.any { it.mode == DeviceMode.LG }
    val powerEnabled = allControl && selected.size == 1
    val isTclLayout = when (state.prefs.remoteLayout) {
        RemoteLayout.TCL -> true
        RemoteLayout.FPT -> false
        RemoteLayout.AUTO -> selected.isNotEmpty() && selected.all { it.mode == DeviceMode.TCL }
    }
    val hasDisconnected = selected.isNotEmpty() && selected.any {
        it.mode != DeviceMode.CAST && it.state != ConnectionState.CONNECTED
    }

    var showPowerConfirm by remember { mutableStateOf(false) }
    var showSaveGroupDialog by remember { mutableStateOf(false) }
    var showAddShortcutDialog by remember { mutableStateOf(false) }

    if (showPowerConfirm && selected.size == 1) {
        PowerConfirmDialog(
            lang = lang,
            deviceName = selected.first().name,
            onConfirm = {
                showPowerConfirm = false
                onPressKey("POWER")
            },
            onDismiss = { showPowerConfirm = false }
        )
    }

    if (showSaveGroupDialog) {
        var groupName by remember { mutableStateOf(selected.joinToString(", ") { it.name }.take(30)) }
        AlertDialog(
            onDismissRequest = { showSaveGroupDialog = false },
            title = { Text(Strings.t(lang, "Lưu nhóm thiết bị", "Save device group")) },
            text = {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text(Strings.t(lang, "Tên nhóm", "Group name")) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveGroup(groupName)
                    showSaveGroupDialog = false
                }) { Text(Strings.t(lang, "Lưu", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveGroupDialog = false }) { Text(Strings.t(lang, "Hủy", "Cancel")) }
            }
        )
    }

    if (showAddShortcutDialog) {
        var name by remember { mutableStateOf("") }
        var appUrl by remember { mutableStateOf(selected.firstOrNull()?.currentApp.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showAddShortcutDialog = false },
            title = { Text(Strings.t(lang, "Ghim ứng dụng", "Pin app shortcut")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(Strings.t(lang, "Tên nút", "Button label")) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = appUrl,
                        onValueChange = { appUrl = it },
                        label = { Text(Strings.t(lang, "URL / Package app", "App URL / Package")) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPinCurrentApp(name, appUrl)
                        showAddShortcutDialog = false
                    },
                    enabled = name.isNotBlank() && appUrl.isNotBlank()
                ) { Text(Strings.t(lang, "Lưu", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddShortcutDialog = false }) { Text(Strings.t(lang, "Hủy", "Cancel")) }
            }
        )
    }

    var diagDevice by remember { mutableStateOf<TvDevice?>(null) }
    diagDevice?.let { d ->
        com.hch.remote.ui.components.DiagnoseDialog(lang = lang, device = d) { diagDevice = null }
    }
    if (showDevicePicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissDevicePicker,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = Strings.t(lang, "Chọn TV điều khiển", "Choose target TV"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                DeviceRailContent(
                    state = state,
                    selected = selected,
                    onSelectDevice = {
                        onSelectDevice(it)
                        if (!state.groupMode) onDismissDevicePicker()
                    },
                    onSelectIds = { ids, gm ->
                        onSelectIds(ids, gm)
                        if (!gm) onDismissDevicePicker()
                    },
                    onSetGroupMode = onSetGroupMode,
                    onToggleFavorite = onToggleFavorite,
                    onRequestSaveGroup = {
                        onDismissDevicePicker()
                        showSaveGroupDialog = true
                    },
                    onDeleteGroup = onDeleteGroup,
                    onNavigateToDevices = {
                        onDismissDevicePicker()
                        onNavigateToDevices()
                    }
                )
            }
        }
    }
    val fitState = remember { mutableStateOf(true) }
    val ledColor: Color = when (state.sendStatus) {
        SendStatus.SENDING -> Color(0xFFF59E0B)
        SendStatus.OK -> if (state.lastStatusViaIr) LocalAppPalette.current.accent else Color(0xFF22C55E)
        SendStatus.FAIL -> Color(0xFFEF4444)
        SendStatus.IDLE -> when {
            selected.isEmpty() -> Color(0xFF64748B)
            selected.any { it.state == ConnectionState.ERROR || it.state == ConnectionState.OFFLINE } -> Color(0xFFEF4444)
            selected.any { it.state == ConnectionState.CONNECTING || it.state == ConnectionState.RECONNECTING } -> Color(0xFFF59E0B)
            selected.all { it.state == ConnectionState.CONNECTED || it.state == ConnectionState.CAST } -> Color(0xFF22C55E)
            else -> Color(0xFF64748B)
        }
    }
    val onOpenDiagnose = {
        val target = selected.firstOrNull { it.state != ConnectionState.CONNECTED } ?: selected.firstOrNull()
        if (target != null) {
            diagDevice = target
        } else {
            onNavigateToDevices()
        }
    }

    if (state.remoteOnlyMode) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = selected.joinToString(", ") { it.name }.ifEmpty { "HCH Remote" },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val castCtx = androidx.compose.ui.platform.LocalContext.current
                    IconButton(onClick = {
                        if (!com.hch.remote.mirror.ScreenMirror.openCastPicker(castCtx)) {
                            android.widget.Toast.makeText(
                                castCtx,
                                Strings.t(lang, "Vuốt từ trên xuống, chọn Cast / Smart View / Phản chiếu màn hình", "Swipe down and tap Cast / Smart View / Screen mirroring"),
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }) {
                        Icon(Icons.Rounded.Cast, contentDescription = "Cast", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { fitState.value = !fitState.value }) {
                        Icon(
                            Icons.Rounded.FitScreen,
                            contentDescription = "Fit to screen",
                            tint = if (fitState.value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onToggleRemoteOnly(false) }) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit full screen")
                    }
                }
                val padContent: @Composable () -> Unit = {
                    RemotePad(
                        lang = lang,
                        skin = state.prefs.remoteSkin,
                        isTclLayout = isTclLayout,
                        touchpadMode = state.prefs.touchpadMode,
                        irSending = state.irSending,
                        controlEnabled = allControl,
                        powerEnabled = powerEnabled,
                        remoteAppsEnabled = allRemote,
                        shortcuts = state.shortcuts,
                        onPressKey = onPressKey,
                        onPowerClick = { showPowerConfirm = true },
                        onToggleTouchpad = onToggleTouchpad,
                        onLaunchApp = { onPerformAction("app:$it") },
                        onVoiceClick = onVoiceClick,
                        supportsPointer = supportsPointer,
                        onMovePointer = onMovePointer,
                        onClickPointer = onClickPointer,
                        ledColor = ledColor
                    )
                }
                if (fitState.value) {
                    // Vừa khít màn hình: tự thu nhỏ remote, không cần cuộn.
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        FitToHeight(modifier = Modifier.fillMaxSize(), content = padContent)
                    }
                } else {
                    // Kích thước thật: cuộn dọc.
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) { padContent() }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Slim real-time status & command feedback strip directly beneath Header
        SlimStatusStrip(
            lang = lang,
            selectedDevices = selected,
            sendStatus = state.sendStatus,
            lastStatusText = state.lastStatusText,
            lastStatusViaIr = state.lastStatusViaIr,
            isCasting = state.isAnyCasting,
            castingLabel = state.activeCastLabel,
            onStopCasting = onStopCasting,
            onDiagnose = onOpenDiagnose,
            onReconnect = if (hasDisconnected) {
                { onConnectDevices(selected.map { it.id }) }
            } else null
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 840.dp
            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        DeviceRailCard(
                            state = state,
                            selected = selected,
                            onSelectDevice = onSelectDevice,
                            onSelectIds = onSelectIds,
                            onSetGroupMode = onSetGroupMode,
                            onToggleFavorite = onToggleFavorite,
                            onRequestSaveGroup = { showSaveGroupDialog = true },
                            onDeleteGroup = onDeleteGroup,
                            onNavigateToDevices = onNavigateToDevices
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(360.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                            RemotePad(
                                lang = lang,
                                skin = state.prefs.remoteSkin,
                                isTclLayout = isTclLayout,
                                touchpadMode = state.prefs.touchpadMode,
                                irSending = state.irSending,
                                controlEnabled = allControl,
                                powerEnabled = powerEnabled,
                                remoteAppsEnabled = allRemote,
                                shortcuts = state.shortcuts,
                                onPressKey = onPressKey,
                                onPowerClick = { showPowerConfirm = true },
                                onToggleTouchpad = onToggleTouchpad,
                                onLaunchApp = { onPerformAction("app:$it") },
                                onVoiceClick = onVoiceClick,
                                supportsPointer = supportsPointer,
                                onMovePointer = onMovePointer,
                                onClickPointer = onClickPointer,
                                ledColor = ledColor
                            )
                            if (state.devices.isEmpty()) {
                                EmptyConnectTvCard(
                                    lang = lang,
                                    onConnectTv = onNavigateToDevices,
                                    onQuickScan = onQuickScan,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        QuickControlPanel(
                            state = state,
                            selected = selected,
                            allRemote = allRemote,
                            allControl = allControl,
                            onPerformAction = onPerformAction,
                            onSendText = onSendText,
                            onSearchYouTube = onSearchYouTube,
                            onSendUrl = onSendUrl,
                            onSetSleepTimer = onSetSleepTimer,
                            onOpenAddShortcut = { showAddShortcutDialog = true },
                            onDeleteShortcut = onDeleteShortcut,
                            onNavigateToMedia = onNavigateToMedia
                        )
                    }
                }
            } else {
                // Single-viewport fit: entire RemotePad visible without scrolling
                val viewportHeight = maxHeight
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(viewportHeight)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        FitToHeight(modifier = Modifier.fillMaxSize()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RemotePad(
                                    lang = lang,
                                    skin = state.prefs.remoteSkin,
                                    isTclLayout = isTclLayout,
                                    touchpadMode = state.prefs.touchpadMode,
                                    irSending = state.irSending,
                                    controlEnabled = allControl,
                                    powerEnabled = powerEnabled,
                                    remoteAppsEnabled = allRemote,
                                    shortcuts = state.shortcuts,
                                    onPressKey = onPressKey,
                                    onPowerClick = { showPowerConfirm = true },
                                    onToggleTouchpad = onToggleTouchpad,
                                    onLaunchApp = { onPerformAction("app:$it") },
                                    onVoiceClick = onVoiceClick,
                                    supportsPointer = supportsPointer,
                                    onMovePointer = onMovePointer,
                                    onClickPointer = onClickPointer,
                                    ledColor = ledColor
                                )
                            }
                        }

                        if (state.devices.isEmpty()) {
                            EmptyConnectTvCard(
                                lang = lang,
                                onConnectTv = onNavigateToDevices,
                                onQuickScan = onQuickScan,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (state.devices.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 16.dp)
                        ) {
                            QuickControlPanel(
                                state = state,
                                selected = selected,
                                allRemote = allRemote,
                                allControl = allControl,
                                onPerformAction = onPerformAction,
                                onSendText = onSendText,
                                onSearchYouTube = onSearchYouTube,
                                onSendUrl = onSendUrl,
                                onSetSleepTimer = onSetSleepTimer,
                                onOpenAddShortcut = { showAddShortcutDialog = true },
                                onDeleteShortcut = onDeleteShortcut,
                                onNavigateToMedia = onNavigateToMedia
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyConnectTvCard(
    lang: com.hch.remote.data.AppLang,
    onConnectTv: () -> Unit,
    onQuickScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.emptyCardBg,
        border = BorderStroke(1.5.dp, palette.emptyCardBorder),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = Strings.t(lang, "Chưa kết nối TV", "No TV connected"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.emptyCardTitle
                )
            }
            Text(
                text = Strings.t(
                    lang,
                    "Kết nối điện thoại và TV cùng Wi-Fi để điều khiển.",
                    "Keep phone and TV on the same Wi-Fi network."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = palette.emptyCardSubtitle,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
                Button(
                    onClick = onConnectTv,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.accentContrast
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_scan_cta")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = Strings.t(lang, "Kết nối TV", "Connect"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onQuickScan,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    border = BorderStroke(1.dp, palette.emptySecondaryBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_quick_scan_btn")
                ) {
                    Icon(Icons.Rounded.WifiFind, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = Strings.t(lang, "Quét LAN", "Scan LAN"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DisconnectedBanner(lang: com.hch.remote.data.AppLang, onDiagnose: () -> Unit, onReconnect: () -> Unit) {
    Surface(
        color = Color(0xFFC62828),
        contentColor = Color.White,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = Strings.t(lang, "Thiết bị chưa kết nối", "Device not connected"),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onDiagnose,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Text(Strings.t(lang, "Chẩn đoán", "Diagnose"))
            }
            TextButton(
                onClick = onReconnect,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(Strings.t(lang, "Kết nối lại", "Reconnect"))
            }
        }
    }
}

@Composable
private fun DeviceRailCard(
    state: MainUiState,
    selected: List<TvDevice>,
    onSelectDevice: (Int) -> Unit,
    onSelectIds: (List<Int>, Boolean) -> Unit,
    onSetGroupMode: (Boolean) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onRequestSaveGroup: () -> Unit,
    onDeleteGroup: (String) -> Unit,
    onNavigateToDevices: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = Strings.t(state.prefs.lang, "Thiết bị của tôi", "My devices"),
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = onNavigateToDevices) {
                    Icon(Icons.Rounded.Add, contentDescription = "Manage devices")
                }
            }
            DeviceRailContent(
                state, selected, onSelectDevice, onSelectIds, onSetGroupMode,
                onToggleFavorite, onRequestSaveGroup, onDeleteGroup, onNavigateToDevices
            )
        }
    }
}

@Composable
private fun DeviceRailContent(
    state: MainUiState,
    selected: List<TvDevice>,
    onSelectDevice: (Int) -> Unit,
    onSelectIds: (List<Int>, Boolean) -> Unit,
    onSetGroupMode: (Boolean) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onRequestSaveGroup: () -> Unit,
    onDeleteGroup: (String) -> Unit,
    onNavigateToDevices: () -> Unit
) {
    val lang = state.prefs.lang
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = !state.groupMode,
                onClick = { onSetGroupMode(false) },
                label = { Text(Strings.t(lang, "Một TV", "Single")) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = state.groupMode,
                onClick = { onSetGroupMode(true) },
                label = { Text(Strings.t(lang, "Chọn nhóm", "Group")) },
                modifier = Modifier.weight(1f)
            )
        }

        if (state.groupMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onSelectIds(state.devices.map { it.id }, true) },
                    modifier = Modifier.weight(1f)
                ) { Text(Strings.t(lang, "Tất cả", "All"), maxLines = 1) }
                OutlinedButton(
                    onClick = { onSelectIds(emptyList(), true) },
                    modifier = Modifier.weight(1f)
                ) { Text(Strings.t(lang, "Bỏ chọn", "Clear"), maxLines = 1) }
                Button(
                    onClick = onRequestSaveGroup,
                    enabled = selected.size >= 2,
                    modifier = Modifier.weight(1f)
                ) { Text(Strings.t(lang, "Lưu", "Save"), maxLines = 1) }
            }
        }

        val ordered = remember(state.devices, state.prefs.favoriteIds) {
            state.devices.sortedByDescending { it.id in state.prefs.favoriteIds }
        }
        ordered.forEach { d ->
            val isSelected = d.id in state.prefs.selectedIds
            val isFav = d.id in state.prefs.favoriteIds
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDevice(d.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = if (state.groupMode) {
                            if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank
                        } else Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(d.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${Strings.modeLabel(d.mode)} · ${Strings.stateLabel(lang, d.state)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(d.id) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) StarGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (state.groups.isNotEmpty()) {
            Text(
                text = Strings.t(lang, "Nhóm đã lưu", "Saved groups"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            state.groups.forEach { g ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectIds(g.ids, true) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Text("${g.name} · ${g.ids.size}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteGroup(g.name) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Delete group", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onNavigateToDevices,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(Strings.t(lang, "Tìm và quản lý thiết bị", "Find & manage devices"))
        }
    }
}

@Composable
private fun QuickControlPanel(
    state: MainUiState,
    selected: List<TvDevice>,
    allRemote: Boolean,
    allControl: Boolean,
    onPerformAction: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSearchYouTube: (String) -> Unit,
    onSendUrl: (String) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onOpenAddShortcut: () -> Unit,
    onDeleteShortcut: (Int) -> Unit,
    onNavigateToMedia: () -> Unit
) {
    val lang = state.prefs.lang
    var textInput by remember { mutableStateOf("") }
    var ytInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }

    // 1. Quick On/Off/Home/Mute + Status
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = Strings.t(lang, "Điều khiển nhanh", "Quick control"),
                    style = MaterialTheme.typography.titleMedium
                )
                val first = selected.firstOrNull()
                if (first != null) {
                    StatusPill(first.state, lang)
                }
            }

            if (selected.size == 1) {
                val d = selected.first()
                val infoParts = mutableListOf<String>()
                if (d.currentApp.isNotEmpty()) infoParts.add(d.currentApp)
                if (d.volumeMax > 0) infoParts.add("🔊 ${d.volumeLevel}/${d.volumeMax}")
                if (d.isOn != null) infoParts.add(if (d.isOn) Strings.t(lang, "Đang bật", "On") else Strings.t(lang, "Đang chờ", "Standby"))
                if (infoParts.isNotEmpty()) {
                    Text(infoParts.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onPerformAction("on") },
                    enabled = allRemote,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGoodBg, contentColor = StatusGoodText),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_all_on")
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.t(lang, "Bật hết", "All On"), maxLines = 1)
                }
                Button(
                    onClick = { onPerformAction("off") },
                    enabled = allRemote,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusBadBg, contentColor = StatusBadText),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("quick_all_off")
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.t(lang, "Tắt hết", "All Off"), maxLines = 1)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onPerformAction("key:HOME") },
                    enabled = allControl,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.t(lang, "Trang chủ", "Home"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onPerformAction("key:VOLUME_MUTE") },
                    enabled = allControl,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeMute, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.t(lang, "Im lặng", "Mute"), maxLines = 1)
                }
            }

            if (selected.any { it.mode == DeviceMode.TCL }) {
                Text(
                    text = Strings.t(lang, "TCL: dùng phím nguồn trên remote; chưa hỗ trợ bật/tắt độc lập và mở app.", "TCL: use the remote power toggle; discrete on/off & apps unsupported."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Pinned app shortcuts
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(Strings.t(lang, "Ứng dụng yêu thích", "Favorite apps"), style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = onOpenAddShortcut) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.t(lang, "Thêm", "Add"))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.shortcuts.forEach { s ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { onPerformAction("app:${s.appUrl}") },
                            enabled = allRemote,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDeleteShortcut(s.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete shortcut", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    // 2. Send Text, YouTube Search, URL Cast
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
            Text(Strings.t(lang, "Nhập liệu & gửi link", "Text, YouTube & Links"), style = MaterialTheme.typography.titleMedium)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text(Strings.t(lang, "Gửi chữ lên TV", "Type on TV")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onSendText(textInput); textInput = "" },
                    enabled = allRemote && textInput.isNotBlank()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send text")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = ytInput,
                    onValueChange = { ytInput = it },
                    label = { Text(Strings.t(lang, "Tìm trên YouTube", "Search YouTube")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onSearchYouTube(ytInput); ytInput = "" },
                    enabled = allRemote && ytInput.isNotBlank()
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search YouTube")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text(Strings.t(lang, "Gửi link (https://...)", "Send link (https://...)")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onSendUrl(urlInput); urlInput = "" },
                    enabled = selected.isNotEmpty() && urlInput.isNotBlank()
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = "Open link")
                }
            }

            OutlinedButton(
                onClick = onNavigateToMedia,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(Strings.t(lang, "Phát ảnh / video / nhạc lên TV", "Cast photos / videos / music"))
            }
        }
    }

    // 3. Sleep timer
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(Strings.t(lang, "Hẹn giờ tắt nhanh", "Quick sleep timer"), style = MaterialTheme.typography.titleMedium)
                val activeSecs = selected.mapNotNull { state.sleepTimersSeconds[it.id] }.maxOrNull()
                if (activeSecs != null && activeSecs > 0) {
                    val mins = (activeSecs + 59) / 60
                    Text("${mins}′", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(30, 60, 90, 0).forEach { min ->
                    OutlinedButton(
                        onClick = { onSetSleepTimer(min) },
                        enabled = allRemote,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (min == 0) "✕" else "${min}′", maxLines = 1)
                    }
                }
            }
        }
    }
}
