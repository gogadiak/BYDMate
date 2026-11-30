package com.bydmate.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class RetroTabsTest {
    /** The app's bottom bar stays under both homes left (standard and Pro); none draws its own tabs. */
    @Test fun noHomeDrawsItsOwnTabs() {
        assertEquals(emptySet<HomeStyle>(), HomeStyle.entries.filter { drawsOwnTabs(it) }.toSet())
    }
}
