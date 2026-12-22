package com.bydmate.app.data.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rear seats' allowlist entries (#327, ventilation 2.1.4), out of WriteAllowlistTest (detekt LargeClass). */
class RearSeatAllowlistTest {
    @Test fun `rear seat heat and vent entries are unvalidated dev 1001 candidates`() {
        val allowlist = WriteAllowlist.loadProduction { "{}" }
        val rear = listOf(
            "rear_left_seat_heat" to 1125122091, "rear_right_seat_heat" to 1125122099,
            "rear_left_seat_vent" to 1125122088, "rear_right_seat_vent" to 1125122096,
        )
        for ((name, fid) in rear) {
            val e = allowlist.find(name)
            assertNotNull(name, e)
            assertEquals(name, 1001, e!!.dev)
            assertEquals(name, fid, e.writeFid)
            assertEquals(name, 1, e.valueMin)
            assertEquals(name, 3, e.valueMax)
            assertEquals(name, "seats", e.category)
            assertFalse(name, e.validated)
        }
    }

    @Test fun `nothing writes the rear seat fids on dev 1023`() {
        val allowlist = WriteAllowlist.loadProduction { "{}" }
        val fids = setOf(1125122091, 1125122099, 1214251019, 1214251027, 1125122088, 1125122096, 1214251016, 1214251024)
        assertTrue(allowlist.allEntries().none { it.dev == 1023 && it.writeFid in fids })
        assertTrue(WriteAllowlist.isBanned(1023, 1125122091))
    }
}
