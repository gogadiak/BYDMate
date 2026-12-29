package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/* ---------------------------------------------------------------- the LEO dashboard (owner's design, 2026-12-29) */

private const val GAP = 20f

/** The car's card, mockup px; the cards' row takes the rest. */
internal const val LEO_W = 2496f
private const val LEO_H = 716f
private const val CARDS_H = 340f

private const val TRIP_W = 480f
private const val PLACE_W = 560f

/** The LEO layout: the car from the side with its engine, battery and tank alive, then Trip, Altitude, Climate and Media. */
@Composable
internal fun LeoCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        val p = LocalGr.current
        Box(Modifier.fillMaxWidth().weight(1f).grCard(p, photo = true)) {
            CompositionLocalProvider(LocalGr provides rememberPhotoPalette()) {
                FitScene(LEO_W, LEO_H, Modifier.fillMaxSize()) {
                    val rpm = rememberQuantizedRpm(s.data.engineRpm?.let { abs(it) }) ?: 0
                    val power = powerNow(s.data)
                    CarFromSide(s, power, running = rpm > 0)
                    RangeAndGear(s.data)
                    EngineFigures(s, rpm)
                    InTheWindows(s, power)
                    BatteryLine(s)
                    Health(s)
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(px(CARDS_H)), Arrangement.spacedBy(px(GAP))) {
            // A running route takes the trip's and the altitude's place.
            if (s.guidance.active && GraphiteLookState.galleryMap) {
                NavCard(s.guidance, Modifier.width(px(TRIP_W + GAP + PLACE_W)).fillMaxHeight(), title = false)
            } else {
                TripShortCard(s, Modifier.width(px(TRIP_W)).fillMaxHeight())
                LocationRow(Modifier.width(px(PLACE_W)).fillMaxHeight().grCard(p).padding(horizontal = px(34)))
            }
            ClimateRows(Modifier.weight(1f).fillMaxHeight())
            MediaShortCard(music, controls, Modifier.width(px(440)).fillMaxHeight())
        }
    }

@Composable
private fun RangeAndGear(d: HomeData) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_range_title), Modifier.at(44, 32, 480))
    Column(Modifier.at(38, 80, 520)) {
        Text(d.totalRangeKm?.takeIf { it > 0 }?.let { grInt(it, lang) } ?: "—", Modifier.cssLine(190f), maxLines = 1, softWrap = false, style = grStyle(200f, GrType.W_HERO, -9f, p.textPrimary))
        Text(lang.words.km, Modifier.padding(start = px(6)), maxLines = 1, softWrap = false, style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false))
    }
    Column(Modifier.at(44, 488, 300)) {
        Text(gearLetter(d.gear).orEmpty(), Modifier.cssLine(112f), maxLines = 1, style = grStyle(120f, GrType.W_ACCENT, color = p.gearColor(d.gear), tnum = false))
        d.driveMode?.let { Text(it, Modifier.padding(top = px(6)), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, color = p.modeColor(it), tnum = false)) }
    }
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = LocalGr.current.textSecondary))

@Composable
private fun Value(text: String, color: Color, modifier: Modifier = Modifier) =
    Text(text, modifier.cssLine(GrType.VALUE), maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = color))

/** Over the bonnet: the rpm with a small dial (on the charger the time to full) and the coolant. */
@Composable
private fun EngineFigures(s: GraphiteCardsState, rpm: Int) = Column(Modifier.at(560, 40, 400), Arrangement.spacedBy(px(8))) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val charging = s.data.chargingStatus == 2
    Row(horizontalArrangement = Arrangement.spacedBy(px(24)), verticalAlignment = Alignment.Bottom) {
        Column(verticalArrangement = Arrangement.spacedBy(px(6))) {
            Caption(stringResource(if (charging) R.string.home_gr_full_title else R.string.home_gr_engine_title))
            Row(horizontalArrangement = Arrangement.spacedBy(px(10))) {
                val (value, unit) = when {
                    charging -> fullIn(s.fullInMinutes())
                    rpm > 0 -> grInt(rpm, lang) to "RPM"
                    else -> stringResource(R.string.home_gr_engine_off) to ""
                }
                Value(value, if (charging) p.electric else if (rpm > 0) p.fuel else p.textSecondary, Modifier.alignByBaseline())
                Caption(unit, Modifier.alignByBaseline())
            }
        }
        if (!charging) RpmDial(rpm)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(px(10))) {
        val c = s.power.coolantC
        Caption(stringResource(R.string.home_gr_coolant), Modifier.alignByBaseline())
        Text(grDeg(c, lang), Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.warnColor(ThermoScale.COOLANT, c) ?: p.textPrimary))
    }
}

