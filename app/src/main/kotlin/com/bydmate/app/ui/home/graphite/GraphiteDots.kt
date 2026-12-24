package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px

/*
 * Scales as rows of dots (owner, 2026-12-16, after Device Status+), chosen in Settings › Appearance
 * (GrScales.DOTS) for every scheme. Each dot meter is as tall as the bar it stands in for, and its
 * dots spread from edge to edge; a column is lit in the colour [colorAt] gives for its place
 * (0..1 along the scale), or null for the track colour.
 */

/** [rows] rows of dots in a strip [heightPx] mockup px tall; [colorAt] null = unlit. */
@Composable
internal fun DotMeter(heightPx: Float, rows: Int, modifier: Modifier = Modifier, colorAt: (Float) -> Color?) {
    val p = LocalGr.current
    Canvas(modifier.fillMaxWidth().height(px(heightPx))) {
        val u = size.height / heightPx
        val d = (heightPx - (rows - 1) * ROW_GAP) / rows * u
        val cols = ((size.width + COL_GAP * u) / (d + COL_GAP * u)).toInt().coerceAtLeast(2)
        val step = (size.width - d) / (cols - 1)
        for (c in 0 until cols) {
            val color = colorAt(c / (cols - 1f)) ?: p.track
            val x = d / 2 + c * step
            for (r in 0 until rows) drawCircle(color, d / 2, Offset(x, d / 2 + r * (d + ROW_GAP * u)))
        }
    }
}

/** A dot meter filled up to [frac], each lit column in the colour of [stops] at its place. */
@Composable
internal fun DotMeter(frac: Float, stops: List<Pair<Float, Color>>, heightPx: Float, rows: Int, modifier: Modifier = Modifier) {
    val f = frac.coerceIn(0f, 1f)
    DotMeter(heightPx, rows, modifier) { t -> if (f > 0f && t <= f) dotColor(stops, t) else null }
}

/** The colour of [stops] at [t] (0..1). */
internal fun dotColor(stops: List<Pair<Float, Color>>, t: Float): Color {
    for (i in 0 until stops.size - 1) {
        val (a, ca) = stops[i]
        val (b, cb) = stops[i + 1]
        if (t <= b) return lerp(ca, cb, ((t - a) / (b - a)).coerceIn(0f, 1f))
    }
    return stops.last().second
}

/** The engine's rpm: two rows of 8 px dots, 18 px (the bar was 12). */
internal const val RPM_DOTS_H = 18f

private const val ROW_GAP = 2f
private const val COL_GAP = 3f
