package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import kotlin.math.cos
import kotlin.math.sin

/* ---------------------------------------------------------------- an instrument of the Duo dashboard (owner, 2026-12-29) */

/** Where every scale starts, clockwise from three o'clock: the lower left; its way round. The level of the source closes the ring below. */
internal const val FROM = 150f
internal const val SWEEP = 240f
private const val LEVEL_FROM = 138f
private const val LEVEL_SWEEP = -96f

/** The rim with the light on it; the band of the marks, its inner edge; the field of light inside it. */
private const val RIM_R = 376f
private const val BAND_R = 336f
private const val BAND_W = 44f
private const val EDGE_R = 314f
private const val FIELD_R = 247f
private const val FIELD_W = 134f
private const val HUB_R = 184f

/** A scale round an instrument: a labelled mark every [step] over [span] and four short ones between; up to [edge] it runs in [low], past it in [high]. */
internal class GaugeScale(private val span: IntRange, private val step: Int, private val edge: Int, val low: Color, private val high: Color, private val label: (Int) -> String) {
    fun place(value: Int): Float = powerFraction(value, span)
    fun color(value: Int): Color = if (value < edge) low else high

    /** The parts of the way between [a] and [b] (0..1), each in its colour. */
    fun parts(a: Float, b: Float): List<Zone> = place(edge).let { at ->
        val from = minOf(a, b)
        val to = maxOf(a, b)
        listOf(Zone(from, minOf(to, at), low), Zone(maxOf(from, at), to, high)).filter { it.from < it.to }
    }

    /** Every mark's place (0..1), whether it is a labelled one, its colour; [parts] of a step between two labels. */
    inline fun marks(parts: Int = 5, draw: (at: Float, main: Boolean, color: Color) -> Unit) {
        val n = (span.last - span.first) * parts / step
        for (i in 0..n) draw(i / n.toFloat(), i % parts == 0, color(span.first + i * step / parts))
    }

    /** The labels, [r] from [centre], on a scale [sweep] degrees round starting at [from], or on its mirror image; a soft shade keeps them off the needle. */
    @Composable
    fun Labels(centre: Offset, r: Float, style: TextStyle, sweep: Float = SWEEP, mirrored: Boolean = false, from: Float = FROM) {
        val shaded = style.copy(shadow = Shadow(LocalGr.current.metal(0.03f), Offset.Zero, with(LocalDensity.current) { px(7).toPx() }))
        for (v in span step step) {
            val c = polar(r, from + sweep * place(v))
            val at = Modifier.offset(px(centre.x + (if (mirrored) -c.x else c.x) - 60), px(centre.y + c.y - 24))
            Box(at.size(px(120), px(48)), Alignment.Center) {
                repeat(3) { OneLine(label(v), shaded) }
            }
        }
    }
}

private val POCKET = svgPath("M-78 92H78Q100 92 116 106L262 226A346 346 0 0 1 -262 226L-116 106Q-100 92 -78 92Z")

internal fun polar(r: Float, degrees: Float): Offset = Math.toRadians(degrees.toDouble()).let { Offset(r * cos(it).toFloat(), r * sin(it).toFloat()) }

/** An arc round the origin. */
internal fun DrawScope.arc(r: Float, from: Float, sweep: Float, brush: Brush, stroke: Stroke) =
    drawArc(brush, from, sweep, false, Offset(-r, -r), Size(2 * r, 2 * r), style = stroke)

/** The same along [zone] of a scale that runs [sweep] degrees round. */
internal fun DrawScope.along(zone: Zone, r: Float, brush: Brush, width: Float, sweep: Float = SWEEP) = arc(r, FROM + sweep * zone.from, sweep * (zone.to - zone.from), brush, Stroke(width))

/** An arc of light on the rim. */
private fun DrawScope.glowing(from: Float, sweep: Float, color: Color) = halo(12f) { w, a -> arc(RIM_R, from, sweep, SolidColor(color.copy(alpha = a)), Stroke(w, cap = StrokeCap.Round)) }

/** [draw] round the middle of a square [side] mockup px wide, a px a unit. */
internal fun DrawScope.centred(side: Float, draw: DrawScope.() -> Unit) =
    translate(size.width / 2, size.height / 2) { scale(size.width / side, size.width / side, Offset.Zero) { draw() } }

