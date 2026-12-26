package com.bydmate.app.ui.battery

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.bydmate.app.domain.battery.DailyBatteryRules
import com.bydmate.app.domain.battery.DailyV12Point
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grStyle

/** The daily 12 V minimum as dots on a line, oldest left, faded down as the dashboard's lines; the healthy 12.5 V is the floor until a day falls under it. */
@Composable
internal fun V12Chart(days: List<DailyV12Point>, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val p = LocalGr.current
    val label = chartLabel(p)
    val bottom = minOf(days.minOf { it.minV }, DailyBatteryRules.V12_HEALTHY_V)
    val top = maxOf(days.maxOf { it.minV }, V12_CEIL_V)
    Canvas(modifier) {
        val plot = size.height - LABEL_ROW_DP.dp.toPx()
        fun y(v: Double) = (plot * (top - v) / (top - bottom)).toFloat()
        dashed(p.track, y(DailyBatteryRules.V12_HEALTHY_V))
        label(measurer, volts(DailyBatteryRules.V12_HEALTHY_V), Offset(0f, y(DailyBatteryRules.V12_HEALTHY_V) - LABEL_LIFT_DP.dp.toPx()), label)
        val step = (size.width - (AXIS_DP + DOT_DP).dp.toPx()) / (days.size - 1).coerceAtLeast(1)
        val points = days.mapIndexed { i, d -> Offset(AXIS_DP.dp.toPx() + i * step, y(d.minV)) }
        val area = Path().apply {
            moveTo(points.first().x, plot)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, plot)
        }
        drawPath(area, Brush.verticalGradient(listOf(p.electric.copy(alpha = FILL_ALPHA), Color.Transparent), 0f, plot))
        points.zipWithNext { a, b -> drawLine(p.electric, a, b, LINE_DP.dp.toPx()) }
        points.forEachIndexed { i, at ->
            drawCircle(if (days[i].minV < DailyBatteryRules.V12_HEALTHY_V) p.heat else p.electric, DOT_DP.dp.toPx(), at)
        }
        dates(measurer, label, points.mapIndexed { i, at -> at.x to days[i].dayKey.substring(DAY_KEY_DAY).reversedDate() }, plot)
    }
}

/** Dates under their marks, the newest first; one that would touch its neighbour is left out. */
private fun DrawScope.dates(measurer: TextMeasurer, style: TextStyle, marks: List<Pair<Float, String>>, plot: Float) {
    var free = size.width
    marks.asReversed().forEach { (x, text) ->
        val date = measurer.measure(text, style)
        val left = minOf(x - date.size.width / 2f, size.width - date.size.width)
        if (left + date.size.width <= free) {
            drawText(date, topLeft = Offset(left, plot + LABEL_GAP_DP.dp.toPx()))
            free = left - DATE_GAP_DP.dp.toPx()
        }
    }
}

private fun chartLabel(p: GrPalette) = grStyle(GrType.NOTE, GrType.W_CAPTION, color = p.caption)

private fun DrawScope.dashed(color: Color, y: Float) = drawLine(
    color, Offset(AXIS_DP.dp.toPx(), y), Offset(size.width, y), 1.dp.toPx(),
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_DP.dp.toPx(), DASH_DP.dp.toPx())),
)

private fun DrawScope.label(measurer: TextMeasurer, text: String, at: Offset, style: TextStyle) =
    drawText(measurer, text, at, style)

/** "12-19" (from yyyy-MM-dd) as "19.12". */
private fun String.reversedDate(): String = split('-').reversed().joinToString(".")

private const val LABEL_ROW_DP = 20
private const val LABEL_GAP_DP = 4
private const val DATE_GAP_DP = 8
private const val LABEL_LIFT_DP = 14
private const val AXIS_DP = 36
private const val DASH_DP = 4
private const val LINE_DP = 2
private const val DOT_DP = 4
private const val FILL_ALPHA = 0.25f
private const val V12_CEIL_V = 13.0
private const val DAY_KEY_DAY = 5
