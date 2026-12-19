package com.bydmate.app.data.nativestack

import com.bydmate.app.data.push.FidPushApplier
import com.bydmate.app.data.remote.diParsData
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * DM 4.0/5.0 hybrids (DM-i, DM-p, DMO) read -40 or garbage from the EV motor/inverter fids — the hybrid dump of
 * 2026-10-04 has mF=-40 iF=-40 iR=202 — while the `_DM40_464` fids carry the live temperatures (AndyShaman 5.1.0, #536).
 */
class HybridMotorTempsTest {

    @After fun reset() = HybridMotorTemps.reset()

    private val evGarbage = mapOf<String, Any?>(
        "motorTempFront" to -40, "motorTempRear" to 12, "inverterTempFront" to -40, "inverterTempRear" to 202,
    )

    @Test
    fun `a hybrid with a live DM40 reading takes all four from the DM40 family`() {
        val decoded = evGarbage + mapOf("motorTempFrontDm40" to 41, "motorTempRearDm40" to 38,
            "inverterTempFrontDm40" to 36, "inverterTempRearDm40" to null)

        assertEquals(
            mapOf("motorTempFront" to 41, "motorTempRear" to 38, "inverterTempFront" to 36, "inverterTempRear" to null),
            HybridMotorTemps.pick(decoded, remember = true),
        )
    }

    @Test
    fun `once DM40 was live a tick it cannot read shows dashes, not the EV garbage`() {
        HybridMotorTemps.pick(evGarbage + ("motorTempFrontDm40" to 41), remember = true)

        val next = HybridMotorTemps.pick(evGarbage + ("motorTempFrontDm40" to null), remember = true)

        assertEquals(listOf(null, null, null, null), next.values.toList())
    }

    @Test
    fun `an EV car has no DM40 fids and keeps its own, guarded`() {
        val ev = mapOf<String, Any?>("motorTempFront" to 45, "motorTempRear" to -40, "inverterTempFront" to 40, "inverterTempRear" to 39)

        assertEquals(
            mapOf("motorTempFront" to 45, "motorTempRear" to null, "inverterTempFront" to 40, "inverterTempRear" to 39),
            HybridMotorTemps.pick(ev, remember = true),
        )
    }

    @Test
    fun `a shadow read does not latch the DM40 family`() {
        HybridMotorTemps.pick(evGarbage + ("motorTempFrontDm40" to 41), remember = false)

        assertEquals(12, HybridMotorTemps.pick(evGarbage + ("motorTempFrontDm40" to null), remember = true)["motorTempRear"])
    }

    @Test
    fun `once DM40 is latched an EV push cannot put the garbage back between polls`() {
        HybridMotorTemps.pick(evGarbage + ("motorTempFrontDm40" to 41), remember = true)

        assertNull(FidPushApplier.apply(diParsData().copy(motorTempFront = 41), "motorTempFront", 50, 50.0))
    }

    @Test
    fun `the 128 kWh a hybrid reports for remaining energy is a stub, zero and real values pass`() {
        assertNull(FieldGuards.double("batteryRemainKwh", 128.0))
        assertNull(FieldGuards.double("batteryRemainKwh", 250.0))
        assertEquals(0.0, FieldGuards.double("batteryRemainKwh", 0.0))
        assertEquals(12.4, FieldGuards.double("batteryRemainKwh", 12.4))
    }
}
