package com.bydmate.app.data.nativestack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Hybrids report 128.0 kWh remaining as a firmware stub (AndyShaman 5.1.0, #536). */
class RemainKwhGuardTest {

    @Test
    fun `the 128 kWh stub and impossible values are dropped, zero and real values pass`() {
        assertNull(FieldGuards.double("batteryRemainKwh", 128.0))
        assertNull(FieldGuards.double("batteryRemainKwh", 250.0))
        assertEquals(0.0, FieldGuards.double("batteryRemainKwh", 0.0))
        assertEquals(12.4, FieldGuards.double("batteryRemainKwh", 12.4))
    }
}
