package com.bydmate.app.ui.home.graphite

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class GalleryPickTest {
    @Test
    fun neverRepeats() {
        val rnd = Random(1)
        repeat(1000) { assertNotEquals(2, nextPhoto(2, 5, rnd)) }
    }

    @Test
    fun photoEveryTwoMinutes() {
        assertEquals(120_000L, PHOTO_PERIOD_MS)
    }

    @Test
    fun zoomGoesThereAndBack() {
        assertEquals(1.02f, galleryZoom(0L), 1e-6f)
        assertEquals(1.05f, galleryZoom(100_000L), 1e-6f)
        assertEquals(1.08f, galleryZoom(200_000L), 1e-6f)
        assertEquals(1.05f, galleryZoom(300_000L), 1e-6f)
        assertEquals(1.02f, galleryZoom(400_000L), 1e-6f)
        assertEquals(1.05f, galleryZoom(500_000L), 1e-6f)
    }
}
