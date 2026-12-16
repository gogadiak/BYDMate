package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.max
import kotlin.math.min

/*
 * The «Расход» chart as lines (owner, 2026-12-16, after Device Status+): on schemes with
 * [GrPalette.lineCharts] each series is a line through its buckets' centres with a fill fading to
 * the baseline, and a dot on the current bucket; the axes, labels and values stay the bars' ones.
 */

/** One series' line, its fill and the current bucket's dot, canvas px. */
internal class ChartLine(val stroke: Path, val fill: Path, val color: Color, val topY: Float, val baseY: Float, val dot: Offset?)

/**
 * The line through [xs] / [ys] (mockup px, ys up from nothing at [base]) scaled by [u]; smoothed,
 * never below the baseline. Null for fewer than two buckets with a value or no value at all.
 */
internal fun chartLine(xs: List<Float>, ys: List<Float>, base: Float, u: Float, color: Color, current: Int): ChartLine? {
    if (xs.size < 2 || ys.all { it >= base }) return null
    val pts = xs.indices.map { Offset(xs[it] * u, ys[it] * u) }
    val floor = base * u
    val stroke = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) {
            val p0 = pts[max(0, i - 2)]; val p1 = pts[i - 1]; val p2 = pts[i]; val p3 = pts[min(pts.size - 1, i + 1)]
            val c1 = Offset(p1.x + (p2.x - p0.x) / SMOOTH, min(floor, p1.y + (p2.y - p0.y) / SMOOTH))
            val c2 = Offset(p2.x - (p3.x - p1.x) / SMOOTH, min(floor, p2.y - (p3.y - p1.y) / SMOOTH))
            cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
        }
    }
    val fill = Path().apply {
        addPath(stroke)
        lineTo(pts.last().x, floor)
        lineTo(pts.first().x, floor)
        close()
    }
    return ChartLine(stroke, fill, color, pts.minOf { it.y }, floor, pts.getOrNull(current))
}

/** The lines revealed from the left up to [progress] of [x1]..[x2] (canvas px); [ring] edges the dots. */
internal fun DrawScope.drawChartLines(lines: List<ChartLine>, x1: Float, x2: Float, progress: Float, u: Float, ring: Color) {
    if (progress <= 0f) return
    val right = x1 + (x2 - x1) * progress.coerceIn(0f, 1f)
    clipRect(left = 0f, right = right) {
        for (l in lines) {
            drawPath(l.fill, Brush.verticalGradient(listOf(l.color.copy(alpha = FILL_ALPHA), l.color.copy(alpha = 0f)), l.topY, l.baseY))
            drawPath(l.stroke, l.color, style = Stroke(width = LINE_W * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    if (progress < 1f) return
    for (l in lines) {
        val d = l.dot ?: continue
        drawCircle(ring, radius = (DOT_R + RING_W) * u, center = d)
        drawCircle(l.color, radius = DOT_R * u, center = d)
    }
}

/** Catmull-Rom to Bézier: the larger, the straighter. */
private const val SMOOTH = 6f
private const val FILL_ALPHA = 0.32f
private const val LINE_W = 3f
private const val DOT_R = 7f
private const val RING_W = 3f
