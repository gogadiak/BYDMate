package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/* ---------------------------------------------------------------- the instrument of the Arc dashboard */

/** The instrument's box and its centre, mockup px. */
private const val DIAL_W = 1120f
private const val DIAL_H = 800f
private const val CX = 560f
private const val CY = 470f

/** The rings run clockwise from the lower left over the top to the lower right, degrees from three o'clock. */
private const val RING_FROM = 150f
private const val RING_SWEEP = 240f

/** The battery's and the fuel's rings: one side each, a gap at the top. */
private const val SOURCE_SWEEP = 115f
private const val SOURCE_DOTS = 60

private const val POWER_R = 350f
private const val RPM_R = 326f

/** Battery, fuel, power and rpm as rings around the range. */
@Composable
internal fun Dial(s: GraphiteCardsState, modifier: Modifier) = FitScene(DIAL_W, DIAL_H, modifier) {
    val p = LocalGr.current
    val d = s.data
    val rpm = rememberQuantizedRpm(d.engineRpm?.let { abs(it) }) ?: 0
    val power = powerNow(d)
    val span = if (d.chargingStatus == 2) CHARGE_KW else DRIVE_KW
    val at by animatedValue(powerFraction(power.kw ?: 0, span), "arcPower")
    val turns by animatedValue(rpmScaleFraction(rpm), "arcRpm")
    val step = rememberSteps(rpm > 0)
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / DIAL_W
        source(d.socPercent, p.electric, p.track, p.dotMeters, left = true)
        if (s.hasFuelTank) source(d.fuelPercent, p.fuel, p.track, p.dotMeters, left = false)
        val zero = powerFraction(0, span)
        ring(POWER_R, 0f, 1f, p.track, 8f)
        if (at != zero) ring(POWER_R, minOf(zero, at), maxOf(zero, at), power.color, 12f)
        drawLine(p.textPrimary, place(POWER_R - 14, zero), place(POWER_R + 14, zero), 5 * u)
        if (rpm > 0) {
            val c = Offset(CX * u, 200 * u)
            drawCircle(Brush.radialGradient(listOf(p.fuel.copy(alpha = 0.34f), Color.Transparent), c, 198 * u), 198 * u, c)
            ring(RPM_R, 0f, 1f, p.fuel.copy(alpha = 0.18f), 7f)
            ring(RPM_R, 0f, turns, p.fuel, 7f)
        }
        for (i in 0..3) cylinder(p, i, step.intValue.takeIf { rpm > 0 }, Offset((476 + i * 56) * u, 186 * u), 20 * u)
    }
    Box(Modifier.fillMaxSize()) {
        ScaleMark(span.first, 326, 624)
        if (span.first < 0) ScaleMark(0, 372, 236)
        ScaleMark(span.last, 802, 624)
        Readings(s, power, rpm)
        Source(d.socPercent, d.evRangeKm, stringResource(R.string.home_gr_battery), kwhFromPercent(d.socPercent, s.capacityKwh, s.soh?.toDouble()), LocalGrLang.current.words.kwh, left = true)
        if (s.hasFuelTank) {
            Source(d.fuelPercent, d.fuelRangeKm, stringResource(R.string.home_gr_fuel), litresFromPercent(d.fuelPercent, s.tankL), stringResource(R.string.home_gr_litres_long), left = false)
        }
    }
}

/** The place of [at] (0..1) on a full ring of radius [r]. */
private fun DrawScope.place(r: Float, at: Float): Offset = polar(r, RING_FROM + RING_SWEEP * at)

private fun DrawScope.polar(r: Float, degrees: Float): Offset {
    val u = size.width / DIAL_W
    val a = Math.toRadians(degrees.toDouble())
    return Offset((CX + r * cos(a).toFloat()) * u, (CY + r * sin(a).toFloat()) * u)
}

private fun DrawScope.ring(r: Float, from: Float, to: Float, color: Color, width: Float) =
    arc(r, RING_FROM + RING_SWEEP * from, RING_SWEEP * (to - from), color, width)

private fun DrawScope.arc(r: Float, from: Float, sweep: Float, color: Color, width: Float) {
    val u = size.width / DIAL_W
    drawArc(color, from, sweep, false, Offset((CX - r) * u, (CY - r) * u), Size(2 * r * u, 2 * r * u), style = Stroke(width * u, cap = StrokeCap.Round))
}

