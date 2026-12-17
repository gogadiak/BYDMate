package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Test

/** The trip's metres up and down from GPS altitudes: jitter below the dead band and standing still count nothing. */
class ClimbTest {

    private fun drive(vararg altM: Double, moving: Boolean = true) =
        altM.fold(Climb()) { c, a -> c.after(a, moving) }

    @Test fun `a pass up and down counts both ways`() =
        assertEquals(Climb(upM = 420.0, downM = 380.0, refM = 1040.0), drive(1000.0, 1420.0, 1040.0))

    @Test fun `jitter inside the dead band counts nothing`() =
        assertEquals(0.0 to 0.0, drive(1000.0, 1006.0, 995.0, 1004.0).let { it.upM to it.downM })

    @Test fun `a slow climb adds up once it passes the dead band`() =
        assertEquals(12.0, drive(1000.0, 1004.0, 1008.0, 1012.0).upM, 1e-9)

    @Test fun `standing still the altitude drifts without counting`() {
        val parked = drive(1000.0, 1030.0, 970.0, moving = false)
        assertEquals(0.0 to 0.0, parked.upM to parked.downM)
        // Driving on from where it stands: only what comes after counts.
        assertEquals(20.0, parked.after(990.0, moving = true).upM, 1e-9)
    }
}
