package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The thermometer (owner, 2026-12-07): blue cold, green comfortable, red hot, per reading. */
class ThermoToneTest {
    @Test fun `a battery inside its LFP optimum is green`() {
        assertEquals(0f, thermoTone(ThermoScale.BATTERY, 15))
        assertEquals(0f, thermoTone(ThermoScale.BATTERY, 35))
    }

    @Test fun `a winter battery is blue, not an alarm`() = assertTrue(thermoTone(ThermoScale.BATTERY, -5) < -0.5f)

    @Test fun `the ends clamp`() {
        assertEquals(-1f, thermoTone(ThermoScale.OUTSIDE, -40))
        assertEquals(1f, thermoTone(ThermoScale.MOTOR, 180))
    }

    @Test fun `an inverter past its raised line goes red`() = assertTrue(thermoTone(ThermoScale.INVERTER, 85) > 0.7f)
}