/** How full a source is, up its side of the instrument: two rows of dots, or a solid band with bar scales. */
private fun DrawScope.source(percent: Int?, color: Color, track: Color, dots: Boolean, left: Boolean) {
    val from = if (left) RING_FROM else RING_FROM + RING_SWEEP
    val way = if (left) 1 else -1
    val full = (percent ?: 0) / 100f
    if (!dots) {
        arc(420f, from, way * SOURCE_SWEEP, track, 20f)
        if (full > 0f) arc(420f, from, way * SOURCE_SWEEP * full, color, 20f)
        return
    }
    val lit = (full * SOURCE_DOTS).roundToInt()
    for (i in 0 until SOURCE_DOTS) {
        val a = from + way * SOURCE_SWEEP * i / (SOURCE_DOTS - 1)
        for (r in listOf(410f, 430f)) drawCircle(if (i < lit) color else track, 5 * size.width / DIAL_W, polar(r, a))
    }
}

/** A figure of the power scale, centred on [x]. */
@Composable
private fun ScaleMark(value: Int, x: Int, y: Int) = Box(Modifier.offset(px(x - 50), px(y)).width(px(100)), Alignment.Center) {
    Text(grInt(value, LocalGrLang.current), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = LocalGr.current.caption))
}

/** Inside the rings: the range, the power beside the engine (on the charger beside the time to full), the gear and the mode. */
@Composable
private fun BoxScope.Readings(s: GraphiteCardsState, power: PowerNow, rpm: Int) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    Column(Modifier.align(Alignment.TopCenter).padding(top = px(226)), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.home_gr_range_title), maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
        Text(d.totalRangeKm?.takeIf { it > 0 }?.let { grInt(it, lang) } ?: "—", Modifier.cssLine(206f), maxLines = 1, softWrap = false, style = grStyle(212f, GrType.W_HERO, -9f, p.textPrimary))
        Text(lang.words.km, maxLines = 1, softWrap = false, style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false))
    }
    Row(Modifier.align(Alignment.TopCenter).padding(top = px(540)), Arrangement.spacedBy(px(56))) {
        Measured(power.text, stringResource(R.string.home_gr_kw), power.color)
        if (d.chargingStatus == 2) fullIn(s.fullInMinutes()).let { (value, unit) -> Measured(value, unit, p.textPrimary) }
        if (rpm > 0) Measured(grInt(rpm, lang), "RPM", p.fuel)
    }
    Row(Modifier.align(Alignment.TopCenter).padding(top = px(664)), Arrangement.spacedBy(px(22))) {
        gearLetter(d.gear)?.let { Text(it, Modifier.cssLine(104f).alignByBaseline(), maxLines = 1, style = grStyle(104f, GrType.W_ACCENT, color = p.gearColor(d.gear), tnum = false)) }
        d.driveMode?.let { Text(it, Modifier.alignByBaseline(), maxLines = 1, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.modeColor(it), tnum = false)) }
    }
}

@Composable
private fun Measured(value: String, unit: String, color: Color) = Row {
    Text(value, Modifier.cssLine(GrType.ACCENT).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, color))
    Text(unit, Modifier.padding(start = px(12)).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = color, tnum = false))
}

/** The battery at the left end of its ring, the fuel at the right: the percent on the outer side, the km beside it, the [amount] left under them. */
@Composable
private fun BoxScope.Source(percent: Int?, km: Int?, name: String, amount: Int?, unit: String, left: Boolean) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val figure = @Composable { Text(percent?.let { "$it%" } ?: "—", maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, p.textPrimary)) }
    Column(
        Modifier.align(if (left) Alignment.TopStart else Alignment.TopEnd).padding(start = px(24), top = px(694), end = px(24)),
        horizontalAlignment = if (left) Alignment.Start else Alignment.End,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(px(14))) {
            if (left) Box(Modifier.alignByBaseline()) { figure() }
            if (km != null) Text("${grInt(km, lang)} ${lang.words.km}", Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary))
            if (!left) Box(Modifier.alignByBaseline()) { figure() }
        }
        Text(listOfNotNull(name, amount?.let { "${grInt(it, lang)} $unit" }).joinToString(" · "), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption))
    }
}
