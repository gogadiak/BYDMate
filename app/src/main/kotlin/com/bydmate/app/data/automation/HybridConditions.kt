package com.bydmate.app.data.automation

/**
 * Conditions for the hybrid (bolatbekb 5.1.1.x, adapted): «Режим EV/HEV» from the car's work mode, «Температура
 * ОЖ» from the Leopard 5's coolant reader, «Стоим (P), мин» from [ParkedClock].
 */
internal object HybridConditions {
    const val EV_HEV = "EvHev"
    const val COOLANT = "Coolant"
    const val PARKED_MIN = "ParkedMin"
    val PARAMS = setOf(EV_HEV, COOLANT, PARKED_MIN)

    const val EV = 1.0
    const val HEV = 2.0

    /** The work mode (0 stop, 1 EV, 2 forced EV, 3 HEV) as the condition's code: HEV only with the engine working. */
    fun evHev(workMode: Int?): Double? = when (workMode) {
        null -> null
        WORK_MODE_HEV -> HEV
        else -> EV
    }

    private const val WORK_MODE_HEV = 3
}

/**
 * Minutes the car has stood in P at a standstill. The engine fires a rule when its conditions turn true and does
 * not look again during a cooldown, so «DRL off after 10 minutes parked» needs this counter, not an event.
 */
internal class ParkedClock {
    private var sinceMs: Long? = null

    /** 0 when not parked; null (and a restart) when the gear or the speed is unknown. */
    @Synchronized
    fun minutes(gear: Int?, speed: Int?, nowMs: Long): Double? {
        if (gear == null || speed == null) {
            sinceMs = null
            return null
        }
        if (gear != GEAR_P || speed != 0) {
            sinceMs = null
            return 0.0
        }
        val start = sinceMs ?: nowMs.also { sinceMs = it }
        return (nowMs - start).coerceAtLeast(0L) / MS_PER_MIN
    }

    private companion object {
        const val GEAR_P = 1
        const val MS_PER_MIN = 60_000.0
    }
}
