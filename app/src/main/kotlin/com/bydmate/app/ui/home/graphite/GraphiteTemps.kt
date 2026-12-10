package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.bydmate.app.R
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- «Temperature» (owner, 2026-12-09) */

/** The row names' column (axle icon over Front / Rear). */
private const val NAME_COL = 120f
private const val CELL_GAP = 16f

/** The column titles' row (Motors, Inverters). */
private const val TITLE_ROW = 39f

/** The battery's column, the dashed divider's margins. */
private const val BATTERY_COL = 172f
private const val DIVIDER_MARGIN = 26f

/** Number of cells drawn in the battery. */
private const val BATTERY_CELLS = 5

/**
 * «Temperature» (the right column's stretching card): motors and inverters as four tiles with the
 * value in the part's colour (owner, 2026-12-10: no ring), the battery drawn as a pack of cells beside them, its coldest and hottest
 * cell under it. The tiles and the pack grow with the card. Colours: the thermometer of each part.
 */
@Composable
internal fun TempsCard(data: HomeData, power: GrPowertrain, modifier: Modifier) {
    val p = LocalGr.current
    val t = power.temps
    CardBody(modifier, bottom = 24) {
        CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title))
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(top = px(12))) {
            val inner = maxHeight.value / px(1).value
            val width = maxWidth.value / px(1).value
            val tileH = floor((inner - TITLE_ROW - 2 * CELL_GAP) / 2)
            val tileW = floor((width - NAME_COL - 2 * CELL_GAP - 2 * DIVIDER_MARGIN - 2 - BATTERY_COL) / 2)
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(px(CELL_GAP))) {
                    Row(Modifier.height(px(TITLE_ROW)), verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(px(NAME_COL + CELL_GAP)))
                        ColumnTitle(stringResource(R.string.home_gr_motors), tileW)
                        Spacer(Modifier.width(px(CELL_GAP)))
                        ColumnTitle(stringResource(R.string.home_gr_inverters), tileW)
                    }
                    PartRow(stringResource(R.string.home_gr_front), rear = false, t?.motorFront, t?.inverterFront, tileW, tileH)
                    PartRow(stringResource(R.string.home_gr_rear), rear = true, t?.motorRear, t?.inverterRear, tileW, tileH)
                }
                Spacer(Modifier.width(px(DIVIDER_MARGIN)))
                DashedDivider(Modifier.fillMaxHeight().width(px(2)))
                Spacer(Modifier.width(px(DIVIDER_MARGIN)))
                BatteryColumn(data, inner, Modifier.width(px(BATTERY_COL)).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun ColumnTitle(title: String, width: Float) {
    val p = LocalGr.current
    Box(Modifier.width(px(width)), contentAlignment = Alignment.Center) {
        FitText(title, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
    }
}

/** «Front»: the axle icon over the name, then the motor's and the inverter's tile. */
@Composable
private fun PartRow(label: String, rear: Boolean, motor: Int?, inverter: Int?, tileW: Float, tileH: Float) {
    val p = LocalGr.current
    Row(Modifier.height(px(tileH)), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(px(NAME_COL)), verticalArrangement = Arrangement.spacedBy(px(4))) {
            AxleCar(rear)
            FitText(label, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
        }
        Spacer(Modifier.width(px(CELL_GAP)))
        ValueTile(ThermoScale.MOTOR, motor, tileW, tileH)
        Spacer(Modifier.width(px(CELL_GAP)))
        ValueTile(ThermoScale.INVERTER, inverter, tileW, tileH)
    }
}

/** The car from above (36 × 54), nose up, the wheels of its axle lit (owner, 2.0.1, variant C). */
@Composable
private fun AxleCar(rear: Boolean) {
    val p = LocalGr.current
    Canvas(Modifier.size(px(36), px(54))) {
        val u = px(1).toPx()
        val on = p.textPrimary
        val off = p.textSecondary.copy(alpha = 0.35f)
        fun wheels(y: Float, lit: Boolean) {
            for (x in listOf(1f, 29f)) {
                val tl = Offset(x * u, y * u)
                val sz = Size(6 * u, 12 * u)
                if (lit) drawRoundRect(on, tl, sz, CornerRadius(2.5f * u))
                drawRoundRect(if (lit) on else off, tl, sz, CornerRadius(2.5f * u), style = Stroke(1.8f * u))
            }
        }
        wheels(8f, !rear)
        wheels(34f, rear)
        scale(u, u, pivot = Offset.Zero) {
            drawPath(CAR_BODY, p.cardBottom)
            drawPath(CAR_BODY, p.textSecondary, style = Stroke(2.2f, join = StrokeJoin.Round))
            drawPath(CAR_GLASS_FRONT, p.textSecondary.copy(alpha = 0.30f))
            drawPath(CAR_GLASS_REAR, p.textSecondary.copy(alpha = 0.30f))
        }
    }
}

private fun carPath(d: String): Path = PathParser().parsePathString(d).toPath()
private val CAR_BODY = carPath("M18 2 Q29 2 29.5 10 V46 Q29.5 52 24 52 H12 Q6.5 52 6.5 46 V10 Q7 2 18 2 Z")
private val CAR_GLASS_FRONT = carPath("M10 17 Q18 13 26 17 L24.5 22 Q18 20 11.5 22 Z")
private val CAR_GLASS_REAR = carPath("M11.5 41 Q18 43 24.5 41 L25.5 45 Q18 47.5 10.5 45 Z")

/** Fill of [t] on [scale]'s thermometer, from its cold end (0) to its hot end (1). */
internal fun arcFraction(scale: ThermoScale, t: Int?): Float? =
    t?.let { ((it - scale.coldEnd).toFloat() / (scale.hotEnd - scale.coldEnd)).coerceIn(0f, 1f) }

/** A part's tile (owner, 2026-12-10): no ring, the value centred as the engine's coolant, the tile in the thermometer's colour. */
@Composable
private fun ValueTile(scale: ThermoScale, t: Int?, w: Float, h: Float) {
    val color = LocalGr.current.thermoColor(scale, t)
    Box(Modifier.size(px(w), px(h)).grTile(color), contentAlignment = Alignment.Center) { TempValue(t, color) }
}

/** A temperature as the engine's coolant shows it: [GrType.ACCENT] in [color], «°C» small and grey after it; or a dash. */
@Composable
internal fun TempValue(t: Int?, color: Color) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Row {
        Text(
            t?.let { grInt(it, lang) } ?: "—", maxLines = 1, softWrap = false,
            style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, color),
            modifier = Modifier.cssLine(GrType.ACCENT),
        )
        if (t != null) {
            Text(
                "°C", maxLines = 1, softWrap = false,
                style = grStyle(GrType.SMALL, GrType.W_CAPTION, color = p.textSecondary, tnum = false),
                modifier = Modifier.padding(start = px(3), top = px(8)),
            )
        }
    }
}

