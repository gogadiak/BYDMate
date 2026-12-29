package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.design.GrDashboard
import org.junit.Assert.assertEquals
import org.junit.Test

class CarSceneTest {
    /** No choice saved, or one that is no longer offered: the dashboard stays as it was. */
    @Test fun dashboardFallsBackToBasic() {
        assertEquals(listOf(GrDashboard.BASIC, GrDashboard.BASIC, GrDashboard.CAR, GrDashboard.PANO, GrDashboard.ARC, GrDashboard.DUO, GrDashboard.LEO), listOf(null, "gone", "car", "pano", "arc", "duo", "leo").map(GrDashboard::fromId))
    }
}
