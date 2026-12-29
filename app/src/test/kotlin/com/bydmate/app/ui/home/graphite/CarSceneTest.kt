package com.bydmate.app.ui.home.graphite

import com.bydmate.app.ui.design.GrDashboard
import org.junit.Assert.assertEquals
import org.junit.Test

class CarSceneTest {
    private val drive = homeSample().data

    /** The dots run to the motors on a drive, back on recovery and on the charger, whatever sign the charger's power has. */
    @Test fun powerFlow() {
        assertEquals(listOf(1, -1, 0, 0), listOf(18, -42, 0, null).map { drive.powerFlow(it) })
        assertEquals(listOf(-1, -1), listOf(74, -74).map { drive.copy(chargingStatus = 2).powerFlow(it) })
    }

    /** No choice saved, or one that is no longer offered: the dashboard stays as it was. */
    @Test fun dashboardFallsBackToBasic() {
        assertEquals(listOf(GrDashboard.BASIC, GrDashboard.BASIC, GrDashboard.CAR, GrDashboard.PANO, GrDashboard.ARC, GrDashboard.DUO, GrDashboard.LEO), listOf(null, "gone", "car", "pano", "arc", "duo", "leo").map(GrDashboard::fromId))
    }
}
