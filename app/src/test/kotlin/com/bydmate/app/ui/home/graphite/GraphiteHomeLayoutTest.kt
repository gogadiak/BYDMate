package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.design.SIDE_COLUMN
import org.junit.Assert.assertEquals
import org.junit.Test

class GraphiteHomeLayoutTest {
    /** The car's 1208 px screen less the top bar (22 + 68 + 20) and the bottom padding 22. */
    private val rowAt1208 = 1208f - 22f - 68f - 20f - 22f

    @Test fun leftColumnStretchesOnlyBatteryAndFuel() {
        // Owner 2026-12-09: Total range 302 and the player 300 are fixed; Battery & Fuel takes the rest.
        assertEquals(434f, rowAt1208 - TOTAL_RANGE_H - MUSIC_CARD_H - 2 * 20f)
    }

    @Test fun centreKeepsEngineAndTheTabbedCardFixed() {
        // At 1208 px the photo card gets 422 (over its 404 minimum), so Location | Energy keeps 470.
        assertEquals(144f, ENGINE_CARD_H)
        assertEquals(422f, rowAt1208 - ENGINE_CARD_H - CENTER_BOTTOM_H - 2 * 20f)
    }

    @Test fun rightColumnStretchesOnlyTemperature() {
        assertEquals(416f, rowAt1208 - RIGHT_BOTTOM_H - 20f)
        assertEquals(SIDE_COLUMN, 2 * RIGHT_PAIR_W + 21f)
    }

    @Test fun sideColumnsKeepTheCentreWidth() {
        assertEquals(790f + 820f, 2 * SIDE_COLUMN)
    }
}
