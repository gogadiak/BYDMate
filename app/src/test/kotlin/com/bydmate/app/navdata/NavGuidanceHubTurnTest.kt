package com.bydmate.app.navdata

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Near its turn the held maneuver is counted down by the car's speed (owner, 2026-12-29). */
class NavGuidanceHubTurnTest {
    private val t0 = 1_000_000L

    @Before fun reset() = NavGuidanceHub.reset()

    private fun read(gaode: Int, dist: Int, atS: Int) = NavGuidanceHub.update(
        NavGuidance(maneuverGaode = gaode, distanceMeters = dist, road = "Maple Avenue", roadIsNextStreet = false), NavGuidanceHub.Source.A11Y, t0 + atS * 1000L,
    )

    /** [kmh] every second over [seconds]. */
    private fun drive(kmh: Double, seconds: IntRange) = seconds.forEach { NavGuidanceHub.onSpeed(kmh, t0 + it * 1000L) }

    private fun shown(atS: Int) = NavGuidanceHub.snapshot(t0 + atS * 1000L).let { it.maneuverGaode to it.distanceMeters }

    @Test fun `the metres go on without the Navigator and the arrow goes 50 m past the turn`() {
        NavGuidanceHub.onSpeed(36.0, t0)
        read(gaode = 2, dist = 100, atS = 0)
        drive(36.0, 1..4)
        assertEquals(2 to 60, shown(4))
        drive(36.0, 5..14)
        assertEquals("40 m past, still at the junction", 2 to 0, shown(14))
        drive(36.0, 15..16)
        assertEquals(0 to 0, shown(16))
    }

    @Test fun `a slow way to the turn keeps the arrow past the 30 s`() {
        NavGuidanceHub.onSpeed(0.0, t0)
        read(gaode = 2, dist = 80, atS = 0)
        drive(0.0, 1..40)
        NavGuidanceHub.keepAlive(t0 + 40_000L) // a read without a maneuver arms the 30 s rule
        assertEquals(2 to 80, shown(41))
        // No speed for more than 5 s: the 30 s rule again.
        assertEquals(0, shown(46).first)
    }

    @Test fun `a new turn without its distance is not counted by the old one's`() {
        NavGuidanceHub.onSpeed(36.0, t0)
        read(gaode = 2, dist = 30, atS = 0)
        drive(36.0, 1..5)
        read(gaode = 1, dist = 0, atS = 5)
        drive(36.0, 6..12)
        assertEquals(1, shown(12).first)
    }

    @Test fun `far from the turn the Navigator's figure stays`() {
        NavGuidanceHub.onSpeed(90.0, t0)
        read(gaode = 2, dist = 1200, atS = 0)
        drive(90.0, 1..4)
        assertEquals(2 to 1200, shown(4))
    }
}
