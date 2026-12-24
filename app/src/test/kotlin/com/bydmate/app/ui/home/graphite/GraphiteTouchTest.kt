package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphiteTouchTest {
    @Test fun tabUnderX() {
        val w = intArrayOf(100, 140, 120)
        assertEquals(0, tabAt(0f, 5f, w)) // left padding belongs to the first tab
        assertEquals(0, tabAt(104f, 5f, w))
        assertEquals(1, tabAt(105f, 5f, w))
        assertEquals(1, tabAt(244f, 5f, w))
        assertEquals(2, tabAt(245f, 5f, w))
        assertEquals(2, tabAt(500f, 5f, w)) // right padding belongs to the last tab
    }
}
