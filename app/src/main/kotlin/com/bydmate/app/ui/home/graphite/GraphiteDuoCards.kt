package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import kotlin.math.abs

/* ---------------------------------------------------------------- the Duo dashboard (owner, 2026-12-29) */

private const val GAP = 20f

/** The instruments' box, mockup px, and the two centres. */
private const val DUO_W = 2496f
private const val DUO_H = 800f
private const val LEFT = 392f
private const val RIGHT = 2104f

/** The rpm scale's red part starts here. */
private const val RED_RPM = 5_000

/** The Duo layout: power with the battery on the left, the engine with the fuel on the right, the range and the car between them, the keys below. */
@Composable
internal fun DuoCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        FitScene(DUO_W, DUO_H, Modifier.fillMaxWidth().weight(1f)) { Instruments(s) }
        Row(Modifier.fillMaxWidth().height(px(KEYS_H)), Arrangement.spacedBy(px(GAP))) {
            ClimateKeys(Modifier.width(px(KEYS_W)).fillMaxHeight())
            MediaRow(music, controls, Modifier.weight(1f).fillMaxHeight())
        }
    }

@Composable
private fun Instruments(s: GraphiteCardsState) {
    val p = LocalGr.current
    val d = s.data
    val routed = s.guidance.active && GraphiteLookState.galleryMap
    if (!routed) Image(painterResource(R.drawable.gr_duo), null, Modifier.at(744, 300, 1007, 370), contentScale = ContentScale.FillBounds)
    PowerGauge(s)
    EngineGauge(s)
    Column(Modifier.at(798, 0, 900), horizontalAlignment = Alignment.CenterHorizontally) { RangeAndGear(d, p) }
    // A running route takes the car's place.
    if (routed) NavCard(s.guidance, Modifier.at(798, 336, 900, 320), title = false)
    Facts(s, Modifier.at(700, 668, 1096, 132))
}

@Composable
private fun PowerGauge(s: GraphiteCardsState) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    val power = powerNow(d)
    val charging = d.chargingStatus == 2
    val scale = GaugeScale(if (charging) CHARGE_KW else DRIVE_KW, if (charging) 25 else 50, 0, p.cold, p.electric) { grInt(it, lang) }
    Gauge(LEFT, DUO_W, scale, power.kw, d.socPercent, p.electric)
    Hub(LEFT, power.title, power.text, stringResource(R.string.home_gr_kw), power.color)
    val kwh = kwhFromPercent(d.socPercent, s.capacityKwh, s.soh?.toDouble())?.let { "${grInt(it, lang)} ${lang.words.kwh}" }
    Pocket(LEFT, R.drawable.gr_ic_battery, p.electric, d.socPercent, d.evRangeKm, listOfNotNull(stringResource(R.string.home_gr_battery), kwh, d.batteryTemp?.let { grDeg(it, lang) }))
}

/** The engine's rpm; at rest «Off», on the charger the time to full. */
@Composable
private fun EngineGauge(s: GraphiteCardsState) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    val rpm = rememberQuantizedRpm(d.engineRpm?.let { abs(it) }) ?: 0
    val scale = GaugeScale(0..ENGINE_SCALE_RPM, 1_000, RED_RPM, p.fuel, p.heat) { "${it / 1_000}" }
    Gauge(RIGHT, DUO_W, scale, rpm.takeIf { it > 0 }, d.fuelPercent, p.fuel)
    val engine = stringResource(R.string.home_gr_engine_title)
    when {
        d.chargingStatus == 2 -> fullIn(s.fullInMinutes()).let { (value, unit) -> Hub(RIGHT, stringResource(R.string.home_gr_full_title), value, unit, p.electric) }
        rpm > 0 -> Hub(RIGHT, engine, grInt(rpm, lang), "RPM", scale.color(rpm))
        else -> Hub(RIGHT, engine, stringResource(R.string.home_gr_engine_off), "", p.textSecondary)
    }
    if (!s.hasFuelTank) return
    val litres = litresFromPercent(d.fuelPercent, s.tankL)?.let { "${grInt(it, lang)} ${stringResource(R.string.home_gr_litres_long)}" }
    Pocket(RIGHT, R.drawable.gr_ic_fuel, p.fuel, d.fuelPercent, d.fuelRangeKm, listOfNotNull(stringResource(R.string.home_gr_fuel), litres))
}

