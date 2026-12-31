package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.design.GrTextures
import com.bydmate.app.ui.design.TOPO_MAX
import com.bydmate.app.ui.design.TextureTile
import com.bydmate.app.ui.design.topoTile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphiteTexturesTest {
    private fun alphas(t: TextureTile) = t.argb.map { it ushr 24 }

    private fun check(t: TextureTile, w: Int, h: Int, cap: Int) {
        assertEquals(w, t.width)
        assertEquals(h, t.height)
        assertEquals(w * h, t.argb.size)
        val a = alphas(t)
        assertTrue("alpha ${a.max()} over $cap", a.max() <= cap)
        assertTrue("an empty tile", a.any { it > 0 })
        // Only black or white specks: the scheme's own fill shows through.
        assertTrue(t.argb.all { (it and 0xFFFFFF) == 0xFFFFFF || (it and 0xFFFFFF) == 0 })
    }

    @Test fun sandFine() = check(GrTextures.sandFine(), 160, 160, GrTextures.SAND_FINE_MAX)

    @Test fun honeycomb() = check(GrTextures.honeycomb(), 24, 42, GrTextures.HONEYCOMB_MAX)

    @Test fun topo() = check(topoTile(), 1024, 1024, TOPO_MAX)

    /** Honeycomb: mostly dark cells, with light walls between them. */
    @Test fun honeycombHasCellsAndWalls() {
        val t = GrTextures.honeycomb()
        val dark = t.argb.count { (it and 0xFFFFFF) == 0 && (it ushr 24) == GrTextures.HONEYCOMB_MAX }
        val wall = t.argb.count { (it and 0xFFFFFF) == 0xFFFFFF && (it ushr 24) > 0 }
        assertTrue("dark $dark", dark > t.argb.size / 2)
        assertTrue("wall $wall", wall > t.argb.size / 20)
    }

    /** A tile repeats cleanly: its wrap-around seams change no more than any inner step. */
    private fun seamless(t: TextureTile) {
        fun at(x: Int, y: Int) = t.argb[Math.floorMod(y, t.height) * t.width + Math.floorMod(x, t.width)]
        fun colStep(x: Int) = (0 until t.height).count { at(x, it) != at(x + 1, it) }
        fun rowStep(y: Int) = (0 until t.width).count { at(it, y) != at(it, y + 1) }
        assertTrue(colStep(t.width - 1) <= (0 until t.width - 1).maxOf { colStep(it) })
        assertTrue(rowStep(t.height - 1) <= (0 until t.height - 1).maxOf { rowStep(it) })
    }

    @Test fun honeycombIsSeamless() = seamless(GrTextures.honeycomb())

    @Test fun topoIsSeamless() = seamless(topoTile())

    @Test fun capsStaySubtle() {
        assertEquals(40, GrTextures.SAND_FINE_MAX)
    }

    @Test fun deterministic() {
        assertArrayEquals(GrTextures.sandFine().argb, GrTextures.sandFine().argb)
        assertArrayEquals(GrTextures.honeycomb().argb, GrTextures.honeycomb().argb)
    }
}
