package com.hch.remote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.Troubleshoot
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hch.remote.R
import com.hch.remote.data.AppLang
import com.hch.remote.data.ConnectionState
import com.hch.remote.data.SendStatus
import com.hch.remote.data.Strings
import com.hch.remote.data.ThemeMode
import com.hch.remote.data.TvDevice
import com.hch.remote.ui.theme.DawnPrimary
import com.hch.remote.ui.theme.DayPrimary
import com.hch.remote.ui.theme.DuskPrimary
import com.hch.remote.ui.theme.HchCyan
import com.hch.remote.ui.theme.JetBrainsMono
import com.hch.remote.ui.theme.LocalAppPalette
import com.hch.remote.ui.theme.LocalChromeColor
import com.hch.remote.ui.theme.LocalIsDarkTheme
import com.hch.remote.ui.theme.NightChrome
import com.hch.remote.ui.theme.StatusCast
import com.hch.remote.ui.theme.StatusConnected
import com.hch.remote.ui.theme.StatusConnecting
import com.hch.remote.ui.theme.StatusError
import com.hch.remote.ui.theme.StatusPairing
import com.hch.remote.ui.theme.StatusUnknown

fun statusColor(state: ConnectionState): Color = when (state) {
    ConnectionState.CONNECTED -> StatusConnected
    ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> StatusConnecting
    ConnectionState.PAIRING -> StatusPairing
    ConnectionState.ERROR, ConnectionState.OFFLINE -> StatusError
    ConnectionState.CAST -> StatusCast
    ConnectionState.UNKNOWN -> StatusUnknown
}

