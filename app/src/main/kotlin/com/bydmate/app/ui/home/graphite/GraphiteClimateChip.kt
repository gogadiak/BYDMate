package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.Chip
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grPill
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.LocalAppTabs
import com.bydmate.app.ui.home.Screen

/* ---------------------------------------------------------------- top bar: climate (owner, 2026-12-02) */

@Composable
internal fun TopBar(data: HomeData, pm25: List<Pm25Side>?, online: Boolean, v12Low: Double?) {
    // Owner (2026-12-02): outside, cabin and PM2.5 moved here from the Temperature card, centred on the
    // screen; where that would reach a neighbour (long words, three-digit PM2.5) it moves off the centre.
    Layout(
        content = {
            TopBarStart(data, v12Low)
            Box { ClimateChip(data, pm25, Modifier) }
            TopBarEnd(data, online)
        },
        modifier = Modifier.fillMaxWidth().height(px(68)),
    ) { measurables, constraints ->
        val (start, climate, end) = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val gap = px(CLIMATE_GAP).roundToPx()
        val (w, h) = constraints.maxWidth to constraints.maxHeight
        layout(w, h) {
            fun put(part: Placeable, x: Int) = part.place(x, (h - part.height) / 2)
            put(start, 0)
            put(end, w - end.width)
            put(climate, ((w - climate.width) / 2).coerceAtMost(w - end.width - gap - climate.width).coerceAtLeast(start.width + gap))
        }
    }
}

/** At least this much between the climate chip and the chips beside it, mockup px. */
private const val CLIMATE_GAP = 8f

/**
 * In the middle of the top bar: «Темп.» outside · cabin (a blue «A/C» after it while the compressor runs),
 * then «PM2.5» outside · cabin. A tree marks outside, a car the cabin. Outside at +3° and below is blue (ice);
 * PM2.5 takes its US AQI grade's colour.
 */
@Composable
internal fun ClimateChip(data: HomeData, pm25: List<Pm25Side>?, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val outside = data.outsideTemp
    val inside = data.insideTemp
    if (outside == null && inside == null && pm25.isNullOrEmpty()) return
    val pmOut = pm25?.firstOrNull { it.label == lang.words.outside }
    val pmIn = pm25?.firstOrNull { it.label == lang.words.cabin }
    Row(
        modifier.height(px(56)).grPill(p.chip, p.chipEdge, 28f).padding(horizontal = px(24)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (outside != null || inside != null) {
            ClimateLabel(stringResource(R.string.home_gr_bar_temp))
            ClimateValue(R.drawable.gr_ic_outside, GrTint.OUTSIDE, grDeg(outside, lang), outsideColor(p, outside))
            Spacer(Modifier.width(px(18)))
            ClimateValue(R.drawable.gr_ic_car, GrTint.CABIN, grDeg(inside, lang), p.thermoColor(ThermoScale.CABIN, inside))
            // The compressor at work (owner, 2026-12-17; the letters instead of a snowflake, 2026-12-24); nothing while it rests.
            if (compressorRunning(data.compressorKw)) {
                Spacer(Modifier.width(px(10)))
                Text("A/C", maxLines = 1, softWrap = false, style = grStyle(GrType.CHIP, 500, color = p.cold, tnum = false))
            }
        }
        if (pmOut != null || pmIn != null) {
            if (outside != null || inside != null) {
                Spacer(Modifier.width(px(22)))
                Box(Modifier.width(px(1)).height(px(28)).background(p.divider))
                Spacer(Modifier.width(px(22)))
            }
            ClimateLabel("PM2.5")
            pmOut?.let { ClimateValue(R.drawable.gr_ic_outside, GrTint.OUTSIDE, grInt(it.value, lang), aqiColor(it.grade)) }
            if (pmOut != null && pmIn != null) Spacer(Modifier.width(px(18)))
            pmIn?.let { ClimateValue(R.drawable.gr_ic_car, GrTint.CABIN, grInt(it.value, lang), aqiColor(it.grade)) }
        }
    }
}

@Composable
private fun ClimateLabel(text: String) {
    val p = LocalGr.current
    Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.CHIP, GrType.W_CHIP, color = p.caption, tnum = false))
    Spacer(Modifier.width(px(12)))
}

@Composable
private fun ClimateValue(icon: Int, tint: Color, value: String, color: Color) {
    GrIcon(icon, 26f, tint)
    Spacer(Modifier.width(px(8)))
    Text(value, maxLines = 1, softWrap = false, style = grStyle(GrType.CHIP, 500, color = color))
}

/** A US AQI grade's colour, in the AQI order green · yellow · orange · red · purple · maroon (bolatbekb 5.0.1.5). */
internal fun aqiColor(g: AqiGrade): Color = Color(
    when (g) {
        AqiGrade.GOOD -> 0xFF6FD08C
        AqiGrade.MODERATE -> 0xFFF2C94C
        AqiGrade.SENSITIVE -> 0xFFF2994A
        AqiGrade.UNHEALTHY -> 0xFFF0605D
        AqiGrade.VERY_UNHEALTHY -> 0xFFBE8CE6
        AqiGrade.HAZARDOUS -> 0xFFD9788F
    },
)

/** Outside on its thermometer; at +3 °C and below (the road may ice) never greener than plain blue. */
internal fun outsideColor(p: GrPalette, c: Int?): Color =
    if (c != null && c <= ICE_RISK_C && thermoTone(ThermoScale.OUTSIDE, c) > -0.5f) p.cold else p.thermoColor(ThermoScale.OUTSIDE, c)


/** Below this the compressor's draw is the sensor's noise, kW. */
private const val COMPRESSOR_ON_KW = 0.1

/** The A/C compressor runs (owner, 2026-12-17: shown by the cabin temperature): its draw, not the A/C button. */
internal fun compressorRunning(kw: Double?): Boolean = kw != null && kw > COMPRESSOR_ON_KW

/** What is wrong now (owner, 2026-12-25): the lowest tyre that warns, the weak 12 V battery at its lowest; a tap opens it. */
@Composable
internal fun AlarmChip(tyreKpa: List<Int?>, v12Low: Double?) {
    val tyre = lowestTyre(tyreKpa)
    if (tyre == null && v12Low == null) return
    val lang = LocalGrLang.current
    val tabs = LocalAppTabs.current
    val context = LocalContext.current
    val heat = LocalGr.current.heat
    val wheel = tyre?.let { tyreNames()[it] + " " + tyreBarText(tyreKpa[it], lang) }
    val volts = v12Low?.let { voltageText(it, lang) }
    val text = when {
        volts == null -> stringResource(R.string.home_gr_alarm_tyre, wheel.orEmpty())
        wheel == null -> stringResource(R.string.home_gr_alarm_12v, volts)
        else -> "$wheel · ${stringResource(R.string.home_gr_footer_12v)} $volts"
    }
    Chip(
        text, tint = heat, lead = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = heat, modifier = Modifier.size(px(30))) },
        modifier = Modifier.grPress {
            if (tyre != null) GraphiteLookState.selectTripTab(context, 1)
            tabs.onSelect((if (tyre != null) Screen.Dashboard else Screen.Settings).route)
        },
    )
}
