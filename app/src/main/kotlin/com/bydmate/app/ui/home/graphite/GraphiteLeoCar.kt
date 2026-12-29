package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- the car from the side (owner's picture, 2026-12-29) */

/** What the picture shows where: the battery between the axles, the tank over the rear one; mockup px of the LEO card. */
private val BATTERY = Rect(1014f, 432f, 1396f, 534f)
private val TANK = Rect(1667f, 288f, 1887f, 396f)
private const val CELLS = 10

/** The fuel to the engine, the engine's current to the front inverter, the battery's to the wheels. */
private val FUEL_LINE = FlowWay(listOf(Offset(1655f, 350f), Offset(858f, 350f)))
private val GENERATOR = FlowWay(listOf(Offset(852f, 372f), Offset(876f, 384f), Offset(932f, 384f), Offset(943f, 395f), Offset(943f, 430f)))
private val TO_FRONT = FlowWay(listOf(Offset(1058f, 538f), Offset(1050f, 553f), Offset(800f, 553f)))
private val TO_REAR = FlowWay(listOf(Offset(1352f, 538f), Offset(1360f, 553f), Offset(1592f, 553f)))

/**
 * The picture with what lives in it over the readings painted there: the engine glows while it runs, dots run where the
 * energy goes, the battery and the tank are as full as they are, the inverters and the motors in the hubs show their temperatures.
 */
@Composable
internal fun CarFromSide(s: GraphiteCardsState, power: PowerNow, running: Boolean) {
    Image(painterResource(R.drawable.gr_leo), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
    val p = LocalGr.current
    val d = s.data
    if (running) {
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / LEO_W
            val c = Offset(760f, 392f) * u
            drawCircle(Brush.radialGradient(listOf(p.fuel.copy(alpha = 0.45f), Color.Transparent), c, 210 * u), 210 * u, c)
        }
        Image(painterResource(R.drawable.gr_leo_engine), null, Modifier.offset(px(606), px(267.5f)).size(px(334), px(246)), contentScale = ContentScale.FillBounds)
    }
    // The charger's current does not come from the wheels.
    val flow = if (d.chargingStatus == 2) 0 else d.powerFlow(power.kw)
    val step = rememberSteps(running || flow != 0)
    val charge by animatedValue((d.socPercent ?: 0) / 100f, "leoCharge")
    val fuel by animatedValue((d.fuelPercent ?: 0) / 100f, "leoFuel")
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / LEO_W
        val n = step.intValue
        if (running) for (way in listOf(FUEL_LINE, GENERATOR)) dots(p.fuel, way, u, n)
        for (way in listOf(TO_FRONT, TO_REAR)) if (flow != 0) dots(power.color, way, u, n * flow)
        battery(p, u, charge)
        tank(p, u, fuel)
    }
    val t = s.power.temps
    val inverter = stringResource(R.string.home_gr_inverter)
    Part(inverter, ThermoScale.INVERTER, t?.inverterFront, Modifier.at(878, 438, 120, 98), size = GrType.VALUE)
    Part(inverter, ThermoScale.INVERTER, t?.inverterRear, Modifier.at(1410, 438, 120, 98), size = GrType.VALUE)
    HubTemp(t?.motorFront, 710)
    HubTemp(t?.motorRear, 1682)
}

/** A shape's soft light: two wider, fainter rims under its own. */
private fun DrawScope.frame(box: Rect, u: Float, r: Float, color: Color) {
    for ((w, a) in listOf(22f to 0.10f, 12f to 0.18f, 4f to 1f)) {
        drawRoundRect(color.copy(alpha = a), box.topLeft * u, box.size * u, CornerRadius(r * u), style = Stroke(w * u))
    }
}

private fun DrawScope.battery(p: GrPalette, u: Float, charge: Float) {
    drawRoundRect(lerp(p.bg, p.electric, 0.05f), BATTERY.topLeft * u, BATTERY.size * u, CornerRadius(20 * u))
    frame(BATTERY, u, 20f, p.electric)
    val lit = (charge * CELLS).roundToInt()
    val w = (BATTERY.width - 24 - (CELLS - 1) * 6) / CELLS
    val h = BATTERY.height - 24
    val top = (BATTERY.top + 12) * u
    val light = Brush.verticalGradient(listOf(lerp(p.electric, Color.White, 0.4f), p.electric, lerp(p.electric, Color.Black, 0.25f)), top, top + h * u)
    val off = SolidColor(lerp(p.bg, p.textPrimary, 0.12f))
    for (i in 0 until CELLS) drawRoundRect(if (i < lit) light else off, Offset((BATTERY.left + 12 + i * (w + 6)) * u, top), Size(w * u, h * u), CornerRadius(6 * u))
}

private fun DrawScope.tank(p: GrPalette, u: Float, level: Float) {
    drawRoundRect(lerp(p.bg, p.fuel, 0.06f), TANK.topLeft * u, TANK.size * u, CornerRadius(24 * u))
    frame(TANK, u, 24f, p.fuel)
    if (level <= 0f) return
    val inner = TANK.deflate(8f)
    val top = inner.bottom - inner.height * level
    // Waves, unless there is no room for them.
    val wave = if (level < 0.95f && level > 0.05f) 7f else 0f
    val half = inner.width / 2
    val fuel = Path().apply {
        moveTo(inner.left * u, top * u)
        relativeQuadraticTo(half / 2 * u, -2 * wave * u, half * u, 0f)
        relativeQuadraticTo(half / 2 * u, 2 * wave * u, half * u, 0f)
        lineTo(inner.right * u, inner.bottom * u)
        lineTo(inner.left * u, inner.bottom * u)
        close()
    }
    val walls = Path().apply { addRoundRect(RoundRect(inner.left * u, inner.top * u, inner.right * u, inner.bottom * u, CornerRadius(16 * u))) }
    val light = Brush.verticalGradient(listOf(lerp(p.fuel, Color.White, 0.35f), p.fuel), top * u, inner.bottom * u)
    clipPath(walls) { drawPath(fuel, light) }
}

/** A motor's temperature in the hub of its wheel, centred on [x]. */
@Composable
private fun HubTemp(t: Int?, x: Int) {
    val p = LocalGr.current
    val warn = p.warnColor(ThermoScale.MOTOR, t)
    val rim = warn ?: p.electric
    Box(Modifier.at(x - 66, 496, 132, 132).background(rim.copy(alpha = 0.22f), CircleShape).padding(px(5)).background(lerp(p.bg, p.textPrimary, 0.03f), CircleShape).border(px(5), rim, CircleShape), Alignment.Center) {
        FitText(grDeg(t, LocalGrLang.current), grStyle(GrType.VALUE, GrType.W_VALUE, color = warn ?: p.textPrimary), GrType.VALUE, 30f, Modifier.padding(horizontal = px(12)), lineBox = true)
    }
}
