package com.hch.remote.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hch.remote.data.ThemeMode
import kotlinx.coroutines.delay
import java.util.Calendar

private val DawnScheme: ColorScheme = lightColorScheme(
    primary = DawnPrimary,
    onPrimary = DawnOnPrimary,
    primaryContainer = DawnPrimaryContainer,
    onPrimaryContainer = DawnOnPrimaryContainer,
    secondary = DawnPrimary,
    background = DawnBackground,
    onBackground = DawnOnSurface,
    surface = DawnSurface,
    onSurface = DawnOnSurface,
    surfaceVariant = DawnSurfaceVariant,
    onSurfaceVariant = DawnOnSurfaceVariant,
    outline = DawnOutline,
    outlineVariant = DawnOutline
)

private val DayScheme: ColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = DayOnPrimary,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = DaySecondary,
    background = DayBackground,
    onBackground = DayOnSurface,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = DayOnSurfaceVariant,
    outline = DayOutline,
    outlineVariant = DayOutline
)

private val DuskScheme: ColorScheme = lightColorScheme(
    primary = DuskPrimary,
    onPrimary = DuskOnPrimary,
    primaryContainer = DuskPrimaryContainer,
    onPrimaryContainer = DuskOnPrimaryContainer,
    secondary = DuskPrimary,
    background = DuskBackground,
    onBackground = DuskOnSurface,
    surface = DuskSurface,
    onSurface = DuskOnSurface,
    surfaceVariant = DuskSurfaceVariant,
    onSurfaceVariant = DuskOnSurfaceVariant,
    outline = DuskOutline,
    outlineVariant = DuskOutline
)

private val NightScheme: ColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    outlineVariant = NightOutline
)

@Immutable
data class AppPalette(
    val effectiveMode: ThemeMode,
    val isDark: Boolean,
    val chrome: Color,
    val chromeDivider: Color,
    val statusStripBg: Color,
    val chipBg: Color,
    val accent: Color,
    val accentContainer: Color,
    val accentContrast: Color,
    val navInactive: Color,
    val remoteBodyTop: Color,
    val remoteBodyBottom: Color,
    val remoteBorderTop: Color,
    val remoteBorderBottom: Color,
    val remoteButton: Color,
    val remoteButtonTop: Color,
    val remoteButtonBorder: Color,
    val remoteButtonText: Color,
    val remoteLabelMuted: Color,
    val remoteRing: Color,
    val remoteRingBorderTop: Color,
    val remoteRingBorderBottom: Color,
    val remoteRingIcon: Color,
    val remoteOk: Color,
    val remoteOkBorder: Color,
    val remoteOkText: Color,
    val remoteRockerTop: Color,
    val remoteRocker: Color,
    val remoteRockerBorder: Color,
    val remoteRockerIcon: Color,
    val remoteRockerLabel: Color,
    val remoteMicBg: Color,
    val remoteMicTint: Color,
    val remotePinnedBg: Color,
    val remotePinnedText: Color,
    val emptyCardBg: Color,
    val emptyCardBorder: Color,
    val emptyCardTitle: Color,
    val emptyCardSubtitle: Color,
    val emptySecondaryBorder: Color
)

