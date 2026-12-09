package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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
 * «Temperature» (the right column's stretching card): motors and inverters as four tiles with a
 * half-ring gauge each, the battery drawn as a pack of cells beside them, its coldest and hottest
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
        Column(Modifier.width(px(NAME_COL)), verticalArrangement = Arrangement.spacedBy(px(6))) {
            AxleIcon(rear, p.textSecondary)
            FitText(label, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
        }
        Spacer(Modifier.width(px(CELL_GAP)))
        ArcTile(ThermoScale.MOTOR, motor, tileW, tileH)
        Spacer(Modifier.width(px(CELL_GAP)))
        ArcTile(ThermoScale.INVERTER, inverter, tileW, tileH)
    }
}

/** Two wheels on an axle (34 × 28); the front one has the steering bar. */
@Composable
private fun AxleIcon(rear: Boolean, color: Color) {
    Canvas(Modifier.size(px(34), px(28))) {
        val u = px(1).toPx()
        val stroke = Stroke(2 * u)
        drawRoundRect(color, Offset(2 * u, 2 * u), Size(7 * u, 24 * u), CornerRadius(2 * u), style = stroke)
        drawRoundRect(color, Offset(25 * u, 2 * u), Size(7 * u, 24 * u), CornerRadius(2 * u), style = stroke)
        drawLine(color, Offset(9 * u, 14 * u), Offset(25 * u, 14 * u), 2.4f * u)
        if (!rear) drawLine(color, Offset(17 * u, 8 * u), Offset(17 * u, 20 * u), 2 * u)
    }
}

/** Fill of [t] on [scale]'s thermometer, from its cold end (0) to its hot end (1). */
internal fun arcFraction(scale: ThermoScale, t: Int?): Float? =
    t?.let { ((it - scale.coldEnd).toFloat() / (scale.hotEnd - scale.coldEnd)).coerceIn(0f, 1f) }

/**
 * A tile with a half ring over its value: the track, the fill from the left in the thermometer's
 * colour with a soft glow, a white knob at its end; the value in that colour inside the bowl.
 */
@Composable
private fun ArcTile(scale: ThermoScale, t: Int?, w: Float, h: Float) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val color = p.thermoColor(scale, t)
    val frac by animatedValue(arcFraction(scale, t), "arcTile")
    val sw = (min(w, h) * 0.085f).roundToInt().toFloat()
    val r = floor(min((w - 24 - sw) / 2, h - 18 - sw / 2 - min(h * 0.28f, 40f)))
    val cy = 12 + sw / 2 + r
    val fsz = min(88f, r * 1.05f).roundToInt().toFloat()
    val innerW = 2 * (r - sw) - 8
    Box(
        Modifier.size(px(w), px(h)).clip(RoundedCornerShape(px(20)))
            .background(p.inset)
            .drawWithCache {
                val u = px(1).toPx()
                val c = Offset(size.width / 2, cy * u)
                val rr = r * u
                val tl = Offset(c.x - rr, c.y - rr)
                val arc = Size(2 * rr, 2 * rr)
                val stroke = Stroke(sw * u, cap = StrokeCap.Round)
                val glow = blurPaint(color.copy(alpha = 0.47f), 8f * u).apply {
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = sw * u
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }
                val oval = android.graphics.RectF(tl.x, tl.y, tl.x + 2 * rr, tl.y + 2 * rr)
                val rim = p.textPrimary.copy(alpha = 0.05f)
                onDrawBehind {
                    drawRoundRect(rim, topLeft = Offset(u / 2, u / 2), size = Size(size.width - u, size.height - u),
                        cornerRadius = CornerRadius(20 * u - u / 2), style = Stroke(u))
                    drawArc(p.track, 180f, 180f, false, tl, arc, style = stroke)
                    val f = frac
                    if (t != null) {
                        if (f > 0f) {
                            drawIntoCanvas { it.nativeCanvas.drawArc(oval, 180f, 180f * f, false, glow) }
                            drawArc(color, 180f, 180f * f, false, tl, arc, style = stroke)
                        }
                        val a = PI * (1 + f)
                        drawCircle(p.textPrimary, sw * 0.55f * u, Offset(c.x + rr * cos(a).toFloat(), c.y + rr * sin(a).toFloat()))
                    }
                }
            },
    ) {
        Box(
            Modifier.offset(x = px((w - innerW) / 2), y = px(cy - fsz * 0.78f)).width(px(innerW)),
            contentAlignment = Alignment.TopCenter,
        ) {
            FitText(
                degreeText(t, lang, color, p.textSecondary, 0.45f),
                grStyle(fsz, GrType.W_ACCENT, -1f, color).copy(lineHeight = fs(fsz)), fsz, 40f, Modifier.cssLine(fsz), lineBox = true,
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
                val edge = p.textSecondary.copy(alpha = 0.30f)
                val capFill = p.textSecondary.copy(alpha = 0.22f)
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
                    drawRoundRect(p.inset, Offset(2 * u, cap * u), Size((bw - 4) * u, (bh - cap - 2) * u), CornerRadius(bw * 0.18f * u))
                    drawRoundRect(edge, Offset(2 * u, cap * u), Size((bw - 4) * u, (bh - cap - 2) * u), CornerRadius(bw * 0.18f * u), style = Stroke(3 * u))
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
                    grStyle(fsz, GrType.W_ACCENT, -1f, p.textPrimary).copy(lineHeight = fs(fsz + 4)), fsz, 30f,
                    Modifier.clip(RoundedCornerShape(px(14))).background(p.inset.copy(alpha = 0.82f)).padding(horizontal = px(8)).cssLine(fsz + 4),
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
