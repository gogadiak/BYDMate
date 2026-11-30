package com.bydmate.app.ui.home.graphite

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GraphiteConsumptionTest {
    @After fun reset() = FuelWindow.clear()

    @Test fun `instant kWh per 100 km is power over speed, none at a standstill`() {
        assertEquals(20.0, instantKwhPer100(12.0, 60)!!, 1e-9)
        assertEquals(-10.0, instantKwhPer100(-6.0, 60)!!, 1e-9) // regenerating
        assertNull(instantKwhPer100(3.0, 2))
        assertNull(instantKwhPer100(null, 60))
    }

    @Test fun `fuel window needs a few engine km, then averages the last ten`() {
        FuelWindow.update(1000, 500.0)
        FuelWindow.update(1002, 500.2)
        assertNull(FuelWindow.lPer100()) // 2 km < 3
        for (km in 1003..1020) FuelWindow.update(km, 500.0 + (km - 1000) * 0.07)
        // last ten km at 0.07 L/km = 7.0 L/100 km
        assertEquals(7.0, FuelWindow.lPer100()!!, 0.05)
    }

    @Test fun `a counter that goes back restarts the window`() {
        for (km in 0..10) FuelWindow.update(km, km * 0.1)
        FuelWindow.update(5, 0.5)
        assertNull(FuelWindow.lPer100())
    }
}