private val DawnPalette = AppPalette(
    effectiveMode = ThemeMode.DAWN,
    isDark = false,
    chrome = DawnChrome,
    chromeDivider = Color(0xFF1E40AF),
    statusStripBg = DawnStatusStripBg,
    chipBg = Color(0xFF93C5FD),
    accent = DawnPrimary,
    accentContainer = DawnPrimaryContainer,
    accentContrast = Color.White,
    navInactive = Color(0xFF0F3299),
    // Bold deep royal-blue and pure-white morning handset styling with crisp white D-Pad ring
    remoteBodyTop = Color(0xFF60A5FA),
    remoteBodyBottom = Color(0xFF2563EB),
    remoteBorderTop = Color(0xFFFFFFFF),
    remoteBorderBottom = Color(0xFF0F3299),
    remoteButton = Color(0xFF0F2B80),
    remoteButtonTop = Color(0xFF1D4ED8),
    remoteButtonBorder = Color(0xFF93C5FD),
    remoteButtonText = Color(0xFFFFFFFF),
    remoteLabelMuted = Color(0xFF041028),
    remoteRing = Color(0xFFFFFFFF),
    remoteRingBorderTop = Color(0xFFFFFFFF),
    remoteRingBorderBottom = Color(0xFF1E40AF),
    remoteRingIcon = Color(0xFF0F3299),
    remoteOk = Color(0xFF0F2B80),
    remoteOkBorder = Color(0xFFBFDBFE),
    remoteOkText = Color(0xFFFFFFFF),
    remoteRockerTop = Color(0xFF1D4ED8),
    remoteRocker = Color(0xFF0F2B80),
    remoteRockerBorder = Color(0xFF93C5FD),
    remoteRockerIcon = Color(0xFFFFFFFF),
    remoteRockerLabel = Color(0xFFDBEAFE),
    remoteMicBg = Color(0xFF0F2B80),
    remoteMicTint = Color(0xFFFFFFFF),
    remotePinnedBg = Color(0xFF93C5FD),
    remotePinnedText = Color(0xFF041028),
    emptyCardBg = Color(0xFFFFFFFF).copy(alpha = 0.98f),
    emptyCardBorder = Color(0xFF0F3299),
    emptyCardTitle = DawnOnSurface,
    emptyCardSubtitle = DawnOnSurfaceVariant,
    emptySecondaryBorder = Color(0xFF0F3299)
)

private val DayPalette = AppPalette(
    effectiveMode = ThemeMode.DAY,
    isDark = false,
    chrome = DayChrome,
    chromeDivider = Color(0xFFB0C1CE),
    statusStripBg = DayStatusStripBg,
    chipBg = DaySurfaceVariant,
    accent = DayPrimary,
    accentContainer = DayPrimaryContainer,
    accentContrast = Color.White,
    navInactive = Color(0xFF3E5667),
    // Matte anti-glare cool slate-steel handset with deep slate-teal keys & crisp soft-white D-Pad ring
    remoteBodyTop = Color(0xFF9FB1BF),
    remoteBodyBottom = Color(0xFF8196A6),
    remoteBorderTop = Color(0xFFD9E4EC),
    remoteBorderBottom = Color(0xFF596F80),
    remoteButton = Color(0xFF142532),
    remoteButtonTop = Color(0xFF233A4C),
    remoteButtonBorder = Color(0xFF476073),
    remoteButtonText = Color(0xFFF8FAFC),
    remoteLabelMuted = Color(0xFF102432),
    remoteRing = Color(0xFFEFF4F7),
    remoteRingBorderTop = Color(0xFFFFFFFF),
    remoteRingBorderBottom = Color(0xFF758C9C),
    remoteRingIcon = Color(0xFF132B3B),
    remoteOk = Color(0xFF0E202D),
    remoteOkBorder = DayPrimary,
    remoteOkText = Color(0xFFFFFFFF),
    remoteRockerTop = Color(0xFF2A4354),
    remoteRocker = Color(0xFF182C3A),
    remoteRockerBorder = Color(0xFF4D6678),
    remoteRockerIcon = Color(0xFFF8FAFC),
    remoteRockerLabel = Color(0xFFC7D7E2),
    remoteMicBg = Color(0xFF0D2C3A),
    remoteMicTint = Color(0xFF22D3EE),
    remotePinnedBg = Color(0xFF0D2C3A),
    remotePinnedText = Color(0xFFA5F3FC),
    emptyCardBg = Color(0xFFF2F7FA).copy(alpha = 0.96f),
    emptyCardBorder = Color(0xFF869CAD),
    emptyCardTitle = DayOnSurface,
    emptyCardSubtitle = DayOnSurfaceVariant,
    emptySecondaryBorder = Color(0xFF698294)
)

