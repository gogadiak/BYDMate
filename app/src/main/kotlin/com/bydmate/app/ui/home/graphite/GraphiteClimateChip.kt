package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.common.px

/* ---------------------------------------------------------------- top bar: climate (owner, 2026-12-02) */

@Composable
internal fun TopBar(data: HomeData, pm25: List<Pm25Side>?, online: Boolean, modifier: Modifier) {
    // Owner (2026-12-02): outside, cabin and PM2.5 moved here from the Temperature card, centred.
    Box(modifier) {
        TopBarRow(data, online, Modifier.fillMaxSize())
        ClimateChip(data, pm25, Modifier.align(Alignment.Center))
    }
}


/**
 * In the middle of the top bar: «Темп.» outside · cabin (a blue snowflake after it while the A/C compressor runs),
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
        modifier.height(px(56)).grPill(p.chip, p.chipEdge, p.edgeStyle, 28f).padding(horizontal = px(24)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (outside != null || inside != null) {
            ClimateLabel(stringResource(R.string.home_gr_bar_temp))
            ClimateValue(R.drawable.gr_ic_outside, GrTint.OUTSIDE, grDeg(outside, lang), outsideColor(p, outside))
            Spacer(Modifier.width(px(18)))
            ClimateValue(R.drawable.gr_ic_car, GrTint.CABIN, grDeg(inside, lang), p.thermoColor(ThermoScale.CABIN, inside))
            // The compressor at work (owner, 2026-12-17): a snowflake after the cabin; nothing while it rests.
            if (compressorRunning(data.compressorKw)) {
                Spacer(Modifier.width(px(10)))
                GrIcon(R.drawable.gr_ic_snow, 26f, p.cold)
            }
        }
        if (pmOut != null || pmIn != null) {
            if (outside != null || inside != null) {
                Spacer(Modifier.width(px(22)))
                Box(Modifier.width(px(1)).height(px(28)).background(p.divider))
                Spacer(Modifier.width(px(22)))
            }
            ClimateLabel("PM2.5")
            pmOut?.let { ClimateValue(R.drawable.gr_ic_outside, GrTint.OUTSIDE, grInt(it.value, lang), p.aqiColor(it.grade)) }
            if (pmOut != null && pmIn != null) Spacer(Modifier.width(px(18)))
            pmIn?.let { ClimateValue(R.drawable.gr_ic_car, GrTint.CABIN, grInt(it.value, lang), p.aqiColor(it.grade)) }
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

/**
 * A US AQI grade's colour, in the AQI order green · yellow · orange · red · purple · maroon (bolatbekb 5.0.1.5): bright on
 * the dark schemes; on a light one a dark set that reads at 4.5:1 on its cards (LightSchemeContrastTest).
 */
internal fun GrPalette.aqiColor(g: AqiGrade): Color = Color(
    if (isLight) {
        when (g) {
            AqiGrade.GOOD -> 0xFF124F28
            AqiGrade.MODERATE -> 0xFF5C4000
            AqiGrade.SENSITIVE -> 0xFF753000
            AqiGrade.UNHEALTHY -> 0xFF861B1B
            AqiGrade.VERY_UNHEALTHY -> 0xFF5E307B
            AqiGrade.HAZARDOUS -> 0xFF821C3F
        }
    } else {
        when (g) {
            AqiGrade.GOOD -> 0xFF6FD08C
            AqiGrade.MODERATE -> 0xFFF2C94C
            AqiGrade.SENSITIVE -> 0xFFF2994A
            AqiGrade.UNHEALTHY -> 0xFFF0605D
            AqiGrade.VERY_UNHEALTHY -> 0xFFBE8CE6
            AqiGrade.HAZARDOUS -> 0xFFD9788F
        }
    },
)

/** Outside on its thermometer; at +3 °C and below (the road may ice) never greener than plain blue. */
internal fun outsideColor(p: GrPalette, c: Int?): Color =
    if (c != null && c <= ICE_RISK_C && thermoTone(ThermoScale.OUTSIDE, c) > -0.5f) p.cold else p.thermoColor(ThermoScale.OUTSIDE, c)


/** Below this the compressor's draw is the sensor's noise, kW. */
private const val COMPRESSOR_ON_KW = 0.1

/** The A/C compressor runs (owner, 2026-12-17: a snowflake by the cabin temperature): its draw, not the A/C button. */
internal fun compressorRunning(kw: Double?): Boolean = kw != null && kw > COMPRESSOR_ON_KW
