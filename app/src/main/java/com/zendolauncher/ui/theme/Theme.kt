package com.zendolauncher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zendolauncher.data.ThemeMode

/**
 * Editorial Paper & Tactile Calm palette with Circadian Night Shield adaptation.
 *
 * One restrained warm-ochre accent is reserved exclusively for active protection
 * states (Night Shield, Dumb Phone Lock, Strict Posture, active breathing orb).
 */
@Immutable
data class LauncherPalette(
    val background: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val secondary: Color,
    val separator: Color,
    val accent: Color,
    val isDark: Boolean,
    val isNightShield: Boolean = false,
)

val DarkPalette = LauncherPalette(
    background = Color(0xFF161617),
    surfaceElevated = Color(0xFF201F1E),
    primary = Color(0xFFECE9E2),
    secondary = Color(0xFF8F8C84),
    separator = Color(0xFF2B2A27),
    accent = Color(0xFFC98A4B),
    isDark = true,
    isNightShield = false,
)

val LightPalette = LauncherPalette(
    background = Color(0xFFECEEE7),
    surfaceElevated = Color(0xFFE2E5DC),
    primary = Color(0xFF1C1E1B),
    secondary = Color(0xFF636860),
    separator = Color(0xFFCFD4C8),
    accent = Color(0xFF8F5B24),
    isDark = false,
    isNightShield = false,
)

val NightShieldPalette = LauncherPalette(
    background = Color(0xFF0E0E0F),
    surfaceElevated = Color(0xFF171616),
    primary = Color(0xFFCFCBC2),
    secondary = Color(0xFF737069),
    separator = Color(0xFF222120),
    accent = Color(0xFFB87B3E),
    isDark = true,
    isNightShield = true,
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

object LauncherColors {
    val current: LauncherPalette
        @Composable get() = LocalPalette.current
}

/**
 * Spacing scale shared by every screen.
 */
object LauncherSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 40.dp
    val gutter = 24.dp
    val hairline = 1.dp
    val touchTarget = 48.dp
}

/**
 * Offline Editorial Typography:
 * System serif gives the clock, screen titles, and daily anchor tactile paper warmth
 * while crisp sans keeps dense app rows effortless to scan. Tabular numerals prevent
 * jitter on timers and usage readouts.
 */
object LauncherType {
    val clock = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 64.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-2.0).sp,
        fontFeatureSettings = "tnum",
    )
    val editorialTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 26.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.4).sp,
        lineHeight = 32.sp,
    )
    val editorialQuote = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp,
    )
    val date = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.1.sp,
    )
    val title = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 22.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.2).sp,
    )
    val section = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.4.sp,
    )
    val appLabel = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
    )
    val body = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
    )
    val secondary = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    )
    val action = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    )
}

/**
 * Pure fitting function ensuring the editorial clock never clips at raised font scales.
 */
fun clockSizeSp(screenWidthDp: Int, fontScale: Float, base: Float = 64f): Float {
    if (fontScale <= 0f) return base
    if (screenWidthDp <= 0) return base
    val available = screenWidthDp - 2 * LauncherSpace.gutter.value
    val digitsEm = 4 * 0.60f
    val colonEm = 0.30f
    val suffixEm = 2 * 0.55f
    val gapDp = LauncherSpace.sm.value
    val suffixSp = suffixEm * LauncherType.secondary.fontSize.value
    val fitted = ((available - gapDp) / fontScale - suffixSp) / (digitsEm + colonEm)
    return fitted.coerceIn(28f, base)
}

private fun ColorScheme.inLauncherPalette(palette: LauncherPalette): ColorScheme = copy(
    background = palette.background,
    surface = palette.background,
    onBackground = palette.primary,
    onSurface = palette.primary,
    primary = palette.primary,
    onPrimary = palette.background,
    outline = palette.separator,
    surfaceContainerLowest = palette.background,
    surfaceContainerLow = palette.background,
    surfaceVariant = palette.surfaceElevated,
    secondaryContainer = palette.surfaceElevated,
    surfaceContainer = palette.surfaceElevated,
    surfaceContainerHigh = palette.separator,
    surfaceContainerHighest = palette.separator,
    onSurfaceVariant = palette.primary,
    onSecondaryContainer = palette.primary,
    outlineVariant = palette.separator,
    inverseSurface = palette.primary,
    inverseOnSurface = palette.background,
    surfaceTint = Color.Transparent,
    scrim = palette.background,
    error = palette.accent,
    onError = palette.background,
)

@Composable
fun LauncherTheme(
    mode: ThemeMode,
    nightShieldActive: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = when {
        nightShieldActive -> NightShieldPalette
        mode == ThemeMode.LIGHT -> LightPalette
        else -> DarkPalette
    }
    val scheme = if (palette.isDark) {
        darkColorScheme().inLauncherPalette(palette)
    } else {
        lightColorScheme().inLauncherPalette(palette)
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
    }
}
