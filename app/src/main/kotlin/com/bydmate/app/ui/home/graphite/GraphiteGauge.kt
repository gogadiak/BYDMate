package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/* ---------------------------------------------------------------- an instrument of the Duo dashboard (owner, 2026-12-29) */

/** The instruments' centre height and the scale's way round, clockwise from the lower left; the level of the source closes the ring below. */
private const val CENTRE = 400f
private const val FROM = 150f
private const val SWEEP = 240f
private const val LEVEL_FROM = 138f
private const val LEVEL_SWEEP = -96f

private const val RING_R = 372f
private const val ZONE_R = 276f
private const val ZONE_W = 166f

/** A scale round the instrument: a labelled mark every [step] over [span]; up to [edge] it runs in [low], past it in [high]. */
internal class GaugeScale(val span: IntRange, val step: Int, val edge: Int, val low: Color, val high: Color, val label: (Int) -> String) {
    fun place(value: Int): Float = powerFraction(value, span)
    fun color(value: Int): Color = if (value < edge) low else high
}

private val HUB = gaugePath("M-150 98A180 180 0 1 1 150 98Q128 92 78 92H-78Q-128 92 -150 98Z")
private val POCKET = gaugePath("M-78 92H78Q100 92 116 106L262 226A346 346 0 0 1 -262 226L-116 106Q-100 92 -78 92Z")

private fun gaugePath(d: String): Path = PathParser().parsePathString(d).toPath()

private fun polar(r: Float, degrees: Float): Offset = Math.toRadians(degrees.toDouble()).let { Offset(r * cos(it).toFloat(), r * sin(it).toFloat()) }

private fun DrawScope.arc(r: Float, from: Float, sweep: Float, brush: Brush, stroke: Stroke) =
    drawArc(brush, from, sweep, false, Offset(-r, -r), Size(2 * r, 2 * r), style = stroke)

/** An arc of light along the ring. */
private fun DrawScope.glowing(from: Float, sweep: Float, color: Color) {
    for ((w, a) in listOf(44f to 0.10f, 28f to 0.16f, 14f to 1f)) arc(RING_R, from, sweep, SolidColor(color.copy(alpha = a)), Stroke(w, cap = StrokeCap.Round))
}

/** The instrument centred on [cx] of the Duo box ([w] wide): [value] on [dial] with its needle, null = at rest; [level] % of the source in [source]'s colour below. */
@Composable
internal fun Gauge(cx: Float, w: Float, dial: GaugeScale, value: Int?, level: Int?, source: Color) {
    val p = LocalGr.current
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / w
        translate(cx * u, CENTRE * u) { scale(u, u, Offset.Zero) { face(p, dial, value != null, source) } }
    }
    val zero = dial.place(0)
    val at by animatedValue(dial.place(value ?: 0), "gauge")
    val full by animatedValue((level ?: 0) / 100f, "gaugeLevel")
    val color = dial.color(value ?: 0)
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / w
        translate(cx * u, CENTRE * u) {
            scale(u, u, Offset.Zero) {
                if (full > 0f) glowing(LEVEL_FROM, LEVEL_SWEEP * full, source)
                if (value != null) {
                    if (at != zero) {
                        arc(ZONE_R, FROM + SWEEP * zero, SWEEP * (at - zero), SolidColor(color.copy(alpha = 0.22f)), Stroke(ZONE_W))
                        glowing(FROM + SWEEP * zero, SWEEP * (at - zero), color)
                    }
                    needle(FROM + SWEEP * at, color)
                }
            }
        }
    }
    val marks = grStyle(34f, GrType.W_LABEL, color = if (value != null) p.textPrimary else p.textSecondary)
    for (v in dial.span step dial.step) {
        val c = polar(268f, FROM + SWEEP * dial.place(v))
        Box(Modifier.offset(px(cx + c.x - 60), px(CENTRE + c.y - 24)).size(px(120), px(48)), Alignment.Center) { Text(dial.label(v), maxLines = 1, softWrap = false, style = marks) }
    }
}

private fun DrawScope.needle(degrees: Float, color: Color) {
    val side = polar(9f, degrees + 90)
    val base = polar(150f, degrees)
    val path = Path().apply {
        polar(320f, degrees).let { moveTo(it.x, it.y) }
        (base + side).let { lineTo(it.x, it.y) }
        (base - side).let { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, color.copy(alpha = 0.22f), style = Stroke(26f, join = StrokeJoin.Round))
    drawPath(path, color, style = Stroke(4f, join = StrokeJoin.Round))
    drawPath(path, color)
}

/** What stands still: the rim, the zones' light, the marks, the empty rings, the source's pocket and the hub over it. */
private fun DrawScope.face(p: GrPalette, dial: GaugeScale, on: Boolean, source: Color) {
    fun metal(a: Float) = lerp(p.bg, p.textPrimary, a)
    drawCircle(Color.Black.copy(alpha = 0.5f), 388f, Offset.Zero, style = Stroke(14f))
    drawCircle(Brush.radialGradient(0f to metal(0.05f), 0.8f to metal(0.015f), 1f to metal(0.06f), center = Offset.Zero, radius = 380f), 380f, Offset.Zero)
    drawCircle(Brush.verticalGradient(0f to metal(0.27f), 0.5f to metal(0.1f), 1f to metal(0.18f), startY = -380f, endY = 380f), 380f, Offset.Zero, style = Stroke(14f))
    val edge = dial.place(dial.edge)
    for ((a, b, c) in listOf(Triple(0f, edge, dial.low), Triple(edge, 1f, dial.high))) {
        val light = Brush.radialGradient(0.5f to c.copy(alpha = 0.02f), 1f to c.copy(alpha = if (on) 0.34f else 0.05f), center = Offset.Zero, radius = 359f)
        if (b > a) arc(ZONE_R, FROM + SWEEP * a, SWEEP * (b - a), light, Stroke(ZONE_W))
    }
    val fifth = dial.step / 5f
    val n = ((dial.span.last - dial.span.first) / fifth).roundToInt()
    for (i in 0..n) {
        val main = i % 5 == 0
        val a = FROM + SWEEP * i / n
        val c = if (on) dial.color((dial.span.first + i * fifth).roundToInt()) else p.textTertiary
        drawLine(c.copy(alpha = if (main) 1f else 0.55f), polar(350f, a), polar(if (main) 314f else 332f, a), if (main) 6f else 2.5f, StrokeCap.Round)
    }
    val empty = SolidColor(metal(0.14f))
    arc(RING_R, FROM, SWEEP, empty, Stroke(12f, cap = StrokeCap.Round))
    arc(RING_R, LEVEL_FROM, LEVEL_SWEEP, empty, Stroke(12f, cap = StrokeCap.Round))
    drawPath(POCKET, lerp(p.cardBottom, source, 0.1f))
    drawPath(POCKET, source.copy(alpha = 0.34f), style = Stroke(2f))
    drawPath(HUB, Brush.verticalGradient(listOf(metal(0.15f), metal(0.04f)), startY = -180f, endY = 98f))
    drawPath(HUB, p.textPrimary.copy(alpha = 0.2f), style = Stroke(2f))
}
