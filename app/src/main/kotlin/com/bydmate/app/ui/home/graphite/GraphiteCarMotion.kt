package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px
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

/** Under the Car's bonnet the engine, the fuel running to it and the battery's power along the other sill ([flow] as [powerFlow]). */
@Composable
internal fun Motion(running: Boolean, flow: Int, power: Color) {
    val p = LocalGr.current
    val step = rememberSteps(running || flow != 0)
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / SCENE_W
        val n = step.intValue
        if (running) {
            val c = Offset(650 * u, 200 * u)
            drawCircle(Brush.radialGradient(listOf(p.fuel.copy(alpha = 0.5f), Color.Transparent), c, 250 * u), 250 * u, c)
        }
        if (flow != 0) dots(power, POWER_WAY, u, n * flow)
        if (running) dots(p.fuel, FUEL_WAY, u, n)
    }
    val plate = RoundedCornerShape(px(GR_TILE_R))
    val rim = if (running) p.fuel.copy(alpha = 0.7f) else p.textPrimary.copy(alpha = 0.16f)
    Box(Modifier.at(500, 108, 300, 184).background(lerp(p.bg, p.fuel, if (running) 0.07f else 0f), plate).border(px(2), rim, plate), Alignment.Center) {
        Image(painterResource(R.drawable.gr_engine), null, Modifier.size(px(ENGINE.width), px(ENGINE.height)), contentScale = ContentScale.FillBounds, colorFilter = if (running) null else AT_REST)
    }
    if (running) Canvas(Modifier.fillMaxSize()) { fire(p, step.intValue, HEADS, 17f, size.width / SCENE_W) }
}

/** The engine's picture on its plate, and the heads of its cylinders on it. */
private val ENGINE = Rect(530f, 114f, 769f, 286f)
private val HEADS = listOf(0.188f, 0.3f, 0.4075f, 0.525f).map { Offset(ENGINE.left + ENGINE.width * it, ENGINE.top + ENGINE.height * 0.427f) }

/** Grey and dim. */
private val AT_REST = ColorFilter.colorMatrix(ColorMatrix(FloatArray(20) { i -> if (i == 18) 1f else if (i < 15) floatArrayOf(0.19f, 0.36f, 0.07f, 0f, 0f)[i % 5] else 0f }))

/** The fire of a four in a line on its picture: [step] lights its [heads], nose to gearbox, in turn, each cools over the other three. */
internal fun DrawScope.fire(p: GrPalette, step: Int, heads: List<Offset>, r: Float, u: Float) = heads.forEachIndexed { i, head ->
    val heat = floatArrayOf(0.9f, 0.4f, 0.12f, 0f)[(step - FIRING.indexOf(i)).mod(4)]
    val light = Brush.radialGradient(0f to lerp(p.fuel, Color.White, 0.75f).copy(alpha = heat), 0.5f to p.fuel.copy(alpha = heat * 0.6f), 1f to Color.Transparent, center = head * u, radius = r * u)
    drawCircle(light, r * u, head * u, blendMode = BlendMode.Plus)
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
private val FUEL_WAY = FlowWay(listOf(Offset(897f, 860f), Offset(897f, 200f), Offset(808f, 200f)))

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

/** Cylinder [i] of four, [r] in radius at [c]: [step] fires them in turn, bright, then cooling over the other three; null = the engine rests. */
internal fun DrawScope.cylinder(p: GrPalette, i: Int, step: Int?, c: Offset, r: Float) {
    val line = Stroke(r / 9)
    val rim = if (step != null) p.fuel else p.textTertiary.copy(alpha = 0.55f)
    drawCircle(rim, r, c, style = line)
    if (step == null) drawCircle(rim.copy(alpha = 0.3f), r * 0.64f, c, style = line)
    else drawCircle(lerp(lerp(p.fuel, Color.White, 0.6f), p.fuelDeep, (step - FIRING.indexOf(i)).mod(4) / 3f), r * 0.64f, c)
}
