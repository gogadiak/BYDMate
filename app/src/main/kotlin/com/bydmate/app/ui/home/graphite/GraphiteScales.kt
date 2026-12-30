package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.blurPaint
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.drawNativeRoundRect
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px

/** Scale labels every 1 000 rpm. */
private val ENGINE_TICKS = (0..ENGINE_SCALE_RPM step 1_000).toList()

/** Fill of the rpm scale, 0..1; 0 for an unknown or stopped engine. */
internal fun rpmScaleFraction(rpm: Int?): Float = ((rpm ?: 0).coerceIn(0, ENGINE_SCALE_RPM)).toFloat() / ENGINE_SCALE_RPM

/** The place of [kw] in [span], 0..1. */
internal fun powerFraction(kw: Int, span: IntRange): Float = (kw.coerceIn(span) - span.first).toFloat() / (span.last - span.first)

/** The rpm scale's track over [span], filled from the zero mark: right for what the battery gives or takes from the charger, left for what it gets back. */
@Composable
internal fun PowerScale(kw: Int, span: IntRange, step: Int, color: Color, modifier: Modifier) {
    val p = LocalGr.current
    val zero = powerFraction(0, span)
    val at by animatedValue(powerFraction(kw, span), "powerScale")
    val from = minOf(zero, at)
    val to = maxOf(zero, at)
    Column(modifier) {
        if (p.dotMeters) DotMeter(RPM_DOTS_H, rows = 2) { t -> color.takeIf { to > from && t in from..to } } else Canvas(Modifier.fillMaxWidth().height(px(12))) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(p.track, cornerRadius = r)
            drawRoundRect(color, Offset(from * size.width, 0f), Size((to - from) * size.width, size.height), r)
            val mark = px(4).toPx()
            if (zero > 0f) drawRect(p.textPrimary, Offset(zero * size.width - mark / 2, -mark), Size(mark, size.height + 2 * mark))
        }
        RangeScaleRow((0..span.last - span.first step step).toList(), span.last - span.first, Modifier.padding(top = px(8)), from = span.first)
    }
}

/** 12 px track; the fill's green → yellow → red gradient spans the whole scale, so a colour is an rpm. */
@Composable
internal fun RpmScale(rpm: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val frac by animatedValue(rpmScaleFraction(rpm), "rpmScale")
    val stops = listOf(0f to p.electric, 0.5f to Color(0xFFE6D84A), 1f to p.heat)
    Column(modifier) {
        if (p.dotMeters) DotMeter(frac, stops, RPM_DOTS_H, rows = 2) else Canvas(Modifier.fillMaxWidth().height(px(12))) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(p.track, size = size, cornerRadius = r)
            val w = size.width * frac.coerceIn(0f, 1f)
            if (w > 0f) {
                val brush = ShaderBrush(
                    LinearGradientShader(Offset.Zero, Offset(size.width, 0f), stops.map { it.second }, stops.map { it.first }),
                )
                drawRoundRect(brush, size = Size(w, size.height), cornerRadius = CornerRadius(minOf(r.x, w / 2), minOf(r.y, w / 2)))
            }
        }
        // Every 2 000 in both languages: at the caption size seven ticks no longer fit (owner, 2026-12-02).
        val k = stringResource(R.string.home_gr_rpm_k)
        val ticks = ENGINE_TICKS.filter { it % 2_000 == 0 }
        // Each label centred under its own mark (the first and last kept inside the scale), so the
        // labels sit where their rpm is, whatever their widths.
        Layout(
            content = {
                ticks.forEach {
                    Text(
                        if (lang == GrLang.RU && it > 0) "${it / 1_000} $k" else grInt(it, lang),
                        maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption),
                        modifier = Modifier.cssLine(22f),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = px(8)),
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val width = constraints.maxWidth
            layout(width, placeables.maxOf { it.height }) {
                // Owner (2026-12-09, the mockup): spread from edge to edge, as CSS space-between.
                val free = (width - placeables.sumOf { it.width }).coerceAtLeast(0)
                val gap = if (placeables.size > 1) free / (placeables.size - 1) else 0
                var x = 0
                placeables.forEach { pl ->
                    pl.place(x, 0)
                    x += pl.width + gap
                }
            }
        }
    }
}

/* ---------------------------------------------------------------- the lit scales of the Car (owner's pictures, 2026-12-29) */