@Composable
fun StatusPill(
    state: ConnectionState,
    lang: AppLang,
    extraText: String = "",
    modifier: Modifier = Modifier
) {
    val bg = statusColor(state)
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = Strings.stateLabel(lang, state) + extraText,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun HchTopBar(
    lang: AppLang,
    themeMode: ThemeMode,
    selectedDevices: List<TvDevice>,
    isRemoteScreen: Boolean,
    remoteOnlyMode: Boolean,
    isCasting: Boolean = false,
    onStopCasting: () -> Unit = {},
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleRemoteOnly: () -> Unit,
    onTapDeviceChip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val chromeColor = palette.chrome
    var themeMenuExpanded by remember { mutableStateOf(false) }
    var castMenuExpanded by remember { mutableStateOf(false) }
    val allConnected = selectedDevices.isNotEmpty() && selectedDevices.all {
        it.state == ConnectionState.CONNECTED || it.state == ConnectionState.CAST
    }
    val anyConnecting = selectedDevices.any {
        it.state == ConnectionState.CONNECTING || it.state == ConnectionState.RECONNECTING || it.state == ConnectionState.PAIRING
    }
    val dotColor by animateColorAsState(
        targetValue = when {
            selectedDevices.isEmpty() -> StatusUnknown
            allConnected -> StatusConnected
            anyConnecting -> StatusConnecting
            else -> StatusError
        },
        animationSpec = tween(220),
        label = "header_status_dot"
    )
    val tvLabel = when (selectedDevices.size) {
        0 -> Strings.t(lang, "Chọn TV", "Select TV")
        1 -> selectedDevices.first().name
        else -> Strings.t(lang, "${selectedDevices.size} TV", "${selectedDevices.size} TVs")
    }
    val contentColor = MaterialTheme.colorScheme.onSurface
    val subtleColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = chromeColor,
        contentColor = contentColor,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Dedicated status bar & cutout area cleanly separated from TopAppBar controls
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .heightIn(min = 54.dp)
                    .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
            ) {
            Image(
                painter = painterResource(id = R.drawable.hch_logo),
                contentDescription = stringResource(R.string.cd_app_logo),
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .padding(2.dp)
            )
            Spacer(Modifier.width(8.dp))

            // Active TV chip gets the full remaining space (no competing Spacer weight)
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.chipBg,
                    border = BorderStroke(
                        1.dp,
                        if (allConnected) StatusConnected.copy(alpha = 0.55f)
                        else palette.chromeDivider
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onTapDeviceChip)
                        .testTag("top_device_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = tvLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = subtleColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Cast / screen mirroring button (shows active indicator & quick stop menu when casting)
            val castCtx = androidx.compose.ui.platform.LocalContext.current
            fun launchCastPicker() {
                if (!com.hch.remote.mirror.ScreenMirror.openCastPicker(castCtx)) {
                    android.widget.Toast.makeText(
                        castCtx,
                        Strings.t(
                            lang,
                            "Vuốt từ trên xuống, chọn Cast / Smart View / Phản chiếu màn hình",
                            "Swipe down and tap Cast / Smart View / Screen mirroring"
                        ),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
            Box {
                IconButton(
                    onClick = {
                        if (isCasting) castMenuExpanded = true else launchCastPicker()
                    },
                    modifier = Modifier.testTag("cast_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isCasting) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                            contentDescription = if (isCasting) {
                                Strings.t(lang, "Đang chiếu màn hình - chạm để tùy chọn", "Mirroring active - tap for options")
                            } else {
                                Strings.t(lang, "Chiếu màn hình lên TV", "Mirror screen to TV")
                            },
                            tint = if (isCasting) palette.accent else subtleColor,
                            modifier = Modifier.size(22.dp)
                        )
                        if (isCasting) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(StatusConnected)
                                    .border(1.dp, chromeColor, CircleShape)
                            )
                        }
                    }
                }
                DropdownMenu(
                    expanded = castMenuExpanded,
                    onDismissRequest = { castMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = Strings.t(lang, "Ngưng chiếu màn hình", "Stop mirroring"),
                                color = StatusError,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.StopScreenShare,
                                contentDescription = null,
                                tint = StatusError,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            castMenuExpanded = false
                            onStopCasting()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(Strings.t(lang, "Đổi TV / Cài đặt Cast", "Switch TV / Cast settings"))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Cast,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            castMenuExpanded = false
                            launchCastPicker()
                        }
                    )
                }
            }

            // Auto-by-time / manual 4-color + Dark Mode theme picker
            Box {
                val themeCd = stringResource(R.string.cd_theme)
                IconButton(
                    onClick = { themeMenuExpanded = true },
                    modifier = Modifier
                        .semantics { contentDescription = themeCd }
                        .testTag("theme_menu_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.chipBg,
                        border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.72f)),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ThemeFourColorSwatch(size = 15.dp)
                        }
                    }
                }
                DropdownMenu(
                    expanded = themeMenuExpanded,
                    onDismissRequest = { themeMenuExpanded = false }
                ) {
                    val orderedModes = listOf(
                        ThemeMode.AUTO,
                        ThemeMode.DAWN,
                        ThemeMode.DAY,
                        ThemeMode.DUSK,
                        ThemeMode.NIGHT,
                        ThemeMode.SYSTEM
                    )
                    orderedModes.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = Strings.themeLabel(lang, mode),
                                    fontWeight = if (mode == themeMode) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                ThemeModeSwatch(mode = mode)
                            },
                            trailingIcon = {
                                if (mode == themeMode) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                themeMenuExpanded = false
                                onSelectTheme(mode)
                            }
                        )
                    }
                }
            }

            if (isRemoteScreen) {
                IconButton(
                    onClick = onToggleRemoteOnly,
                    modifier = Modifier.testTag("fullscreen_toggle_button")
                ) {
                    Icon(
                        imageVector = if (remoteOnlyMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(R.string.cd_fullscreen),
                        tint = subtleColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.chromeDivider)
            )
        }
    }
}

@Composable
fun ThemeFourColorSwatch(size: androidx.compose.ui.unit.Dp = 16.dp) {
    val dotSize = size * 0.43f
    val gap = size * 0.14f
    Column(
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(DawnPrimary)
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(DayPrimary)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(DuskPrimary)
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(NightChrome)
                    .border(0.8.dp, HchCyan, CircleShape)
            )
        }
    }
}

