package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px

/* ---------------------------------------------------------------- the Location card's ridges */

/** Two faint ridges, the far one with snow on its peaks, fading out to the left (owner, 2026-12-02). */
@Composable
internal fun Mountains(modifier: Modifier) {
    val p = LocalGr.current
    val line = p.textSecondary
    val snow = p.textPrimary
    // No offscreen layer and mask (1.0.4 drew a dark seam on its left edge): every fill and stroke
    // carries the left fade in its own shader instead.
    Canvas(modifier) {
        fun path(pts: List<Pair<Float, Float>>, closed: Boolean) = Path().apply {
            pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * size.width, y * size.height) else lineTo(x * size.width, y * size.height) }
            if (closed) {
                lineTo(size.width, size.height)
                lineTo(pts.first().first * size.width, size.height)
                close()
            }
        }
        val stroke = Stroke(px(1.6f).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(path(FAR_RIDGE, true), fadedFill(line, 0.16f))
        drawPath(path(FAR_RIDGE, false), fadedLine(line, 0.35f, size.width), style = stroke)
        SNOW_CAPS.forEach { cap -> drawPath(path(cap, false).apply { close() }, snow.copy(alpha = 0.5f)) }
        drawPath(path(NEAR_RIDGE, true), fadedFill(line, 0.28f))
        drawPath(path(NEAR_RIDGE, false), fadedLine(line, 0.5f, size.width), style = stroke)
    }
}

/** [c] at [alpha], clear in the left quarter. */
private fun fadedLine(c: Color, alpha: Float, width: Float): Brush =
    Brush.horizontalGradient(0f to c.copy(alpha = 0f), 0.25f to c.copy(alpha = alpha), startX = 0f, endX = width)

/** [c] at [alpha] at the top fading to nothing at the bottom, and clear in the left quarter. */
private fun fadedFill(c: Color, alpha: Float): Brush = object : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val down = android.graphics.LinearGradient(
            0f, 0f, 0f, size.height, c.copy(alpha = alpha).toArgb(), c.copy(alpha = 0f).toArgb(), android.graphics.Shader.TileMode.CLAMP,
        )
        val across = android.graphics.LinearGradient(
            0f, 0f, size.width * 0.25f, 0f, Color.Transparent.toArgb(), Color.Black.toArgb(), android.graphics.Shader.TileMode.CLAMP,
        )
        return android.graphics.ComposeShader(down, across, android.graphics.PorterDuff.Mode.DST_IN)
    }
}

// The ridges in a 330 × 150 box, as fractions.
private fun ridge(vararg pts: Int): List<Pair<Float, Float>> = pts.toList().chunked(2).map { (x, y) -> x / 330f to y / 150f }
private val FAR_RIDGE = ridge(0, 120, 50, 92, 80, 104, 120, 62, 150, 80, 185, 38, 215, 66, 245, 50, 285, 84, 330, 70)
private val NEAR_RIDGE = ridge(40, 150, 95, 112, 125, 124, 165, 90, 195, 106, 235, 80, 265, 98, 300, 86, 330, 100)
private val SNOW_CAPS = listOf(
    ridge(175, 50, 185, 38, 196, 52, 190, 49, 185, 54, 180, 49),
    ridge(238, 58, 245, 50, 253, 60, 248, 58, 245, 61),
)
