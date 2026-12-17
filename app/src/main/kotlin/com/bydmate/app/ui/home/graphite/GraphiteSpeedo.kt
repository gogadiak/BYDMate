package com.bydmate.app.ui.home.graphite

import android.location.Location
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.bydmate.app.ui.home.common.px
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/* ---------------------------------------------------------------- Speedometer (owner, 2026-12-17) */

/** The arc is full at this speed (the Leopard 5's top speed). */
internal const val SPEEDO_MAX_KMH = 180

/** Below this a standing GPS only drifts: it reads 0. */
private const val CRAWL_KMH = 2

/** The GPS speed in km/h; null without a speed or a fresh fix. */
internal fun gpsKmh(loc: Location?, fresh: Boolean): Int? {
    if (loc == null || !fresh || !loc.hasSpeed()) return null
    val kmh = (loc.speed * MPS_TO_KMH).roundToInt()
    return if (kmh < CRAWL_KMH) 0 else kmh
}

/** How far the arc is filled for [kmh], 0..1. */
internal fun speedoFraction(kmh: Int?): Float = ((kmh ?: 0).toFloat() / SPEEDO_MAX_KMH).coerceIn(0f, 1f)

private const val MPS_TO_KMH = 3.6f

/** The speedometer's box, mockup px: as wide as the rose was, in the Location tab's left column. */
internal const val SPEEDO_W = 240f
internal const val SPEEDO_H = 196f

/** The arc: 240° open at the bottom, as a car's speedometer; [R] its radius, [STROKE] its width, mockup px. */
private const val SWEEP = 240f
private const val START = 150f
private const val R = 106f
private const val STROKE = 12f
private const val DOTS = 31
private const val DOT_D = 10f

/** The digits sit this far above the arc's centre, so «km/h» under them stays in the opening. */
private const val DIGITS_LIFT = 10f

/**
 * The GPS speed inside a 240° arc: the digits ([GrType.HERO], white as the altitude) and «km/h» under them in the arc's opening; the
 * arc fills green → yellow → red as the engine's rpm scale, as a bar or as dots after Settings › Appearance › Scales.
 */
@Composable
internal fun Speedometer(kmh: Int?, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val frac by animatedValue(speedoFraction(kmh), "speedo")
    val stops = listOf(0f to p.electric, 0.5f to Color(0xFFE6D84A), 1f to p.heat)
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / SPEEDO_W
            val c = Offset(size.width / 2, (STROKE / 2 + R) * k)
            if (p.dotMeters) {
                for (i in 0 until DOTS) {
                    val t = i / (DOTS - 1f)
                    val a = (START + SWEEP * t) * PI / 180
                    val at = Offset(c.x + R * k * cos(a).toFloat(), c.y + R * k * sin(a).toFloat())
                    drawCircle(if (frac > 0f && t <= frac) dotColor(stops, t) else p.track, DOT_D / 2 * k, at)
                }
            } else {
                val box = Size(2 * R * k, 2 * R * k)
                val tl = Offset(c.x - R * k, c.y - R * k)
                val line = Stroke(STROKE * k, cap = StrokeCap.Round)
                drawArc(p.track, START, SWEEP, false, tl, box, style = line)
                if (frac > 0f) {
                    // The sweep gradient starts at 3 o'clock: turned to the arc's start, its colours at 0°, 120° and 240°
                    // run along the 240° arc; green again at 360° keeps the round cap before the start green.
                    rotate(START, c) {
                        val brush = Brush.sweepGradient(stops.map { it.second } + stops.first().second, center = c)
                        drawArc(brush, 0f, SWEEP * frac, false, tl, box, style = line)
                    }
                }
            }
        }
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = px(STROKE / 2 + R - GrType.HERO / 2 - DIGITS_LIFT)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                kmh?.let { grInt(it, lang) } ?: "—", maxLines = 1, softWrap = false,
                style = grStyle(GrType.HERO, GrType.W_HERO, -3f, p.textPrimary),
                modifier = Modifier.cssLine(GrType.HERO),
            )
            Text(
                lang.words.kmh, maxLines = 1, softWrap = false,
                style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false),
                modifier = Modifier.cssLine(32f),
            )
        }
    }
}
