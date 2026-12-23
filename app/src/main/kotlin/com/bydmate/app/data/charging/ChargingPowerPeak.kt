package com.bydmate.app.data.charging

/**
 * The peak charging power of a session, for telling AC from DC at the gun's disconnect. Power is negative while energy
 * flows into the battery, but so is recuperation: only a sample with the gun in counts (AndyShaman 5.2.0).
 * The poll loop adds samples while the disconnect's coroutine takes the peak.
 */
class ChargingPowerPeak {
    private var peakKw = 0.0

    @Synchronized
    fun onSample(powerKw: Double?, chargeGunState: Int?) {
        if (powerKw == null || (chargeGunState ?: 0) < GUN_PLUGGED) return
        peakKw = maxOf(peakKw, -powerKw)
    }

    /** The peak since the last call, kW, or null when nothing charged; clears it. */
    @Synchronized
    fun takePeakKw(): Double? = peakKw.takeIf { it > 0.0 }.also { peakKw = 0.0 }

    private companion object {
        /** 2 AC, 3 DC, 4 both, 5 VTOL; below it no gun. */
        const val GUN_PLUGGED = 2
    }
}
