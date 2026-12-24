package com.bydmate.app.ui.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

// fork: a getter, not a val: rebuilt from the scheme on every read (cheap), so Material
// components follow a scheme switch along with the app's own tokens.
private val DarkColorScheme get() = darkColorScheme(
    background = NavyDark,
    surface = CardSurface,
    surfaceVariant = CardSurfaceElevated,
    primary = AccentGreen,
    secondary = AccentBlue,
    error = SocRed,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onPrimary = NavyDark,
    onSecondary = NavyDark,
    outline = CardBorder,
    surfaceTint = Color.Transparent
)

/**
 * fork: text is as big as the design draws it, whatever the system's font scale (owner, 2026-12-24: one style, no
 * text size setting). A window re-provides LocalDensity from its own context, so its content starts with this again.
 */
@Composable
fun FixedTextSize(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f), content = content)

@Composable
fun BYDMateTheme(content: @Composable () -> Unit) = FixedTextSize {
    GrLookProvider {
        MaterialTheme(colorScheme = DarkColorScheme, typography = BYDMateTypography, shapes = AppShapes, content = content)
    }
}

/** The dashboard's Inter with its figure set (grStyle): one font on every page. */
private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Medium) = TextStyle(
    fontFamily = GrInter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, fontFeatureSettings = "tnum, cv11, ss01",
)

val BYDMateTypography = Typography(
    displayLarge = type(57, 64), displayMedium = type(45, 52), displaySmall = type(36, 44),
    headlineLarge = type(22, 28, FontWeight.SemiBold), headlineMedium = type(22, 28), headlineSmall = type(18, 24),
    titleLarge = type(18, 24), titleMedium = type(16, 22), titleSmall = type(14, 20),
    bodyLarge = type(16, 22, FontWeight.Normal), bodyMedium = type(14, 20, FontWeight.Normal), bodySmall = type(12, 16, FontWeight.Normal),
    labelLarge = type(14, 20), labelMedium = type(12, 16), labelSmall = type(12, 16),
)

/** The tile's corner on controls, the card's on dialogs. */
internal val AppShapes = RoundedCornerShape(px(GR_TILE_R)).let { tile ->
    val card = RoundedCornerShape(px(GR_CARD_RADIUS))
    Shapes(extraSmall = tile, small = tile, medium = tile, large = card, extraLarge = card)
}

// fork: the author's names for the dashboard's scheme (GrPalette): the rule editor and the windows over other apps
// read them. Getters: one read inside a composable follows a scheme switch.
private val scheme get() = GraphiteLookState.scheme.palette

val NavyDark: Color get() = scheme.bg
val CardSurface: Color get() = scheme.cardTop
val CardSurfaceElevated: Color get() = scheme.tabActive.compositeOver(scheme.cardTop)
val CardBorder: Color get() = scheme.track.compositeOver(scheme.cardTop)

val AccentGreen: Color get() = scheme.highlight
val AccentBlue: Color get() = scheme.cold
val AccentOrange: Color get() = scheme.fuel

val TextPrimary: Color get() = scheme.textPrimary
val TextSecondary: Color get() = scheme.textSecondary
val TextMuted: Color get() = scheme.textTertiary

val SocRed: Color get() = scheme.heat
