package com.bydmate.app.data.nativestack

import java.util.concurrent.atomic.AtomicBoolean

/**
 * DM 4.0/5.0 hybrids (DM-i, DM-p, DMO) read -40 or garbage from the EV motor/inverter fids while the `_DM40_464`
 * fids carry the live temperatures (AndyShaman 5.1.0, #536). The four are taken as one family: once a DM40 reading
 * is live the family stays DM40 for the process, so a one-tick read gap shows a dash and an EV push cannot put the
 * garbage back between polls.
 */
object HybridMotorTemps {

    /** The snapshot's four fields; each DM40 twin is the same name plus `Dm40`. */
    val EV_FIELDS = listOf("motorTempFront", "motorTempRear", "inverterTempFront", "inverterTempRear")

    private val latched = AtomicBoolean(false)

    /** True once a remembered hybrid poll read a live DM40 temperature. */
    val dm40: Boolean get() = latched.get()

    /**
     * The four temperatures, keyed by [EV_FIELDS]. A car without DM40 fids in [decoded] (an EV) keeps its own; a
     * hybrid takes the DM40 family when one of it reads live, or once [dm40]. A shadow read ([remember] false)
     * compares without latching.
     */
    fun pick(decoded: Map<String, Any?>, remember: Boolean): Map<String, Int?> {
        val dm40 = EV_FIELDS.associateWith { guarded(decoded, it + "Dm40", it) }
        val hybrid = EV_FIELDS.any { it + "Dm40" in decoded }
        val live = hybrid && dm40.values.any { it != null }
        if (live && remember) latched.set(true)
        return if (live || (hybrid && latched.get())) dm40 else EV_FIELDS.associateWith { guarded(decoded, it, it) }
    }

    fun reset() = latched.set(false)

    private fun guarded(decoded: Map<String, Any?>, key: String, field: String): Int? =
        (decoded[key] as? Int)?.let { FieldGuards.int(field, it) }
}