/** A level: the empty tube with a mark every tenth, its filled part a lit capsule in its own frame. */
@Composable
internal fun LevelBar(color: Color, fill: Float, modifier: Modifier = Modifier) {
    val p = LocalGr.current
    Canvas(modifier.fillMaxWidth().height(px(26))) {
        val u = size.height / 26
        val tube = CornerRadius(8 * u)
        drawRoundRect(p.track, Offset(0f, 5 * u), Size(size.width, 16 * u), tube)
        drawRoundRect(p.track, Offset(0f, 5 * u), Size(size.width, 16 * u), tube, Stroke(2 * u))
        if (fill > 0f) {
            val w = (size.width * fill).coerceIn(size.height, size.width)
            val shine = Brush.horizontalGradient(listOf(lerp(color, Color.Black, 0.15f), lerp(color, Color.White, 0.3f)), endX = w)
            drawNativeRoundRect(Rect(0f, 0f, w, size.height), size.height / 2, blurPaint(color.copy(alpha = 0.7f), 20 * u, stroke = 5 * u))
            drawRoundRect(p.cardBottom, size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2))
            drawRoundRect(shine, size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2), style = Stroke(2.5f * u))
            drawRoundRect(shine, Offset(6 * u, 6 * u), Size(w - 12 * u, 14 * u), CornerRadius(7 * u))
        }
        for (i in 1..9) drawRect(p.textPrimary.copy(alpha = 0.35f), Offset(size.width * i / 10 - u, 9 * u), Size(2 * u, 8 * u))
    }
}

/** A lit stretch of a [Ladder], 0..1 along it. */
internal data class Zone(val from: Float, val to: Float, val color: Color)

/** The zone that lights segment [i] of [n]: any part of it is enough, so the smallest reading shows. */
internal fun List<Zone>.at(i: Int, n: Int): Zone? = firstOrNull { it.from * n < i + 1 - TOUCH && it.to * n > i + TOUCH }

private const val TOUCH = 0.001f

/** Segments in a frame, lit in the colours of [zones]; a [vertical] one goes from the bottom up. [mark]: a white line across, the scale's zero. */
@Composable
internal fun Ladder(zones: List<Zone>, modifier: Modifier, vertical: Boolean = false, mark: Float? = null) {
    val p = LocalGr.current
    val lit = zones.filter { it.from < it.to }
    Canvas(modifier) {
        val u = px(1).toPx()
        val length = if (vertical) size.height else size.width
        fun part(from: Float, to: Float, inset: Float) =
            if (vertical) Rect(inset, length - to, size.width - inset, length - from) else Rect(from, inset, to, size.height - inset)
        for (z in lit) drawNativeRoundRect(part(length * z.from, length * z.to, 2 * u), 6 * u, blurPaint(z.color.copy(alpha = 0.45f), 26 * u))
        frame(p.textPrimary.copy(alpha = 0.2f), u)
        for (z in lit) part(length * z.from, length * z.to, -u).let { clipRect(it.left, it.top, it.right, it.bottom) { frame(z.color, u) } }
        val pad = 7 * u
        val n = ((length - 2 * pad) / (SEGMENT * u)).toInt()
        val step = (length - 2 * pad) / n
        for (i in 0 until n) {
            val z = lit.at(i, n)
            val at = pad + i * step
            val color = z?.run { lerp(p.cardBottom, color, 0.6f + 0.4f * (((i + 1f) / n - from) / (to - from)).coerceIn(0f, 1f)) } ?: p.track
            part(at + step * 0.25f, at + step * 0.75f, 6 * u).let { drawRoundRect(color, it.topLeft, it.size, CornerRadius(2 * u)) }
        }
        if (mark != null) part(length * mark - 1.5f * u, length * mark + 1.5f * u, -5 * u).let { drawRect(p.textPrimary, it.topLeft, it.size) }
    }
}

/** The engine's [rpm] on a [Ladder], red from [RED_RPM]. */
@Composable
internal fun RpmLadder(rpm: Int, modifier: Modifier, vertical: Boolean = false) {
    val p = LocalGr.current
    val revs by animatedValue(rpmScaleFraction(rpm), "rpmScale")
    val red = rpmScaleFraction(RED_RPM)
    Ladder(listOf(Zone(0f, minOf(revs, red), p.fuel), Zone(red, maxOf(revs, red), p.heat)), modifier, vertical)
}

/** The pitch of a [Ladder]'s segments, mockup px. */
private const val SEGMENT = 11f

private fun DrawScope.frame(color: Color, u: Float) =
    drawRoundRect(color, Offset(u, u), Size(size.width - 2 * u, size.height - 2 * u), CornerRadius(8 * u), Stroke(2 * u))