@Composable
fun ThemeModeSwatch(mode: ThemeMode) {
    when (mode) {
        ThemeMode.AUTO -> Box(contentAlignment = Alignment.Center, modifier = Modifier.size(18.dp)) {
            ThemeFourColorSwatch(size = 15.dp)
        }
        ThemeMode.DAWN -> Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(DawnPrimary)
                .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        )
        ThemeMode.DAY -> Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(DayPrimary)
                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
        ThemeMode.DUSK -> Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(DuskPrimary)
                .border(1.dp, Color(0xFFFFF8F0), CircleShape)
        )
        ThemeMode.NIGHT -> Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(NightChrome)
                .border(1.5.dp, HchCyan, CircleShape)
        )
        ThemeMode.SYSTEM -> Icon(
            imageVector = Icons.Rounded.DarkMode,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Slim real-time command/connection feedback strip placed right under the Header.
 * Tapping it opens Connection Diagnostics immediately.
 */
@Composable
fun SlimStatusStrip(
    lang: AppLang,
    selectedDevices: List<TvDevice>,
    sendStatus: SendStatus,
    lastStatusText: String,
    lastStatusViaIr: Boolean,
    isCasting: Boolean = false,
    castingLabel: String = "",
    onStopCasting: () -> Unit = {},
    onDiagnose: () -> Unit,
    onReconnect: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val hasError = selectedDevices.any { it.state == ConnectionState.ERROR || it.state == ConnectionState.OFFLINE }
    val isReconnecting = selectedDevices.any { it.state == ConnectionState.RECONNECTING || it.state == ConnectionState.CONNECTING }
    val isPairing = selectedDevices.any { it.state == ConnectionState.PAIRING }
    val allConnected = selectedDevices.isNotEmpty() && selectedDevices.all {
        it.state == ConnectionState.CONNECTED || it.state == ConnectionState.CAST
    }

    val (dotColor, message) = when {
        isCasting -> {
            val target = castingLabel.ifBlank { Strings.t(lang, "Màn hình điện thoại", "Phone screen") }
            StatusConnected to Strings.t(lang, "Đang chiếu: $target", "Casting: $target")
        }
        sendStatus == SendStatus.FAIL && lastStatusText.isNotBlank() -> StatusError to lastStatusText
        sendStatus == SendStatus.OK && lastStatusText.isNotBlank() ->
            (if (lastStatusViaIr) palette.accent else StatusConnected) to lastStatusText
        sendStatus == SendStatus.SENDING -> StatusConnecting to Strings.t(lang, "Đang gửi lệnh...", "Sending command...")
        selectedDevices.isEmpty() -> StatusUnknown to Strings.t(lang, "Chưa kết nối TV • Chạm để kiểm tra", "No TV connected • Tap to check")
        isPairing -> StatusPairing to Strings.t(lang, "Đang chờ ghép nối PIN...", "Waiting for PIN pairing...")
        isReconnecting -> StatusConnecting to Strings.t(lang, "Đang kết nối lại...", "Reconnecting...")
        hasError -> StatusError to Strings.t(lang, "Mất kết nối LAN • Chạm để chẩn đoán", "LAN disconnected • Tap to diagnose")
        allConnected -> {
            val d = selectedDevices.first()
            val label = if (selectedDevices.size == 1 && d.mode.displayLabel.isNotBlank()) {
                Strings.t(lang, "Đã kết nối • ${d.mode.displayLabel}", "Connected • ${d.mode.displayLabel}")
            } else {
                Strings.t(lang, "Đã kết nối LAN", "LAN connected")
            }
            StatusConnected to label
        }
        else -> StatusUnknown to Strings.t(lang, "Chưa sẵn sàng • Chạm để chẩn đoán", "Not ready • Tap to diagnose")
    }

    val bgColor by animateColorAsState(
        targetValue = when {
            isCasting -> StatusConnected.copy(alpha = if (isDark) 0.16f else 0.12f)
            dotColor == StatusError -> StatusError.copy(alpha = if (isDark) 0.14f else 0.10f)
            dotColor == StatusConnecting || dotColor == StatusPairing -> StatusConnecting.copy(alpha = if (isDark) 0.14f else 0.10f)
            lastStatusViaIr && sendStatus == SendStatus.OK -> palette.accent.copy(alpha = 0.14f)
            else -> palette.statusStripBg
        },
        animationSpec = tween(200),
        label = "status_strip_bg"
    )
    val animatedDot by animateColorAsState(dotColor, tween(200), label = "status_strip_dot")
    val showRetry = !isCasting && onReconnect != null && hasError && !isReconnecting && selectedDevices.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .clickable(onClick = onDiagnose)
            .testTag("slim_status_strip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(
                    start = 16.dp,
                    end = if (showRetry) 4.dp else 12.dp,
                    top = if (showRetry || isCasting) 0.dp else 8.dp,
                    bottom = if (showRetry || isCasting) 0.dp else 8.dp
                )
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(animatedDot)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isCasting || dotColor == StatusError || lastStatusViaIr) FontWeight.SemiBold else FontWeight.Medium,
                color = when {
                    isCasting -> if (isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
                    dotColor == StatusError -> if (isDark) Color(0xFFFCA5A5) else StatusError
                    dotColor == StatusConnecting || dotColor == StatusPairing -> if (isDark) Color(0xFFFCD34D) else StatusConnecting
                    lastStatusViaIr && sendStatus == SendStatus.OK -> palette.accent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            if (isCasting) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StatusError.copy(alpha = if (isDark) 0.22f else 0.12f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onStopCasting)
                        .testTag("stop_cast_strip_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StopScreenShare,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFCA5A5) else StatusError,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = Strings.t(lang, "Tắt chiếu", "Stop"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFFCA5A5) else StatusError,
                            maxLines = 1
                        )
                    }
                }
            } else if (showRetry) {
                IconButton(
                    onClick = onReconnect!!,
                    modifier = Modifier.testTag("status_strip_retry")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = Strings.t(lang, "Kết nối lại", "Reconnect"),
                        tint = if (isDark) Color(0xFFFCA5A5) else StatusError,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Troubleshoot,
                    contentDescription = Strings.t(lang, "Chẩn đoán kết nối", "Diagnose connection"),
                    tint = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.chromeDivider.copy(alpha = 0.7f))
        )
    }
}

