package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.bydmate.app.R
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px

/* ---------------------------------------------------------------- «Temperature» (owner, 2026-12-01) */

/**
 * Header «Temperature»; an inset strip Outside · Inside · PM2.5 (as the range card's footer); then the
 * range card's rings: Motors and Inverters, front over rear, and the battery's large ring with its
 * coldest and hottest cell under it. Every value takes the colour of its grade (GraphiteThermal).
 */
@Composable
internal fun TempsCard(data: HomeData, pm25: List<Pm25Side>?, power: GrPowertrain, modifier: Modifier) {
    val p = LocalGr.current
    CardBody(modifier, bottom = 22) {
        CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title))
        TempsStrip(data, pm25, Modifier.padding(top = px(14)))
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(16))) {
            RingColumn(
                Modifier.weight(1f), R.drawable.gr_ic_bolt, stringResource(R.string.home_gr_motors), ThermalKind.MOTOR,
                power.temps?.motorFront, power.temps?.motorRear,
            )
            ColumnDivider(p.divider)
            RingColumn(
                Modifier.weight(1f), R.drawable.gr_ic_chip, stringResource(R.string.home_gr_inverters), ThermalKind.INVERTER,
                power.temps?.inverterFront, power.temps?.inverterRear,
            )
            ColumnDivider(p.divider)
            BatteryColumn(data, Modifier.weight(1.35f))
        }
    }
}

@Composable
private fun ColumnDivider(color: Color) {
    Spacer(Modifier.width(px(18)))
    Box(Modifier.width(px(1)).fillMaxHeight().background(color))
    Spacer(Modifier.width(px(18)))
}

/** Column title as in the range card: icon and a grey name. */
@Composable
private fun ColumnTitle(icon: Int, title: String, tint: Color) {
    val p = LocalGr.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, 22f, tint)
        Spacer(Modifier.width(px(10)))
        Text(
            title, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            style = grStyle(22f, 450, 0.1f, p.textSecondary, tnum = false),
        )
    }
}

/** Motors or inverters: the front ring over the rear one. */
@Composable
private fun RingColumn(modifier: Modifier, icon: Int, title: String, kind: ThermalKind, front: Int?, rear: Int?) {
    val p = LocalGr.current
    Column(modifier.fillMaxHeight()) {
        ColumnTitle(icon, title, p.textTertiary)
        Column(
            Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            SmallRing(kind, front, stringResource(R.string.home_gr_front))
            SmallRing(kind, rear, stringResource(R.string.home_gr_rear))
        }
    }
}

private const val SMALL_RING = 98f
private const val BATTERY_RING = 164f

/** A small ring: the value (bold, in its grade's colour) inside, the position in the arc's gap. */
@Composable
private fun SmallRing(kind: ThermalKind, t: Int?, caption: String) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val color = p.thermalColor(thermalLevel(kind, t))
    ThermoRing(thermalFraction(kind, t), color, SMALL_RING) {
        Text(
            degreeText(t, lang, color, p.textSecondary, 16f), maxLines = 1, softWrap = false,
            style = grStyle(28f, 560, color = color).copy(lineHeight = fs(30f)),
            modifier = Modifier.align(Alignment.Center).padding(bottom = px(4)),
        )
        Text(
            caption, maxLines = 1, softWrap = false,
            style = grStyle(15f, 400, color = p.textTertiary, tnum = false).copy(lineHeight = fs(17f)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = px(4)),
        )
    }
}

/** The battery: the range card's large ring with a thermometer hub, the value in the gap, min · max under it. */
@Composable
private fun BatteryColumn(data: HomeData, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val t = data.batteryTemp
    val color = p.thermalColor(thermalLevel(ThermalKind.BATTERY, t))
    Column(modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) { ColumnTitle(R.drawable.gr_ic_battery, stringResource(R.string.home_gr_battery), p.electric) }
        Column(
            Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            ThermoRing(thermalFraction(ThermalKind.BATTERY, t), color, BATTERY_RING, stroke = 10f, ticks = true, hub = true) {
                GrIcon(R.drawable.gr_ic_therm, 30f, color)
                Text(
                    degreeText(t, lang, color, p.textSecondary, 18f), maxLines = 1, softWrap = false,
                    style = grStyle(34f, 560, color = color).copy(lineHeight = fs(36f)),
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            val min = data.batteryTempMin
            val max = data.batteryTempMax
            if (min != null && max != null) {
                Text(
                    stringResource(R.string.home_gr_bat_minmax, grDeg(min, lang), grDeg(max, lang)),
                    maxLines = 1, softWrap = false,
                    style = grStyle(17f, 400, color = p.textTertiary, tnum = false),
                    modifier = Modifier.padding(top = px(8)),
                )
            }
        }
    }
}

/** "42°" with a smaller grey degree sign, or a dash. */
private fun degreeText(t: Int?, lang: GrLang, color: Color, unit: Color, unitSize: Float): AnnotatedString = buildAnnotatedString {
    if (t == null) {
        append("—")
        return@buildAnnotatedString
    }
    withStyle(SpanStyle(color = color)) { append(grInt(t, lang)) }
    withStyle(SpanStyle(color = unit, fontSize = fs(unitSize), fontWeight = FontWeight(400))) { append("°") }
}

/** Outside · Inside · PM2.5 in the range card's inset style: grey label, value in its colour. */
@Composable
private fun TempsStrip(data: HomeData, pm25: List<Pm25Side>?, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val outside = data.outsideTemp
    val outsideColor = if (outside != null && outside <= ICE_RISK_C) p.cold else p.textPrimary
    // cabin first, then outside: «8 / 48»
    val pm = pm25?.sortedBy { if (it.label == lang.words.cabin) 0 else 1 }
    InsetBox(22f, modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = px(20), vertical = px(12)),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            StripCell(lang.words.outside, AnnotatedString(grDeg(outside, lang)), outsideColor, first = true)
            StripCell(lang.words.cabin, AnnotatedString(grDeg(data.insideTemp, lang)), p.textPrimary)
            val pmText = if (pm.isNullOrEmpty()) AnnotatedString("—") else buildAnnotatedString {
                pm.forEachIndexed { i, side ->
                    if (i > 0) withStyle(SpanStyle(color = p.textTertiary, fontWeight = FontWeight(300))) { append(" / ") }
                    withStyle(SpanStyle(color = p.pmTone(side.tone))) { append(grInt(side.value, lang)) }
                }
            }
            StripCell("PM2.5", pmText, p.textPrimary)
        }
    }
}

@Composable
private fun StripCell(label: String, value: AnnotatedString, color: Color, first: Boolean = false) {
    val p = LocalGr.current
    if (!first) {
        Spacer(Modifier.width(px(26)))
        Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
        Spacer(Modifier.width(px(26)))
    }
    val text = buildAnnotatedString {
        append("$label ")
        withStyle(SpanStyle(color = color, fontWeight = FontWeight(560))) { append(value) }
    }
    Text(text, maxLines = 1, softWrap = false, style = grStyle(23f, 400, color = p.textTertiary, tnum = false))
}

private fun GrPalette.pmTone(t: Tone): Color = when (t) {
    Tone.ELECTRIC -> electric
    Tone.FUEL -> fuel
    Tone.HEAT -> heat
}

/** Width of the fill of a bar [width] wide: nothing for an unknown value, else the clamped [fraction] of it. */
internal fun tempFillWidth(width: Float, fraction: Float?): Float =
    if (fraction == null) 0f else width * fraction.coerceIn(0f, 1f)
