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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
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
