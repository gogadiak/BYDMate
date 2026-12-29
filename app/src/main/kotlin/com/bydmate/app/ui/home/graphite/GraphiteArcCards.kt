package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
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
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/* ---------------------------------------------------------------- the Arc dashboard (owner, 2026-12-29) */

private const val GAP = 20f
private const val SIDE_W = 668f

/** The climate's and the player's row. */
private const val KEYS_H = 256f
private const val CLIMATE_W = 1500f

/** The compass with the altitude: its row, and its card while a route has the trip's place. */
private const val PLACE_ROW_H = 182f
private const val PLACE_CARD_H = 220f

/** The Arc layout: temperatures and the car's health on the left, the instrument in the middle, the trip and the altitude on the right, the keys below. */
@Composable
internal fun ArcCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(GAP))) {
            val side = Modifier.width(px(SIDE_W)).fillMaxHeight()
            CarHealthCard(s, side)
            FitScene(DIAL_W, DIAL_H, Modifier.weight(1f).fillMaxHeight()) { Dial(s) }
            if (s.guidance.active && GraphiteLookState.galleryMap) {
                Column(side, Arrangement.spacedBy(px(GAP))) {
                    NavCard(s.guidance, Modifier.fillMaxWidth().weight(1f), narrow = true)
                    LocationRow(Modifier.fillMaxWidth().height(px(PLACE_CARD_H)).grCard(LocalGr.current).padding(horizontal = px(34)))
                }
            } else {
                CardBody(side) {
                    TripBlock(s, Modifier.weight(1f))
                    Box(Modifier.padding(vertical = px(28)).fillMaxWidth().height(px(1)).background(LocalGr.current.divider))
                    LocationRow(Modifier.fillMaxWidth().height(px(PLACE_ROW_H)))
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(px(KEYS_H)), Arrangement.spacedBy(px(GAP))) {
            ClimateKeys(Modifier.width(px(CLIMATE_W)).fillMaxHeight())
            MediaRow(music, controls, Modifier.weight(1f).fillMaxHeight())
        }
    }

/** Temperatures as Basic's card, the coolant, SOH · 12 V · insulation, the odometer. */
@Composable
private fun CarHealthCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier) {
    val p = LocalGr.current
    CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title))
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(12)), Arrangement.SpaceBetween) {
        TempsGrid(s.data, s.power, TempsColumns.NARROW, Modifier.fillMaxWidth().height(px(330)))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(stringResource(R.string.home_gr_coolant), maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
            TempValue(s.power.coolantC, p.warnColor(ThermoScale.COOLANT, s.power.coolantC) ?: p.textPrimary)
        }
        Cells(
            healthCells(s.data, s.soh, s.v12Low), Alignment.CenterHorizontally,
            Modifier.fillMaxWidth().height(px(100)).grTile(p.textSecondary, grey = true).padding(horizontal = px(30)),
        )
        Cells(odometers(s.data).map { (name, km) -> Triple(name, km, p.textPrimary) }, Alignment.Start, Modifier.fillMaxWidth())
    }
}

/* ---------------------------------------------------------------- the instrument */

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

