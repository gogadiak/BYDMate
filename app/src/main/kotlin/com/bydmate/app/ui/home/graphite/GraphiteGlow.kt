package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.blurPaint
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.drawNativeRoundRect
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px

/* ---------------------------------------------------------------- what the lit dashboards share (owner's pictures, 2026-12-29) */

/** How far a stroke's light reaches past it, mockup px, in how many steps it fades and how strong the brightest one, at the stroke, is. */
private const val REACH = 22f
private const val STEPS = 12
private const val STEP_ALPHA = 0.08f

/**
 * A stroke [width] wide and its light: under it the same stroke wider and fainter, step by step. No blur, so a needle can
 * move in it. [draw] gets each stroke's width and alpha.
 */
internal inline fun halo(width: Float, reach: Float = REACH, draw: (width: Float, alpha: Float) -> Unit) {
    for (i in STEPS downTo 1) draw(width + 2 * reach * i / STEPS, STEP_ALPHA * (STEPS + 1 - i) / STEPS)
    draw(width, 1f)
}

/** Metal of the scheme: its background, [light] of the way to its text. */
internal fun GrPalette.metal(light: Float): Color = lerp(bg, textPrimary, light)

/** Figures polished like metal: the light falls on them from above. */
internal fun TextStyle.polished(p: GrPalette): TextStyle =
    copy(Brush.verticalGradient(0.22f to lerp(p.textPrimary, Color.White, 0.55f), 0.5f to p.textPrimary, 0.8f to lerp(p.textPrimary, Color.Black, 0.3f)))

/** One line of text, never wrapped. */
@Composable
internal fun OneLine(text: String, style: TextStyle, modifier: Modifier = Modifier) = Text(text, modifier, maxLines = 1, softWrap = false, style = style)

@Composable
internal fun Label(text: String, modifier: Modifier = Modifier, color: Color = LocalGr.current.textSecondary) =
    OneLine(text, grStyle(GrType.LABEL, GrType.W_LABEL, color = color, tnum = false), modifier)

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier, color: Color = LocalGr.current.caption) =
    OneLine(text, grStyle(GrType.CAPTION, GrType.W_CAPTION, color = color), modifier)

/** A figure [size] high with its [unit] on one line, both in [color] and its light. */
@Composable
internal fun Measure(value: String, unit: String, color: Color, modifier: Modifier = Modifier, size: Float = GrType.ACCENT, light: Color = color) = Row(modifier) {
    OneLine(value, grStyle(size, GrType.W_ACCENT, -1f, color).lit(light), Modifier.cssLine(size).alignByBaseline())
    if (unit.isNotEmpty()) Caption(unit, Modifier.padding(start = px(10)).alignByBaseline(), color)
}

/** A little lamp: a dot or a step of a scale in [color]; [lit]: it gives light. */
@Composable
internal fun Modifier.lamp(color: Color, lit: Boolean): Modifier = this then remember(color, lit) {
    Modifier.drawWithCache {
        val glow = blurPaint(color, 7 * px(1).toPx())
        onDrawBehind {
            if (lit) drawNativeRoundRect(Rect(Offset.Zero, size), size.height / 2, glow)
            drawRoundRect(color, cornerRadius = CornerRadius(size.height / 2))
        }
    }
}

/** A thin level [share] full, coloured along its way as [scale] and alight in [light]; [mark]: with a tick at its end, as the place on a scale. Null: unread, the way alone. */
@Composable
internal fun LevelBar(share: Float?, scale: List<Color>, light: Color, modifier: Modifier, mark: Boolean = false) {
    val track = LocalGr.current.track
    Box(modifier.height(px(8)).then(remember(share, scale, light, track, mark) {
        Modifier.drawWithCache {
            val u = px(1).toPx()
            val r = size.height / 2
            val lit = Size((size.width * (share ?: 0f)).coerceAtLeast(size.height), size.height)
            val fill = Brush.horizontalGradient(scale, 0f, size.width)
            val glow = blurPaint(light.copy(alpha = 0.7f), 12 * u)
            val tick = Offset((size.width * (share ?: 0f) - 2 * u).coerceIn(0f, size.width - 4 * u), -5 * u)
            onDrawBehind {
                drawRoundRect(track, cornerRadius = CornerRadius(r))
                if (share == null) return@onDrawBehind
                drawNativeRoundRect(Rect(Offset.Zero, lit), r, glow)
                drawRoundRect(fill, size = lit, cornerRadius = CornerRadius(r))
                if (mark) drawRoundRect(lerp(light, Color.White, 0.6f), tick, Size(4 * u, size.height + 10 * u), CornerRadius(2 * u))
            }
        }
    }))
}
