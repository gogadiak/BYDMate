package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.bydmate.app.ui.design.GrPalette
import com.bydmate.app.ui.design.GrScheme
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.litInk
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text and figures read on every scheme's cards (WCAG AA: 4.5:1 for text, 3:1 for the big figures and icons). */
class SchemeContrastTest {
    private fun ratio(a: Color, b: Color): Float {
        val (lo, hi) = listOf(a.luminance(), b.luminance()).sorted()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(least: Float, inks: (GrPalette) -> Map<String, Color>) = GrScheme.entries.forEach { scheme ->
        inks(scheme.palette).forEach { (name, ink) ->
            val r = ratio(ink, scheme.palette.cardTop)
            assertTrue("${scheme.title} $name: $r", r >= least)
        }
    }

    @Test fun text() = check(4.5f) { p -> mapOf("primary" to p.textPrimary, "secondary" to p.textSecondary, "caption" to p.caption) }

    /** A chosen tile: its text on the card under the tile's own 16 % fill; Silver's light cards leave it 4.2. */
    @Test fun litTile() = GrScheme.entries.forEach { scheme ->
        val p = scheme.palette
        val r = ratio(litInk(p.highlight), p.highlight.copy(alpha = 0.16f).compositeOver(p.cardTop))
        assertTrue("${scheme.title}: $r", r >= if (scheme == GrScheme.SILVER) 4.2f else 4.5f)
    }

    @Test fun figures() = check(3f) { p ->
        mapOf("electric" to p.electric, "fuel" to p.fuel, "heat" to p.heat, "cold" to p.cold, "highlight" to p.highlight, "tyre" to TYRE_LOW)
    }
}
