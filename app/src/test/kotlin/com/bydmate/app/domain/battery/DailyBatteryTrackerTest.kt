package com.bydmate.app.domain.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The daily 12 V minimum and its early warning (AndyShaman 5.1.0, battery cells and 12 V trend). */
class DailyBatteryTrackerTest {

    @Test
    fun `noise filter requires two consecutive consistent valid readings and resets on invalid`() {
        val filter = V12NoiseFilter()

        // Invalid readings are ignored
        assertNull(filter.accept(null))
        assertNull(filter.accept(0.0))
        assertNull(filter.accept(5.5))
        assertNull(filter.accept(15.6))
        assertNull(filter.accept(Double.NaN))

        // Single valid reading waits for confirmation
        assertNull(filter.accept(12.2))
        // Inconsistent jump > 1.0 V does not emit and shifts pending to 13.9
        assertNull(filter.accept(13.9))
        // Consistent pair emits maxOf(prev, curr) so a single dip does not drag min down
        assertEquals(13.9, filter.accept(13.5)!!, 1e-6)

        // Jump > 1.0 V from 13.5 -> 12.1 waits for confirmation; second 12.1 emits 12.1
        assertNull(filter.accept(12.1))
        assertEquals(12.1, filter.accept(12.1)!!, 1e-6)
    }

    @Test
    fun `noise filter emits conservative maxOf on confirmed pair and resets pending on invalid`() {
        val filter = V12NoiseFilter()

        // 12.0 followed by 12.4 (diff 0.4 <= 1.0) -> conservative maxOf = 12.4
        assertNull(filter.accept(12.0))
        assertEquals(12.4, filter.accept(12.4)!!, 1e-6)

        // Invalid reading clears pending state, so next valid reading must wait for a pair again
        assertNull(filter.accept(0.0))
        assertNull(filter.accept(12.1))
        assertEquals(12.1, filter.accept(12.1)!!, 1e-6)
    }

    @Test
    fun `mergeDailyMin12v keeps lower resting voltage when dc-dc 13_9v arrives later`() {
        assertNull(DailyBatteryRules.mergeDailyMin12v(null, null))
        assertEquals(12.6, DailyBatteryRules.mergeDailyMin12v(null, 12.6)!!, 1e-6)
        assertEquals(12.2, DailyBatteryRules.mergeDailyMin12v(12.2, null)!!, 1e-6)
        assertEquals(12.2, DailyBatteryRules.mergeDailyMin12v(12.2, 13.9)!!, 1e-6)
        assertEquals(12.1, DailyBatteryRules.mergeDailyMin12v(13.8, 12.1)!!, 1e-6)
    }

    @Test
    fun `validBmsSoh accepts 50 to 100 range and rejects invalid values`() {
        assertEquals(50.0, DailyBatteryRules.validBmsSoh(50.0)!!, 1e-6)
        assertEquals(97.4, DailyBatteryRules.validBmsSoh(97.4)!!, 1e-6)
        assertEquals(100.0, DailyBatteryRules.validBmsSoh(100.0)!!, 1e-6)

        assertNull(DailyBatteryRules.validBmsSoh(null))
        assertNull(DailyBatteryRules.validBmsSoh(0.0))
        assertNull(DailyBatteryRules.validBmsSoh(49.9))
        assertNull(DailyBatteryRules.validBmsSoh(100.1))
    }

    @Test
    fun `detectV12LowTrend deduplicates days, applies windowDays, and fires at 3 low days`() {
        // Only 2 days strictly below 12.5 (12.5 itself is healthy) -> null
        val belowThreshold = listOf(
            DailyV12Point("2026-12-18", 12.3),
            DailyV12Point("2026-12-18", 12.2), // duplicate dayKey must count once
            DailyV12Point("2026-12-17", 12.5),
            DailyV12Point("2026-12-16", 12.4),
            DailyV12Point("2026-12-15", 12.7),
            DailyV12Point("2026-12-14", 12.6),
        )
        assertNull(DailyBatteryRules.detectV12LowTrend(belowThreshold, windowDays = 5, minLowDays = 3))

        // 3 low days outside the newest 5-day window -> null
        val staleLows = listOf(
            DailyV12Point("2026-12-18", 12.7),
            DailyV12Point("2026-12-17", 12.7),
            DailyV12Point("2026-12-16", 12.6),
            DailyV12Point("2026-12-15", 12.6),
            DailyV12Point("2026-12-14", 12.7),
            DailyV12Point("2026-12-13", 12.1),
            DailyV12Point("2026-12-12", 12.1),
            DailyV12Point("2026-12-11", 12.1),
        )
        assertNull(DailyBatteryRules.detectV12LowTrend(staleLows, windowDays = 5, minLowDays = 3))

        // 3 low days within the newest 5 unique days -> alert
        val alerting = listOf(
            DailyV12Point("2026-12-18", 12.2),
            DailyV12Point("2026-12-17", 12.6),
            DailyV12Point("2026-12-16", 12.3),
            DailyV12Point("2026-12-15", 12.7),
            DailyV12Point("2026-12-14", 12.4),
        )
        val alert = DailyBatteryRules.detectV12LowTrend(alerting, windowDays = 5, minLowDays = 3)
        assertNotNull(alert)
        assertEquals(3, alert!!.lowDays)
        assertEquals(5, alert.windowDays)
        assertEquals(12.2, alert.latestMinV, 1e-6)
    }
}
