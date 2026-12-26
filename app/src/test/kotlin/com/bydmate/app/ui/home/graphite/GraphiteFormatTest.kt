package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.design.GrLang
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class GraphiteFormatTest {
    @Test fun ints() {
        assertEquals("1240", grInt(1240))
        assertEquals("13 972", grInt(13972))
        assertEquals("−7", grInt(-7))
        assertEquals("0", grInt(0))
        assertEquals("9,059", grInt(9_059, GrLang.EN, groupFrom = 4))
    }
    @Test fun decimals() {
        assertEquals("47,3", grDec(47.3))
        assertEquals("1284,0", grDec(1284.0))
        assertEquals("12 840,0", grDec(12840.0))
    }
    @Test fun nonFiniteDecimalIsDash() {
        assertEquals("—", grDec(Double.NaN))
        assertEquals("—", grDec(Double.POSITIVE_INFINITY))
        assertEquals("—", grDec(Double.NEGATIVE_INFINITY))
    }
    @Test fun deg() {
        assertEquals("−7°", grDeg(-7))
        assertEquals("—", grDeg(null))
    }
    @Test fun durations() {
        assertEquals("1 ч 12 мин", grDuration(72))
        assertEquals("2 ч", grDuration(120))
        assertEquals("45 мин", grDuration(45))
    }
    @Test fun date() {
        assertEquals("Пн, 16 ноября 2026", grDate(LocalDate.of(2026, 11, 16)))
        assertEquals("Вс, 1 марта 2026", grDate(LocalDate.of(2026, 3, 1)))
    }
    @Test fun trackTime() {
        assertEquals("1:47", grTrackTime(107_000))
        assertEquals("1:02:05", grTrackTime(3_725_000))
        assertEquals("—:—", grTrackTime(null))
    }
}
