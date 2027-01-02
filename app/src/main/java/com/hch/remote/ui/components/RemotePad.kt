package com.hch.remote.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hch.remote.R
import com.hch.remote.data.AppLang
import com.hch.remote.data.AppShortcut
import com.hch.remote.data.RemoteSkin
import com.hch.remote.data.Strings
import com.hch.remote.ui.theme.HchCyan
import com.hch.remote.ui.theme.LocalAppPalette
import com.hch.remote.ui.theme.PowerSoftRed
import com.hch.remote.ui.theme.RemoteGreyBodyBottom
import com.hch.remote.ui.theme.RemoteGreyBodyTop
import com.hch.remote.ui.theme.RemoteGreyButton
import com.hch.remote.ui.theme.RemoteGreyOk
import com.hch.remote.ui.theme.RemoteGreyRing
import com.hch.remote.ui.theme.RemoteGreyRingIcon
import com.hch.remote.ui.theme.RemoteGreyRocker
import com.hch.remote.ui.theme.TclBlue
import com.hch.remote.ui.theme.TclGreen
import com.hch.remote.ui.theme.TclRed
import com.hch.remote.ui.theme.TclYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun RemotePad(
    lang: AppLang,
    skin: RemoteSkin,
    isTclLayout: Boolean,
    touchpadMode: Boolean,
    irSending: Boolean,
    controlEnabled: Boolean,
    powerEnabled: Boolean,
    remoteAppsEnabled: Boolean,
    shortcuts: List<AppShortcut>,
    onPressKey: (String) -> Unit,
    onPowerClick: () -> Unit,
    onToggleTouchpad: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onVoiceClick: () -> Unit,
    supportsPointer: Boolean = false,
    onMovePointer: (Int, Int) -> Unit = { _, _ -> },
    onClickPointer: () -> Unit = {},
    ledColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val isGrey = skin == RemoteSkin.GREY
    val useDarkColors = isGrey || palette.isDark
    val bodyBrush = if (isGrey) {
        Brush.verticalGradient(listOf(RemoteGreyBodyTop, RemoteGreyBodyBottom))
    } else {
        Brush.verticalGradient(listOf(palette.remoteBodyTop, palette.remoteBodyBottom))
    }
    val bodyBorderTop = if (isGrey) Color.White.copy(alpha = 0.55f) else palette.remoteBorderTop
    val bodyBorderBottom = if (isGrey) Color(0xFF4B525C) else palette.remoteBorderBottom
    val btnBg = if (isGrey) RemoteGreyButton else palette.remoteButton
    val btnTopBg = if (isGrey) Color(0xFF323B4B) else palette.remoteButtonTop
    val btnBorder = if (isGrey) Color(0xFF4D586B) else palette.remoteButtonBorder
    val btnText = if (isGrey) Color.White else palette.remoteButtonText
    val labelMuted = if (isGrey) Color(0xFF1A2029) else palette.remoteLabelMuted
    val rockerTop = if (isGrey) Color(0xFF727A85) else palette.remoteRockerTop
    val rockerBg = if (isGrey) RemoteGreyRocker else palette.remoteRocker
    val rockerBorder = if (isGrey) Color(0xFF939AA4) else palette.remoteRockerBorder
    val rockerIcon = if (isGrey) Color.White else palette.remoteRockerIcon
    val rockerLabel = if (isGrey) Color(0xFFE2E8F0) else palette.remoteRockerLabel
    val ringBg = if (isGrey) RemoteGreyRing else palette.remoteRing
    val ringIconTint = if (isGrey) RemoteGreyRingIcon else palette.remoteRingIcon
    val ringBorderTop = if (isGrey) Color.White else palette.remoteRingBorderTop
    val ringBorderBottom = if (isGrey) Color(0xFFB4BCC7) else palette.remoteRingBorderBottom
    val okBg = if (isGrey) RemoteGreyOk else palette.remoteOk
    val okBorder = if (isGrey) HchCyan else palette.remoteOkBorder
    val okText = if (isGrey) Color.White else palette.remoteOkText
    val accent = if (isGrey) HchCyan else palette.accent
    val micBg = if (isGrey) Color(0xFF0C2D42) else palette.remoteMicBg
    val micTint = if (isGrey) HchCyan else palette.remoteMicTint
    val pinnedBg = if (isGrey) Color(0xFF0C2D42) else palette.remotePinnedBg
    val pinnedTextColor = if (isGrey) Color(0xFFB3E8FC) else palette.remotePinnedText
    val shadowAlpha = if (useDarkColors) 0.62f else 0.28f
    val bodyElevation = if (useDarkColors) 14.dp else 10.dp
    val powerBg = PowerSoftRed
    val powerTint = Color.White
    val inactiveLed = if (useDarkColors) Color(0xFF47161B) else Color(0xFF64748B)
    val irColor by animateColorAsState(if (irSending) PowerSoftRed else inactiveLed, label = "ir_led")
    val resolvedLed = ledColor ?: irColor
    var showNumpad by remember { mutableStateOf(false) }

    if (!isTclLayout) {
        FptPlayRemotePad(
            lang = lang,
            touchpadMode = touchpadMode,
            controlEnabled = controlEnabled,
            powerEnabled = powerEnabled,
            remoteAppsEnabled = remoteAppsEnabled,
            shortcuts = shortcuts,
            onPressKey = onPressKey,
            onPowerClick = onPowerClick,
            onToggleTouchpad = onToggleTouchpad,
            onLaunchApp = onLaunchApp,
            onVoiceClick = onVoiceClick,
            supportsPointer = supportsPointer,
            onMovePointer = onMovePointer,
            onClickPointer = onClickPointer,
            ledColor = resolvedLed,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .widthIn(max = 352.dp)
            .fillMaxWidth()
            .shadow(
                elevation = bodyElevation,
                shape = RoundedCornerShape(32.dp),
                ambientColor = Color.Black.copy(alpha = shadowAlpha),
                spotColor = Color.Black.copy(alpha = shadowAlpha)
            )
            .clip(RoundedCornerShape(32.dp))
            .background(bodyBrush)
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(listOf(bodyBorderTop, bodyBorderBottom)),
                shape = RoundedCornerShape(32.dp)
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // ===== Top Row: Power (#EF4444) Left | Status LED Center | Mute Right =====
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RoundRemoteButton(
                    icon = Icons.Rounded.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_power),
                    bg = powerBg,
                    bgTop = Color(0xFFF87171),
                    borderColor = Color(0xFFFCA5A5).copy(alpha = 0.45f),
                    tint = powerTint,
                    enabled = powerEnabled,
                    testTag = "btn_power",
                    size = 48.dp,
                    rippleColor = accent,
                    onClick = onPowerClick
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .drawBehind {
                                drawCircle(
                                    color = resolvedLed.copy(alpha = 0.35f),
                                    radius = size.minDimension * 0.95f
                                )
                            }
                            .clip(CircleShape)
                            .background(resolvedLed)
                    )
                    Text(
                        text = if (isTclLayout) "SMART TV" else "HCH",
                        color = labelMuted,
                        letterSpacing = 2.5.sp,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                RoundRemoteButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeMute,
                    contentDescription = stringResource(R.string.cd_mute),
                    bg = btnBg,
                    bgTop = btnTopBg,
                    borderColor = btnBorder,
                    tint = btnText,
                    enabled = controlEnabled,
                    testTag = "btn_mute",
                    size = 48.dp,
                    rippleColor = accent
                ) { onPressKey("VOLUME_MUTE") }
            }

            // ===== Center Navigation: Enlarged D-Pad (218dp) or Touchpad =====
            if (!isTclLayout && touchpadMode) {
                SwipeTouchpad(
                    lang = lang,
                    bg = ringBg,
                    borderColor = accent.copy(alpha = if (supportsPointer) 0.72f else 0.45f),
                    accentColor = accent,
                    textColor = if (useDarkColors) Color(0xFFE2E8F0) else labelMuted,
                    supportsPointer = supportsPointer,
                    enabled = controlEnabled,
                    onPressKey = onPressKey,
                    onMovePointer = onMovePointer,
                    onClickPointer = onClickPointer
                )
            } else {
                DPadRing(
                    ringBg = ringBg,
                    ringBorderTop = ringBorderTop,
                    ringBorderBottom = ringBorderBottom,
                    iconTint = ringIconTint,
                    okBg = okBg,
                    okBorder = okBorder,
                    okText = okText,
                    rippleColor = accent,
                    isDarkSurface = useDarkColors,
                    enabled = controlEnabled,
                    onPressKey = onPressKey
                )
            }

            // ===== Prominent Circular Mic Button directly below D-Pad =====
            MicHeroButton(
                contentDescription = stringResource(R.string.cd_mic),
                accent = accent,
                activeBg = micBg,
                activeTint = micTint,
                inactiveBg = btnBg,
                inactiveBorder = btnBorder,
                inactiveTint = micTint.copy(alpha = 0.88f),
                enabled = remoteAppsEnabled || isTclLayout && controlEnabled,
                onClick = onVoiceClick
            )

            // ===== Symmetric 3-Column Control Cluster: VOL Pill | Home / Back | CH Pill =====
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                VerticalPillRocker(
                    label = "VOL",
                    bgTop = rockerTop,
                    bg = rockerBg,
                    borderColor = rockerBorder,
                    iconTint = rockerIcon,
                    labelTint = rockerLabel,
                    isDarkSurface = useDarkColors,
                    enabled = controlEnabled,
                    onUp = { onPressKey("VOLUME_UP") },
                    onDown = { onPressKey("VOLUME_DOWN") },
                    tagPrefix = "vol"
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RoundRemoteButton(
                        icon = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.cd_home),
                        bg = btnBg,
                        bgTop = btnTopBg,
                        borderColor = btnBorder,
                        tint = btnText,
                        enabled = controlEnabled,
                        testTag = "btn_home",
                        size = 48.dp,
                        rippleColor = accent
                    ) { onPressKey("HOME") }

                    RoundRemoteButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        bg = btnBg,
                        bgTop = btnTopBg,
                        borderColor = btnBorder,
                        tint = btnText,
                        enabled = controlEnabled,
                        testTag = "btn_back",
                        size = 48.dp,
                        rippleColor = accent
                    ) { onPressKey("BACK") }
                }

                VerticalPillRocker(
                    label = "CH",
                    bgTop = rockerTop,
                    bg = rockerBg,
                    borderColor = rockerBorder,
                    iconTint = rockerIcon,
                    labelTint = rockerLabel,
                    isDarkSurface = useDarkColors,
                    enabled = controlEnabled,
                    onUp = { onPressKey("CHANNEL_UP") },
                    onDown = { onPressKey("CHANNEL_DOWN") },
                    tagPrefix = "ch"
                )
            }

            // ===== Secondary Utility Row (all Material Symbols Rounded) =====
            if (isTclLayout) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundRemoteButton(Icons.Rounded.Input, "Input", btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_source", size = 48.dp, rippleColor = accent) { onPressKey("SOURCE") }
                    RoundRemoteButton(Icons.Rounded.Menu, stringResource(R.string.cd_menu), btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_menu", size = 48.dp, rippleColor = accent) { onPressKey("MENU") }
                    RoundRemoteButton(Icons.Rounded.Info, "Info", btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_info", size = 48.dp, rippleColor = accent) { onPressKey("INFO") }
                    RoundRemoteButton(
                        icon = Icons.Rounded.Dialpad,
                        contentDescription = "123",
                        bg = if (showNumpad) pinnedBg else btnBg,
                        bgTop = if (showNumpad) pinnedBg else btnTopBg,
                        borderColor = if (showNumpad) accent else btnBorder,
                        tint = if (showNumpad) micTint else btnText,
                        enabled = controlEnabled,
                        testTag = "btn_numpad_toggle",
                        size = 48.dp,
                        rippleColor = accent
                    ) { showNumpad = !showNumpad }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundRemoteButton(
                        icon = Icons.Rounded.TouchApp,
                        contentDescription = stringResource(R.string.cd_touchpad),
                        bg = if (touchpadMode) pinnedBg else btnBg,
                        bgTop = if (touchpadMode) pinnedBg else btnTopBg,
                        borderColor = if (touchpadMode) accent else btnBorder,
                        tint = if (touchpadMode) micTint else btnText,
                        enabled = true,
                        testTag = "btn_touchpad_toggle",
                        size = 48.dp,
                        rippleColor = accent,
                        onClick = onToggleTouchpad
                    )
                    RoundRemoteButton(Icons.Rounded.Settings, stringResource(R.string.cd_settings), btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_settings", size = 48.dp, rippleColor = accent) { onPressKey("SETTINGS") }
                    RoundRemoteButton(Icons.Rounded.Menu, stringResource(R.string.cd_menu), btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_menu", size = 48.dp, rippleColor = accent) { onPressKey("MENU") }
                    RoundRemoteButton(
                        icon = Icons.Rounded.Dialpad,
                        contentDescription = Strings.t(lang, "Phím số 123", "123 Numpad"),
                        bg = if (showNumpad) pinnedBg else btnBg,
                        bgTop = if (showNumpad) pinnedBg else btnTopBg,
                        borderColor = if (showNumpad) accent else btnBorder,
                        tint = if (showNumpad) micTint else btnText,
                        enabled = true,
                        testTag = "btn_numpad_toggle",
                        size = 48.dp,
                        rippleColor = accent
                    ) { showNumpad = !showNumpad }
                }
            }

            AnimatedVisibility(visible = showNumpad) {
                NumberPadGrid(
                    bg = btnBg,
                    bgTop = btnTopBg,
                    borderColor = btnBorder,
                    textTint = btnText,
                    rippleColor = accent,
                    enabled = controlEnabled,
                    includeMuteDel = !isTclLayout,
                    onPressKey = onPressKey
                )
            }

            // ===== Media Playback Row =====
            MediaRow(btnBg, btnTopBg, btnBorder, btnText, accent, controlEnabled, onPressKey)

            // ===== TCL Extras or Pinned Apps =====
            if (isTclLayout) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundRemoteButton(Icons.Rounded.Tv, "Smart TV", btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_smarttv", size = 48.dp, rippleColor = accent) { onPressKey("SMARTTV") }
                    RoundRemoteButton(Icons.Rounded.Settings, stringResource(R.string.cd_settings), btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_settings", size = 48.dp, rippleColor = accent) { onPressKey("SETTINGS") }
                    RoundRemoteButton(Icons.Rounded.SmartDisplay, "TV", btnBg, btnTopBg, btnBorder, btnText, controlEnabled, "btn_tv", size = 48.dp, rippleColor = accent) { onPressKey("TV") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "RED" to TclRed,
                        "GREEN" to TclGreen,
                        "YELLOW" to TclYellow,
                        "BLUE" to TclBlue
                    ).forEach { (key, col) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable(enabled = controlEnabled) { onPressKey(key) }
                                .testTag("btn_tcl_${key.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (controlEnabled) col else col.copy(alpha = 0.35f))
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TactilePillButton("YouTube", btnBg, btnBorder, controlEnabled, Modifier.weight(1f), textColor = btnText) { onPressKey("YOUTUBE") }
                        TactilePillButton(Strings.t(lang, "Ứng dụng", "Apps"), btnBg, btnBorder, controlEnabled, Modifier.weight(1f), textColor = btnText) { onPressKey("ALLAPP") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TactilePillButton(Strings.t(lang, "Cửa hàng", "Store"), btnBg, btnBorder, controlEnabled, Modifier.weight(1f), textColor = btnText) { onPressKey("APPSTORE") }
                        TactilePillButton(Strings.t(lang, "Hướng dẫn", "Guide"), btnBg, btnBorder, controlEnabled, Modifier.weight(1f), textColor = btnText) { onPressKey("GUIDE") }
                    }
                }
            } else if (shortcuts.isNotEmpty()) {
                shortcuts.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { s ->
                            TactilePillButton(
                                text = s.name,
                                bg = if (remoteAppsEnabled) pinnedBg else btnBg,
                                borderColor = if (remoteAppsEnabled) accent.copy(alpha = 0.65f) else btnBorder,
                                textColor = if (remoteAppsEnabled) pinnedTextColor else btnText.copy(alpha = 0.85f),
                                enabled = remoteAppsEnabled,
                                modifier = Modifier.weight(1f)
                            ) { onLaunchApp(s.appUrl) }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DPadRing(
    ringBg: Color,
    ringBorderTop: Color,
    ringBorderBottom: Color,
    iconTint: Color,
    okBg: Color,
    okBorder: Color,
    okText: Color,
    rippleColor: Color,
    isDarkSurface: Boolean,
    enabled: Boolean,
    onPressKey: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val okInteraction = remember { MutableInteractionSource() }
    val okPressed by okInteraction.collectIsPressedAsState()
    val okScale by animateFloatAsState(
        targetValue = if (okPressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ok_scale"
    )
    val ringShadowAlpha = if (isDarkSurface) 0.60f else 0.28f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(218.dp)
            .shadow(
                elevation = if (isDarkSurface) 10.dp else 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = ringShadowAlpha),
                spotColor = Color.Black.copy(alpha = ringShadowAlpha)
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(ringBg, ringBg.copy(alpha = 0.98f))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(ringBorderTop, ringBorderBottom)),
                shape = CircleShape
            )
    ) {
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowUp,
            cd = stringResource(R.string.cd_dpad_up),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_up",
            iconSize = 32.dp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_UP")
        }
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowDown,
            cd = stringResource(R.string.cd_dpad_down),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_down",
            iconSize = 32.dp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_DOWN")
        }
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowLeft,
            cd = stringResource(R.string.cd_dpad_left),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_left",
            iconSize = 32.dp,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_LEFT")
        }
        RepeatableIconButton(
            icon = Icons.Rounded.KeyboardArrowRight,
            cd = stringResource(R.string.cd_dpad_right),
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_dpad_right",
            iconSize = 32.dp,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_RIGHT")
        }

        // Center OK button with glowing HCH brand border
        val glowAlpha = if (enabled) 0.40f else 0.24f
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(94.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(okBorder.copy(alpha = glowAlpha), Color.Transparent)
                        ),
                        radius = size.minDimension * 0.60f
                    )
                }
        ) {
            Surface(
                shape = CircleShape,
                color = if (enabled) okBg else okBg.copy(alpha = 0.92f),
                border = BorderStroke(2.dp, if (enabled) okBorder else okBorder.copy(alpha = 0.85f)),
                shadowElevation = if (enabled) 6.dp else 4.dp,
                modifier = Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        scaleX = okScale
                        scaleY = okScale
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                        )
                    )
                    .clickable(
                        interactionSource = okInteraction,
                        indication = androidx.compose.material3.ripple(color = rippleColor),
                        enabled = enabled
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPressKey("DPAD_CENTER")
                    }
                    .testTag("btn_dpad_ok")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "OK",
                        color = if (enabled) okText else okText.copy(alpha = 0.90f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun MicHeroButton(
    contentDescription: String,
    accent: Color,
    activeBg: Color,
    activeTint: Color,
    inactiveBg: Color,
    inactiveBorder: Color,
    inactiveTint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "mic_scale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(54.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = if (enabled) 0.34f else 0.18f), Color.Transparent)
                    ),
                    radius = size.minDimension * 0.72f
                )
            }
    ) {
        Surface(
            shape = CircleShape,
            color = if (enabled) activeBg else inactiveBg.copy(alpha = 0.94f),
            border = BorderStroke(1.6.dp, if (enabled) accent else accent.copy(alpha = 0.72f)),
            shadowElevation = if (enabled) 6.dp else 4.dp,
            modifier = Modifier
                .size(50.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(color = accent),
                    enabled = enabled
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
                .testTag("btn_mic")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = contentDescription,
                    tint = if (enabled) activeTint else inactiveTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
internal fun SwipeTouchpad(
    lang: AppLang,
    bg: Color,
    borderColor: Color,
    accentColor: Color,
    textColor: Color,
    supportsPointer: Boolean,
    enabled: Boolean,
    onPressKey: (String) -> Unit,
    onMovePointer: (Int, Int) -> Unit,
    onClickPointer: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var accumX by remember { mutableFloatStateOf(0f) }
    var accumY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(218.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(bg)
            .border(1.4.dp, if (isDragging) accentColor else borderColor, RoundedCornerShape(28.dp))
            .pointerInput(enabled, supportsPointer) {
                if (!enabled) return@pointerInput
                detectTapGestures {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (supportsPointer) onClickPointer() else onPressKey("DPAD_CENTER")
                }
            }
            .pointerInput(enabled, supportsPointer) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragX = 0f
                        dragY = 0f
                        accumX = 0f
                        accumY = 0f
                    },
                    onDragCancel = { isDragging = false },
                    onDrag = { _, dragAmount ->
                        if (supportsPointer) {
                            accumX += dragAmount.x * 1.6f
                            accumY += dragAmount.y * 1.6f
                            val ix = accumX.toInt()
                            val iy = accumY.toInt()
                            if (ix != 0 || iy != 0) {
                                accumX -= ix
                                accumY -= iy
                                onMovePointer(ix, iy)
                            }
                        } else {
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        if (!supportsPointer && (abs(dragX) > 28f || abs(dragY) > 28f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val key = if (abs(dragX) > abs(dragY)) {
                                if (dragX > 0) "DPAD_RIGHT" else "DPAD_LEFT"
                            } else {
                                if (dragY > 0) "DPAD_DOWN" else "DPAD_UP"
                            }
                            onPressKey(key)
                        }
                    }
                )
            }
            .testTag("swipe_touchpad")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = if (supportsPointer || isDragging) accentColor else textColor.copy(alpha = 0.72f),
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = if (supportsPointer) {
                    Strings.t(
                        lang,
                        "Chuột LG webOS\nKéo để di chuyển con trỏ TV • Chạm để click",
                        "LG webOS mouse\nDrag to move TV cursor • Tap to click"
                    )
                } else {
                    Strings.t(
                        lang,
                        "Bàn vuốt D-Pad\nVuốt để chuyển ô chọn • Chạm để OK\n(TV này không hỗ trợ con trỏ chuột qua mạng)",
                        "D-Pad swipe pad\nSwipe to navigate • Tap for OK\n(This TV has no network cursor)"
                    )
                },
                color = textColor,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun VerticalPillRocker(
    label: String,
    bgTop: Color,
    bg: Color,
    borderColor: Color,
    iconTint: Color,
    labelTint: Color,
    isDarkSurface: Boolean,
    enabled: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    tagPrefix: String
) {
    val haptic = LocalHapticFeedback.current
    val shadowAlpha = if (isDarkSurface) 0.50f else 0.28f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .width(64.dp)
            .height(122.dp)
            .shadow(
                elevation = if (isDarkSurface) 6.dp else 5.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = Color.Black.copy(alpha = shadowAlpha),
                spotColor = Color.Black.copy(alpha = shadowAlpha)
            )
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(listOf(bgTop, bg))
            )
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .padding(vertical = 2.dp)
    ) {
        RepeatableIconButton(
            icon = if (label == "VOL") Icons.Rounded.Add else Icons.Rounded.KeyboardArrowUp,
            cd = "$label +",
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_${tagPrefix}_up",
            iconSize = 26.dp,
            onAction = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUp()
            }
        )
        Text(
            text = label,
            color = labelTint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        RepeatableIconButton(
            icon = if (label == "VOL") Icons.Rounded.Remove else Icons.Rounded.KeyboardArrowDown,
            cd = "$label -",
            tint = iconTint,
            enabled = enabled,
            testTag = "btn_${tagPrefix}_down",
            iconSize = 26.dp,
            onAction = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDown()
            }
        )
    }
}

@Composable
private fun MediaRow(
    bg: Color,
    bgTop: Color,
    borderColor: Color,
    textTint: Color,
    rippleColor: Color,
    enabled: Boolean,
    onPressKey: (String) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
    ) {
        RoundRemoteButton(Icons.Rounded.FastRewind, "Rewind", bg, bgTop, borderColor, textTint, enabled, "btn_rewind", size = 48.dp, rippleColor = rippleColor) { onPressKey("MEDIA_REWIND") }
        RoundRemoteButton(Icons.Rounded.PlayArrow, "Play/Pause", bg, bgTop, borderColor, textTint, enabled, "btn_play_pause", size = 48.dp, rippleColor = rippleColor) { onPressKey("MEDIA_PLAY_PAUSE") }
        RoundRemoteButton(Icons.Rounded.FastForward, "Forward", bg, bgTop, borderColor, textTint, enabled, "btn_forward", size = 48.dp, rippleColor = rippleColor) { onPressKey("MEDIA_FAST_FORWARD") }
    }
}

