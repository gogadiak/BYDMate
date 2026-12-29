package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.bydmate.app.R
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGlow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import kotlin.math.abs

/* ---------------------------------------------------------------- the Duo dashboard (owner, 2026-12-29) */

private const val GAP = 20f

/** The instruments' box, mockup px, and the two centres. */
private const val DUO_W = 2496f
private const val DUO_H = 800f
private const val LEFT = 392
private const val RIGHT = 2104

/** The Duo layout: power with the battery on the left, the engine with the fuel on the right, the range and the car between them, the keys and the player below. */
@Composable
internal fun DuoCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        FitScene(DUO_W, DUO_H, Modifier.fillMaxWidth().weight(1f)) { Instruments(s) }
        Row(Modifier.fillMaxWidth().height(px(KEYS_H)).grCard(LocalGr.current).padding(start = px(36), end = px(22)), Arrangement.spacedBy(px(24)), Alignment.CenterVertically) {
            ClimateKeys(Modifier.width(px(KEYS_W)))
            MediaRow(music, controls, Modifier.weight(1f).height(px(212)).grTile(LocalGr.current.textSecondary, grey = true))
        }
    }

@Composable
private fun Instruments(s: GraphiteCardsState) {
    val p = LocalGr.current
    val d = s.data
    val routed = s.guidance.active && GraphiteLookState.galleryMap
    if (!routed) Image(painterResource(R.drawable.gr_duo), null, Modifier.at(743, 296, 1009, 378), contentScale = ContentScale.FillBounds)
    PowerGauge(s)
    EngineGauge(s)
    Column(Modifier.at(798, 0, 900), horizontalAlignment = Alignment.CenterHorizontally) {
        Label(stringResource(R.string.home_gr_range_title))
        Row {
            val total = d.totalRangeKm?.takeIf { it > 0 }?.let { grInt(it, LocalGrLang.current) } ?: "—"
            OneLine(total, heroStyle(224f, -8f, p.textPrimary).copy(shadow = null).polished(p), Modifier.cssLine(196f).alignByBaseline())
            OneLine(LocalGrLang.current.words.km, grStyle(48f, 300, color = p.textSecondary, tnum = false), Modifier.padding(start = px(18)).alignByBaseline())
        }
        Row(Modifier.padding(top = px(8)), Arrangement.spacedBy(px(20)), Alignment.CenterVertically) {
            GearBadge(d.gear, 86)
            ModeBadge(d.driveMode)
        }
    }
    // A running route takes the car's place.
    if (routed) NavCard(s.guidance, Modifier.at(798, 342, 900, 314), title = false)
    Facts(s, Modifier.at(700, 668, 1096, 132))
}

@Composable
private fun PowerGauge(s: GraphiteCardsState) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val power = powerNow(s.data)
    val battery = s.battery()
    val scale = GaugeScale(power.span, if (power.span == CHARGE_KW) 25 else 50, 0, p.cold, p.electric) { grInt(it, lang) }
    Gauge(LEFT, scale, power.kw, battery)
    Hub(LEFT, power.shown)
    Pocket(LEFT, battery, listOfNotNull(battery.name, battery.left, s.data.batteryTemp?.let { grDeg(it, lang) }))
}

/** The engine's rpm; at rest «Off», on the charger the time to full. */
@Composable
private fun EngineGauge(s: GraphiteCardsState) {
    val p = LocalGr.current
    val rpm = rememberQuantizedRpm(s.data.engineRpm?.let { abs(it) }) ?: 0
    val tank = s.tank()
    Gauge(RIGHT, GaugeScale(0..ENGINE_SCALE_RPM, 1_000, RED_RPM, p.fuel, p.heat) { "${it / 1_000}" }, rpm.takeIf { it > 0 }, tank)
    Hub(RIGHT, engineNow(s, rpm))
    if (tank != null) Pocket(RIGHT, tank, listOfNotNull(tank.name, tank.left))
}

