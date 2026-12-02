package com.bydmate.app.ui.home.graphite

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.common.LocalMockupExtra
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/* ---------------------------------------------------------------- «Общий запас хода» */

@Composable
fun RangeCard(
    data: HomeData,
    sohPercent: Float?,
    tankL: Double?,
    capacityKwh: Double?,
    modifier: Modifier,
) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val w = lang.words
    val total = data.totalRangeKm?.takeIf { it > 0 }
    // Compact: the card is 76 shorter (the PM2.5 line below); only the gaps shrink.
    // Owner (2026-12-02): with the larger dials only the compact gaps leave room for SOH · 12V · insulation.
    val g = RangeGaps.Compact.stretched(LocalMockupExtra.current)
    CardBody(modifier, bottom = g.bottom) {
        // Owner (2026-12-01): odometer, EV and HEV km and the gear letter stand on the right, beside the number.
        Box(Modifier.fillMaxWidth()) {
            Column {
                CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_range_title))
                Row(Modifier.padding(top = px(g.number)).height(px(148))) {
                    Text(
                        total?.let { grInt(it, lang) } ?: "—", maxLines = 1, softWrap = false,
                        style = grStyle(148f, 250, -6f, p.textPrimary).copy(lineHeight = fs(148f)),
                        modifier = Modifier.alignByBaseline(),
                    )
                    if (total != null) {
                        Spacer(Modifier.width(px(12)))
                        Text(
                            w.km, maxLines = 1, softWrap = false,
                            style = grStyle(40f, 300, color = p.textSecondary, tnum = false),
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
            }
            RangeOdometer(data, Modifier.align(Alignment.TopEnd))
            RangeGear(data.gear, Modifier.align(Alignment.TopEnd).padding(top = px(GEAR_TOP)))
        }
        RangeBar(total, data.evRangeKm, Modifier.padding(top = px(g.bar)))
        if (total != null) RangeScaleRow(rangeScale(total).ticks, total, Modifier.padding(top = px(g.scale)))
        Box(Modifier.padding(top = px(g.divider)).fillMaxWidth().height(px(1)).background(p.divider))
        // Owner: no engine rpm in this card (neither the line nor the ring); it moves to another card.
        // Owner (2026-12-01): no consumption either: the dials hold what is left, kWh and litres.
        val rpmSlot = false
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = px(g.gauges))) {
            RangeGauge(
                Modifier.weight(1f), R.drawable.gr_ic_battery, R.drawable.gr_ic_bolt, stringResource(R.string.home_gr_battery),
                data.socPercent,
                p.electric,
                kmLine(data.evRangeKm, null, lang),
                rate = (kwhFromPercent(data.socPercent, capacityKwh)?.let { grInt(it, lang) } ?: "—") to w.kwh,
                shimmer = data.chargingStatus == 2,
                rpmSlot = rpmSlot,
            )
            Box(Modifier.width(px(26)))
            Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
            Box(Modifier.width(px(26)))
            RangeGauge(
                Modifier.weight(1f), R.drawable.gr_ic_fuel, R.drawable.gr_ic_fuel, stringResource(R.string.home_gr_fuel),
                data.fuelPercent,
                p.fuel,
                kmLine(data.fuelRangeKm, null, lang),
                rate = (litresFromPercent(data.fuelPercent, tankL)?.let { grInt(it, lang) } ?: "—") to
                    stringResource(R.string.home_gr_litres_long),
                rpmSlot = rpmSlot,
            )
        }
        RangeFooter(data, sohPercent, capacityKwh, g.footerPad, Modifier.padding(top = px(g.footer)))
    }
}

/** The range card's vertical gaps, mockup px; Compact takes 78 off (the card loses 76). */
internal data class RangeGaps(
    val number: Int, val bar: Int, val scale: Int, val divider: Int, val gauges: Int, val footer: Int,
    val footerPad: Int, val bottom: Int,
) {
    companion object {
        val Regular = RangeGaps(number = 10, bar = 26, scale = 12, divider = 26, gauges = 24, footer = 24, footerPad = 18, bottom = 30)
        val Compact = RangeGaps(number = 0, bar = 16, scale = 8, divider = 14, gauges = 14, footer = 12, footerPad = 12, bottom = 22)
    }
}

/** Spreads the row's extra height (0..232 mockup px) evenly over the six gaps; the remainder goes to [bottom]. */
internal fun RangeGaps.stretched(extra: Float): RangeGaps {
    val each = (extra / 6f).toInt()
    val rest = extra.toInt() - each * 6
    return copy(
        number = number + each, bar = bar + each, scale = scale + each, divider = divider + each,
        gauges = gauges + each, footer = footer + each, bottom = bottom + rest,
    )
}

