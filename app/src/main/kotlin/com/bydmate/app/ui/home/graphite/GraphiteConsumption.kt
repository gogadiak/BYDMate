package com.bydmate.app.ui.home.graphite

/**
 * Consumption shown in the gaps of the range card's dials (owner, 2026-11-30).
 *
 * Electric: instantaneous, battery power over speed. Fuel: the car has no fuel-flow reading, only a
 * lifetime fuel counter in 0.1 L steps, so it is the average over the last [FUEL_WINDOW_KM] km driven
 * on the engine (10 km keeps the 0.1 L step at 1 L/100 km).
 */

/** Below this speed kWh/100 km is meaningless (it runs to infinity at a standstill). */
internal const val INSTANT_MIN_KMH = 5

/** kWh/100 km now: battery kW / km/h × 100; negative while regenerating; null when standing or unknown. */
internal fun instantKwhPer100(batteryKw: Double?, speedKmh: Int?): Double? {
    if (batteryKw == null || speedKmh == null || speedKmh < INSTANT_MIN_KMH) return null
    return batteryKw / speedKmh * 100.0
}

internal const val FUEL_WINDOW_KM = 10
/** Fewer engine km than this in the window: no number yet. */
internal const val FUEL_MIN_KM = 3

/**
 * Recent L/100 km on the engine, from the car's lifetime counters ([HomeData.engineKm], [HomeData.fuelTotalL]).
 * Keeps one sample per engine km for the window; process-wide so leaving the home keeps it.
 */
internal object FuelWindow {
    private val samples = ArrayDeque<Pair<Int, Double>>()

    @Synchronized
    fun update(engineKm: Int?, fuelL: Double?) {
        if (engineKm == null || fuelL == null) return
        val last = samples.lastOrNull()
        // A counter that went back (another car, a reset) starts the window over.
        if (last != null && (engineKm < last.first || fuelL < last.second)) samples.clear()
        if (samples.isEmpty() || engineKm > samples.last().first) samples.addLast(engineKm to fuelL)
        while (samples.size > 1 && samples.last().first - samples[1].first >= FUEL_WINDOW_KM) samples.removeFirst()
    }

    /** L/100 km over the window, or null with fewer than [FUEL_MIN_KM] engine km in it. */
    @Synchronized
    fun lPer100(): Double? {
        val first = samples.firstOrNull() ?: return null
        val last = samples.last()
        val km = last.first - first.first
        if (km < FUEL_MIN_KM) return null
        return (last.second - first.second) / km * 100.0
    }

    @Synchronized
    fun clear() = samples.clear()
}

/** One decimal in the app's number style, or a dash. */
internal fun grDec1(v: Double?, lang: GrLang): String = v?.let { grDec(it, 1, lang) } ?: "—"
