package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.design.GrMaterial
import com.bydmate.app.ui.design.GrScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class GraphiteLookTest {
    /** The owner's five, in the order Settings shows them (2026-12-24). */
    @Test fun schemes() {
        assertEquals(listOf("DIAK", "Onyx", "Soft", "Dark", "Silver"), GrScheme.entries.map { it.title })
        for (s in GrScheme.entries) assertSame(s, GrScheme.fromId(s.id))
    }

    @Test fun aDroppedOrUnknownSchemeIsSoft() {
        for (id in listOf(null, "edge", "mocha", "grey", "suede", "hub", "nope")) assertSame(id, GrScheme.SOFT, GrScheme.fromId(id))
    }

    @Test fun materials() {
        assertEquals(listOf("none", "sand_fine", "honeycomb", "topo"), GrMaterial.entries.map { it.id })
        for (m in GrMaterial.entries) assertSame(m, GrMaterial.fromId(m.id))
        for (id in listOf(null, "glass", "metal", "sand_coarse")) assertSame(id, GrMaterial.SAND_FINE, GrMaterial.fromId(id))
    }
}
