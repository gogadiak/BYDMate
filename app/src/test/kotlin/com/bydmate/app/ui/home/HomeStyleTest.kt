package com.bydmate.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class HomeStyleTest {
    @Test fun idsRoundTrip() {
        for (s in HomeStyle.entries) assertSame(s, HomeStyle.fromId(s.id))
    }

    @Test fun unknownIsStandard() {
        assertSame(HomeStyle.STANDARD, HomeStyle.fromId(null))
        assertSame(HomeStyle.STANDARD, HomeStyle.fromId("radio"))
    }

    @Test fun theRemovedRetroStacksOpenPro() {
        assertSame(HomeStyle.GRAPHITE, HomeStyle.fromId("hybrid"))
        for (old in listOf("kenwood", "onkyo", "cdrive")) assertSame(HomeStyle.GRAPHITE, HomeStyle.fromId(old))
    }

    @Test fun onlyStandardAndProRemain() {
        assertEquals(listOf("standard", "graphite"), HomeStyle.entries.map { it.id })
    }
}
