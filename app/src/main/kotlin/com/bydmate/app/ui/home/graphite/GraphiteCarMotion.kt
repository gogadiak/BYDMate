package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.home.HomeData
import kotlinx.coroutines.delay

/* ---------------------------------------------------------------- what moves on a dashboard: the cylinders and the power */

/** A step of the motion: a few redraws of one small layer a second, not every frame. */
private const val STEP_MS = 140L

/** The dots' pitch along a flow; a step moves them a third of it. */
private const val PITCH = 18f

/** The order an in-line four fires in. */
private val FIRING = intArrayOf(0, 2, 3, 1)

/** Which way the battery's power runs: 1 to the motors, −1 back into the battery, 0 nowhere. */
internal fun HomeData.powerFlow(kw: Int?): Int = when {
    kw == null || kw == 0 -> 0
    chargingStatus == 2 || kw < 0 -> -1
    else -> 1
}

/** Counts [STEP_MS] steps while [on]; the frame clock stops it with the screen. */
@Composable
internal fun rememberSteps(on: Boolean): IntState {
    val step = remember { mutableIntStateOf(0) }
    LaunchedEffect(on) {
        while (on) {
            delay(STEP_MS)
            withFrameMillis { step.intValue++ }
        }
    }
    return step
}

/** The engine's cylinders, the fuel running to them and the battery's power along the other sill ([flow] as [powerFlow]). */
@Composable
internal fun Motion(running: Boolean, flow: Int, power: Color) {
    val p = LocalGr.current
    val step = rememberSteps(running || flow != 0)
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / SCENE_W
        val n = step.intValue
        if (running) {
            val c = Offset(650 * u, 256 * u)
            drawCircle(Brush.radialGradient(listOf(p.fuel.copy(alpha = 0.42f), Color.Transparent), c, 210 * u), 210 * u, c)
        }
        engine(p, u, n.takeIf { running })
        if (flow != 0) dots(power, POWER_WAY, u, n * flow)
        if (running) dots(p.fuel, FUEL_WAY, u, n)
    }
}

/** A flow's way: a broken line through [points], mockup px. */
internal class FlowWay(private val points: List<Offset>) {
    private val legs = points.zipWithNext { a, b -> (b - a).getDistance() }
    val length = legs.sum()

    /** The place [way] px from the start. */
    fun at(way: Float): Offset {
        var left = way
        legs.forEachIndexed { i, leg ->
            if (left <= leg) return lerp(points[i], points[i + 1], left / leg)
            left -= leg
        }
        return points.last()
    }
}

/** On the Car: the battery's power along the left sill, the fuel from the tank along the right one to the engine. */
private val POWER_WAY = FlowWay(listOf(Offset(403f, 855f), Offset(403f, 300f)))
private val FUEL_WAY = FlowWay(listOf(Offset(897f, 860f), Offset(897f, 160f), Offset(718f, 160f)))

/** Glowing dots every [PITCH] along [way], [n] steps on (back for a negative one); [u]: px of the screen in one of the mockup. */
internal fun DrawScope.dots(color: Color, way: FlowWay, u: Float, n: Int) {
    var at = n.mod(3) * PITCH / 3
    while (at <= way.length) {
        val c = way.at(at) * u
        drawCircle(color.copy(alpha = 0.22f), 9f * u, c)
        drawCircle(color, 4.5f * u, c)
        at += PITCH
    }
}

/** Four cylinders in a line, nose to cabin; [step] fires them in turn, null = the engine rests. */
private fun DrawScope.engine(p: GrPalette, u: Float, step: Int?) {
    val on = step != null
    val rim = if (on) p.fuel else p.textTertiary
    val box = Offset(590 * u, 111 * u)
    val r = CornerRadius(GR_TILE_R * u)
    drawRoundRect(lerp(p.cardBottom, rim, if (on) 0.2f else 0.04f), box, Size(120 * u, 288 * u), r)
    drawRoundRect(rim.copy(alpha = if (on) 0.7f else 0.2f), box, Size(120 * u, 288 * u), r, style = Stroke(2 * u))
    for (i in 0..3) cylinder(p, i, step, Offset(650 * u, (160 + i * 64) * u), 28 * u)
}

/** Cylinder [i] of four, [r] in radius at [c]: [step] fires them in turn, bright, then cooling over the other three; null = the engine rests. */
internal fun DrawScope.cylinder(p: GrPalette, i: Int, step: Int?, c: Offset, r: Float) {
    val line = Stroke(r / 9)
    val rim = if (step != null) p.fuel else p.textTertiary.copy(alpha = 0.55f)
    drawCircle(rim, r, c, style = line)
    if (step == null) drawCircle(rim.copy(alpha = 0.3f), r * 0.64f, c, style = line)
    else drawCircle(lerp(lerp(p.fuel, Color.White, 0.6f), p.fuelDeep, (step - FIRING.indexOf(i)).mod(4) / 3f), r * 0.64f, c)
}
