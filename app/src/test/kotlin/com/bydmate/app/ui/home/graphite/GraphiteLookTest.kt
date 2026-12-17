package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class GraphiteLookTest {
    @Test fun schemeIdsRoundTrip() {
        for (s in GrScheme.entries) assertSame(s, GrScheme.fromId(s.id))
        assertEquals(listOf("soft", "dark", "edge", "mocha", "grey", "silver", "diak", "onyx", "suede"), GrScheme.entries.map { it.id })
    }

    @Test fun schemeTitlesAndPalettes() {
        assertEquals(listOf("Soft", "Dark", "Edge", "Mocha", "Grey", "Silver", "DIAK", "Onyx", "Suede"), GrScheme.entries.map { it.title })
        assertSame(GrSoft, GrScheme.SOFT.palette)
        assertSame(GrDark, GrScheme.DARK.palette)
        assertSame(GrEdge, GrScheme.EDGE.palette)
        assertSame(GrMocha, GrScheme.MOCHA.palette)
        assertSame(GrOnyx, GrScheme.ONYX.palette)
        assertSame(GrSuede, GrScheme.SUEDE.palette)
    }

    @Test fun everySchemeShowsPastBarsAt70Percent() {
        GrScheme.entries.forEach { assertEquals(it.id, 0.70f, it.palette.dimOpacity, 0f) }
    }

    @Test fun unknownSchemeIsSoft() {
        assertSame(GrScheme.SOFT, GrScheme.fromId(null))
        assertSame(GrScheme.SOFT, GrScheme.fromId("graphite_soft"))
    }

    @Test fun droppedSchemesBecomeDark() {
        for (id in listOf("hub", "one", "code", "dilink")) assertSame(id, GrScheme.DARK, GrScheme.fromId(id))
    }

    @Test fun materialIdsRoundTrip() {
        assertEquals(
            listOf("none", "glass", "frosted_glass", "piano_black", "metal", "titanium", "sand_fine", "concrete", "honeycomb", "dark_wood", "topo"),
            GrMaterial.entries.map { it.id },
        )
        assertEquals(
            listOf("Без материала", "Стекло", "Матовое стекло", "Рояльный лак", "Металл", "Титан", "Песок мелкий", "Бетон", "Сота", "Тёмное дерево", "Топография"),
            GrMaterial.entries.map { it.title },
        )
        // Owner (2.0.3): only three are offered; a saved dropped one reads as fine sand.
        assertEquals(listOf(GrMaterial.NONE, GrMaterial.SAND_FINE, GrMaterial.HONEYCOMB, GrMaterial.TOPO), GrMaterial.OFFERED)
        for (m in GrMaterial.OFFERED) assertSame(m, GrMaterial.fromId(m.id))
        for (id in listOf("glass", "frosted_glass", "piano_black", "metal", "titanium", "concrete", "dark_wood")) {
            assertSame(id, GrMaterial.SAND_FINE, GrMaterial.fromId(id))
        }
        assertSame(GrMaterial.SAND_FINE, GrMaterial.fromId(null))
        assertSame(GrMaterial.SAND_FINE, GrMaterial.fromId("wood"))
        assertSame(GrMaterial.SAND_FINE, GrMaterial.fromId("sand_coarse"))
    }

    @Test fun reliefIdsRoundTrip() {
        assertEquals(listOf("flat", "convex", "concave"), GrRelief.entries.map { it.id })
        assertEquals(listOf("Плоский", "Выпуклый", "Вогнутый"), GrRelief.entries.map { it.title })
        for (r in GrRelief.entries) assertSame(r, GrRelief.fromId(r.id))
        assertSame(GrRelief.FLAT, GrRelief.fromId(null))
        assertSame(GrRelief.FLAT, GrRelief.fromId("bumpy"))
    }

    @Test fun defaultLookIsTodays() {
        assertEquals(GrLook(GrMaterial.NONE, GrRelief.FLAT, false), GrLook())
    }

    @Test fun graphiteSkinsMigrateToTheirScheme() {
        assertSame(GrScheme.SOFT, schemeFromLegacySkin("graphite_soft"))
        assertSame(GrScheme.DARK, schemeFromLegacySkin("graphite_dark"))
        assertSame(GrScheme.EDGE, schemeFromLegacySkin("graphite_edge"))
        assertSame(GrScheme.MOCHA, schemeFromLegacySkin("graphite_mocha"))
        assertSame(GrScheme.DARK, schemeFromLegacySkin("graphite_hub"))
        assertSame(GrScheme.DARK, schemeFromLegacySkin("graphite_one"))
        assertSame(GrScheme.DARK, schemeFromLegacySkin("graphite_code"))
    }

    @Test fun otherSkinsDoNotMigrate() {
        assertNull(schemeFromLegacySkin(null))
        assertNull(schemeFromLegacySkin("classic"))
        assertNull(schemeFromLegacySkin("graphite")) // Graphite Pro stays an app skin
        assertNull(schemeFromLegacySkin("graphite_neon"))
    }

    @Test fun fontIdsRoundTripAndDefaultIsInter() {
        for (f in GrFont.entries) assertSame(f, GrFont.fromId(f.id))
        assertSame(GrFont.INTER, GrFont.fromId(null))
        assertSame(GrFont.INTER, GrFont.fromId("nope"))
    }
}