/** A half ring with a needle; its last sixth is red. */
@Composable
private fun RpmDial(rpm: Int) {
    val p = LocalGr.current
    val at by animatedValue(rpmScaleFraction(rpm), "leoRpm")
    Canvas(Modifier.size(px(120), px(66))) {
        val u = size.width / 120
        fun ring(from: Float, to: Float, color: Color) =
            drawArc(color, 180 + 180 * from, 180 * (to - from), false, Offset(12 * u, 10 * u), Size(96 * u, 96 * u), style = Stroke(10 * u))
        ring(0f, 1f, p.track)
        ring(5 / 6f, 1f, p.heat.copy(alpha = 0.6f))
        ring(0f, at, p.fuel)
        val ink = if (rpm > 0) p.textPrimary else p.textSecondary
        val c = Offset(60 * u, 58 * u)
        val a = PI * (1 + at)
        drawLine(ink, c, c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (34 * u), 4 * u, StrokeCap.Round)
        drawCircle(ink, 6 * u, c)
    }
}

/** On the front door's glass the power, on the rear one's the fuel. */
@Composable
private fun InTheWindows(s: GraphiteCardsState, power: PowerNow) {
    val lang = LocalGrLang.current
    val fuel = LocalGr.current.fuel
    val gap = Arrangement.spacedBy(px(6))
    Column(Modifier.at(1124, 128, 170), gap) {
        Caption(power.title)
        FitText("${power.text} ${stringResource(R.string.home_gr_kw)}", grStyle(40f, GrType.W_VALUE, color = power.color), 40f, 26f, Modifier)
    }
    if (!s.hasFuelTank) return
    Column(Modifier.at(1364, 128, 170), gap) {
        Caption(stringResource(R.string.home_gr_fuel))
        FitText(s.data.fuelPercent?.let { "$it%" } ?: "—", grStyle(40f, GrType.W_VALUE, color = fuel), 40f, 26f, Modifier)
        litresFromPercent(s.data.fuelPercent, s.tankL)?.let { Caption("${grInt(it, lang)} ${lang.words.litre}") }
    }
}

/** Between the wheels: the charge, its km, kWh and the battery's temperature. */
@Composable
private fun BatteryLine(s: GraphiteCardsState) = Row(Modifier.at(850, 610, 700), Arrangement.spacedBy(px(18), Alignment.CenterHorizontally)) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    Text(d.socPercent?.let { "$it%" } ?: "—", Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, p.electric))
    d.evRangeKm?.let { Text("${grInt(it, lang)} ${lang.words.km}", Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary)) }
    kwhFromPercent(d.socPercent, s.capacityKwh, s.soh?.toDouble())?.let { Caption("${grInt(it, lang)} ${lang.words.kwh}", Modifier.alignByBaseline()) }
    Text(grDeg(d.batteryTemp, lang), Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.warnColor(ThermoScale.BATTERY, d.batteryTemp) ?: p.textPrimary))
}

/** The car's figures one under another at the right edge. */
@Composable
private fun Health(s: GraphiteCardsState) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    fun km(v: Int?) = v?.let { "${grInt(it, lang)} ${lang.words.km}" } ?: "—"
    val rows = buildList {
        add(Triple(stringResource(R.string.home_gr_range_ev), km(s.data.evRangeKm), p.textPrimary))
        if (s.hasFuelTank) add(Triple(stringResource(R.string.home_gr_range_fuel), km(s.data.fuelRangeKm), p.textPrimary))
        addAll(healthCells(s.data, s.soh, s.v12Low))
        odometers(s.data).firstOrNull()?.let { (name, km) -> add(Triple(name, km, p.textPrimary)) }
    }
    Column(Modifier.at(2200, 28, 268, 660).solid(0.72f).grTile(p.textSecondary, grey = true).padding(horizontal = px(28), vertical = px(8))) {
        rows.forEachIndexed { i, (name, value, color) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(px(1)).background(p.divider))
            Column(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(4), Alignment.CenterVertically), Alignment.End) {
                Caption(name)
                FitText(value, grStyle(40f, GrType.W_VALUE, color = color), 40f, 26f, Modifier)
            }
        }
    }
}
