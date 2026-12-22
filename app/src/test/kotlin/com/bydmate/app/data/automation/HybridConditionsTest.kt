package com.bydmate.app.data.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The hybrid's conditions (bolatbekb 5.1.1.x, adapted): EV/HEV right now and minutes parked in P. */
class HybridConditionsTest {

    @Test
    fun `HEV only when the engine works, every other known mode is EV, no reading is no data`() {
        assertEquals(HybridConditions.HEV, HybridConditions.evHev(3))
        for (mode in listOf(0, 1, 2)) assertEquals("$mode", HybridConditions.EV, HybridConditions.evHev(mode))
        assertNull(HybridConditions.evHev(null))
    }

    @Test
    fun `parked minutes count from the first P at a standstill and any drive starts over`() {
        val clock = ParkedClock()
        val t0 = 1_800_000_000_000L

        assertEquals(0.0, clock.minutes(gear = 1, speed = 0, nowMs = t0)!!, 1e-9)
        assertEquals(10.0, clock.minutes(gear = 1, speed = 0, nowMs = t0 + 600_000)!!, 1e-9)
        assertEquals(0.0, clock.minutes(gear = 4, speed = 12, nowMs = t0 + 660_000)!!, 1e-9)
        assertEquals(0.0, clock.minutes(gear = 1, speed = 0, nowMs = t0 + 700_000)!!, 1e-9)
        assertEquals(1.0, clock.minutes(gear = 1, speed = 0, nowMs = t0 + 760_000)!!, 1e-9)
    }

    @Test
    fun `an unknown gear or speed is no data and starts over`() {
        val clock = ParkedClock()
        clock.minutes(gear = 1, speed = 0, nowMs = 0L)

        assertNull(clock.minutes(gear = null, speed = 0, nowMs = 60_000L))
        assertEquals(0.0, clock.minutes(gear = 1, speed = 0, nowMs = 120_000L)!!, 1e-9)
    }
}
