package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** A light scheme's coloured figures read at 4.5:1 (WCAG AA) on its darker surfaces, the cards' foot and the chips. */
class LightSchemeContrastTest {

    private fun ratio(a: Color, b: Color): Float {
        val (lo, hi) = listOf(a.luminance(), b.luminance()).sorted()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test fun `accents, captions and PM2,5 grades read at 4,5 to 1`() {
        val light = GrScheme.entries.map { it.palette }.filter { it.isLight }
        assertTrue("a light scheme exists", light.isNotEmpty())
        light.forEach { p ->
            val inks = listOf(p.electric, p.fuel, p.heat, p.cold, p.textSecondary) + AqiGrade.entries.map { p.aqiColor(it) }
            for (ground in listOf(p.cardBottom, p.chip)) {
                inks.forEach { ink ->
                    val r = ratio(ink, ground)
                    assertTrue("${ink.value.toString(16)} on ${ground.value.toString(16)}: $r", r >= 4.5f)
                }
            }
        }
    }
}
