package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import com.bydmate.app.ui.design.GrPalette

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

/** −1 at the cold end (deep blue), 0 inside the comfortable band (green), +1 at the hot end (red). */
internal fun thermoTone(scale: ThermoScale, c: Int): Float = when {
    c < scale.comfLow -> -((scale.comfLow - c).toFloat() / (scale.comfLow - scale.coldEnd)).coerceIn(0f, 1f)
    c > scale.comfHigh -> ((c - scale.comfHigh).toFloat() / (scale.hotEnd - scale.comfHigh)).coerceIn(0f, 1f)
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

/** How hot the hottest of [parts] is past its comfortable band, 0 while none is; null when the car gives no temperature. Cold does not count. */
internal fun overheat(parts: List<Pair<ThermoScale, Int?>>): Float? = parts.mapNotNull { (scale, c) -> c?.let { thermoTone(scale, it).coerceAtLeast(0f) } }.maxOrNull()

/**
 * A part's colour when it asks for attention (owner, 2026-12-25: quiet while all is well): orange to red past its
 * comfortable band, blue for a battery below zero, which charges slowly; null while it is fine.
 */
internal fun GrPalette.warnColor(scale: ThermoScale, c: Int?): Color? {
    val tone = thermoTone(scale, c ?: return null)
    return when {
        tone > 0f -> androidx.compose.ui.graphics.lerp(fuel, heat, tone)
        scale == ThermoScale.BATTERY && c < 0 -> cold
        else -> null
    }
}

/** Outside at +3 °C and below the road may ice: the value turns blue. */
internal const val ICE_RISK_C = 3
