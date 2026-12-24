package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.automation.LevelFamily
import com.bydmate.app.ui.design.GrSeats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** The «Климат» seat buttons heat or ventilate (owner, 2026-12-22). */
class SeatModeTest {

    @Test
    fun `the mode is saved by id, an unknown id is heat`() {
        for (m in GrSeats.entries) assertSame(m, GrSeats.fromId(m.id))
        assertSame(GrSeats.HEAT, GrSeats.fromId(null))
        assertSame(GrSeats.HEAT, GrSeats.fromId("cool"))
    }

    @Test
    fun `heat drives all four seats`() {
        assertEquals(
            listOf(LevelFamily.SEAT_HEAT_DRIVER, LevelFamily.SEAT_HEAT_PASSENGER, LevelFamily.SEAT_HEAT_REAR_LEFT, LevelFamily.SEAT_HEAT_REAR_RIGHT),
            (0..3).map { seatFamily(GrSeats.HEAT, it) },
        )
    }

    @Test
    fun `ventilation drives all four seats too`() {
        // Owner, 2026-12-22: the rear seats ventilate the same way they heat.
        assertEquals(
            listOf(LevelFamily.SEAT_VENT_DRIVER, LevelFamily.SEAT_VENT_PASSENGER, LevelFamily.SEAT_VENT_REAR_LEFT, LevelFamily.SEAT_VENT_REAR_RIGHT),
            (0..3).map { seatFamily(GrSeats.VENT, it) },
        )
    }
}
