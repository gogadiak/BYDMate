package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A light scheme's coloured figures read at 4.5:1 (WCAG AA) on its darker surfaces, the cards' foot and the chips. */
class LightSchemeContrastTest {

    private fun ratio(a: Color, b: Color): Float {
        val (lo, hi) = listOf(a.luminance(), b.luminance()).sorted()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun assertReads(ink: Color, ground: Color, least: Float) {
        val r = ratio(ink, ground)
        assertTrue("${ink.value.toString(16)} on ${ground.value.toString(16)}: $r", r >= least)
    }

    @Test fun `accents, captions and PM2,5 grades read at 4,5 to 1`() {
        val light = GrScheme.entries.map { it.palette }.filter { it.isLight }
        assertTrue("a light scheme exists", light.isNotEmpty())
        light.forEach { p ->
            val icons = listOf(GrTint.RANGE, GrTint.THERM, GrTint.TRIP, GrTint.GEO, GrTint.ALTITUDE, GrTint.PIN, GrTint.MUSIC, GrTint.OUTSIDE, GrTint.CABIN)
            val inks = listOf(p.electric, p.fuel, p.heat, p.cold, p.textSecondary, p.tyreLow) + AqiGrade.entries.map { p.aqiColor(it) }
            for (ground in listOf(p.cardBottom, p.chip)) {
                inks.forEach { assertReads(it, ground, 4.5f) }
                icons.forEach { assertReads(p.ink(it), ground, ICON_RATIO) }
            }
        }
    }

    @Test fun `a dark scheme keeps the icons' own colours`() {
        assertEquals(GrTint.THERM, GrSoft.ink(GrTint.THERM))
    }
}
