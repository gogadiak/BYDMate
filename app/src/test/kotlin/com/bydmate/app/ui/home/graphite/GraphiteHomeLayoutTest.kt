package com.bydmate.app.ui.home.graphite

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphiteHomeLayoutTest {
    @Test fun bottomCardsKeepRoomForTheTripFigures() {
        // The trip card is the bottom height minus the small card and the gap: 208 fits its rows.
        assertEquals(366f, BOTTOM_CARD_H)
    }

    @Test fun swapPutsMediaLeft() {
        assertEquals(SideCard.RANGE to SideCard.MEDIA, topCards(mediaLeft = false))
        assertEquals(SideCard.MEDIA to SideCard.RANGE, topCards(mediaLeft = true))
    }

    @Test fun sideColumnsKeepTheCentreWidth() {
        assertEquals(790f + 820f, 2 * SIDE_COLUMN)
    }
}