/** The 2 px dashed line between the parts and the battery. */
@Composable
private fun DashedDivider(modifier: Modifier) {
    val p = LocalGr.current
    Canvas(modifier) {
        val u = px(1).toPx()
        drawLine(
            p.divider.copy(alpha = max(p.divider.alpha, 0.16f)), Offset(size.width / 2, 0f), Offset(size.width / 2, size.height),
            strokeWidth = 2 * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6 * u, 6 * u)),
        )
    }
}

/**
 * The battery drawn as a pack: a cap, a rounded body and five cells lit from the bottom as far as
 * the temperature goes on its thermometer, the value on a dark pill in the middle; the coldest …
 * hottest cell under it. The pack grows with the card.
 */
@Composable
private fun BatteryColumn(data: HomeData, inner: Float, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val t = data.batteryTemp
    val color = p.thermoColor(ThermoScale.BATTERY, t)
    val frac = arcFraction(ThermoScale.BATTERY, t)
    val lit = frac?.let { (it * BATTERY_CELLS).roundToInt().coerceIn(1, BATTERY_CELLS) } ?: 0
    val bh = (inner - TITLE_ROW - 10 - 39 - 29 - 10).coerceIn(130f, 240f)
    val bw = (bh * 0.62f).roundToInt().toFloat()
    val cap = (bh * 0.075f).roundToInt().toFloat()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(px(TITLE_ROW)), contentAlignment = Alignment.Center) {
            FitText(stringResource(R.string.home_gr_battery), grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
        }
        Box(
            Modifier.padding(top = px(10)).size(px(bw), px(bh)).drawWithCache {
                val u = px(1).toPx()
                val glow = blurPaint(color.copy(alpha = 0.25f), 16f * u)
                // The body as the tiles: the reading's colour at 6 % with a 1.5 px rim at 30 % (owner, 2.0.1).
                val edge = color.copy(alpha = 0.30f)
                val capFill = color.copy(alpha = 0.30f)
                val top = cap + 6
                val inH = bh - top - 14
                val g = 6f
                val ch = (inH - (BATTERY_CELLS - 1) * g) / BATTERY_CELLS
                val cellR = min(6f, ch / 3) * u
                onDrawBehind {
                    if (t != null) drawIntoCanvas {
                        it.nativeCanvas.drawRoundRect(2 * u, cap * u, size.width - 2 * u, size.height - 2 * u, bw * 0.18f * u, bw * 0.18f * u, glow)
                    }
                    drawRoundRect(capFill, Offset(bw * 0.32f * u, u), Size(bw * 0.36f * u, (cap + 2) * u), CornerRadius(4 * u))
                    val body = Offset(2.75f * u, (cap + 0.75f) * u)
                    val bodySize = Size((bw - 5.5f) * u, (bh - cap - 3.5f) * u)
                    drawRoundRect(color.copy(alpha = 0.06f), body, bodySize, CornerRadius(bw * 0.18f * u))
                    drawRoundRect(edge, body, bodySize, CornerRadius(bw * 0.18f * u), style = Stroke(1.5f * u))
                    for (i in 0 until BATTERY_CELLS) {
                        val on = i >= BATTERY_CELLS - lit
                        val y = (top + 8 + i * (ch + g)) * u
                        val box = Size((bw - 24) * u, (ch - 2) * u)
                        val fill = if (on) color.copy(alpha = 0.22f + i * 0.12f) else p.track
                        drawRoundRect(fill, Offset(12 * u, y), box, CornerRadius(cellR))
                        drawRoundRect(
                            if (on) color.copy(alpha = 0.7f) else p.textSecondary.copy(alpha = 0.18f), Offset(12 * u, y), box,
                            CornerRadius(cellR), style = Stroke(1.2f * u),
                        )
                    }
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            val fsz = min(72f, bw * 0.55f).roundToInt().toFloat()
            Box(Modifier.fillMaxWidth().padding(start = px(8), top = px(cap), end = px(8)), contentAlignment = Alignment.Center) {
                FitText(
                    degreeText(t, lang, p.textPrimary, p.textSecondary, 0.5f),
                    // No pill under the figure (owner, 2.0.1): a soft shadow in the card's colour keeps it off the cells.
                    grStyle(fsz, GrType.W_ACCENT, -1f, p.textPrimary).copy(
                        lineHeight = fs(fsz + 4), shadow = Shadow(p.cardBottom, Offset.Zero, with(LocalDensity.current) { px(10).toPx() }),
                    ),
                    fsz, 30f, Modifier.padding(horizontal = px(8)).cssLine(fsz + 4),
                    lineBox = true,
                )
            }
        }
        val min = data.batteryTempMin
        val max = data.batteryTempMax
        FitText(
            if (min != null && max != null) "${grInt(min, lang)}…${grDeg(max, lang)}" else "—",
            grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, 24f, Modifier.padding(top = px(10)), lineBox = true,
        )
        Text(
            stringResource(R.string.home_gr_bat_minmax_cap), maxLines = 1, softWrap = false,
            style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
        )
    }
}

/** "42°" with the degree sign [unitEm] of the figure and grey, or a dash. */
private fun degreeText(t: Int?, lang: GrLang, color: Color, unit: Color, unitEm: Float): AnnotatedString = buildAnnotatedString {
    if (t == null) {
        append("—")
        return@buildAnnotatedString
    }
    withStyle(SpanStyle(color = color)) { append(grInt(t, lang)) }
    withStyle(SpanStyle(color = unit, fontSize = unitEm.em, fontWeight = FontWeight(400))) { append("°") }
}
