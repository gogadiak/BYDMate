package com.bydmate.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundActivityCounterTest {

    @Test fun `the first resume is the foreground edge, the last pause the background edge`() {
        val counter = ForegroundActivityCounter()
        assertTrue(counter.onResumed())
        assertFalse(counter.onResumed())
        assertFalse(counter.onPaused())
        assertTrue(counter.onPaused())
        assertEquals(0, counter.resumedCount)
    }

    @Test fun `a stray pause cannot drive the counter negative`() {
        val counter = ForegroundActivityCounter()
        assertTrue(counter.onPaused())
        assertEquals(0, counter.resumedCount)
        assertTrue(counter.onResumed())
    }
}