@Composable
private fun Dial(s: GraphiteCardsState) {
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
        ring(POWER_R, 0f, 1f, p.track, 8f, StrokeCap.Butt)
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

private fun DrawScope.ring(r: Float, from: Float, to: Float, color: Color, width: Float, cap: StrokeCap = StrokeCap.Round) =
    arc(r, RING_FROM + RING_SWEEP * from, RING_SWEEP * (to - from), color, width, cap)

private fun DrawScope.arc(r: Float, from: Float, sweep: Float, color: Color, width: Float, cap: StrokeCap) {
    val u = size.width / DIAL_W
    drawArc(color, from, sweep, false, Offset((CX - r) * u, (CY - r) * u), Size(2 * r * u, 2 * r * u), style = Stroke(width * u, cap = cap))
}

/** How full a source is, up its side of the instrument: two rows of dots, or a solid band with bar scales. */
private fun DrawScope.source(percent: Int?, color: Color, track: Color, dots: Boolean, left: Boolean) {
    val from = if (left) RING_FROM else RING_FROM + RING_SWEEP
    val way = if (left) 1 else -1
    val full = (percent ?: 0) / 100f
    if (!dots) {
        arc(420f, from, way * SOURCE_SWEEP, track, 20f, StrokeCap.Round)
        if (full > 0f) arc(420f, from, way * SOURCE_SWEEP * full, color, 20f, StrokeCap.Round)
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

/* ---------------------------------------------------------------- the keys */

/** Front seats, rear seats (their sides lettered), the wheel, the glass, the wipers and the fan, each under its name. */
@Composable
private fun ClimateKeys(modifier: Modifier) {
    val p = LocalGr.current
    val (c, act) = rememberClimate()
    Row(modifier.grCard(p).padding(horizontal = px(38)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        for (rear in 0..1) Named(if (rear == 1) R.string.home_gr_seats_rear else R.string.home_gr_seats_front) {
            Row(horizontalArrangement = Arrangement.spacedBy(px(14))) {
                for (i in rear * 2..rear * 2 + 1) SidedSeat(c, i, Modifier.size(px(140), px(KEY_H))) { act.cycleSeat(i) }
            }
        }
        val key = Modifier.size(px(120), px(KEY_H))
        Named(R.string.home_gr_cl_wheel) { GrTile(c.wheel == true, act::toggleWheel, key, accent = p.fuel) { ClimateIcon(ClimateIcons.WHEEL, it) } }
        Named(R.string.home_gr_cl_glass) { GrTile(c.rearGlass == true, act::toggleRearGlass, key, accent = p.fuel) { ClimateIcon(ClimateIcons.REAR, it) } }
        Named(R.string.home_gr_cl_wipers) { GrTile(c.wiperService == true, act::toggleWiper, key, accent = p.fuel) { ClimateIcon(ClimateIcons.WIPER, it) } }
        Named(R.string.home_gr_cl_fan) {
            Row(horizontalArrangement = Arrangement.spacedBy(px(10)), verticalAlignment = Alignment.CenterVertically) {
                val figure = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary)
                GrTile(false, { act.fan(false) }, Modifier.size(px(104), px(KEY_H))) { Text("−", style = figure) }
                Box(Modifier.width(px(60)), Alignment.Center) { Text(c.fan?.takeIf { c.climateOn != false }?.toString() ?: "—", style = figure) }
                GrTile(false, { act.fan(true) }, Modifier.size(px(104), px(KEY_H))) { Text("+", style = figure) }
            }
        }
    }
}

private const val KEY_H = 128f

@Composable
private fun Named(name: Int, content: @Composable ColumnScope.() -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(px(14))) {
    Text(stringResource(name), maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = LocalGr.current.textSecondary, tnum = false))
    content()
}

/** Seat [i] with its side's letter in the outer corner (owner, 2026-12-29). */
@Composable
private fun SidedSeat(c: ClimateState, i: Int, modifier: Modifier, onClick: () -> Unit) = Box(modifier) {
    val mode = GraphiteLookState.seats
    val left = i % 2 == 0
    SeatButton(c.seats.of(mode, i), i, mode, Modifier.fillMaxSize(), onClick)
    Text(
        stringResource(if (left) R.string.home_gr_side_left else R.string.home_gr_side_right),
        Modifier.align(if (left) Alignment.TopStart else Alignment.TopEnd).padding(horizontal = px(14), vertical = px(8)),
        style = grStyle(GrType.CAPTION, GrType.W_VALUE, color = LocalGr.current.textSecondary, tnum = false),
    )
}

/** The player in one line: the track, then its keys; a tap on the track opens the player. */
@Composable
private fun MediaRow(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) {
    val music = musicState.value
    Row(modifier.grCard(LocalGr.current).padding(horizontal = px(34)), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).grPress(music.hasTrack) { controls.openSource() }) {
            CardHeader(R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title))
            Track(music, Modifier.fillMaxWidth().padding(top = px(10)))
        }
        Spacer(Modifier.width(px(30)))
        Box(Modifier.width(px(330))) { Controls(music, controls, extras = false) }
    }
}
