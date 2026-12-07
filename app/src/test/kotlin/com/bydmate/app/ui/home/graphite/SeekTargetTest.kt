package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Test

class SeekTargetTest {
    @Test fun `the middle of a track is its half`() = assertEquals(110_500L, seekTarget(0.5f, 221_000L))

    @Test fun `a drag past either end stays inside the track`() {
        assertEquals(0L, seekTarget(-0.2f, 221_000L))
        assertEquals(220_000L, seekTarget(1.3f, 221_000L))
    }

    @Test fun `the very end stops a second short so the track does not skip`() =
        assertEquals(220_000L, seekTarget(1f, 221_000L))
}
