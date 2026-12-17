package com.bydmate.app.ui.home.graphite

import android.location.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The Location tab's speedometer: GPS speed in km/h, a crawl's jitter as 0, the arc full at 180. */
@RunWith(RobolectricTestRunner::class)
class SpeedometerTest {

    private fun fix(mps: Float?) = Location("gps").apply { mps?.let { speed = it } }

    @Test fun `metres per second read as whole km per hour`() = assertEquals(108, gpsKmh(fix(30f), fresh = true))

    @Test fun `a standing GPS's drift reads 0`() = assertEquals(0, gpsKmh(fix(0.4f), fresh = true))

    @Test fun `no speed or a stale fix reads nothing`() {
        assertNull(gpsKmh(fix(null), fresh = true))
        assertNull(gpsKmh(fix(30f), fresh = false))
        assertNull(gpsKmh(null, fresh = true))
    }

    @Test fun `the arc fills to 180 and no further`() {
        assertEquals(0.5f, speedoFraction(90), 1e-6f)
        assertEquals(1f, speedoFraction(240), 1e-6f)
        assertEquals(0f, speedoFraction(null), 1e-6f)
    }
}
