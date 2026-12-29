package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.LocalGr
import kotlinx.coroutines.delay

/* ---------------------------------------------------------------- what moves on a dashboard: the engine */

/** A step of the motion: a few redraws of one small layer a second, not every frame. */
private const val STEP_MS = 140L

/** The order an in-line four fires in. */
private val FIRING = intArrayOf(0, 2, 3, 1)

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

/** Under the Car's bonnet the engine's cover (the owner's own, DMO): grey, and while it runs its outline and emblem are lit and the bonnet with them. */
@Composable
internal fun Engine(running: Boolean) {
    val hot = LocalGr.current.fuel
    val cover = Modifier.at(487, 90, 325, 220)
    if (running) Canvas(Modifier.fillMaxSize()) {
        val u = size.width / SCENE_W
        val c = Offset(650 * u, 180 * u)
        drawCircle(Brush.radialGradient(listOf(hot.copy(alpha = 0.42f), Color.Transparent), c, 250 * u), 250 * u, c)
    }
    Image(painterResource(R.drawable.gr_engine), null, cover)
    if (running) Image(painterResource(R.drawable.gr_engine_lit), null, cover, colorFilter = ColorFilter.tint(hot))
}

/** Cylinder [i] of four, [r] in radius at [c]: [step] fires them in turn, bright, then cooling over the other three; null = the engine rests. */
internal fun DrawScope.cylinder(p: GrPalette, i: Int, step: Int?, c: Offset, r: Float) {
    val line = Stroke(r / 9)
    val rim = if (step != null) p.fuel else p.textTertiary.copy(alpha = 0.55f)
    drawCircle(rim, r, c, style = line)
    if (step == null) drawCircle(rim.copy(alpha = 0.3f), r * 0.64f, c, style = line)
    else drawCircle(lerp(lerp(p.fuel, Color.White, 0.6f), p.fuelDeep, (step - FIRING.indexOf(i)).mod(4) / 3f), r * 0.64f, c)
}
