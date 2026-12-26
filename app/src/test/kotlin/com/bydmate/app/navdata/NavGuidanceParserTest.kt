package com.bydmate.app.navdata

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavGuidanceParserTest {

    private fun raw(
        maneuverDesc: String? = null, exitNumber: String? = null,
        distance: String? = null, distanceUnit: String? = null,
        nextStreet: String? = null, statusPanel: String? = null,
        etaTime: String? = null, etaDistance: String? = null, speedLimit: String? = null,
    ) = NavGuidanceParser.RawFields(
        maneuverDesc, exitNumber, distance, distanceUnit,
        nextStreet, statusPanel, etaTime, etaDistance, speedLimit,
    )

    @Test fun `no guidance widgets means null`() {
        assertNull(NavGuidanceParser.parse(raw(etaTime = "27 мин", speedLimit = "60")))
    }

    @Test fun `meters distance parsed`() {
        val d = NavGuidanceParser.parse(raw(maneuverDesc = "Поверните направо", distance = "250", distanceUnit = "м"))!!
        assertEquals(2, d.maneuverGaode)
        assertEquals(250, d.distanceMeters)
    }

    @Test fun `fractional km distance parsed`() {
        val d = NavGuidanceParser.parse(raw(maneuverDesc = ">>>", distance = "1,2", distanceUnit = "км"))!!
        assertEquals(1200, d.distanceMeters)
    }

    /** The Navigator numbers exits and turns in one strip; the owner's glass drew a roundabout for a slight right (2026-12-25). */
    @Test fun `a numbered exit or turn is a roundabout only at a roundabout`() {
        fun read(desc: String?, strip: String) = NavGuidanceParser.parse(raw(maneuverDesc = desc, exitNumber = strip, distance = "300"))!!.maneuverGaode
        assertEquals(4, read("Поверните правее", "2-й съезд"))
        assertEquals(2, read("Поверните направо", "2-й поворот"))
        assertEquals(26, read("Кольцевое движение", "2-й съезд"))
        assertEquals(26, read(null, "2-й съезд"))
        assertEquals(0, read(null, "2-й поворот"))
    }

    @Test fun `exit number per-exit codes and out-of-range fallback`() {
        fun parse(exitNum: String?) = NavGuidanceParser.parse(
            raw(maneuverDesc = "Выезд с кольца", exitNumber = exitNum, distance = "100", distanceUnit = "м")
        )!!.maneuverGaode
        assertEquals(25, parse("1"))
        assertEquals(34, parse("10"))
        assertEquals(24, parse("11"))   // out of 1..10 icon range falls back to flat 24
        assertEquals(24, parse(null))   // absent exit number uses maneuverDesc ("Выезд с кольца" -> 24)
    }

    @Test fun `eta minutes and hours parsed`() {
        assertEquals(27 * 60, NavGuidanceParser.parse(raw(maneuverDesc = ">>>", etaTime = "27 мин"))!!.etaSeconds)
        assertEquals(3900, NavGuidanceParser.parse(raw(maneuverDesc = ">>>", etaTime = "1 ч 5 мин"))!!.etaSeconds)
    }

    @Test fun `total distance km parsed`() {
        assertEquals(28000, NavGuidanceParser.parse(raw(maneuverDesc = ">>>", etaDistance = "28 км"))!!.totalDistMeters)
        assertEquals(800, NavGuidanceParser.parse(raw(maneuverDesc = ">>>", etaDistance = "800 м"))!!.totalDistMeters)
    }

    @Test fun `road prefers next street over status panel`() {
        assertEquals("ул. Ленина", NavGuidanceParser.parse(raw(maneuverDesc = ">>>", nextStreet = "ул. Ленина", statusPanel = "ул. Качаны"))!!.road)
        assertEquals("ул. Качаны", NavGuidanceParser.parse(raw(maneuverDesc = ">>>", statusPanel = "ул. Качаны"))!!.road)
    }

    @Test fun `speed limit parsed`() {
        assertEquals(60, NavGuidanceParser.parse(raw(maneuverDesc = ">>>", speedLimit = "60"))!!.speedLimit)
    }

    @Test fun `distance text combined parsed`() {
        assertEquals(300, NavGuidanceParser.parseDistanceText("300 м"))
        assertEquals(1200, NavGuidanceParser.parseDistanceText("1,2 км"))
        assertEquals(0, NavGuidanceParser.parseDistanceText("скоро"))
        assertEquals(0, NavGuidanceParser.parseDistanceText(null))
    }

    @Test fun `the raw maneuver input is the balloon description, or the exit number when it decides`() {
        assertEquals("desc:key=поверните направо",
            NavGuidanceParser.parse(raw(maneuverDesc = "Поверните направо", distance = "250"))!!.maneuverRaw)
        assertEquals("exit:2",
            NavGuidanceParser.parse(raw(maneuverDesc = "Выезд с кольца", exitNumber = "2"))!!.maneuverRaw)
        // The exit widget's text is never logged, only the number parsed from it.
        assertEquals("exit:2",
            NavGuidanceParser.parse(raw(maneuverDesc = "Выезд с кольца", exitNumber = "2 Тверская"))!!.maneuverRaw)
    }

    @Test fun `only a next street counts as one, the status panel fallback does not`() {
        assertEquals(true, NavGuidanceParser.parse(raw(maneuverDesc = ">>>", nextStreet = "ул. Ленина", statusPanel = "ул. Качаны"))!!.roadIsNextStreet)
        assertEquals(false, NavGuidanceParser.parse(raw(maneuverDesc = ">>>", statusPanel = "ул. Качаны"))!!.roadIsNextStreet)
    }
}
