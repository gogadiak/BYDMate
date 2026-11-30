package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.bydmate.app.R
import com.bydmate.app.fork.cells.motors.MotorTemps
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.common.px

/* ---------------------------------------------------------------- «Temperature» (owner, 2026-11-30) */

/** Motor / inverter and coolant °C polled for this card; null = not read (a dash). */
data class GrPowertrain(val temps: MotorTemps? = null, val coolantC: Int? = null)

/**
 * Header «Temperature»; on top, larger and bolder, Motor F/R · Inverter F/R · Battery (the battery the
 * boldest); below, Outside · Inside (with the climate note) · PM2.5. Every cell centred in its column.
 * Coolant lives in the Engine card. Same height as before.
 */
@Composable
internal fun TempsCard(data: HomeData, pm25: List<Pm25Side>?, power: GrPowertrain, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    CardBody(modifier, bottom = 24) {
        CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title))
        // Top row lines up with the bottom one: Motor over Outside, Inverter over Inside, Battery over PM2.5.
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = px(20))) {
            BigTemp(Modifier.weight(1f), false, R.drawable.gr_ic_bolt, p.cold, stringResource(R.string.home_gr_motor_fr),
                pairText(power.temps?.motorFront, power.temps?.motorRear, lang), unit = false, strong = false)
            BigTemp(Modifier.weight(1f), true, R.drawable.gr_ic_flow, p.heat, stringResource(R.string.home_gr_inverter_fr),
                pairText(power.temps?.inverterFront, power.temps?.inverterRear, lang), unit = false, strong = false)
            BigTemp(Modifier.weight(PM_WEIGHT), true, R.drawable.gr_ic_battery, p.electric, stringResource(R.string.home_gr_battery),
                data.batteryTemp?.let { grInt(it, lang) }, unit = true, strong = true)
        }
        Box(Modifier.padding(top = px(22)).fillMaxWidth().height(px(1)).background(p.divider))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = px(20))) {
            SmallTemp(
                Modifier.weight(1f), false, R.drawable.gr_ic_tree, lang.words.outside,
                data.outsideTemp?.let { grDec(it.toDouble(), lang = lang) }, data.outsideTemp?.let { tempFraction(TempKind.OUTSIDE, it) },
                listOf(0f to p.coldDeep, 1f to p.cold),
                outsideNote(data.outsideTemp, lang)?.let { Triple(R.drawable.gr_ic_snow, it, p.cold) },
            )
            SmallTemp(
                Modifier.weight(1f), true, R.drawable.gr_ic_seat, lang.words.cabin,
                data.insideTemp?.let { grDec(it.toDouble(), lang = lang) }, data.insideTemp?.let { tempFraction(TempKind.CABIN, it) },
                listOf(0f to p.cold, 0.55f to p.fuel, 1f to p.heat),
                cabinNote(data.acAuto, data.acOn, data.acTemp, lang)?.let { Triple(R.drawable.gr_ic_fan, it, p.textTertiary) },
            )
            Pm25Column(pm25, Modifier.weight(PM_WEIGHT))
        }
    }
}

private const val PM_WEIGHT = 1.25f

/** "32° / 28°" with a dimmer slash; a dash for each side the car does not report. */
@Composable
private fun pairText(front: Int?, rear: Int?, lang: GrLang): AnnotatedString? {
    if (front == null && rear == null) return null
    val p = LocalGr.current
    return buildAnnotatedString {
        append(grDeg(front, lang))
        withStyle(SpanStyle(color = p.textTertiary, fontWeight = FontWeight(300))) { append(" / ") }
        append(grDeg(rear, lang))
    }
}

/** Left divider of a cell (none on the first), the cell's own left padding after it. */
private fun Modifier.cellDivider(on: Boolean, color: Color): Modifier =
    if (!on) this else drawBehind { drawRect(color, Offset.Zero, Size(px(1).toPx(), size.height)) }.padding(start = px(22))

@Composable
private fun CellTitle(icon: Int, tint: Color, title: String, size: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, size + 2f, tint)
        Spacer(Modifier.width(px(10)))
        Text(
            title, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            style = grStyle(size, 450, 0.1f, color, tnum = false),
        )
    }
}

/** Top row: coloured icon + title, then a large, bolder value (°C after a single value). */
@Composable
private fun BigTemp(
    modifier: Modifier, divider: Boolean, icon: Int, tint: Color, title: String, value: Any?, unit: Boolean, strong: Boolean,
) {
    val p = LocalGr.current
    val size = if (strong) 60f else 44f
    Column(modifier.cellDivider(divider, p.divider).padding(end = px(12)), horizontalAlignment = Alignment.CenterHorizontally) {
        CellTitle(icon, tint, title, 20f, p.textSecondary)
        Row(Modifier.padding(top = px(if (strong) 4 else 10))) {
            val text = when (value) {
                is AnnotatedString -> value
                is String -> AnnotatedString(value)
                else -> AnnotatedString("—")
            }
            FitText(text, grStyle(size, if (strong) 650 else 500, -1f, p.textPrimary), size, 32f, Modifier.weight(1f, fill = false))
            if (unit && value != null) {
                Text(
                    "°C", maxLines = 1, softWrap = false,
                    style = grStyle(if (strong) 25f else 21f, 400, color = p.textSecondary, tnum = false),
                    modifier = Modifier.padding(start = px(4), top = px(if (strong) 10 else 6)),
                )
            }
        }
    }
}

