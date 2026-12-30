package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntRect
import com.bydmate.app.R
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- the car and its parts (owner's picture, 2026-12-29) */

/** The Leopard 5 on the card's own background, a callout with a line to each part: mockup px of the LEO card. */
@Composable
internal fun CarWithCallouts(s: GraphiteCardsState) {
    Image(painterResource(R.drawable.gr_leo), null, Modifier.at(540, 36, 1410, 680))
    val t = s.power.temps
    val names = listOf(R.string.home_gr_front_inverter, R.string.home_gr_front_motor, R.string.home_gr_rear_inverter, R.string.home_gr_rear_motor).map { stringResource(it) }
    PartCallout(stringResource(R.string.home_gr_coolant), ThermoScale.COOLANT, s.power.coolantC, IntRect(560, 106, 748, 206), way(748, 156, 778, 156, 867, 277))
    PartCallout(names[0], ThermoScale.INVERTER, t?.inverterFront, IntRect(292, 328, 504, 428), way(504, 378, 570, 378))
    PartCallout(names[1], ThermoScale.MOTOR, t?.motorFront, IntRect(330, 560, 520, 660), way(520, 610, 566, 610, 622, 566))
    PartCallout(names[2], ThermoScale.INVERTER, t?.inverterRear, IntRect(1956, 306, 2162, 406), way(1956, 356, 1812, 356))
    PartCallout(names[3], ThermoScale.MOTOR, t?.motorRear, IntRect(1956, 500, 2162, 600), way(1956, 550, 1936, 550, 1900, 456))
    AltitudeCallout()
    s.tank(LocalGrLang.current.words.litre)?.let { FuelCallout(it) }
    BatteryCallout(s.battery(), s.data.batteryTemp)
}

private fun way(vararg xy: Int): List<Offset> = xy.toList().chunked(2) { (x, y) -> Offset(x.toFloat(), y.toFloat()) }

/** A callout in [box], no plate behind it, and its calm line along [way] to the part, in [color]; its text stands at the line's end. */
@Composable
private fun Callout(box: IntRect, way: List<Offset>, color: Color, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.at(box.left, box.top, box.width, box.height).drawBehind {
        val u = size.width / box.width
        translate(-box.left * u, -box.top * u) {
            scale(u, u, Offset.Zero) {
                val line = Path().apply { way.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
                drawPath(line, color.copy(alpha = 0.45f), style = Stroke(2f, join = StrokeJoin.Round))
                drawCircle(color.copy(alpha = 0.7f), 5f, way.last())
            }
        }
    }.padding(horizontal = px(14)),
    Arrangement.spacedBy(px(2), Alignment.CenterVertically),
    if (way.first().x == box.right.toFloat()) Alignment.End else Alignment.Start,
    content,
)

/** A part's temperature; past its comfortable band the figure and the line turn with it. */
@Composable
private fun PartCallout(name: String, scale: ThermoScale, t: Int?, box: IntRect, way: List<Offset>) {
    val p = LocalGr.current
    val warn = p.warnColor(scale, t)
    Callout(box, way, warn ?: p.electric) {
        CalloutName(name)
        CalloutFigure(grDeg(t, LocalGrLang.current), warn ?: p.textPrimary)
    }
}

@Composable
private fun CalloutName(name: String) = FitText(name, grStyle(GrType.CAPTION, GrType.W_CHIP, color = LocalGr.current.textSecondary, tnum = false), GrType.CAPTION, 18f, Modifier)

@Composable
private fun CalloutFigure(text: String, color: Color) =
    Measure(text, "", color, size = GrType.VALUE, light = if (color == LocalGr.current.textPrimary) Color.Transparent else color)

/** The altitude: no line, the car is there as a whole. */
@Composable
private fun AltitudeCallout() = Row(Modifier.at(800, 40, 256, 60), Arrangement.spacedBy(px(10)), Alignment.CenterVertically) {
    GrIcon(R.drawable.gr_ic_mountain, 32f, GrTint.ALTITUDE)
    CalloutFigure(rememberPlace().altitude, LocalGr.current.textPrimary)
    Caption(stringResource(R.string.home_gr_geo_m), Modifier.padding(top = px(12)), LocalGr.current.textSecondary)
}

@Composable
private fun FuelCallout(tank: Store) = Callout(IntRect(1950, 86, 2170, 226), way(1950, 156, 1924, 156, 1812, 289), tank.color) {
    Row(horizontalArrangement = Arrangement.spacedBy(px(14)), verticalAlignment = Alignment.CenterVertically) {
        GrIcon(tank.icon, 42f, tank.color)
        Column {
            CalloutName(tank.name)
            CalloutFigure(tank.text, tank.color)
            tank.left?.let { Caption(it, color = LocalGr.current.textPrimary) }
        }
    }
}

/** The battery between the axles: its charge as cells, then the percent, the kWh and its temperature. */
@Composable
private fun BatteryCallout(battery: Store, t: Int?) = Callout(IntRect(1222, 590, 1634, 704), way(1502, 590, 1502, 524), battery.color) {
    val p = LocalGr.current
    val full by animatedValue(battery.share, "leoBattery")
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        CalloutName(battery.name)
        Canvas(Modifier.size(px(226), px(36))) { scale(size.height / 36, size.height / 36, Offset.Zero) { cells(full, battery.color, p) } }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(px(20))) {
        CalloutFigure(battery.text, battery.color)
        Spacer(Modifier.weight(1f))
        val small = grStyle(GrType.TILE, GrType.W_VALUE, color = p.textPrimary)
        battery.left?.let { OneLine(it, small, Modifier.align(Alignment.CenterVertically)) }
        OneLine(grDeg(t, LocalGrLang.current), small.copy(color = p.warnColor(ThermoScale.BATTERY, t) ?: p.textPrimary), Modifier.align(Alignment.CenterVertically))
    }
}

private const val CELLS = 10

private fun DrawScope.cells(full: Float, color: Color, p: GrPalette) {
    halo(2.5f, 12f) { w, a -> drawRoundRect(color.copy(alpha = a), Offset(1.25f, 1.25f), Size(213f, 33.5f), CornerRadius(8f), Stroke(w)) }
    drawRoundRect(p.metal(0.01f), Offset(2.5f, 2.5f), Size(210.5f, 31f), CornerRadius(7f))
    drawRoundRect(color, Offset(218f, 11f), Size(5f, 14f), CornerRadius(2f))
    val on = (full * CELLS).roundToInt()
    for (i in 0 until CELLS) drawRoundRect(if (i < on) color else p.textPrimary.copy(alpha = 0.1f), Offset(7 + i * 20.2f, 7f), Size(16f, 22f), CornerRadius(3f))
}
