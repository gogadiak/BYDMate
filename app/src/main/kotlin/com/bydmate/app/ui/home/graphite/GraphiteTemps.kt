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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.glowTile
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import kotlin.math.floor
import kotlin.math.max

/* ---------------------------------------------------------------- «Temperature» (owner, 2026-12-09) */

private const val CELL_GAP = 16f

/** The column titles' row (Motors, Inverters). */
internal const val TEMPS_TITLE_ROW = 39f

/** The columns of [TempsGrid]: the row names (axle icon over Front / Rear), the battery, the dashed divider's margins; the tiles' unit. */
internal enum class TempsColumns(val axle: Float, val battery: Float, val margin: Float, val unit: String) {
    WIDE(120f, 172f, 26f, "°C"),
    NARROW(76f, 120f, 16f, "°"),
}

/**
 * «Temperature» (the right column's stretching card): motors and inverters as four tiles, the battery drawn as a pack of cells beside them, its coldest and hottest
 * cell under it. The tiles and the pack grow with the card. Colour only as a warning: [warnColor].
 */
@Composable
internal fun TempsCard(data: HomeData, power: GrPowertrain, modifier: Modifier, cols: TempsColumns = TempsColumns.WIDE) = CardBody(modifier, bottom = 24) {
    TempsHeader(data, power)
    TempsGrid(data, power, cols, Modifier.fillMaxWidth().weight(1f).padding(top = px(12)))
}

/** The card's name and whether all is well: «Normal», or «High» once a part is past its comfortable band. */
@Composable
internal fun TempsHeader(data: HomeData, power: GrPowertrain) = CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title)) {
    val p = LocalGr.current
    val t = power.temps
    val hot = overheat(
        listOf(
            ThermoScale.MOTOR to t?.motorFront, ThermoScale.MOTOR to t?.motorRear,
            ThermoScale.INVERTER to t?.inverterFront, ThermoScale.INVERTER to t?.inverterRear, ThermoScale.BATTERY to data.batteryTemp,
        ),
    ) ?: return@CardHeader
    if (hot > 0f) StateChip(stringResource(R.string.home_gr_temps_high), lerp(p.fuel, p.heat, hot)) else StateChip(stringResource(R.string.home_gr_temps_normal), p.electric)
}

/** The four tiles and the battery beside them, filling [modifier]'s box. */
@Composable
internal fun TempsGrid(data: HomeData, power: GrPowertrain, cols: TempsColumns, modifier: Modifier) = BoxWithConstraints(modifier) {
    val t = power.temps
    val inner = maxHeight.value / px(1).value
    val width = maxWidth.value / px(1).value
    val tile = Modifier.size(
        px(floor((width - cols.axle - 2 * CELL_GAP - 2 * cols.margin - 2 - cols.battery) / 2)), px(floor((inner - TEMPS_TITLE_ROW - 2 * CELL_GAP) / 2)),
    )
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxHeight().weight(1f), verticalArrangement = Arrangement.spacedBy(px(CELL_GAP))) {
            Row(Modifier.height(px(TEMPS_TITLE_ROW)), Arrangement.spacedBy(px(CELL_GAP)), Alignment.CenterVertically) {
                Spacer(Modifier.width(px(cols.axle)))
                ColumnTitle(stringResource(R.string.home_gr_motors), Modifier.weight(1f))
                ColumnTitle(stringResource(R.string.home_gr_inverters), Modifier.weight(1f))
            }
            PartRow(rear = false, t?.motorFront, t?.inverterFront, cols, tile)
            PartRow(rear = true, t?.motorRear, t?.inverterRear, cols, tile)
        }
        DashedDivider(Modifier.padding(horizontal = px(cols.margin)).fillMaxHeight().width(px(2)))
        BatteryColumn(data, inner, cols, Modifier.width(px(cols.battery)).fillMaxHeight())
    }
}

