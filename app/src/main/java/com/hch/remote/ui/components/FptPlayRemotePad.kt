package com.hch.remote.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hch.remote.R
import com.hch.remote.data.AppLang
import com.hch.remote.data.AppLinks
import com.hch.remote.data.AppShortcut
import com.hch.remote.data.Strings
import com.hch.remote.ui.theme.LocalAppPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FptPowerRed = Color(0xFFE53935)
private val FptPowerBlue = Color(0xFF2E7CF6)
private val FptKeyTop = Color(0xFF262B31)
private val FptKeyBottom = Color(0xFF13161A)
private val FptKeyRim = Color(0xFF454C55)
private val FptWhiteTop = Color(0xFFF6F7F9)
private val FptWhiteBottom = Color(0xFFE1E5EA)

/**
 * Default FPT Play Android TV Box remote designed after the real physical FPT Play remote:
 * matte slate-gray body, red/blue power + TV bracket, LIFE/SHOP/SET row, large white circular
 * D-Pad ring with black center OK button, symmetric vertical CH (left) / VOL (right) pill rockers
 * flanking Back, Home & 4-color Mic, compact utility row with 123 toggle, collapsible 4×3 numpad,
 * quick YouTube/Netflix launch buttons, and FPT Play mark.
 */
@Composable
internal fun FptPlayRemotePad(
    lang: AppLang,
    touchpadMode: Boolean,
    controlEnabled: Boolean,
    powerEnabled: Boolean,
    remoteAppsEnabled: Boolean,
    shortcuts: List<AppShortcut>,
    onPressKey: (String) -> Unit,
    onPowerClick: () -> Unit,
    onToggleTouchpad: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onVoiceClick: () -> Unit,
    supportsPointer: Boolean,
    onMovePointer: (Int, Int) -> Unit,
    onClickPointer: () -> Unit,
    ledColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val bodyBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF727A82), Color(0xFF5D656C), Color(0xFF4E555C)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF8C949A), Color(0xFF7B8289), Color(0xFF6B7278)))
    }
    val bodyRimTop = Color.White.copy(alpha = if (isDark) 0.28f else 0.45f)
    val bodyRimBottom = Color(0xFF2D3238)
    val accent = palette.accent
    var showNumpad by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 312.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 16.dp else 12.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.34f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.34f)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(bodyBrush)
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(listOf(bodyRimTop, bodyRimBottom)),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // ===== Top 2 rows + authentic right-side "TV" bracket =====
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 10.dp)
                    ) {
                        // Row 1: Red Power | LED + MIC pinhole | Blue TV Power
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FptOvalKey(
                                width = 62.dp,
                                visualHeight = 36.dp,
                                enabled = powerEnabled,
                                testTag = "btn_power",
                                onClick = onPowerClick
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = stringResource(R.string.cd_power),
                                    tint = FptPowerRed,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .drawBehind {
                                            drawCircle(
                                                color = ledColor.copy(alpha = 0.45f),
                                                radius = size.minDimension * 1.1f
                                            )
                                        }
                                        .clip(CircleShape)
                                        .background(ledColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1F2328))
                                )
                                Text(
                                    text = "MIC",
                                    color = Color(0xFFE5E7EB),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    lineHeight = 9.sp
                                )
                            }

                            FptOvalKey(
                                width = 62.dp,
                                visualHeight = 36.dp,
                                enabled = powerEnabled,
                                testTag = "btn_tv_power",
                                onClick = onPowerClick
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = Strings.t(lang, "Nguồn TV", "TV Power"),
                                    tint = FptPowerBlue,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // Row 2: LIFE | SHOP | SET (blue)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FptOvalKey(
                                width = 62.dp,
                                visualHeight = 32.dp,
                                enabled = controlEnabled,
                                testTag = "btn_menu",
                                onClick = { onPressKey("MENU") }
                            ) {
                                Text(
                                    text = "LIFE",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                            FptOvalKey(
                                width = 62.dp,
                                visualHeight = 32.dp,
                                enabled = controlEnabled,
                                testTag = "btn_source",
                                onClick = { onPressKey("SOURCE") }
                            ) {
                                Text(
                                    text = "SHOP",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            FptOvalKey(
                                width = 62.dp,
                                visualHeight = 32.dp,
                                enabled = controlEnabled,
                                testTag = "btn_settings",
                                onClick = { onPressKey("SETTINGS") }
                            ) {
                                Text(
                                    text = "SET",
                                    color = FptPowerBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                    }

                    // Right-side "TV" IR-group bracket connecting Blue Power & SET
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(vertical = 22.dp)
                            .width(12.dp)
                            .height(52.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(1.dp)
                                .background(Color(0xFFD1D5DB).copy(alpha = 0.8f))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .width(1.dp)
                                .weight(1f)
                                .background(Color(0xFFD1D5DB).copy(alpha = 0.8f))
                        )
                        Text(
                            text = "TV",
                            color = Color(0xFFE5E7EB),
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 7.sp,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .width(1.dp)
                                .weight(1f)
                                .background(Color(0xFFD1D5DB).copy(alpha = 0.8f))
                        )
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(1.dp)
                                .background(Color(0xFFD1D5DB).copy(alpha = 0.8f))
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // ===== Iconic Large White Circular D-Pad Ring + Black Center OK =====
                if (touchpadMode) {
                    SwipeTouchpad(
                        lang = lang,
                        bg = FptWhiteTop,
                        borderColor = accent.copy(alpha = if (supportsPointer) 0.85f else 0.55f),
                        accentColor = accent,
                        textColor = Color(0xFF334155),
                        supportsPointer = supportsPointer,
                        enabled = controlEnabled,
                        onPressKey = onPressKey,
                        onMovePointer = onMovePointer,
                        onClickPointer = onClickPointer
                    )
                } else {
                    FptWhiteDPadRing(
                        enabled = controlEnabled,
                        onPressKey = onPressKey
                    )
                }

                Spacer(Modifier.height(2.dp))

                // ===== Symmetric 3-Column Cluster: Vertical CH (left) | Back / Home / Mic | Vertical VOL (right) =====
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    FptVerticalPillRocker(
                        label = "CH",
                        enabled = controlEnabled,
                        tagPrefix = "ch",
                        usePlusMinus = false,
                        onUp = { onPressKey("CHANNEL_UP") },
                        onDown = { onPressKey("CHANNEL_DOWN") }
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FptOvalKey(
                            width = 74.dp,
                            visualHeight = 36.dp,
                            enabled = controlEnabled,
                            testTag = "btn_back",
                            onClick = { onPressKey("BACK") }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        FptWhiteOvalKey(
                            width = 74.dp,
                            visualHeight = 36.dp,
                            enabled = controlEnabled,
                            testTag = "btn_home",
                            onClick = { onPressKey("HOME") }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = stringResource(R.string.cd_home),
                                tint = Color(0xFF374151),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        FptWhiteOvalKey(
                            width = 82.dp,
                            visualHeight = 38.dp,
                            enabled = remoteAppsEnabled || controlEnabled,
                            testTag = "btn_mic",
                            onClick = onVoiceClick
                        ) {
                            GoogleAssistantMicIcon(modifier = Modifier.size(24.dp))
                        }
                    }

                    FptVerticalPillRocker(
                        label = "VOL",
                        enabled = controlEnabled,
                        tagPrefix = "vol",
                        usePlusMinus = true,
                        onUp = { onPressKey("VOLUME_UP") },
                        onDown = { onPressKey("VOLUME_DOWN") }
                    )
                }

                // ===== Compact Utility Row: Mute | Play/Pause | Touchpad | 123 Numpad Toggle =====
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FptMiniUtilityIcon(
                        icon = Icons.AutoMirrored.Rounded.VolumeMute,
                        cd = stringResource(R.string.cd_mute),
                        active = false,
                        accent = accent,
                        enabled = controlEnabled,
                        testTag = "btn_mute",
                        onClick = { onPressKey("VOLUME_MUTE") }
                    )
                    FptMiniUtilityIcon(
                        icon = Icons.Rounded.PlayArrow,
                        cd = "Play/Pause",
                        active = false,
                        accent = accent,
                        enabled = controlEnabled,
                        testTag = "btn_play_pause",
                        onClick = { onPressKey("MEDIA_PLAY_PAUSE") }
                    )
                    FptMiniUtilityIcon(
                        icon = Icons.Rounded.TouchApp,
                        cd = stringResource(R.string.cd_touchpad),
                        active = touchpadMode,
                        accent = accent,
                        enabled = true,
                        testTag = "btn_touchpad_toggle",
                        onClick = onToggleTouchpad
                    )
                    FptMiniUtilityIcon(
                        icon = Icons.Rounded.Dialpad,
                        cd = Strings.t(lang, "Ẩn/hiện phím số 123", "Toggle 123 numpad"),
                        active = showNumpad,
                        accent = accent,
                        enabled = true,
                        testTag = "btn_numpad_toggle",
                        onClick = { showNumpad = !showNumpad }
                    )
                }

                // ===== Collapsible 4×3 Black Oval Numpad Grid (hidden by default for compact fit) =====
                AnimatedVisibility(
                    visible = showNumpad,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9")
                        ).forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                row.forEach { d ->
                                    FptOvalKey(
                                        width = 68.dp,
                                        visualHeight = 33.dp,
                                        enabled = controlEnabled,
                                        testTag = "btn_num_$d",
                                        onClick = { onPressKey("KEYCODE_$d") }
                                    ) {
                                        Text(
                                            text = d,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom numpad row: Mute | 0 | Backspace/Delete
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FptOvalKey(
                                width = 68.dp,
                                visualHeight = 33.dp,
                                enabled = controlEnabled,
                                testTag = "btn_num_mute",
                                onClick = { onPressKey("VOLUME_MUTE") }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeMute,
                                    contentDescription = stringResource(R.string.cd_mute),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            FptOvalKey(
                                width = 68.dp,
                                visualHeight = 33.dp,
                                enabled = controlEnabled,
                                testTag = "btn_num_0",
                                onClick = { onPressKey("KEYCODE_0") }
                            ) {
                                Text(
                                    text = "0",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FptOvalKey(
                                width = 68.dp,
                                visualHeight = 33.dp,
                                enabled = controlEnabled,
                                testTag = "btn_del",
                                onClick = { onPressKey("DEL") }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = Strings.t(lang, "Xóa", "Delete"),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // ===== Quick Launch Row: YouTube & Netflix =====
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FptOvalKey(
                        width = null,
                        visualHeight = 34.dp,
                        enabled = remoteAppsEnabled || controlEnabled,
                        testTag = "btn_quick_youtube",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchApp(AppLinks.KEY_LINKS.getValue("YOUTUBE")) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(13.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFFFF0000))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = "YouTube",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    FptOvalKey(
                        width = null,
                        visualHeight = 34.dp,
                        enabled = remoteAppsEnabled || controlEnabled,
                        testTag = "btn_quick_netflix",
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchApp(AppLinks.KEY_LINKS.getValue("NETFLIX")) }
                    ) {
                        Text(
                            text = "NETFLIX",
                            color = Color(0xFFE50914),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            maxLines = 1
                        )
                    }
                }

                // ===== Authentic Bottom Brand Wordmark =====
                Text(
                    text = "FPT Play",
                    color = Color(0xFFE5E7EB).copy(alpha = 0.88f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                    modifier = Modifier.padding(top = 0.dp, bottom = 2.dp)
                )
            }
        }

        // Extra pinned shortcuts sit neatly beneath the physical remote body (skip duplicates of YouTube/Netflix)
        val extraShortcuts = shortcuts.filter {
            val n = it.name.trim().lowercase()
            n != "youtube" && n != "netflix"
        }
        if (extraShortcuts.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .widthIn(max = 312.dp)
                    .fillMaxWidth()
            ) {
                extraShortcuts.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { s ->
                            TactilePillButton(
                                text = s.name,
                                bg = if (remoteAppsEnabled) palette.remotePinnedBg else palette.remoteButton,
                                borderColor = if (remoteAppsEnabled) accent.copy(alpha = 0.65f) else palette.remoteButtonBorder,
                                textColor = if (remoteAppsEnabled) palette.remotePinnedText else palette.remoteButtonText,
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
private fun FptWhiteDPadRing(
    enabled: Boolean,
    onPressKey: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val okInteraction = remember { MutableInteractionSource() }
    val okPressed by okInteraction.collectIsPressedAsState()
    val okScale by animateFloatAsState(
        targetValue = if (okPressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fpt_ok_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(204.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.40f),
                spotColor = Color.Black.copy(alpha = 0.40f)
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(listOf(FptWhiteTop, FptWhiteBottom))
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFBFC6CF))),
                shape = CircleShape
            )
    ) {
        val subtleChevron = Color(0xFF64748B).copy(alpha = 0.30f)
        FptRepeatableZone(
            icon = Icons.Rounded.KeyboardArrowUp,
            cd = stringResource(R.string.cd_dpad_up),
            tint = subtleChevron,
            enabled = enabled,
            testTag = "btn_dpad_up",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_UP")
        }
        FptRepeatableZone(
            icon = Icons.Rounded.KeyboardArrowDown,
            cd = stringResource(R.string.cd_dpad_down),
            tint = subtleChevron,
            enabled = enabled,
            testTag = "btn_dpad_down",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_DOWN")
        }
        FptRepeatableZone(
            icon = Icons.Rounded.KeyboardArrowLeft,
            cd = stringResource(R.string.cd_dpad_left),
            tint = subtleChevron,
            enabled = enabled,
            testTag = "btn_dpad_left",
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_LEFT")
        }
        FptRepeatableZone(
            icon = Icons.Rounded.KeyboardArrowRight,
            cd = stringResource(R.string.cd_dpad_right),
            tint = subtleChevron,
            enabled = enabled,
            testTag = "btn_dpad_right",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp)
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPressKey("DPAD_RIGHT")
        }

        // Matte black center OK circle matching the physical FPT Play remote
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0xFF3E454E)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(82.dp)
                .graphicsLayer {
                    scaleX = okScale
                    scaleY = okScale
                }
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(FptKeyTop, FptKeyBottom)))
                .clickable(
                    interactionSource = okInteraction,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    enabled = enabled,
                    role = Role.Button
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPressKey("DPAD_CENTER")
                }
                .testTag("btn_dpad_ok")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "OK",
                    color = Color.White.copy(alpha = 0.28f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun FptRepeatableZone(
    icon: ImageVector,
    cd: String,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onAction: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(54.dp)
            .clip(CircleShape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { onAction() },
                    onPress = {
                        val job = scope.launch {
                            delay(450L)
                            while (true) {
                                onAction()
                                delay(240L)
                            }
                        }
                        tryAwaitRelease()
                        job.cancel()
                    }
                )
            }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun FptOvalKey(
    width: Dp? = null,
    visualHeight: Dp,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "fpt_key_$testTag"
    )
    val outerSizeMod = if (width != null) modifier.width(width) else modifier
    val innerWidthMod = if (width != null) Modifier.width((width - 4.dp).coerceAtLeast(16.dp)) else Modifier.fillMaxWidth().padding(horizontal = 2.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = outerSizeMod
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                enabled = enabled,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            border = BorderStroke(0.9.dp, FptKeyRim),
            shadowElevation = 3.dp,
            modifier = innerWidthMod
                .height(visualHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.verticalGradient(listOf(FptKeyTop, FptKeyBottom)))
        ) {
            Box(contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

@Composable
private fun FptWhiteOvalKey(
    width: Dp,
    visualHeight: Dp,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "fpt_white_key_$testTag"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(width)
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color(0xFF4285F4)),
                enabled = enabled,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            border = BorderStroke(0.9.dp, Color.White),
            shadowElevation = 4.dp,
            modifier = Modifier
                .width(width - 4.dp)
                .height(visualHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.verticalGradient(listOf(FptWhiteTop, FptWhiteBottom)))
        ) {
            Box(contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

@Composable
private fun GoogleAssistantMicIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f

        // Blue mic capsule
        drawRoundRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(w * 0.36f, h * 0.10f),
            size = Size(w * 0.28f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        // Left yellow arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.21f, h * 0.22f),
            size = Size(w * 0.58f, h * 0.46f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Right red arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 0f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.21f, h * 0.22f),
            size = Size(w * 0.58f, h * 0.46f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Green stem
        drawLine(
            color = Color(0xFF34A853),
            start = Offset(w * 0.50f, h * 0.69f),
            end = Offset(w * 0.50f, h * 0.89f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun FptVerticalPillRocker(
    label: String,
    enabled: Boolean,
    tagPrefix: String,
    usePlusMinus: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, FptKeyRim),
        shadowElevation = 4.dp,
        modifier = Modifier
            .width(58.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.verticalGradient(listOf(FptKeyTop, FptKeyBottom)))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectTapGestures(
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUp()
                            },
                            onPress = {
                                val job = scope.launch {
                                    delay(450L)
                                    while (true) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUp()
                                        delay(180L)
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                            }
                        )
                    }
                    .testTag("btn_${tagPrefix}_up")
            ) {
                Icon(
                    imageVector = if (usePlusMinus) Icons.Rounded.Add else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "$label +",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = label,
                color = Color(0xFFD1D5DB),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                maxLines = 1
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectTapGestures(
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDown()
                            },
                            onPress = {
                                val job = scope.launch {
                                    delay(450L)
                                    while (true) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDown()
                                        delay(180L)
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                            }
                        )
                    }
                    .testTag("btn_${tagPrefix}_down")
            ) {
                Icon(
                    imageVector = if (usePlusMinus) Icons.Rounded.Remove else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "$label -",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FptMiniUtilityIcon(
    icon: ImageVector,
    cd: String,
    active: Boolean,
    accent: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clickable(enabled = enabled, role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (active) accent else Color(0xFF1F242A).copy(alpha = 0.62f))
                .border(1.dp, if (active) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.24f), CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = cd,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
