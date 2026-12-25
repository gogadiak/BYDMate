package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.design.GrScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    /** Quiet while all is well (owner, 2026-12-25): a cold motor or a warming engine is no warning. */
    @Test fun `only a hot part or a battery below zero takes a colour`() {
        val p = GrScheme.DIAK.palette
        listOf(ThermoScale.MOTOR to -4, ThermoScale.INVERTER to 70, ThermoScale.COOLANT to 58, ThermoScale.BATTERY to 0, ThermoScale.BATTERY to null)
            .forEach { (scale, c) -> assertNull("$scale $c", p.warnColor(scale, c)) }
        assertEquals(p.cold, p.warnColor(ThermoScale.BATTERY, -1))
        assertEquals(p.heat, p.warnColor(ThermoScale.INVERTER, 90))
    }

    @Test fun `an inverter past its raised line goes red`() = assertTrue(thermoTone(ThermoScale.INVERTER, 85) > 0.7f)
}