/** The instrument centred on [cx] of the Duo box: [value] on [dial] with its needle, null = at rest; how full the [source] is below. What moves has a layer of its own. */
@Composable
internal fun Gauge(cx: Int, dial: GaugeScale, value: Int?, source: Store?) {
    val p = LocalGr.current
    val box = Modifier.at(cx - 400, 0, 800, 800)
    Canvas(box) { centred(800f) { face(p, dial, value != null, source?.color) } }
    val zero = dial.place(0)
    val at by animatedValue(dial.place(value ?: 0), "gauge")
    val full by animatedValue(source?.share, "gaugeLevel")
    Canvas(box.graphicsLayer()) {
        centred(800f) {
            if (source != null && full > 0f) glowing(LEVEL_FROM, LEVEL_SWEEP * full, source.color)
            if (value != null) {
                val way = dial.parts(zero, at)
                for (z in way) along(z, BAND_R, SolidColor(z.color.copy(alpha = 0.3f)), BAND_W)
                for (z in way.asReversed()) glowing(FROM + SWEEP * z.from, SWEEP * (z.to - z.from), z.color)
                needle(FROM + SWEEP * at, dial.color(value))
            }
        }
    }
    dial.Labels(Offset(cx.toFloat(), 400f), 268f, grStyle(34f, GrType.W_LABEL, color = if (value != null) p.textPrimary else p.textSecondary))
}

private fun DrawScope.needle(degrees: Float, color: Color) {
    val side = polar(11f, degrees + 90)
    val base = polar(170f, degrees)
    val path = Path().apply {
        polar(352f, degrees).let { moveTo(it.x, it.y) }
        (base + side).let { lineTo(it.x, it.y) }
        (base - side).let { lineTo(it.x, it.y) }
        close()
    }
    val steel = lerp(color, Color.White, 0.18f)
    halo(2f) { w, a -> drawPath(path, if (a < 1f) color.copy(alpha = a) else steel, style = Stroke(w, join = StrokeJoin.Round)) }
    drawPath(path, steel)
}

/** What stands still: the rim, the zones' light, the marks, the empty rings, the hub and the pocket of the [source] over it. */
private fun DrawScope.face(p: GrPalette, dial: GaugeScale, on: Boolean, source: Color?) {
    val o = Offset.Zero
    drawCircle(Brush.radialGradient(listOf(p.metal(0.05f), p.metal(0.013f)), o, RIM_R), RIM_R, o)
    drawCircle(Brush.verticalGradient(0f to p.metal(0.33f), 0.45f to p.metal(0.125f), 1f to p.metal(0.18f), startY = -RIM_R, endY = RIM_R), RIM_R, o, style = Stroke(22f))
    drawCircle(p.textPrimary.copy(alpha = 0.12f), 386.5f, o, style = Stroke(1.5f))
    drawCircle(Color.Black.copy(alpha = 0.6f), 364f, o, style = Stroke(5f))
    val dim = if (on) 1f else 0.25f
    for (z in dial.parts(0f, 1f)) {
        along(z, FIELD_R, Brush.radialGradient(0.6f to z.color.copy(alpha = 0f), 1f to z.color.copy(alpha = 0.42f * dim), center = o, radius = EDGE_R), FIELD_W)
        along(z, BAND_R, SolidColor(z.color.copy(alpha = 0.36f * dim)), BAND_W)
        along(z, EDGE_R, SolidColor(z.color.copy(alpha = 0.75f * dim)), 2f)
    }
    dial.marks { at, main, c ->
        val a = FROM + SWEEP * at
        drawLine(c.copy(alpha = if (main) maxOf(0.35f, dim) else 0.7f * maxOf(0.5f, dim)), polar(356f, a), polar(if (main) 316f else 340f, a), if (main) 6f else 2.5f, StrokeCap.Round)
    }
    val empty = SolidColor(p.metal(0.19f))
    arc(RIM_R, LEVEL_FROM, LEVEL_SWEEP, empty, Stroke(12f, cap = StrokeCap.Round))
    drawCircle(Brush.verticalGradient(listOf(p.metal(0.13f), p.metal(0.027f)), startY = -HUB_R, endY = HUB_R), HUB_R, o)
    drawCircle(p.textPrimary.copy(alpha = 0.2f), HUB_R, o, style = Stroke(2f))
    if (source == null) return
    halo(2f) { w, a -> drawPath(POCKET, source.copy(alpha = a * 0.6f), style = Stroke(w, join = StrokeJoin.Round)) }
    drawPath(POCKET, p.metal(0.022f))
    drawPath(POCKET, Brush.verticalGradient(listOf(source.copy(alpha = 0.3f), source.copy(alpha = 0.08f)), startY = 92f, endY = 346f))
    drawPath(POCKET, source.copy(alpha = 0.6f), style = Stroke(2f))
}