private val DuskPalette = AppPalette(
    effectiveMode = ThemeMode.DUSK,
    isDark = false,
    chrome = DuskChrome,
    chromeDivider = Color(0xFFCEB8A2),
    statusStripBg = DuskStatusStripBg,
    chipBg = DuskSurfaceVariant,
    accent = DuskPrimary,
    accentContainer = DuskPrimaryContainer,
    accentContrast = Color.White,
    navInactive = Color(0xFF6F5644),
    // Warm brushed bronze-taupe handset with espresso keys & warm ivory D-Pad ring
    remoteBodyTop = Color(0xFFBCA690),
    remoteBodyBottom = Color(0xFF9E866F),
    remoteBorderTop = Color(0xFFEADAC9),
    remoteBorderBottom = Color(0xFF735C47),
    remoteButton = Color(0xFF24170E),
    remoteButtonTop = Color(0xFF3C291B),
    remoteButtonBorder = Color(0xFF614937),
    remoteButtonText = Color(0xFFFFF8F0),
    remoteLabelMuted = Color(0xFF26180F),
    remoteRing = Color(0xFFF7EFE6),
    remoteRingBorderTop = Color(0xFFFFF8F0),
    remoteRingBorderBottom = Color(0xFF9B836B),
    remoteRingIcon = Color(0xFF362316),
    remoteOk = Color(0xFF21150D),
    remoteOkBorder = DuskPrimary,
    remoteOkText = Color(0xFFFFF8F0),
    remoteRockerTop = Color(0xFF422D1F),
    remoteRocker = Color(0xFF281A10),
    remoteRockerBorder = Color(0xFF694F3D),
    remoteRockerIcon = Color(0xFFFFF8F0),
    remoteRockerLabel = Color(0xFFE2D0BE),
    remoteMicBg = Color(0xFF331F12),
    remoteMicTint = Color(0xFFFDBA74),
    remotePinnedBg = Color(0xFF331F12),
    remotePinnedText = Color(0xFFFED7AA),
    emptyCardBg = Color(0xFFFDF6EE).copy(alpha = 0.96f),
    emptyCardBorder = Color(0xFFB39A80),
    emptyCardTitle = DuskOnSurface,
    emptyCardSubtitle = DuskOnSurfaceVariant,
    emptySecondaryBorder = Color(0xFF947A61)
)

private val NightPalette = AppPalette(
    effectiveMode = ThemeMode.NIGHT,
    isDark = true,
    chrome = NightChrome,
    chromeDivider = Color(0xFF1F2A40),
    statusStripBg = NightStatusStripBg,
    chipBg = Color(0xFF1A2234),
    accent = HchCyan,
    accentContainer = Color(0xFF0C2D42),
    accentContrast = Color(0xFF04131E),
    navInactive = Color(0xFF8293AB),
    // Exact dark palette (#0B0F17 / #0F172A / #1A2234 / #2A344B / #00AEEF) with elevated tactile keys
    remoteBodyTop = RemoteBlackBodyTop,
    remoteBodyBottom = RemoteBlackBodyBottom,
    remoteBorderTop = RemoteBlackBorderTop,
    remoteBorderBottom = RemoteBlackBorder,
    remoteButton = RemoteBlackButton,
    remoteButtonTop = RemoteBlackButtonTop,
    remoteButtonBorder = Color(0xFF415377),
    remoteButtonText = Color(0xFFF8FAFC),
    remoteLabelMuted = Color(0xFFCBD5E1),
    remoteRing = RemoteBlackRing,
    remoteRingBorderTop = Color(0xFF4A5F88),
    remoteRingBorderBottom = RemoteBlackBorder,
    remoteRingIcon = Color(0xFFF1F5F9),
    remoteOk = RemoteBlackOk,
    remoteOkBorder = RemoteBlackOkBorder,
    remoteOkText = Color.White,
    remoteRockerTop = Color(0xFF26344E),
    remoteRocker = RemoteBlackRocker,
    remoteRockerBorder = Color(0xFF415377),
    remoteRockerIcon = Color(0xFFF8FAFC),
    remoteRockerLabel = Color(0xFFCBD5E1),
    remoteMicBg = Color(0xFF0C2D42),
    remoteMicTint = HchCyanGlow,
    remotePinnedBg = Color(0xFF0C2D42),
    remotePinnedText = Color(0xFFB3E8FC),
    emptyCardBg = Color(0xFF141B29).copy(alpha = 0.96f),
    emptyCardBorder = Color(0xFF334361),
    emptyCardTitle = Color(0xFFF8FAFC),
    emptyCardSubtitle = Color(0xFFCBD5E1),
    emptySecondaryBorder = Color(0xFF45587C)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalChromeColor = staticCompositionLocalOf { NightChrome }
val LocalAppPalette = staticCompositionLocalOf { NightPalette }

fun currentMinuteOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

/**
 * Resolve 4 time-of-day windows:
 * - Sáng (DAWN): 05:00 - 10:59 (300..659)
 * - Trưa (DAY): 11:00 - 16:59 (660..1019)
 * - Chiều/Hoàng hôn (DUSK): 17:00 - 20:59 (1020..1259)
 * - Đêm (NIGHT): 21:00 - 04:59 (1260..1439, 0..299)
 */
fun resolveEffectiveTheme(mode: ThemeMode, minuteOfDay: Int = currentMinuteOfDay()): ThemeMode {
    if (mode != ThemeMode.AUTO) return mode
    return when (minuteOfDay) {
        in 300..659 -> ThemeMode.DAWN
        in 660..1019 -> ThemeMode.DAY
        in 1020..1259 -> ThemeMode.DUSK
        else -> ThemeMode.NIGHT
    }
}

@Composable
private fun animateScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 260)
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer")
    val background by animateColorAsState(target.background, spec, label = "background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant")
    val outline by animateColorAsState(target.outline, spec, label = "outline")
    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outline
    )
}

