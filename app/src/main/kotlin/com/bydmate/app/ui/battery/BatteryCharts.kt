package com.bydmate.app.ui.battery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bydmate.app.domain.battery.CellAnalyzer
import com.bydmate.app.domain.battery.DailyBatteryRules
import com.bydmate.app.domain.battery.DailyV12Point
import com.bydmate.app.ui.theme.CardBorder
import com.bydmate.app.ui.theme.ConsumptionBad
import com.bydmate.app.ui.theme.ConsumptionGood
import com.bydmate.app.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One bar per honest snapshot, oldest left, coloured by the pack spread bands; the bands as dashed lines. */
@Composable
internal fun SpreadChart(days: List<CellDay>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val colors = days.map { spreadColor(it.deltaMv) }
    val label = TextStyle(color = TextMuted, fontSize = 11.sp)
    val grid = CardBorder
    val top = maxOf(days.maxOfOrNull { it.deltaMv } ?: 0, CellAnalyzer.SPREAD_CRIT_MV + SPREAD_HEADROOM_MV).toFloat()
    Canvas(modifier.height(CHART_DP.dp)) {
        val plot = size.height - LABEL_ROW_DP.dp.toPx()
        listOf(CellAnalyzer.SPREAD_WARN_MV, CellAnalyzer.SPREAD_CRIT_MV).forEach { mv ->
            dashed(grid, plot * (1 - mv / top))
            label(measurer, "$mv", Offset(0f, plot * (1 - mv / top) - LABEL_LIFT_DP.dp.toPx()), label)
        }
        val slot = (size.width - AXIS_DP.dp.toPx()) / days.size.coerceAtLeast(MIN_SLOTS)
        days.forEachIndexed { i, d ->
            val x = AXIS_DP.dp.toPx() + i * slot + slot * BAR_INSET
            val h = (plot * d.deltaMv / top).coerceAtLeast(MIN_BAR_DP.dp.toPx())
            drawRoundRect(colors[i], Offset(x, plot - h), Size(slot * (1 - 2 * BAR_INSET), h), CornerRadius(BAR_RADIUS_DP.dp.toPx()))
        }
        // The first and the last day only: fourteen dates do not fit half of the screen.
        days.firstOrNull()?.let { label(measurer, dayMonth(it.timestamp), Offset(AXIS_DP.dp.toPx() + slot * BAR_INSET, plot + LABEL_GAP_DP.dp.toPx()), label) }
        if (days.size > 1) {
            val last = measurer.measure(dayMonth(days.last().timestamp), label)
            val right = AXIS_DP.dp.toPx() + days.size * slot - slot * BAR_INSET
            drawText(last, topLeft = Offset(right - last.size.width, plot + LABEL_GAP_DP.dp.toPx()))
        }
    }
}

/** The daily 12 V minimum as dots joined by a line, oldest left, against the healthy 12.5 V level. */
@Composable
internal fun V12Chart(days: List<DailyV12Point>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val label = TextStyle(color = TextMuted, fontSize = 11.sp)
    val grid = CardBorder
    val ok = ConsumptionGood
    val low = ConsumptionBad
    val bottom = minOf(days.minOf { it.minV }, V12_FLOOR_V)
    val top = maxOf(days.maxOf { it.minV }, V12_CEIL_V)
    Canvas(modifier.height(CHART_DP.dp)) {
        val plot = size.height - LABEL_ROW_DP.dp.toPx()
        fun y(v: Double) = (plot * (top - v) / (top - bottom)).toFloat()
        dashed(grid, y(DailyBatteryRules.V12_HEALTHY_V))
        label(measurer, volts(DailyBatteryRules.V12_HEALTHY_V), Offset(0f, y(DailyBatteryRules.V12_HEALTHY_V) - LABEL_LIFT_DP.dp.toPx()), label)
        val step = (size.width - AXIS_DP.dp.toPx()) / (days.size - 1).coerceAtLeast(1)
        val points = days.mapIndexed { i, d -> Offset(AXIS_DP.dp.toPx() + i * step, y(d.minV)) }
        points.zipWithNext { a, b -> drawLine(grid, a, b, LINE_DP.dp.toPx()) }
        points.forEachIndexed { i, p ->
            drawCircle(if (days[i].minV < DailyBatteryRules.V12_HEALTHY_V) low else ok, DOT_DP.dp.toPx(), p)
        }
        // The first date under its dot, the last one ending at the edge, so neither is cut.
        listOf(0, days.lastIndex).distinct().forEach { i ->
            val text = days[i].dayKey.substring(DAY_KEY_DAY).reversedDate()
            val w = measurer.measure(text, label).size.width
            val x = (points[i].x - w / 2f).coerceIn(0f, size.width - w)
            label(measurer, text, Offset(x, plot + LABEL_GAP_DP.dp.toPx()), label)
        }
    }
}

private fun DrawScope.dashed(color: Color, y: Float) = drawLine(
    color, Offset(AXIS_DP.dp.toPx(), y), Offset(size.width, y), 1.dp.toPx(),
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_DP.dp.toPx(), DASH_DP.dp.toPx())),
)

private fun DrawScope.label(measurer: TextMeasurer, text: String, at: Offset, style: TextStyle) =
    drawText(measurer, text, at, style)

private fun dayMonth(ms: Long): String = SimpleDateFormat("dd.MM", Locale.US).format(Date(ms))

/** "12-19" (from yyyy-MM-dd) as "19.12". */
private fun String.reversedDate(): String = split('-').reversed().joinToString(".")

internal const val CHART_DP = 140
private const val LABEL_ROW_DP = 20
private const val LABEL_GAP_DP = 4
private const val LABEL_LIFT_DP = 14
private const val AXIS_DP = 36
private const val MIN_SLOTS = 7
private const val BAR_INSET = 0.18f
private const val MIN_BAR_DP = 3
private const val BAR_RADIUS_DP = 3
private const val SPREAD_HEADROOM_MV = 20
private const val DASH_DP = 4
private const val LINE_DP = 2
private const val DOT_DP = 4
private const val V12_FLOOR_V = 11.8
private const val V12_CEIL_V = 13.0
private const val DAY_KEY_DAY = 5
