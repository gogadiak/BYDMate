package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.bydmate.app.ui.home.common.px

/**
 * A scale as two rows of dots (owner, 2026-12-16, after Device Status+): the columns up to [frac]
 * lit in the colour of [stops] at their place, the rest in the track colour. As tall as the bar it
 * replaces ([DOT_METER_H]), the dots spread from edge to edge.
 */
@Composable
internal fun DotMeter(frac: Float, stops: List<Pair<Float, Color>>, modifier: Modifier = Modifier) {
    val p = LocalGr.current
    Canvas(modifier.fillMaxWidth().height(px(DOT_METER_H))) {
        val u = size.height / DOT_METER_H
        val d = DOT * u
        val cols = ((size.width + GAP * u) / ((DOT + GAP) * u)).toInt().coerceAtLeast(2)
        val step = (size.width - d) / (cols - 1)
        val lit = (frac.coerceIn(0f, 1f) * cols).toInt()
        for (c in 0 until cols) {
            val color = if (c < lit) dotColor(stops, c / (cols - 1f)) else p.track
            val x = d / 2 + c * step
            drawCircle(color, d / 2, Offset(x, d / 2))
            drawCircle(color, d / 2, Offset(x, size.height - d / 2))
        }
    }
}

/** The colour of [stops] at [t] (0..1). */
private fun dotColor(stops: List<Pair<Float, Color>>, t: Float): Color {
    for (i in 0 until stops.size - 1) {
        val (a, ca) = stops[i]
        val (b, cb) = stops[i + 1]
        if (t <= b) return lerp(ca, cb, ((t - a) / (b - a)).coerceIn(0f, 1f))
    }
    return stops.last().second
}

/** Two rows of [DOT] with [GAP] between them: 14 mockup px, the bar's 12 and a little air. */
private const val DOT = 6f
private const val GAP = 3f
private const val DOT_METER_H = 2 * DOT + 2f