@Composable
private fun ColumnTitle(title: String, modifier: Modifier) {
    val p = LocalGr.current
    Box(modifier, contentAlignment = Alignment.Center) {
        FitText(title, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
    }
}

/** «Front»: the axle icon over the name, then the motor's and the inverter's tile. */
@Composable
private fun PartRow(rear: Boolean, motor: Int?, inverter: Int?, cols: TempsColumns, tile: Modifier) {
    val p = LocalGr.current
    val label = stringResource(if (rear) R.string.home_gr_rear else R.string.home_gr_front)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(px(cols.axle)), verticalArrangement = Arrangement.spacedBy(px(4))) {
            AxleCar(rear)
            FitText(label, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 22f, Modifier, lineBox = true)
        }
        Spacer(Modifier.width(px(CELL_GAP)))
        TempTile(ThermoScale.MOTOR, motor, tile, unit = cols.unit)
        Spacer(Modifier.width(px(CELL_GAP)))
        TempTile(ThermoScale.INVERTER, inverter, tile, unit = cols.unit)
    }
}

/** The car from above (36 × 54), nose up, the wheels of its axle lit (owner, 2.0.1, variant C), and the lights at that end (his picture, 2026-12-30). */
@Composable
private fun AxleCar(rear: Boolean) {
    val p = LocalGr.current
    Canvas(Modifier.size(px(36), px(54))) {
        val u = px(1).toPx()
        scale(u, u, pivot = Offset.Zero) {
            if (!rear) drawPath(BEAMS, Brush.verticalGradient(listOf(Color.Transparent, HEADLIGHT.copy(alpha = 0.5f)), startY = -13f, endY = 3f))
            for ((y, lit) in listOf(8f to !rear, 34f to rear)) for (x in listOf(1f, 29f)) {
                if (lit) lamp(HEADLIGHT, Offset(x, y), Size(6f, 12f)) else drawRoundRect(p.textSecondary.copy(alpha = 0.35f), Offset(x, y), Size(6f, 12f), CornerRadius(2.5f))
            }
            drawPath(CAR_BODY, p.cardBottom)
            drawPath(CAR_BODY, p.textSecondary, style = Stroke(2.2f, join = StrokeJoin.Round))
            drawPath(CAR_GLASS_FRONT, p.textSecondary.copy(alpha = 0.30f))
            drawPath(CAR_GLASS_REAR, p.textSecondary.copy(alpha = 0.30f))
            for (x in listOf(9.5f, 20.5f)) lamp(if (rear) p.heat else HEADLIGHT, Offset(x, if (rear) 49f else 4.5f), Size(6f, 2.6f))
        }
    }
}

/** A part of the car that gives light. */
private fun DrawScope.lamp(color: Color, at: Offset, size: Size) {
    val r = CornerRadius(minOf(size.width, size.height) * 0.42f)
    halo(0f, 5f) { w, a -> if (a < 1f) drawRoundRect(color.copy(alpha = a), at, size, r, style = Stroke(w)) }
    drawRoundRect(color, at, size, r)
}

private val HEADLIGHT = Color(0xFFDFF1FF)
private val BEAMS = svgPath("M9 3L3 -13H13L14 2ZM27 3L33 -13H23L22 2Z")
private val CAR_BODY = svgPath("M18 2 Q29 2 29.5 10 V46 Q29.5 52 24 52 H12 Q6.5 52 6.5 46 V10 Q7 2 18 2 Z")
private val CAR_GLASS_FRONT = svgPath("M10 17 Q18 13 26 17 L24.5 22 Q18 20 11.5 22 Z")
private val CAR_GLASS_REAR = svgPath("M11.5 41 Q18 43 24.5 41 L25.5 45 Q18 47.5 10.5 45 Z")

/** Fill of [t] on [scale]'s thermometer, from its cold end (0) to its hot end (1). */
internal fun arcFraction(scale: ThermoScale, t: Int?): Float? =
    t?.let { ((it - scale.coldEnd).toFloat() / (scale.hotEnd - scale.coldEnd)).coerceIn(0f, 1f) }

/** A part's tile (owner, 2026-12-10): the value centred, white on grey, or all in the warning's colour. */
@Composable
internal fun TempTile(scale: ThermoScale, t: Int?, modifier: Modifier, side: Float = 0f, unit: String = "°C") {
    val p = LocalGr.current
    val warn = p.warnColor(scale, t)
    val tile = if (warn != null) Modifier.glowTile(warn) else Modifier.grTile()
    Box(modifier.then(tile).padding(horizontal = px(side)), contentAlignment = Alignment.Center) {
        TempValue(t, warn ?: p.textPrimary, unit)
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