/** The reading in the instrument's middle. */
@Composable
private fun Hub(cx: Float, title: String, value: String, unit: String, color: Color) {
    val p = LocalGr.current
    Column(Modifier.at((cx - 165).toInt(), 278, 330), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
        FitText(value, grStyle(116f, GrType.W_HERO, -4f, if (unit.isEmpty()) p.textSecondary else p.textPrimary), 116f, 60f, Modifier.cssLine(122f))
        Text(unit, maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = color, tnum = false))
    }
}

/** What the source holds, in the pocket under the hub: the percent with its km, then [facts]. */
@Composable
private fun Pocket(cx: Float, icon: Int, color: Color, percent: Int?, km: Int?, facts: List<String>) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Column(Modifier.at((cx - 220).toInt(), 510, 440), horizontalAlignment = Alignment.CenterHorizontally) {
        GrIcon(icon, 38f, color)
        Row(Modifier.padding(top = px(10)), Arrangement.spacedBy(px(16))) {
            Text(percent?.let { "$it%" } ?: "—", Modifier.cssLine(72f).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(72f, GrType.W_ACCENT, -1f, p.textPrimary))
            if (km != null) Text("${grInt(km, lang)} ${lang.words.km}", Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary))
        }
        Text(facts.joinToString(" · "), Modifier.padding(top = px(8)), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.textSecondary))
    }
}

@Composable
private fun RangeAndGear(d: HomeData, p: GrPalette) {
    val lang = LocalGrLang.current
    Text(stringResource(R.string.home_gr_range_title), maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
    Row {
        Text(d.totalRangeKm?.takeIf { it > 0 }?.let { grInt(it, lang) } ?: "—", Modifier.cssLine(196f).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(212f, GrType.W_HERO, -9f, p.textPrimary))
        Text(lang.words.km, Modifier.padding(start = px(18)).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false))
    }
    Row(Modifier.padding(top = px(10)), Arrangement.spacedBy(px(24))) {
        gearLetter(d.gear)?.let { Text(it, Modifier.cssLine(84f).alignByBaseline(), maxLines = 1, style = grStyle(88f, GrType.W_ACCENT, color = p.gearColor(d.gear), tnum = false)) }
        d.driveMode?.let { Text(it, Modifier.alignByBaseline(), maxLines = 1, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.modeColor(it), tnum = false)) }
    }
}

/** The rest of the readings in two lines: motors and inverters, front and rear, the coolant; the trip, SOH, insulation, 12 V. */
@Composable
private fun Facts(s: GraphiteCardsState, modifier: Modifier) = Column(modifier.grCard(LocalGr.current, 28f).padding(horizontal = px(30)), Arrangement.spacedBy(px(12), Alignment.CenterVertically)) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val t = s.power.temps
    val coolant = s.power.coolantC
    val row = Modifier.fillMaxWidth()
    Row(row, Arrangement.SpaceBetween) {
        Fact(R.drawable.gr_ic_engine, stringResource(R.string.home_gr_motors), axles(ThermoScale.MOTOR, t?.motorFront, t?.motorRear))
        Fact(R.drawable.gr_ic_chip, stringResource(R.string.home_gr_inverters), axles(ThermoScale.INVERTER, t?.inverterFront, t?.inverterRear))
        Fact(R.drawable.gr_ic_droplet, stringResource(R.string.home_gr_coolant), AnnotatedString(grDeg(coolant, lang), SpanStyle(p.warnColor(ThermoScale.COOLANT, coolant) ?: p.textPrimary)))
    }
    Row(row, Arrangement.spacedBy(px(24))) {
        val trip = tripTotals(s.trip, s.hasFuelTank, lang)
        Fact(R.drawable.gr_ic_route, "", AnnotatedString("${trip.km} ${lang.words.km} · ${trip.time}"), Modifier.weight(1f))
        val volts = stringResource(R.string.home_gr_footer_12v)
        healthCells(s.data, s.soh, s.v12Low).forEach { (name, value, color) ->
            val icon = when (name) {
                "SOH" -> R.drawable.gr_ic_heart
                volts -> R.drawable.gr_ic_battery
                else -> R.drawable.gr_ic_shield
            }
            Fact(icon, name, AnnotatedString(value, SpanStyle(color)))
        }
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
