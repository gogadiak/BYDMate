package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** A plate of the scheme's dark glass over a picture, its rim grey or alight in [tint]. */
@Composable
internal fun Modifier.glass(tint: Color? = null, radius: Float = 22f): Modifier = LocalGr.current.let { p ->
    this then remember(p, tint, radius) {
        Modifier.drawWithCache {
            val u = px(1).toPx()
            val r = CornerRadius(radius * u)
            val around = blurPaint(tint?.copy(alpha = 0.3f) ?: Color.Black.copy(alpha = 0.45f), 26 * u)
            val fill = Brush.verticalGradient(listOf(0.13f to 0.88f, 0.04f to 0.92f).map { (light, a) -> p.metal(light).let { if (tint == null) it else lerp(it, tint, 0.14f) }.copy(alpha = a) })
            val rim = (tint ?: p.textPrimary).copy(alpha = if (tint == null) 0.16f else 0.7f)
            onDrawBehind {
                drawNativeRoundRect(Rect(Offset(0f, if (tint == null) 8 * u else 0f), size), r.x, around)
                drawRoundRect(fill, cornerRadius = r)
                drawRoundRect(rim, cornerRadius = r, style = Stroke(1.5f * u))
            }
        }
    }
}
