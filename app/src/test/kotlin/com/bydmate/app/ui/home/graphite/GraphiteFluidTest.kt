package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphiteFluidTest {
    @Test fun chartGrowsWithExtra() {
        assertEquals(266f, chartHeight(0f), 0f)
        assertEquals(498f, chartHeight(232f), 0f)
    }

    @Test fun coverGrowsByHalf() {
        assertEquals(230f, coverSide(false, 0f), 0f)
        assertEquals(192f, coverSide(true, 0f), 0f)
        assertEquals(346f, coverSide(false, 232f), 0f)
    }

    @Test fun coverLeavesTheTitleRoom() {
        // SIDE_COLUMN - padding 2*34 - gap 30 - cover
        for (compact in listOf(false, true)) assertTrue(SIDE_COLUMN - 68f - 30f - coverSide(compact, 232f) >= 320f)
    }
}