@Composable
private fun animatePalette(target: AppPalette): AppPalette {
    val spec = tween<Color>(durationMillis = 260)
    val chrome by animateColorAsState(target.chrome, spec, label = "p_chrome")
    val chromeDivider by animateColorAsState(target.chromeDivider, spec, label = "p_chrome_div")
    val statusStripBg by animateColorAsState(target.statusStripBg, spec, label = "p_strip")
    val chipBg by animateColorAsState(target.chipBg, spec, label = "p_chip")
    val accent by animateColorAsState(target.accent, spec, label = "p_accent")
    val accentContainer by animateColorAsState(target.accentContainer, spec, label = "p_accent_c")
    val navInactive by animateColorAsState(target.navInactive, spec, label = "p_nav")
    val remoteBodyTop by animateColorAsState(target.remoteBodyTop, spec, label = "p_rb_top")
    val remoteBodyBottom by animateColorAsState(target.remoteBodyBottom, spec, label = "p_rb_bot")
    val remoteBorderTop by animateColorAsState(target.remoteBorderTop, spec, label = "p_rbd_top")
    val remoteBorderBottom by animateColorAsState(target.remoteBorderBottom, spec, label = "p_rbd_bot")
    val remoteButton by animateColorAsState(target.remoteButton, spec, label = "p_btn")
    val remoteButtonTop by animateColorAsState(target.remoteButtonTop, spec, label = "p_btn_top")
    val remoteButtonBorder by animateColorAsState(target.remoteButtonBorder, spec, label = "p_btn_bd")
    val remoteButtonText by animateColorAsState(target.remoteButtonText, spec, label = "p_btn_tx")
    val remoteLabelMuted by animateColorAsState(target.remoteLabelMuted, spec, label = "p_lbl")
    val remoteRing by animateColorAsState(target.remoteRing, spec, label = "p_ring")
    val remoteRingBorderTop by animateColorAsState(target.remoteRingBorderTop, spec, label = "p_ring_bt")
    val remoteRingBorderBottom by animateColorAsState(target.remoteRingBorderBottom, spec, label = "p_ring_bb")
    val remoteRingIcon by animateColorAsState(target.remoteRingIcon, spec, label = "p_ring_ic")
    val remoteOk by animateColorAsState(target.remoteOk, spec, label = "p_ok")
    val remoteOkBorder by animateColorAsState(target.remoteOkBorder, spec, label = "p_ok_bd")
    val remoteOkText by animateColorAsState(target.remoteOkText, spec, label = "p_ok_tx")
    val remoteRockerTop by animateColorAsState(target.remoteRockerTop, spec, label = "p_rck_top")
    val remoteRocker by animateColorAsState(target.remoteRocker, spec, label = "p_rck")
    val remoteRockerBorder by animateColorAsState(target.remoteRockerBorder, spec, label = "p_rck_bd")
    val remoteRockerIcon by animateColorAsState(target.remoteRockerIcon, spec, label = "p_rck_ic")
    val remoteRockerLabel by animateColorAsState(target.remoteRockerLabel, spec, label = "p_rck_lb")
    val remoteMicBg by animateColorAsState(target.remoteMicBg, spec, label = "p_mic_bg")
    val remoteMicTint by animateColorAsState(target.remoteMicTint, spec, label = "p_mic_tx")
    val remotePinnedBg by animateColorAsState(target.remotePinnedBg, spec, label = "p_pin_bg")
    val remotePinnedText by animateColorAsState(target.remotePinnedText, spec, label = "p_pin_tx")
    val emptyCardBg by animateColorAsState(target.emptyCardBg, spec, label = "p_ec_bg")
    val emptyCardBorder by animateColorAsState(target.emptyCardBorder, spec, label = "p_ec_bd")
    val emptyCardTitle by animateColorAsState(target.emptyCardTitle, spec, label = "p_ec_t")
    val emptyCardSubtitle by animateColorAsState(target.emptyCardSubtitle, spec, label = "p_ec_st")
    val emptySecondaryBorder by animateColorAsState(target.emptySecondaryBorder, spec, label = "p_ec_sb")
    return target.copy(
        chrome = chrome,
        chromeDivider = chromeDivider,
        statusStripBg = statusStripBg,
        chipBg = chipBg,
        accent = accent,
        accentContainer = accentContainer,
        navInactive = navInactive,
        remoteBodyTop = remoteBodyTop,
        remoteBodyBottom = remoteBodyBottom,
        remoteBorderTop = remoteBorderTop,
        remoteBorderBottom = remoteBorderBottom,
        remoteButton = remoteButton,
        remoteButtonTop = remoteButtonTop,
        remoteButtonBorder = remoteButtonBorder,
        remoteButtonText = remoteButtonText,
        remoteLabelMuted = remoteLabelMuted,
        remoteRing = remoteRing,
        remoteRingBorderTop = remoteRingBorderTop,
        remoteRingBorderBottom = remoteRingBorderBottom,
        remoteRingIcon = remoteRingIcon,
        remoteOk = remoteOk,
        remoteOkBorder = remoteOkBorder,
        remoteOkText = remoteOkText,
        remoteRockerTop = remoteRockerTop,
        remoteRocker = remoteRocker,
        remoteRockerBorder = remoteRockerBorder,
        remoteRockerIcon = remoteRockerIcon,
        remoteRockerLabel = remoteRockerLabel,
        remoteMicBg = remoteMicBg,
        remoteMicTint = remoteMicTint,
        remotePinnedBg = remotePinnedBg,
        remotePinnedText = remotePinnedText,
        emptyCardBg = emptyCardBg,
        emptyCardBorder = emptyCardBorder,
        emptyCardTitle = emptyCardTitle,
        emptyCardSubtitle = emptyCardSubtitle,
        emptySecondaryBorder = emptySecondaryBorder
    )
}