/** Bottom row: the old temperature column, smaller (title 17, value 36, bar, note). */
@Composable
private fun SmallTemp(
    modifier: Modifier,
    divider: Boolean,
    icon: Int,
    title: String,
    value: String?,
    fraction: Float?,
    stops: List<Pair<Float, Color>>,
    note: Triple<Int, String, Color>?,
) {
    val p = LocalGr.current
    Column(modifier.cellDivider(divider, p.divider).padding(end = px(22)), horizontalAlignment = Alignment.CenterHorizontally) {
        CellTitle(icon, p.textTertiary, title, 17f, p.textSecondary)
        Row(Modifier.padding(top = px(6))) {
            FitText(
                value ?: "—", grStyle(36f, 300, -1f, p.textPrimary), 36f, 28f,
                if (value != null) Modifier.weight(1f, fill = false) else Modifier,
            )
            if (value != null) {
                Text(
                    "°C", maxLines = 1, softWrap = false,
                    style = grStyle(18f, 400, color = p.textSecondary, tnum = false),
                    modifier = Modifier.padding(start = px(2), top = px(5)),
                )
            }
        }
        TempBar(fraction, stops, Modifier.padding(top = px(10)))
        if (note != null) {
            Row(Modifier.padding(top = px(10)), verticalAlignment = Alignment.CenterVertically) {
                GrIcon(note.first, 17f, note.third)
                Spacer(Modifier.width(px(7)))
                Text(
                    note.second, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                    style = grStyle(16f, 400, color = p.textTertiary, tnum = false),
                )
            }
        }
    }
}

/** PM2.5: fan + «PM2.5», then one line per side — label, value, grade in its colour — in aligned columns. */
@Composable
private fun Pm25Column(sides: List<Pm25Side>?, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    // Outside first, then inside (the card reads outside → inside on the row above).
    val ordered = sides?.sortedBy { if (it.label == lang.words.outside) 0 else 1 }
    Column(modifier.cellDivider(true, p.divider), horizontalAlignment = Alignment.CenterHorizontally) {
        CellTitle(R.drawable.gr_ic_fan, p.textTertiary, "PM2.5", 17f, p.textSecondary)
        if (ordered.isNullOrEmpty()) {
            Text("—", style = grStyle(23f, 500, color = p.textPrimary), modifier = Modifier.padding(top = px(8)))
        } else {
            Row(Modifier.padding(top = px(8)), horizontalArrangement = Arrangement.spacedBy(px(12))) {
                Column(verticalArrangement = Arrangement.spacedBy(px(4))) {
                    ordered.forEach { PmCell(it.label, grStyle(17f, 400, color = p.textTertiary, tnum = false)) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(px(4))) {
                    ordered.forEach { PmCell(grInt(it.value, lang), grStyle(23f, 500, color = p.textPrimary)) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(px(4))) {
                    ordered.forEach { PmCell(it.quality, grStyle(17f, 400, color = p.tone(it.tone), tnum = false)) }
                }
            }
        }
    }
}

/** One PM2.5 table cell: a fixed line box so the three columns stay on the same lines. */
@Composable
private fun PmCell(text: String, style: TextStyle) {
    Box(Modifier.height(px(30)), contentAlignment = Alignment.CenterStart) {
        Text(text, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = style)
    }
}

private fun GrPalette.tone(t: Tone): Color = when (t) {
    Tone.ELECTRIC -> electric
    Tone.FUEL -> fuel
    Tone.HEAT -> heat
}

/** Width of the fill of a bar [width] wide: nothing for an unknown value, else the clamped [fraction] of it. */
internal fun tempFillWidth(width: Float, fraction: Float?): Float =
    if (fraction == null) 0f else width * fraction.coerceIn(0f, 1f)

/**
 * 6 px scale without a knob (it only shows a value, it is not a slider): the whole bar is Track, the fill
 * runs from 0 to the value with round ends. The gradient [stops] span the WHOLE bar and are clipped at the
 * fill end, so one colour always means one temperature. Unknown value: the track only.
 */
@Composable
private fun TempBar(fraction: Float?, stops: List<Pair<Float, Color>>, modifier: Modifier) {
    val p = LocalGr.current
    val eased by animatedValue(fraction, "tempFill")
    Canvas(modifier.fillMaxWidth().height(px(6))) {
        val r = CornerRadius(px(3).toPx())
        drawRoundRect(p.track, size = size, cornerRadius = r)
        val w = tempFillWidth(size.width, if (fraction == null) null else eased)
        if (w > 0f) {
            val brush = ShaderBrush(LinearGradientShader(Offset.Zero, Offset(size.width, 0f), stops.map { it.second }, stops.map { it.first }))
            drawRoundRect(brush, size = Size(w, size.height), cornerRadius = CornerRadius(minOf(r.x, w / 2), minOf(r.y, w / 2)))
        }
    }
}
