package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import com.bydmate.app.ui.home.common.px
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/* ---------------------------------------------------------------- temperature grades (owner, 2026-12-01) */

/** How a temperature reads: too cold, normal, raised, critical. */
internal enum class ThermalLevel { COLD, OK, WARN, CRIT }

/**
 * The owner's ranges, °C: [warn] and above is raised, [crit] and above critical, below [cold] (when
 * there is one) too cold. A full ring is [crit]: the fill shows how close a part is to the red.
 */
internal enum class ThermalKind(val cold: Int?, val warn: Int, val crit: Int) {
    BATTERY(cold = 0, warn = 45, crit = 60),
    MOTOR(cold = null, warn = 100, crit = 140),
    INVERTER(cold = null, warn = 70, crit = 90),
    COOLANT(cold = 70, warn = 105, crit = 115),
}

/** The grade of [t] for [kind]; null when the car does not report it. */
internal fun thermalLevel(kind: ThermalKind, t: Int?): ThermalLevel? = when {
    t == null -> null
    t >= kind.crit -> ThermalLevel.CRIT
    t >= kind.warn -> ThermalLevel.WARN
    kind.cold != null && t < kind.cold -> ThermalLevel.COLD
    else -> ThermalLevel.OK
}

/** Ring fill of [t]: 0 at 0 °C (and below), 1 at the critical line. */
internal fun thermalFraction(kind: ThermalKind, t: Int?): Float? =
    t?.let { (it.toFloat() / kind.crit).coerceIn(0f, 1f) }

/* ---------------------------------------------------------------- thermometer (owner, 2026-12-07; bolatbekb b0c8951e0) */

/**
 * A reading as a thermometer: cold is blue, its comfortable band green, then amber and red as it nears
 * its hot end. Each kind has its own band (battery after the BYD Blade LFP optimum 15–35 °C; the parts
 * green from warm-up to the owner's raised line), so a cold pack in winter reads blue, not alarm.
 */
internal enum class ThermoScale(val coldEnd: Int, val comfLow: Int, val comfHigh: Int, val hotEnd: Int) {
    OUTSIDE(coldEnd = -15, comfLow = 12, comfHigh = 24, hotEnd = 40),
    CABIN(coldEnd = 2, comfLow = 18, comfHigh = 25, hotEnd = 36),
    BATTERY(coldEnd = -10, comfLow = 15, comfHigh = 35, hotEnd = 55),
    MOTOR(coldEnd = -20, comfLow = 20, comfHigh = 100, hotEnd = 140),
    INVERTER(coldEnd = -20, comfLow = 20, comfHigh = 70, hotEnd = 90),
    COOLANT(coldEnd = 0, comfLow = 70, comfHigh = 105, hotEnd = 115),
}

/** The scale of a part's [ThermalKind]. */
internal val ThermalKind.thermo: ThermoScale
    get() = when (this) {
        ThermalKind.BATTERY -> ThermoScale.BATTERY
        ThermalKind.MOTOR -> ThermoScale.MOTOR
        ThermalKind.INVERTER -> ThermoScale.INVERTER
        ThermalKind.COOLANT -> ThermoScale.COOLANT
    }

/** −1 at the cold end (deep blue), 0 inside the comfortable band (green), +1 at the hot end (red). */
internal fun thermoTone(scale: ThermoScale, c: Int): Float = when {
    c <= scale.comfLow -> -((scale.comfLow - c).toFloat() / (scale.comfLow - scale.coldEnd)).coerceIn(0f, 1f)
    c >= scale.comfHigh -> ((c - scale.comfHigh).toFloat() / (scale.hotEnd - scale.comfHigh)).coerceIn(0f, 1f)
    else -> 0f
}

/** The thermometer colour of [c] in the active scheme: coldDeep → cold → electric → fuel → heat; grey unknown. */
internal fun GrPalette.thermoColor(scale: ThermoScale, c: Int?): Color {
    val tone = c?.let { thermoTone(scale, it) } ?: return textTertiary
    val stops = listOf(-1f to coldDeep, -0.5f to cold, 0f to electric, 0.5f to fuel, 1f to heat)
    for (i in 0 until stops.size - 1) {
        val (lo, loColor) = stops[i]
        val (hi, hiColor) = stops[i + 1]
        if (tone <= hi) return androidx.compose.ui.graphics.lerp(loColor, hiColor, ((tone - lo) / (hi - lo)).coerceIn(0f, 1f))
    }
    return heat
}

/** Outside at +3 °C and below the road may ice: the value turns blue. */
internal const val ICE_RISK_C = 3

/**
 * The range card's ring, for temperatures: arc r 62 / stroke [stroke] from -135° to +135° in a 150
 * viewBox, the glow under the fill, [ticks] r 44–49 and a hub when asked; [content] sits in the middle.
 */
@Composable
internal fun ThermoRing(
    fraction: Float?,
    color: Color,
    side: Float,
    modifier: Modifier = Modifier,
    stroke: Float = 9f,
    ticks: Boolean = false,
    hub: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val p = LocalGr.current
    val frac by animatedValue(fraction, "thermo")
    Box(modifier.size(px(side)), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(px(side)).graphicsLayer().drawWithCache {
                val k = size.width / 150f
                val c = Offset(75f * k, 75f * k)
                val r = 62f * k
                val sw = stroke * k
                val tl = Offset(c.x - r, c.y - r)
                val arcSize = Size(2 * r, 2 * r)
                val glow = blurPaint(color.copy(alpha = 0.5f), 5f * px(1).toPx()).apply {
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = sw
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }
                val oval = android.graphics.RectF(tl.x, tl.y, tl.x + 2 * r, tl.y + 2 * r)
                val arcStroke = Stroke(sw, cap = StrokeCap.Round)
                val tick = p.textPrimary.copy(alpha = 0.18f)
                val tickLines = if (!ticks) emptyList() else List(21) { i ->
                    val a = (135.0 + 270.0 * i / 20) * PI / 180
                    val ca = cos(a).toFloat()
                    val sa = sin(a).toFloat()
                    Offset(c.x + 44f * k * ca, c.y + 44f * k * sa) to Offset(c.x + 49f * k * ca, c.y + 49f * k * sa)
                }
                val hubEdge = p.textPrimary.copy(alpha = 0.06f)
                onDrawBehind {
                    drawArc(p.track, 135f, 270f, false, tl, arcSize, style = arcStroke)
                    val f = frac
                    if (fraction != null && f > 0f) {
                        // a value just above 0 °C still shows a dot, not an empty ring
                        val sweep = (270f * f).coerceAtLeast(4f)
                        drawIntoCanvas { it.nativeCanvas.drawArc(oval, 135f, sweep, false, glow) }
                        drawArc(color, 135f, sweep, false, tl, arcSize, style = arcStroke)
                    }
                    for ((from, to) in tickLines) drawLine(tick, from, to, strokeWidth = 1.2f * k)
                    if (hub) {
                        drawCircle(p.inset, 30f * k, c)
                        drawCircle(hubEdge, 30f * k, c, style = Stroke(k))
                    }
                }
            },
        )
        content()
    }
}

/** Width of the fill of a bar [width] wide: nothing for an unknown value, else the clamped [fraction] of it. */
internal fun tempFillWidth(width: Float, fraction: Float?): Float =
    if (fraction == null) 0f else width * fraction.coerceIn(0f, 1f)
