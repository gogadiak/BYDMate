package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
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

/* ---------------------------------------------------------------- «Temperature» (owner, 2026-12-02) */

/**
 * Motors and Inverters: front over rear, each a large value in its grade's colour over a bar whose
 * raised-to-critical part is tinted ahead. The battery as a battery, filled to its temperature, the
 * value inside, coldest and hottest cell under it. Outside, cabin and PM2.5 live in the top bar.
 */
@Composable
internal fun TempsCard(data: HomeData, power: GrPowertrain, modifier: Modifier) {
    val p = LocalGr.current
    CardBody(modifier, bottom = 24) {
        CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title))
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(14))) {
            PartColumn(
                Modifier.weight(1f), R.drawable.gr_ic_motor, GrTint.MOTOR, stringResource(R.string.home_gr_motors), ThermalKind.MOTOR,
                power.temps?.motorFront, power.temps?.motorRear,
            )
            ColumnDivider(p.divider)
            PartColumn(
                Modifier.weight(1f), R.drawable.gr_ic_chip, GrTint.INVERTER, stringResource(R.string.home_gr_inverters), ThermalKind.INVERTER,
                power.temps?.inverterFront, power.temps?.inverterRear,
            )
            ColumnDivider(p.divider)
            BatteryColumn(data, Modifier.width(px(BATTERY_COLUMN)))
        }
    }
}

private const val BATTERY_COLUMN = 196f
private const val BATTERY_W = 112f
private const val BATTERY_H = 186f

@Composable
private fun ColumnDivider(color: Color) {
    Spacer(Modifier.width(px(26)))
    Box(Modifier.width(px(1)).fillMaxHeight().background(color))
    Spacer(Modifier.width(px(26)))
}

/** Column title: the icon in its colour and a grey name. */
@Composable
private fun ColumnTitle(icon: Int, title: String, tint: Color) {
    val p = LocalGr.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, 24f, tint)
        Spacer(Modifier.width(px(10)))
        Text(
            title, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            style = grStyle(23f, 450, 0.1f, p.textSecondary, tnum = false),
        )
    }
}

/** Motors or inverters: the front part over the rear one. */
@Composable
private fun PartColumn(modifier: Modifier, icon: Int, tint: Color, title: String, kind: ThermalKind, front: Int?, rear: Int?) {
    Column(modifier.fillMaxHeight()) {
        ColumnTitle(icon, title, tint)
        Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
            PartRow(kind, front, stringResource(R.string.home_gr_front))
            PartRow(kind, rear, stringResource(R.string.home_gr_rear))
        }
    }
}

/** «front» and the value (bold, its grade's colour) on one line, the zone bar under them. */
@Composable
private fun PartRow(kind: ThermalKind, t: Int?, caption: String) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val color = p.thermalColor(thermalLevel(kind, t))
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                caption, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                style = grStyle(20f, 400, color = p.textTertiary, tnum = false), modifier = Modifier.weight(1f).padding(bottom = px(6)),
            )
            Text(
                degreeText(t, lang, color, p.textSecondary, 24f), maxLines = 1, softWrap = false,
                style = grStyle(50f, 560, -1f, color).copy(lineHeight = fs(52f)),
            )
        }
        ZoneBar(kind, t, color, Modifier.padding(top = px(6)).fillMaxWidth().height(px(8)))
    }
}

/** Track, the raised-to-critical part tinted ahead (orange to red), the fill to the value. */
@Composable
private fun ZoneBar(kind: ThermalKind, t: Int?, color: Color, modifier: Modifier) {
    val p = LocalGr.current
    val frac by animatedValue(thermalFraction(kind, t), "zone")
    val known = t != null
    val warnFrom = kind.warn.toFloat() / kind.crit
    Box(
        modifier.drawWithCache {
            val r = CornerRadius(size.height / 2, size.height / 2)
            val zone = Brush.horizontalGradient(
                listOf(p.fuel.copy(alpha = 0.25f), p.heat.copy(alpha = 0.40f)),
                startX = size.width * warnFrom, endX = size.width,
            )
            onDrawBehind {
                drawRoundRect(p.track, cornerRadius = r)
                drawRoundRect(zone, Offset(size.width * warnFrom, 0f), Size(size.width * (1 - warnFrom), size.height), r)
                if (known) {
                    val w = (size.width * frac).coerceAtLeast(size.height)
                    drawRoundRect(color, size = Size(w, size.height), cornerRadius = r)
                }
            }
        },
    )
}

/** The battery drawn as a battery, filled from the bottom to its temperature; min · max under it. */
@Composable
private fun BatteryColumn(data: HomeData, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val t = data.batteryTemp
    val color = p.thermalColor(thermalLevel(ThermalKind.BATTERY, t))
    val frac by animatedValue(thermalFraction(ThermalKind.BATTERY, t), "battery")
    val known = t != null
    Column(modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) { ColumnTitle(R.drawable.gr_ic_battery, stringResource(R.string.home_gr_battery), p.electric) }
        Column(
            Modifier.fillMaxWidth().weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(px(BATTERY_W), px(BATTERY_H)).drawWithCache {
                    val u = px(1).toPx()
                    val capW = 24 * u
                    val capH = 8 * u
                    val body = Size(size.width, size.height - capH)
                    val edge = p.textSecondary.copy(alpha = 0.30f)
                    val pad = 7 * u
                    val innerH = body.height - 2 * pad
                    val glow = blurPaint(color.copy(alpha = 0.35f), 9 * u)
                    onDrawBehind {
                        drawRoundRect(edge, Offset((size.width - capW) / 2, 0f), Size(capW, capH + 2 * u), CornerRadius(3 * u, 3 * u))
                        drawRoundRect(
                            edge, Offset(0f, capH), body, CornerRadius(20 * u, 20 * u), style = Stroke(3 * u),
                        )
                        if (known) {
                            val h = (innerH * frac).coerceAtLeast(14 * u)
                            val top = capH + pad + innerH - h
                            drawIntoCanvas {
                                it.nativeCanvas.drawRoundRect(pad, top, size.width - pad, top + h, 12 * u, 12 * u, glow)
                            }
                            drawRoundRect(
                                Brush.verticalGradient(listOf(color.copy(alpha = 0.50f), color.copy(alpha = 0.90f)), startY = top, endY = top + h),
                                Offset(pad, top), Size(size.width - 2 * pad, h), CornerRadius(12 * u, 12 * u),
                            )
                        }
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    degreeText(t, lang, color, p.textSecondary, 26f), maxLines = 1, softWrap = false,
                    style = grStyle(54f, 560, -1f, color).copy(lineHeight = fs(56f)),
                    modifier = Modifier.padding(top = px(8)),
                )
            }
            val min = data.batteryTempMin
            val max = data.batteryTempMax
            if (min != null && max != null) {
                Text(
                    stringResource(R.string.home_gr_bat_minmax, grDeg(min, lang), grDeg(max, lang)),
                    maxLines = 1, softWrap = false,
                    style = grStyle(19f, 400, color = p.textTertiary, tnum = false),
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
