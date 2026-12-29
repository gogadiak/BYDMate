package com.bydmate.app.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.bydmate.app.ui.design.GrBody
import com.bydmate.app.ui.design.GrDashboard
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.px

/** The sketches' own size. */
private const val SKETCH_W = 84f
private const val SKETCH_H = 50f

/** A dashboard: a sketch of its layout over its name. */
@Composable
internal fun DashboardTile(dashboard: GrDashboard, on: Boolean, modifier: Modifier, onClick: () -> Unit) = GrTile(on, onClick, modifier) { ink ->
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(px(12))) {
        Canvas(Modifier.size(px(SKETCH_W), px(SKETCH_H))) { scale(size.width / SKETCH_W, size.height / SKETCH_H, Offset.Zero) { sketch(dashboard, ink) } }
        GrBody(dashboard.title, color = if (on) ink else LocalGr.current.textPrimary, maxLines = 1)
    }
}

private val PEAKS = path("M2 28L22 10L34 21L52 5L82 28")
private val SIDE_VIEW = path("M4 32V22L20 19L34 6H72Q76 6 77 10L80 32M29 32H56M4 32H9M76 32H80M10 32a9 9 0 1 1 18 0a9 9 0 1 1 -18 0M57 32a9 9 0 1 1 18 0a9 9 0 1 1 -18 0")

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

/** Filled places are cards, lines are what the layout is about. */
private fun DrawScope.sketch(dashboard: GrDashboard, ink: Color) {
    val line = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun cards(vararg xywh: Float) = xywh.toList().chunked(4).forEach { c -> drawRoundRect(ink.copy(alpha = 0.35f), Offset(c[0], c[1]), Size(c[2], c[3]), CornerRadius(4f)) }
    fun ring(x: Float, y: Float, r: Float) = drawArc(ink, 150f, 240f, false, Offset(x - r, y - r), Size(2 * r, 2 * r), style = line)
    when (dashboard) {
        GrDashboard.BASIC -> cards(0f, 0f, 24f, 16f, 0f, 20f, 24f, 30f, 28f, 0f, 28f, 28f, 28f, 32f, 28f, 18f, 60f, 0f, 24f, 24f, 60f, 28f, 24f, 22f)
        GrDashboard.CAR -> {
            cards(0f, 0f, 20f, 20f, 0f, 24f, 20f, 26f, 64f, 0f, 20f, 26f, 64f, 30f, 20f, 20f)
            drawRoundRect(ink, Offset(31f, 2f), Size(22f, 46f), CornerRadius(7f), style = line)
            drawLine(ink, Offset(33f, 17f), Offset(51f, 17f), 3f)
        }
        GrDashboard.PANO -> {
            drawPath(PEAKS, ink, style = line)
            cards(0f, 34f, 18f, 16f, 22f, 34f, 18f, 16f, 44f, 34f, 18f, 16f, 66f, 34f, 18f, 16f)
        }
        GrDashboard.ARC -> {
            cards(0f, 0f, 14f, 36f, 70f, 0f, 14f, 36f, 0f, 41f, 84f, 9f)
            ring(42f, 21f, 19f)
        }
        GrDashboard.DUO -> {
            ring(20f, 20f, 17f)
            ring(64f, 20f, 17f)
            cards(0f, 41f, 84f, 9f)
        }
        GrDashboard.LEO -> {
            drawPath(SIDE_VIEW, ink, style = line)
            cards(0f, 45f, 25f, 5f, 29f, 45f, 26f, 5f, 59f, 45f, 25f, 5f)
        }
    }
}