@Composable
fun PairingPinDialog(
    lang: AppLang,
    deviceName: String,
    secondsLeft: Int,
    error: String,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { Icon(Icons.Rounded.Tv, contentDescription = null) },
        title = {
            Text(Strings.t(lang, "Ghép nối $deviceName", "Pair $deviceName"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = Strings.t(
                        lang,
                        "Nhập mã 6 ký tự (0–9, A–F) hiển thị trên TV. Còn lại: ${secondsLeft}s",
                        "Enter the 6-character code (0–9, A–F) shown on TV. Time left: ${secondsLeft}s"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it.uppercase() },
                    label = { Text("PIN (6 hex)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pairing_pin_input")
                )
                if (error.isNotEmpty()) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pin) },
                enabled = pin.length == 6,
                modifier = Modifier.testTag("pairing_submit_button")
            ) {
                Text(Strings.t(lang, "Xác nhận", "Confirm"))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(Strings.t(lang, "Hủy", "Cancel"))
            }
        }
    )
}

@Composable
fun PinPromptDialog(
    lang: AppLang,
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    text = Strings.t(lang, "Mã PIN phụ huynh (4–8 chữ số). Lần đầu là đặt mã mới.", "Parental PIN (4–8 digits). First time sets a new PIN."),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pin) },
                enabled = pin.length in 4..8
            ) {
                Text(Strings.t(lang, "Xác nhận", "OK"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(Strings.t(lang, "Hủy", "Cancel")) }
        }
    )
}

@Composable
fun PowerConfirmDialog(
    lang: AppLang,
    deviceName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.t(lang, "Nguồn TV", "TV Power")) },
        text = {
            Text(Strings.t(lang, "Đổi trạng thái nguồn của $deviceName?", "Toggle power state for $deviceName?"))
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("power_confirm_button")) {
                Text(Strings.t(lang, "Gửi lệnh", "Send"))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(Strings.t(lang, "Hủy", "Cancel"))
            }
        }
    )
}

@Composable
fun ToastOverlay(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (message.isBlank()) return
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
            }
        }
    }
}
