package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphiteHomeLayoutTest {
    @Test fun bottomCardsKeepRoomForTheTripFigures() {
        // The trip card is the bottom height minus the small card and the gap: 208 fits its rows.
        assertEquals(366f, BOTTOM_CARD_H)
    }

    @Test fun tripAndTheCardUnderItShareTheRightColumnEqually() {
        // Owner 2026-12-01: Trip and Tires/Weather fill the Engine + bottom band in two equal halves.
        assertEquals(252f, (SMALL_CARD_H + 20f + BOTTOM_CARD_H - 20f) / 2)
    }

    @Test fun sideColumnsKeepTheCentreWidth() {
        assertEquals(790f + 820f, 2 * SIDE_COLUMN)
    }
}