@Composable
fun HchTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    var minuteOfDay by remember { mutableIntStateOf(currentMinuteOfDay()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh automatically whenever the app resumes
    DisposableEffect(lifecycleOwner, themeMode) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                minuteOfDay = currentMinuteOfDay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Check clock every 60s when Auto-by-time is active
    LaunchedEffect(themeMode) {
        if (themeMode == ThemeMode.AUTO) {
            minuteOfDay = currentMinuteOfDay()
            while (true) {
                delay(60_000L)
                minuteOfDay = currentMinuteOfDay()
            }
        }
    }

    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val effective = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemDark) ThemeMode.NIGHT else ThemeMode.DAY
        ThemeMode.AUTO -> resolveEffectiveTheme(ThemeMode.AUTO, minuteOfDay)
        else -> themeMode
    }
    val targetScheme = when (effective) {
        ThemeMode.DAWN -> DawnScheme
        ThemeMode.DAY -> DayScheme
        ThemeMode.DUSK -> DuskScheme
        else -> NightScheme
    }
    val targetPalette = when (effective) {
        ThemeMode.DAWN -> DawnPalette
        ThemeMode.DAY -> DayPalette
        ThemeMode.DUSK -> DuskPalette
        else -> NightPalette
    }
    val scheme = animateScheme(targetScheme)
    val palette = animatePalette(targetPalette)

    CompositionLocalProvider(
        LocalIsDarkTheme provides palette.isDark,
        LocalChromeColor provides palette.chrome,
        LocalAppPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