private fun kmLine(km: Int?, tail: String?, lang: GrLang): Pair<String, String?> =
    (if (km == null) "—" else "${grInt(km, lang)} ${lang.words.km}") to tail

/** EV then fuel share of [total] with a 3 px gap, rounded ends; the split eases to new values. */
@Composable
private fun RangeBar(total: Int?, ev: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val evKm = (ev ?: 0).coerceAtLeast(0)
    val fuelKm = if (total == null) 0 else (total - evKm).coerceAtLeast(0)
    val share by animatedValue(if (evKm + fuelKm > 0) evKm.toFloat() / (evKm + fuelKm) else null, "rangeSplit")
    val known = total != null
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

/** Tick labels at value/total of the width; the first hugs the left edge, the last the right; a middle label too close to a neighbour is skipped. */
@Composable
private fun RangeScaleRow(ticks: List<Int>, total: Int, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val style = grStyle(19f, 400, color = p.textTertiary)
    Layout(
        content = { ticks.forEach { Text(grInt(it, lang), maxLines = 1, softWrap = false, style = style) } },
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

@Composable
private fun RangeGauge(
    modifier: Modifier,
    labelIcon: Int,
    centerIcon: Int,
    label: String,
    percent: Int?,
    accent: Color,
    line: Pair<String, String?>,
    rate: Pair<String, String>? = null,
    shimmer: Boolean = false,
    rpm: Int? = null,
    rpmSlot: Boolean = false,
) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val ice = stringResource(R.string.home_gr_ice)
    val running = rpm?.takeIf { it > 0 }
    val engineOn = running != null
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        GaugeDial(percent, accent, centerIcon, shimmer, running, rate)
        Spacer(Modifier.width(px(14)))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GrIcon(labelIcon, 24f, accent)
                Spacer(Modifier.width(px(12)))
                // Line boxes here and in the footer: Chinese lines must not grow the card (see FitText).
                FitText(label, grStyle(24f, 450, 0.1f, p.textSecondary, tnum = false), 24f, 20f, Modifier, lineBox = true)
            }
            // Owner (2026-12-01): the percent larger and centred in the free room, the km under it larger too.
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                // FitText: «100%» shrinks rather than run under the divider
                FitText(
                    percentText(percent, p), grStyle(84f, 300, -3f, p.textPrimary).copy(lineHeight = fs(86f)), 84f, 56f,
                    Modifier.padding(top = px(8)),
                )
                FitText(
                    line.first, grStyle(36f, 560, color = p.textPrimary), 36f, 26f,
                    Modifier.padding(top = px(6)), lineBox = true,
                )
            }
            // The rpm line has a fixed slot (in both gauges), so the engine starting moves nothing.
            if (rpmSlot || engineOn) {
                Box(Modifier.padding(top = px(6)).height(px(RPM_LINE_H)).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (running != null) {
                        FitText(
                            buildAnnotatedString {
                                append("$ice ")
                                withStyle(SpanStyle(fontWeight = FontWeight(500))) { append("${grInt(running, lang)} ${lang.words.rpm}") }
                            },
                            grStyle(19f, 400, color = p.fuel, tnum = true), 19f, 15f, Modifier,
                            // The size is fitted once, to the widest rpm, so it does not jump as the rpm changes.
                            fitTo = buildAnnotatedString {
                                append("$ice ")
                                withStyle(SpanStyle(fontWeight = FontWeight(500))) { append("${grInt(8888, lang)} ${lang.words.rpm}") }
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun percentText(percent: Int?, p: GrPalette): AnnotatedString = buildAnnotatedString {
    append(percent?.toString() ?: "—")
    if (percent != null) {
        withStyle(SpanStyle(fontSize = fs(36f), color = p.textSecondary, fontWeight = FontWeight(400), letterSpacing = fs(0f))) {
            append("%")
        }
    }
}

/**
 * viewBox 150 → 164 box: arc r 62 / stroke 10 from -135° to +135°, 21 ticks r 44–49, hub r 30.
 * The fill eases to a new value; [shimmer] (charging) runs a highlight along it every 2.4 s;
 * [rpm] (engine running) adds an inner ring r 39 / stroke 4, rpm / 6 000.
 */
@Composable
private fun GaugeDial(percent: Int?, accent: Color, centerIcon: Int, shimmer: Boolean, rpm: Int?, rate: Pair<String, String>? = null) {
    val p = LocalGr.current
    val frac by animatedValue(percent?.let { (it / 100f).coerceIn(0f, 1f) }, "gauge")
    val ring = rpm != null
    // 100-rpm steps with hysteresis and a 150-ms ease: the dial no longer redraws on every poll
    val rpmStep = rememberQuantizedRpm(rpm)
    val rpmFrac by animatedValue(rpmStep?.let { rpmFraction(it) }, "rpm", RpmSpec)
    // The transition exists only while charging: nothing ticks at rest.
    val phase: State<Float>? = if (shimmer) {
        rememberInfiniteTransition(label = "charge").animateFloat(
            0f, 1f, infiniteRepeatable(tween(SHIMMER_MS, easing = LinearEasing)), label = "shimmer",
        )
    } else null
    Box(Modifier.size(px(DIAL_SIDE)), contentAlignment = Alignment.Center) {
        Box(
            // Its own layer: the shimmer and the rpm ring redraw only this box.
            Modifier.size(px(DIAL_SIDE)).graphicsLayer().drawWithCache {
                val k = size.width / 150f
                val c = Offset(75f * k, 75f * k)
                val r = 62f * k
                val sw = 10f * k
                val tl = Offset(c.x - r, c.y - r)
                val arcSize = Size(2 * r, 2 * r)
                val glow = blurPaint(accent.copy(alpha = 0.53f), 6f * px(1).toPx()).apply {
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = sw
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }
                val oval = android.graphics.RectF(tl.x, tl.y, tl.x + 2 * r, tl.y + 2 * r)
                val tick = p.textPrimary.copy(alpha = 0.18f)
                val arcStroke = Stroke(sw, cap = StrokeCap.Round)
                val hubStroke = Stroke(k)
                val hub = p.textPrimary.copy(alpha = 0.06f)
                val tickLines = Array(21) { i ->
                    val a = (135.0 + 270.0 * i / 20) * PI / 180
                    val ca = cos(a).toFloat()
                    val sa = sin(a).toFloat()
                    Offset(c.x + 44f * k * ca, c.y + 44f * k * sa) to Offset(c.x + 49f * k * ca, c.y + 49f * k * sa)
                }
                val ri = 39f * k
                val tlInner = Offset(c.x - ri, c.y - ri)
                val innerSize = Size(2 * ri, 2 * ri)
                val innerStroke = Stroke(4f * k, cap = StrokeCap.Round)
                // A 30° white band at 180° of the sweep, turned to the highlight's angle when drawn.
                val clear = Color.White.copy(alpha = 0f)
                val band = Brush.sweepGradient(
                    0f to clear, 165f / 360f to clear, 0.5f to Color.White.copy(alpha = 0.35f), 195f / 360f to clear, 1f to clear,
                    center = c,
                )
                onDrawBehind {
                    val f = frac
                    drawArc(p.track, 135f, 270f, false, tl, arcSize, style = arcStroke)
                    if (f > 0f) {
                        drawIntoCanvas { it.nativeCanvas.drawArc(oval, 135f, 270f * f, false, glow) }
                        drawArc(accent, 135f, 270f * f, false, tl, arcSize, style = arcStroke)
                        val ph = phase?.value
                        if (ph != null) {
                            // The band runs from 15° before the fill to 15° past its end.
                            val head = 120f + (270f * f + 30f) * ph
                            val turn = head - 180f
                            rotate(turn, c) { drawArc(band, 135f - turn, 270f * f, false, tl, arcSize, style = arcStroke) }
                        }
                    }
                    for ((from, to) in tickLines) drawLine(tick, from, to, strokeWidth = 1.2f * k)
                    if (ring) {
                        val rf = rpmFrac
                        drawArc(p.track, 135f, 270f, false, tlInner, innerSize, style = innerStroke)
                        if (rf > 0f) drawArc(p.fuel, 135f, 270f * rf, false, tlInner, innerSize, style = innerStroke)
                    }
                    drawCircle(p.inset, 30f * k, c)
                    drawCircle(hub, 30f * k, c, style = hubStroke)
                }
            },
        )
        GrIcon(centerIcon, 36f, accent)
        // What is left (kWh / litres) in the open gap at the bottom of the arc: the number over its unit.
        if (rate != null) {
            Column(
                Modifier.align(Alignment.BottomCenter).padding(bottom = px(2)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    rate.first, maxLines = 1, softWrap = false,
                    style = grStyle(32f, 560, color = p.textPrimary, tnum = true).copy(lineHeight = fs(34f)),
                )
                Text(
                    rate.second, maxLines = 1, softWrap = false,
                    style = grStyle(16f, 450, color = p.textSecondary, tnum = false).copy(lineHeight = fs(18f)),
                )
            }
        }
    }
}

private const val SHIMMER_MS = 2_400

/** The gauge's side (owner, 2026-12-01: larger, the card had room to spare). */
private const val DIAL_SIDE = 172f

/** The gear letter's top: the odometer lines end at 108, the bar starts at 198. */
private const val GEAR_TOP = 118f

/** Odometer, then the km on the battery and on the engine (all in the odometer's grey), then the gear. */
@Composable
private fun RangeOdometer(data: HomeData, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val km = lang.words.km
    // Owner (2026-12-02): larger, with more air between the three lines.
    val style = grStyle(27f, 400, color = p.textTertiary, tnum = false).copy(lineHeight = fs(32f))
    Column(modifier, horizontalAlignment = Alignment.End) {
        data.odometerKm?.let {
            Text(stringResource(R.string.home_gr_odometer, "${grInt(it, lang)} $km"), maxLines = 1, softWrap = false, style = style)
        }
        data.evKm?.let {
            Text(stringResource(R.string.home_gr_mileage_ev, "${grInt(it, lang)} $km"), maxLines = 1, softWrap = false, style = style,
                modifier = Modifier.padding(top = px(6)))
        }
        data.engineKm?.let {
            Text(stringResource(R.string.home_gr_mileage_hev, "${grInt(it, lang)} $km"), maxLines = 1, softWrap = false, style = style,
                modifier = Modifier.padding(top = px(6)))
        }
    }
}

/** The gear letter, larger, half-way between the HEV line and the bar (owner, 2026-12-02). */
@Composable
private fun RangeGear(gear: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val letter = gearLetter(gear) ?: return
    Text(
        letter, maxLines = 1, softWrap = false,
        style = grStyle(68f, 700, color = p.gearColor(gear), tnum = false).copy(lineHeight = fs(68f)),
        modifier = modifier,
    )
}

private const val RPM_LINE_H = 19f * 1.2f

/** One footer cell: icon in its own colour, label, value. */
private data class FooterCell(val icon: Int, val tint: Color, val label: String, val value: String)

@Composable
private fun RangeFooter(data: HomeData, sohPercent: Float?, capacityKwh: Double?, padV: Int, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val eta = ChargeEta.minutesToFull(
        data.chargingStatus == 2, data.socPercent, data.liveCapacityKwh ?: capacityKwh, data.batteryPowerKw ?: data.powerKw,
    )
    val volts = stringResource(R.string.home_gr_footer_12v) + " "
    val insulation = stringResource(R.string.home_gr_footer_insulation) + " "
    val toFull = stringResource(R.string.home_gr_footer_to_full) + " "
    val cells = buildList<FooterCell> {
        sohPercent?.takeIf { it.isFinite() }?.let { add(FooterCell(R.drawable.gr_ic_battery, p.electric, "SOH ", sohText(it))) }
        data.voltage12v?.takeIf { it.isFinite() }?.let { add(FooterCell(R.drawable.gr_ic_bolt, GrTint.VOLT, volts, voltageText(it, lang))) }
        data.insulationKohm?.let { add(FooterCell(R.drawable.gr_ic_shield, GrTint.INSULATION, insulation, insulationText(it, lang))) }
        if (eta != null) add(FooterCell(R.drawable.gr_ic_plug, p.electric, toFull, grDuration(eta, lang)))
    }
    if (cells.isEmpty()) return
    InsetBox(22f, modifier.fillMaxWidth()) {
        // Owner: up to three cells sit centred at a larger size; the fourth (while charging) needs the
        // old full-width row that shrinks to fit.
        val centred = cells.size <= CENTRED_FOOTER_CELLS
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = px(20), vertical = px(padV)),
            horizontalArrangement = if (centred) Arrangement.Center else Arrangement.Start,
        ) {
            cells.forEachIndexed { i, (icon, tint, label, value) ->
                val cell = if (centred) Modifier.fillMaxHeight() else Modifier.weight((label.length + value.length + 5).toFloat()).fillMaxHeight()
                Row(cell, verticalAlignment = Alignment.CenterVertically) {
                    if (i > 0) {
                        if (centred) Spacer(Modifier.width(px(28)))
                        Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
                        Spacer(Modifier.width(px(if (centred) 28 else 18)))
                    }
                    GrIcon(icon, if (centred) 26f else 22f, tint)
                    Spacer(Modifier.width(px(10)))
                    val text = buildAnnotatedString {
                        append(label)
                        withStyle(SpanStyle(color = p.textPrimary, fontWeight = FontWeight(500))) { append(value) }
                    }
                    if (centred) {
                        Text(text, maxLines = 1, softWrap = false, style = grStyle(23f, 400, color = p.textTertiary, tnum = false))
                    } else {
                        FitText(
                            text, grStyle(19f, 400, color = p.textTertiary, tnum = false), 19f, 15f, Modifier.weight(1f),
                            lineBox = true,
                        )
                    }
                }
            }
        }
    }
}

private const val CENTRED_FOOTER_CELLS = 3
