package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.bydmate.app.R
import com.bydmate.app.ui.design.LocalGlow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The rose, [side] mockup px, drawn in a 240 box: a dial with no fill of its own (owner, 2.0.1), 5° ticks (every 30° longer, N red), an eight-point star, the
 * letters, and the needle with a hub. Heading up (owner, 2.0.10): the needle stands still, red up to where the car goes, blue
 * behind, and the dial turns by [bearing] under it, its letters upright. No bearing: north up, no needle.
 */
@Composable
internal fun CompassRose(bearing: Float?, side: Float) {
    val p = LocalGr.current
    val measurer = rememberTextMeasurer()
    val letters = listOf(
        stringResource(R.string.home_gr_cmp_n), stringResource(R.string.home_gr_cmp_e),
        stringResource(R.string.home_gr_cmp_s), stringResource(R.string.home_gr_cmp_w),
    )
    val north = grStyle(28f * side / COMPASS, 600, color = p.heat, tnum = false)
    val other = grStyle(26f * side / COMPASS, 600, color = p.textSecondary, tnum = false)
    val layouts = remember(letters, p) {
        letters.mapIndexed { i, l -> measurer.measure(l, if (i == 0) north else other) }
    }
    val line = p.textSecondary
    val glow = LocalGlow.current != null
    Canvas(Modifier.size(px(side))) {
        val k = size.width / COMPASS
        fun pt(r: Float, a: Double) = Offset(120 * k + r * k * sin(a).toFloat(), 120 * k - r * k * cos(a).toFloat())
        val c = Offset(120 * k, 120 * k)
        val turn = -(bearing ?: 0f)
        if (glow) drawCircle(Brush.verticalGradient(listOf(line.copy(alpha = 0.75f), line.copy(alpha = 0.2f))), 115 * k, c, style = Stroke(6 * k))
        else drawCircle(line.copy(alpha = 0.22f), 116 * k, c, style = Stroke(2.5f * k))
        rotate(turn, c) { dial(line, p.heat, ::pt, c, k) }
        // Letters by their baselines as the mockup sets them: N (120, 48), E (194, 129), S (120, 210), W (46, 129); each
        // goes round with the dial and stays upright.
        val spots = listOf(Offset(120f, 48f), Offset(194f, 129f), Offset(120f, 210f), Offset(46f, 129f))
        layouts.forEachIndexed { i, l ->
            val mid = Offset(spots[i].x * k, spots[i].y * k - l.firstBaseline + l.size.height / 2f)
            val at = c + (mid - c).turned(turn)
            drawText(l, topLeft = Offset(at.x - l.size.width / 2f, at.y - l.size.height / 2f))
        }
        if (bearing != null) for ((way, color) in listOf(PI to p.cold, 0.0 to p.heat)) {
            val tip = pt(78f, way)
            val right = pt(10f, PI / 2)
            drawPath(triangle(tip, right, pt(10f, -PI / 2)), color)
            if (glow) drawPath(triangle(tip, right, c), Color.Black.copy(alpha = 0.3f)) // its far side in the shade
        }
        drawCircle(p.cardTop, 11 * k, c)
        drawCircle(line, 11 * k, c, style = Stroke(3 * k))
    }
}

private fun triangle(a: Offset, b: Offset, c: Offset) = Path().apply {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    close()
}

/** The turning part of the rose: rings, ticks (N red) and the star, north up. */
private fun DrawScope.dial(line: Color, north: Color, pt: (Float, Double) -> Offset, c: Offset, k: Float) {
    drawCircle(line.copy(alpha = 0.10f), 96 * k, c, style = Stroke(1.5f * k))
    for (i in 0 until 72) {
        val a = i * 5 * PI / 180
        val major = i % 6 == 0
        val color = when {
            i == 0 -> north
            major -> line
            else -> line.copy(alpha = 0.35f)
        }
        drawLine(color, pt(if (major) 100f else 104f, a), pt(110f, a), (if (major) 2.4f else 1.3f) * k)
    }
    drawCircle(line.copy(alpha = 0.12f), 54 * k, c, style = Stroke(1.5f * k))
    for (d in 0 until 360 step 45) {
        val a = d * PI / 180
        val len = if (d % 90 == 0) 62f else 40f
        val star = Path().apply {
            val tip = pt(len, a)
            val l = pt(9f, a + 0.35)
            val r = pt(9f, a - 0.35)
            moveTo(tip.x, tip.y); lineTo(l.x, l.y); lineTo(c.x, c.y); lineTo(r.x, r.y); close()
        }
        drawPath(star, line.copy(alpha = if (d % 90 == 0) 0.16f else 0.10f))
    }
}

/** This vector turned by [degrees] clockwise on screen (y down). */
internal fun Offset.turned(degrees: Float): Offset {
    val a = degrees * PI / 180
    val cs = cos(a).toFloat()
    val sn = sin(a).toFloat()
    return Offset(x * cs - y * sn, x * sn + y * cs)
}