@Composable
private fun NumberPadGrid(
    bg: Color,
    bgTop: Color,
    borderColor: Color,
    textTint: Color,
    rippleColor: Color,
    enabled: Boolean,
    includeMuteDel: Boolean,
    onPressKey: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { d ->
                    TextRemoteButton(d, bg, bgTop, borderColor, textTint, enabled, "btn_num_$d", rippleColor = rippleColor) { onPressKey("KEYCODE_$d") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            if (includeMuteDel) {
                RoundRemoteButton(Icons.AutoMirrored.Rounded.VolumeMute, stringResource(R.string.cd_mute), bg, bgTop, borderColor, textTint, enabled, "btn_mute_num", rippleColor = rippleColor) { onPressKey("VOLUME_MUTE") }
            } else {
                Spacer(Modifier.size(50.dp))
            }
            TextRemoteButton("0", bg, bgTop, borderColor, textTint, enabled, "btn_num_0", rippleColor = rippleColor) { onPressKey("KEYCODE_0") }
            if (includeMuteDel) {
                RoundRemoteButton(Icons.AutoMirrored.Rounded.Backspace, "Delete", bg, bgTop, borderColor, textTint, enabled, "btn_del", rippleColor = rippleColor) { onPressKey("DEL") }
            } else {
                Spacer(Modifier.size(50.dp))
            }
        }
    }
}

