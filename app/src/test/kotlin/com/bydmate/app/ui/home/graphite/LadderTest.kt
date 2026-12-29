package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class LadderTest {
    /** A power of a few kW beside the zero still lights a segment; where two zones meet, the first has it; past them none. */
    @Test fun segments() {
        val zones = listOf(Zone(0.33f, 0.34f, Color.Green), Zone(0.34f, 0.5f, Color.Red))
        assertEquals(listOf(null, null, null, Color.Green, Color.Red, null), (0..5).map { zones.at(it, 10)?.color })
    }
}
