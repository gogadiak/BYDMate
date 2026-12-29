package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData

/* ---------------------------------------------------------------- «Общий запас хода» */

/**
 * «Total range» (owner, 2026-12-09: its own card, the gauges moved to «Battery & Fuel»): the total in
 * the hero size, odometer / EV / HEV km and the gear letter on the right, the electric and fuel split
 * bar with its km scale at the bottom. 302 high: 40 title, 148 number, the bar and its scale.
 */
@Composable
internal fun TotalRangeCard(data: HomeData, modifier: Modifier) {
    val total = data.totalRangeKm?.takeIf { it > 0 }
    CardBody(modifier, bottom = 24) {
        Box(Modifier.fillMaxWidth()) {
            RangeTotal(total)
            // Laid over the title and the number: neither changes the block's height (as in the mockup).
            RangeOdometer(data, Modifier.align(Alignment.TopEnd).offset(y = px(ODOMETER_TOP)))
            RangeGear(data.gear, Modifier.align(Alignment.TopEnd).offset(y = px(GEAR_TOP)).cssLine(GrType.ACCENT))
        }
        Spacer(Modifier.weight(1f))
        RangeBar(total, data.evRangeKm, Modifier)
        if (total != null) RangeScaleRow(rangeScale(total).ticks, total, Modifier.padding(top = px(8)))
    }
}

/** The card's title and the total under it, in the hero size. */
@Composable
internal fun RangeTotal(total: Int?) = Column {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_range_title))
    Row(Modifier.height(px(148))) {
        Text(
            total?.let { grInt(it, lang) } ?: "—", maxLines = 1, softWrap = false,
            style = heroStyle(GrType.HERO_XL, -6f, p.electric),
            modifier = Modifier.cssLine(GrType.HERO_XL).alignByBaseline(),
        )
        if (total != null) {
            Spacer(Modifier.width(px(12)))
            Text(
                lang.words.km, maxLines = 1, softWrap = false,
                style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false),
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/** The odometer table's top: level with the title. */
private const val ODOMETER_TOP = 6f

/** The gear letter's top: under the odometer's three lines (6 + 3 × 39 + 2 × 4 = 131). */
private const val GEAR_TOP = 134f

/** EV then fuel share of [total] with a 3 px gap, rounded ends; the split eases to new values. */
@Composable
internal fun RangeBar(total: Int?, ev: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val evKm = (ev ?: 0).coerceAtLeast(0)
    val fuelKm = if (total == null) 0 else (total - evKm).coerceAtLeast(0)
    val share by animatedValue(if (evKm + fuelKm > 0) evKm.toFloat() / (evKm + fuelKm) else null, "rangeSplit")
    val known = total != null
    if (p.dotMeters) {
        // Dots: EV's share of the columns green, the rest along the fuel gradient; unknown all unlit.
        DotMeter(14f, rows = 2, modifier) { t ->
            when {
                !known -> null
                t <= share -> p.electric
                else -> lerp(p.fuel, p.fuelDeep, ((t - share) / (1f - share).coerceAtLeast(0.001f)).coerceIn(0f, 1f))
            }
        }
        return
    }
    Canvas(modifier.fillMaxWidth().height(px(14)).clip(RoundedCornerShape(px(7)))) {
        if (!known) {
            drawRect(p.track)
            return@Canvas
        }
        val f = share
        val gap = if (f > 0.001f && f < 0.999f) px(3).toPx() else 0f
        val evW = (size.width - gap) * f
        if (evW > 0f) drawRect(p.electric, size = Size(evW, size.height))
        val fx = evW + gap
        if (fx < size.width) {
            drawRect(
                Brush.horizontalGradient(listOf(p.fuel, p.fuelDeep), startX = fx, endX = size.width),
                topLeft = Offset(fx, 0f), size = Size(size.width - fx, size.height),
            )
        }
    }
}

/** Tick labels at value/total of the width, counted from [from]; the first hugs the left edge, the last the right; a middle label too close to a neighbour is skipped. */
@Composable
internal fun RangeScaleRow(ticks: List<Int>, total: Int, modifier: Modifier, from: Int = 0) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption)
    Layout(
        content = { ticks.forEach { Text(grInt(from + it, lang), maxLines = 1, softWrap = false, style = style) } },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, c ->
        val placeables = measurables.map { it.measure(c.copy(minWidth = 0, minHeight = 0)) }
        val w = c.maxWidth
        val h = placeables.maxOfOrNull { it.height } ?: 0
        val lefts = placeables.mapIndexed { i, pl ->
            when (i) {
                0 -> 0
                placeables.lastIndex -> w - pl.width
                else -> (ticks[i].toFloat() / total * w - pl.width / 2f).toInt().coerceIn(0, w - pl.width)
            }
        }
        val show = visibleTicks(lefts.map { it.toFloat() }, placeables.map { it.width.toFloat() }, px(16).toPx())
        layout(w, h) {
            show.forEach { placeables[it].place(IntOffset(lefts[it], 0)) }
        }
    }
}

/** Odometer, EV and HEV km, each with its name; what the car does not report is left out. */
@Composable
internal fun odometers(data: HomeData): List<Pair<String, String>> {
    val lang = LocalGrLang.current
    return listOf(R.string.home_gr_odo_label to data.odometerKm, R.string.home_gr_ev_label to data.evKm, R.string.home_gr_hev_label to data.engineKm)
        .mapNotNull { (label, km) -> km?.let { stringResource(label) to grInt(it, lang, groupFrom = 4) } }
}

/**
 * Odometer, EV and HEV km as a small table (owner, 2026-12-02): the words right-aligned on one line,
 * the figures right-aligned on another.
 */
@Composable
private fun RangeOdometer(data: HomeData, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val rows = odometers(data).map { (label, km) -> label to "$km ${lang.words.km}" }
    if (rows.isEmpty()) return
    val labelStyle = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false)
    val valueStyle = grStyle(GrType.SMALL, GrType.W_CAPTION, color = p.textSecondary) // quiet beside the total (owner, 2026-12-25)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelW = with(density) { rows.maxOf { measurer.measure(it.first, labelStyle).size.width }.toDp() }
    val valueW = with(density) { rows.maxOf { measurer.measure(it.second, valueStyle).size.width }.toDp() }
    Column(modifier) {
        rows.forEachIndexed { i, (label, value) ->
            Row(Modifier.padding(top = px(if (i == 0) 0 else 4))) {
                Text(label, maxLines = 1, softWrap = false, style = labelStyle, textAlign = TextAlign.End,
                    modifier = Modifier.width(labelW).alignByBaseline())
                Spacer(Modifier.width(px(14)))
                Text(value, maxLines = 1, softWrap = false, style = valueStyle, textAlign = TextAlign.End,
                    modifier = Modifier.width(valueW).alignByBaseline())
            }
        }
    }
}
