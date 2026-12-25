package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.bydmate.app.R
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.InsetBox
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.fs
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.cdrive.ChartPeriod
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- «Расход энергии» */

/**
 * «Energy» tab (owner, 2026-12-09): day / week / month on the right, the totals (kWh, litres, km),
 * then the chart filling the rest, its axis units in the bottom row.
 */
@Composable
internal fun EnergyPane(series: EnergySeries?, period: ChartPeriod, onPeriod: (ChartPeriod) -> Unit, hasFuelTank: Boolean) {
    val p = LocalGr.current
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(px(44)), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            PeriodTabs(period, onPeriod)
        }
        if (series != null) EnergyTotals(series, hasFuelTank)
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = px(20))) {
            EnergyChart(series, hasFuelTank, fill = true)
            if (series?.empty == true) {
                Text(
                    stringResource(R.string.home_gr_energy_empty), maxLines = 1, softWrap = false,
                    style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

private val TAB_LABELS = listOf(
    ChartPeriod.DAY to R.string.home_gr_period_day,
    ChartPeriod.WEEK to R.string.home_gr_period_week,
    ChartPeriod.MONTH to R.string.home_gr_period_month,
)

private const val TABS_PAD = 4f

/** Day / week / month. */
@Composable
internal fun PeriodTabs(period: ChartPeriod, onPeriod: (ChartPeriod) -> Unit) {
    val p = LocalGr.current
    InsetBox(22f) {
        Row(Modifier.padding(px(TABS_PAD))) {
            TAB_LABELS.forEach { (value, labelRes) ->
                val on = value == period
                Text(
                    stringResource(labelRes), maxLines = 1, softWrap = false,
                    style = grStyle(22f, GrType.W_CHIP, color = if (on) p.textPrimary else p.textSecondary, tnum = false)
                        .copy(lineHeight = fs(36f)),
                    modifier = Modifier
                        .grPress { onPeriod(value) }
                        .clip(RoundedCornerShape(px(18)))
                        // Only the chosen period is marked, by a faint fill (owner, 2.0.1: no opaque blocks).
                        .then(if (on) Modifier.background(p.textSecondary.copy(alpha = 0.14f)) else Modifier)
                        .padding(horizontal = px(22)),
                )
            }
        }
    }
}

@Composable
private fun EnergyTotals(s: EnergySeries, hasFuelTank: Boolean) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val w = lang.words
    val evShare = s.electricShare?.let { stringResource(R.string.home_gr_energy_ev_share, "$it") }
    // The mockup's flex 1.1 / 1 / 1 shares the room left after the 26 px paddings (CSS flex-basis 0),
    // so the first column is a little narrower than 1.1 of the others.
    val fuel = s.totalLitres != null || hasFuelTank
    Row(Modifier.fillMaxWidth().padding(top = px(12))) {
        TotalColumn(
            if (s.empty) "0" else grDec(s.totalKwh, lang = lang), w.kwh, s.kwhPer100?.let { per100(it, w.kwh, lang) }, p.electric,
            Modifier.weight(if (fuel) 0.99f else 1.026f), first = true,
        )
        // A car with a tank always shows its litres, «0» for a window without fuel.
        if (s.totalLitres != null || hasFuelTank) {
            TotalColumn(
                if (s.empty || s.totalLitres == null) "0" else grDec(s.totalLitres, lang = lang), w.litre,
                s.litresPer100?.let { per100(it, w.litre, lang) }, p.fuel,
                Modifier.weight(1f), first = false,
            )
        }
        TotalColumn(
            grInt(s.totalKm.roundToInt(), lang), w.km, evShare, null,
            Modifier.weight(1f), first = false,
        )
    }
}

/** «12,3 кВт·ч / 100 км» in [lang]. */
private fun per100(v: Double, unit: String, lang: GrLang): String = grDec(v, lang = lang) + " $unit / 100 " + lang.words.km

@Composable
private fun TotalColumn(value: String, unit: String, sub: String?, dot: Color?, modifier: Modifier, first: Boolean) {
    val p = LocalGr.current
    val line = p.divider
    Column(
        modifier
            .then(
                if (first) Modifier else Modifier
                    .drawBehind { drawLine(line, Offset.Zero, Offset(0f, size.height), px(1).toPx()) }
                    .padding(start = px(26)),
            ),
    ) {
        Text(
            buildAnnotatedString {
                append(value)
                withStyle(SpanStyle(fontSize = fs(14f), letterSpacing = fs(0f))) { append(" ") }
                withStyle(SpanStyle(fontSize = fs(19f), color = p.textSecondary, letterSpacing = fs(0f), fontWeight = FontWeight(400))) {
                    append(unit)
                }
            },
            maxLines = 1, softWrap = false,
            style = grStyle(GrType.SMALL, GrType.W_SMALL, -0.5f, p.textPrimary), // owner 2026-12-01: totals are accents
            modifier = Modifier.cssLine(38f),
        )
        if (sub != null) {
            Row(Modifier.padding(top = px(14)), verticalAlignment = Alignment.CenterVertically) {
                if (dot != null) {
                    Box(Modifier.size(px(10)).clip(RoundedCornerShape(px(3))).drawBehind { drawRect(dot) })
                    Spacer(Modifier.width(px(8)))
                }
                FitText(sub, grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.CAPTION, 16f, Modifier.cssLine(29f))
            }
        }
    }
}