/** The reading in the instrument's middle. */
@Composable
private fun Hub(cx: Int, r: Shown) = Column(Modifier.at(cx - 165, 274, 330), horizontalAlignment = Alignment.CenterHorizontally) {
    val p = LocalGr.current
    Label(r.title)
    FitText(r.text, grStyle(112f, LocalGlow.current ?: GrType.W_HERO, -4f, if (r.unit.isEmpty()) p.textSecondary else p.textPrimary), 112f, 60f, Modifier.cssLine(122f))
    OneLine(r.unit, grStyle(34f, GrType.W_VALUE, color = r.color, tnum = false).lit(r.color))
}

/** What the source holds, in the pocket under the hub: the percent with its km, then [facts]. */
@Composable
private fun Pocket(cx: Int, source: Store, facts: List<String>) = Column(Modifier.at(cx - 220, 508, 440), horizontalAlignment = Alignment.CenterHorizontally) {
    val p = LocalGr.current
    GrIcon(source.icon, 40f, source.color)
    Row(Modifier.padding(top = px(12)), Arrangement.spacedBy(px(16))) {
        Measure(source.text, "", p.textPrimary, Modifier.alignByBaseline(), size = 72f, light = source.color)
        source.km?.let { OneLine(it, grStyle(34f, GrType.W_VALUE, color = p.textPrimary), Modifier.alignByBaseline()) }
    }
    Caption(facts.joinToString(" · "), Modifier.padding(top = px(8)), p.textSecondary)
}

/** The rest of the readings in two lines: motors and inverters, front and rear, the coolant; the trip, SOH, insulation, 12 V. */
@Composable
private fun Facts(s: GraphiteCardsState, modifier: Modifier) = Column(modifier.glass(radius = 28f).padding(horizontal = px(30)), Arrangement.spacedBy(px(14), Alignment.CenterVertically)) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val t = s.power.temps
    val row = Modifier.fillMaxWidth()
    Row(row, Arrangement.SpaceBetween) {
        Fact(R.drawable.gr_ic_engine, stringResource(R.string.home_gr_motors), axles(ThermoScale.MOTOR, t?.motorFront, t?.motorRear))
        Fact(R.drawable.gr_ic_chip, stringResource(R.string.home_gr_inverters), axles(ThermoScale.INVERTER, t?.inverterFront, t?.inverterRear))
        coolantNow(s).let { Fact(R.drawable.gr_ic_droplet, it.title, AnnotatedString(it.text, SpanStyle(it.color))) }
    }
    Row(row, Arrangement.spacedBy(px(24))) {
        val trip = tripTotals(s.trip, s.hasFuelTank, lang)
        Fact(R.drawable.gr_ic_route, "", AnnotatedString("${trip.km} ${lang.words.km} · ${trip.time}"), Modifier.weight(1f))
        healthCells(s.data, s.soh, s.v12Low).forEach { (name, value, color) -> Fact(factIcon(name), name, AnnotatedString(value, SpanStyle(color))) }
    }
}

/** «F 31° / R 14°»: the front and the rear axle's temperature on [scale]. */
@Composable
private fun axles(scale: ThermoScale, front: Int?, rear: Int?): AnnotatedString {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val f = stringResource(R.string.home_gr_axle_front)
    val r = stringResource(R.string.home_gr_axle_rear)
    return buildAnnotatedString {
        fun axle(letter: String, t: Int?) {
            withStyle(SpanStyle(p.textSecondary)) { append("$letter ") }
            withStyle(SpanStyle(p.warnColor(scale, t) ?: p.textPrimary)) { append(grDeg(t, lang)) }
        }
        axle(f, front)
        withStyle(SpanStyle(p.textTertiary)) { append(" / ") }
        axle(r, rear)
    }
}

/** An icon, its [name] unless the figure says enough, the [value]. */
@Composable
private fun Fact(icon: Int, name: String, value: AnnotatedString, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(px(12)), Alignment.CenterVertically) {
    val p = LocalGr.current
    GrIcon(icon, 28f, p.textSecondary)
    if (name.isNotEmpty()) Text(name, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.textSecondary, tnum = false))
    FitText(value, grStyle(GrType.TILE, GrType.W_SMALL, color = p.textPrimary), GrType.TILE, 20f, Modifier.weight(1f, fill = false), lineBox = true)
}
