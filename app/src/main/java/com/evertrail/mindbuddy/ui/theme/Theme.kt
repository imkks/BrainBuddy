package com.evertrail.mindbuddy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * MindBuddy design tokens — "calm paper journal meets a kind clinician".
 *
 * Source: MindBuddy-stitch/stitch-manifest.md (Stitch design system, quieted
 * per its translation notes). Rules the screen lanes should keep:
 * - warm paper, deep pine, sage; amber rationed to ONE element per screen
 *   (a sun, a progress end-dot, a bookmark) and never used as light-mode text
 *   (amber on paper is 2.3:1 — decorative only; dark amber is 10.9:1).
 * - flat: elevation 0 everywhere, depth from hairlines + whitespace.
 * - 24dp page margins, 4dp spacing grid, system sans, weights 400/500/600.
 * - three text roles only: primary / secondary / muted (see [MindColors]).
 * - no gradients, glows, emoji, uppercase tracked labels, or badge pills.
 */

// ---------------------------------------------------------------- palette
val Paper = Color(0xFFFAF8F5)
val SurfaceLow = Color(0xFFF5F3F0)
val Ink = Color(0xFF1B1C1A)
val InkVariant = Color(0xFF414944)          // secondary text, 8.8:1 on paper
val InkMuted = Color(0xFF5A655E)            // muted text, 5.7:1 on paper
val PineDeep = Color(0xFF013626)
val Pine = Color(0xFF1E4D3B)                // primary / button fill
val Sage = Color(0xFF446554)                // 6.1:1 on paper
val SageTint = Color(0xFFDFE2DD)            // sage at ~15% over paper (quieted selected fill)
val Hairline = Color(0xFFE5E0D8)
val Amber = Color(0xFFD99B4E)               // decorative only in light mode
val ErrorRed = Color(0xFFBA1A1A)

val DarkBg = Color(0xFF0D1512)
val DarkElevated = Color(0xFF19221E)
val DarkInk = Color(0xFFDCE5DF)             // 14.4:1 on DarkBg
val DarkInkVariant = Color(0xFFA9B8AE)      // secondary text, 9.0:1 on DarkBg
val DarkInkMuted = Color(0xFF93A69A)        // muted text, 7.2:1 on DarkBg, 6.3:1 on elevated
val DarkPrimary = Color(0xFF99D3B8)         // 10.9:1 on DarkBg
val DarkPrimaryContainer = Color(0xFF354C41)
val DarkSageTint = Color(0xFF22302A)        // quiet selected/icon-chip fill on dark
val DarkHairline = Color(0xFF2A3530)
val DarkAmber = Color(0xFFFCBA5F)

// Scene bands (GardenScene / HillsDivider): flat colour, never gradients.
// Sky shifts by time of day; hills layer far → near in sage → pine steps.
val SceneSkyDawn = Color(0xFFF7E3C2)
val SceneSkyDay = Color(0xFFF3ECDD)
val SceneSkyDusk = Color(0xFFF2D8B8)
val SceneSkyNight = Color(0xFF14231C)
val HillFar = Color(0xFFC7D8C4)
val HillMid = Color(0xFF8DAE92)
val HillNear = Color(0xFF2C5F47)
val HillFarDark = Color(0xFF1E3328)
val HillMidDark = Color(0xFF2A4A38)
val HillNearDark = Color(0xFF38634C)
val MoonPaper = Color(0xFFEDE6D4)

/**
 * Roles Material's scheme has no slot for. Read via `MindTheme.colors`.
 * [textPrimary]/[textSecondary]/[textMuted] are the only three text colours;
 * all pass 4.5:1 on their background in both themes.
 */
data class MindColors(
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val hairline: Color,
    val sageTint: Color,
    val pine: Color,
    val amber: Color,
    val isDark: Boolean,
)

private val LightMindColors = MindColors(
    textPrimary = Ink,
    textSecondary = InkVariant,
    textMuted = InkMuted,
    hairline = Hairline,
    sageTint = SageTint,
    pine = Pine,
    amber = Amber,
    isDark = false,
)

private val DarkMindColors = MindColors(
    textPrimary = DarkInk,
    textSecondary = DarkInkVariant,
    textMuted = DarkInkMuted,
    hairline = DarkHairline,
    sageTint = DarkSageTint,
    pine = DarkPrimary,
    amber = DarkAmber,
    isDark = true,
)

val LocalMindColors = staticCompositionLocalOf { LightMindColors }

/** Access point for design tokens: `MindTheme.colors`, `.spacing`, `.radius`. */
object MindTheme {
    val colors: MindColors
        @Composable @ReadOnlyComposable get() = LocalMindColors.current
    val spacing: MindSpacing get() = MindSpacing
    val radius: MindRadius get() = MindRadius
}