@Composable
private fun RoundRemoteButton(
    icon: ImageVector,
    contentDescription: String,
    bg: Color,
    bgTop: Color,
    borderColor: Color,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    size: Dp = 50.dp,
    rippleColor: Color = HchCyan,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn_scale_$testTag"
    )
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.82f)),
        shadowElevation = if (enabled) 5.dp else 3.dp,
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (enabled) listOf(bgTop, bg) else listOf(bgTop.copy(alpha = 0.92f), bg.copy(alpha = 0.92f))
                )
            )
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = rippleColor),
                enabled = enabled
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.86f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TextRemoteButton(
    label: String,
    bg: Color,
    bgTop: Color,
    borderColor: Color,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    size: Dp = 50.dp,
    rippleColor: Color = HchCyan,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "txt_btn_scale_$testTag"
    )
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.82f)),
        shadowElevation = if (enabled) 4.dp else 3.dp,
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (enabled) listOf(bgTop, bg) else listOf(bgTop.copy(alpha = 0.92f), bg.copy(alpha = 0.92f))
                )
            )
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = rippleColor),
                enabled = enabled
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (enabled) tint else tint.copy(alpha = 0.86f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun TactilePillButton(
    text: String,
    bg: Color,
    borderColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) bg else bg.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.80f)),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = text,
                color = if (enabled) textColor else textColor.copy(alpha = 0.85f),
                maxLines = 1,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RepeatableIconButton(
    icon: ImageVector,
    cd: String,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    iconSize: Dp = 30.dp,
    modifier: Modifier = Modifier,
    onAction: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(50.dp)
            .clip(CircleShape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { onAction() },
                    onPress = {
                        val repeatJob = scope.launch {
                            delay(450L)
                            while (true) {
                                onAction()
                                delay(250L)
                            }
                        }
                        tryAwaitRelease()
                        repeatJob.cancel()
                    }
                )
            }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = if (enabled) tint else tint.copy(alpha = 0.84f),
            modifier = Modifier.size(iconSize)
        )
    }
}
