package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphiteFluidTest {
    @Test fun chartGrowsWithExtra() {
        assertEquals(266f, chartHeight(0f), 0f)
        assertEquals(498f, chartHeight(232f), 0f)
    }
}