// ---------------------------------------------------------------- spacing
/** 4dp grid. Page margin 24, gutter 16, section gaps 24–40. */
object MindSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 40.dp
    val pageMargin = 24.dp
    val gutter = 16.dp
    val sectionGap = 32.dp
    val rowVertical = 16.dp
    val cardPadding = 20.dp
    val touchTarget = 48.dp
}

/** Nested radius: inner = outer − padding, never below 4. Not everything is a pill. */
object MindRadius {
    val chip = 6.dp
    val control = 8.dp   // buttons, fields
    val inner = 12.dp    // elements nested inside a card
    val card = 16.dp
    val sheet = 20.dp
}

object MindElevation {
    val flat = 0.dp      // the only elevation in the app
}

object MindIconSize {
    val small = 18.dp
    val standard = 20.dp
    val large = 24.dp
    val chip = 40.dp     // icon-chip container
}

// ---------------------------------------------------------------- schemes
private val LightScheme = lightColorScheme(
    primary = Pine,
    onPrimary = Color.White,               // 9.6:1 on Pine
    primaryContainer = SageTint,
    onPrimaryContainer = PineDeep,         // 10.3:1 on SageTint
    secondary = Sage,
    onSecondary = Color.White,
    secondaryContainer = SageTint,
    onSecondaryContainer = PineDeep,
    tertiary = Amber,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFFF7E3C2),
    onTertiaryContainer = Color(0xFF4A320F),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = SurfaceLow,
    onSurfaceVariant = InkVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = Color(0xFFEFEBE4),
    surfaceContainerHigh = Color(0xFFE9E4DA),
    surfaceContainerHighest = Color(0xFFE3DDD1),
    outline = Color(0xFF717974),
    outlineVariant = Hairline,
    error = ErrorRed,
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkBg,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkInk,
    secondary = DarkPrimary,
    onSecondary = DarkBg,
    secondaryContainer = DarkSageTint,
    onSecondaryContainer = DarkInk,
    tertiary = DarkAmber,
    onTertiary = DarkBg,
    tertiaryContainer = Color(0xFF4A320F),
    onTertiaryContainer = DarkAmber,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkBg,
    onSurface = DarkInk,
    surfaceVariant = DarkElevated,
    onSurfaceVariant = DarkInkVariant,
    surfaceContainerLowest = Color(0xFF0A100D),
    surfaceContainerLow = Color(0xFF121B17),
    surfaceContainer = DarkElevated,
    surfaceContainerHigh = Color(0xFF202B25),
    surfaceContainerHighest = Color(0xFF28352E),
    outline = Color(0xFF8A9A8F),
    outlineVariant = DarkHairline,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF3A0A06),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(MindRadius.chip),
    small = RoundedCornerShape(MindRadius.control),
    medium = RoundedCornerShape(MindRadius.inner),
    large = RoundedCornerShape(MindRadius.card),
    extraLarge = RoundedCornerShape(MindRadius.sheet),
)

// System sans, sentence case, weights 400/500/600 only, no tracking on small
// text; display steps get a touch of tight tracking, as large type allows.
private fun style(weight: FontWeight, size: Int, line: Int, tracking: Float = 0f) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

private val AppTypography = Typography(
    // Display steps for the greeting / affirmation moments (Stitch headlines
    // were serif; per plan we keep system sans and take the scale + air).
    displayLarge = style(FontWeight.Medium, 40, 48, tracking = -0.5f),
    displayMedium = style(FontWeight.Medium, 34, 42, tracking = -0.4f),
    displaySmall = style(FontWeight.Medium, 32, 40, tracking = -0.3f),
    headlineLarge = style(FontWeight.Medium, 28, 36),
    headlineMedium = style(FontWeight.Medium, 24, 32),
    headlineSmall = style(FontWeight.Medium, 20, 28),
    titleLarge = style(FontWeight.SemiBold, 18, 24),
    titleMedium = style(FontWeight.SemiBold, 16, 22),
    titleSmall = style(FontWeight.SemiBold, 15, 20),
    bodyLarge = style(FontWeight.Normal, 17, 26),
    bodyMedium = style(FontWeight.Normal, 15, 23),
    bodySmall = style(FontWeight.Normal, 13, 19),
    labelLarge = style(FontWeight.Medium, 14, 18),
    labelMedium = style(FontWeight.Medium, 12, 16),
    labelSmall = style(FontWeight.Medium, 12, 16),
)

@Composable
fun MindBuddyTheme(themeMode: String = "system", content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    CompositionLocalProvider(
        LocalMindColors provides if (dark) DarkMindColors else LightMindColors,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
