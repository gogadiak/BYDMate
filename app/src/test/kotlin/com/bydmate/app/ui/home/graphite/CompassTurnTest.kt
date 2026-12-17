package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

/** Heading up: the dial turns by minus the heading, so the side the car drives to stands at the top. */
class CompassTurnTest {

    private val north = Offset(0f, -1f)   // the N letter, up from the centre (screen y down)

    private fun assertAt(expected: Offset, actual: Offset) {
        assertEquals(expected.x, actual.x, 1e-5f)
        assertEquals(expected.y, actual.y, 1e-5f)
    }

    @Test fun `driving south puts N at the bottom`() = assertAt(Offset(0f, 1f), north.turned(-180f))

    @Test fun `driving east puts N on the left`() = assertAt(Offset(-1f, 0f), north.turned(-90f))

    @Test fun `driving north leaves the dial as drawn`() = assertAt(north, north.turned(-0f))
}
