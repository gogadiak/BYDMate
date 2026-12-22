package com.bydmate.app.data.vehicle

import com.bydmate.app.data.nativestack.FidCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The fallback channel's dev=1023 front seat states: heat only at the validated fids (#441); ventilation read at
 * whatever fid the car's catalog names (read only, for the home's vent buttons, 2.1.3).
 */
class FrontSeatStateTest {

    private val catalog = FidCatalog.parse(
        """
        Setting.SET_DRIVER_SEAT_HEATING_STATE=1335885835
        Setting.SET_PASSENGER_SEAT_HEATING_STATE=1335885843
        Setting.SET_DRIVER_SEAT_VENTILATING_STATE=1335885819
        Setting.SET_PASSENGER_SEAT_VENTILATING_STATE=1335885827
        """.trimIndent(),
    )

    @Test
    fun `heat at its validated fids, ventilation at the catalog's`() {
        assertEquals(1335885835, FrontSeatState.stateFid(catalog, SeatGroup.DRIVER_HEAT))
        assertEquals(1335885843, FrontSeatState.stateFid(catalog, SeatGroup.PASSENGER_HEAT))
        assertEquals(1335885819, FrontSeatState.stateFid(catalog, SeatGroup.DRIVER_VENT))
        assertEquals(1335885827, FrontSeatState.stateFid(catalog, SeatGroup.PASSENGER_VENT))
    }

    @Test
    fun `no catalog, or a symbol it lacks, reads nothing`() {
        assertNull(FrontSeatState.stateFid(null, SeatGroup.DRIVER_VENT))
        assertNull(FrontSeatState.stateFid(FidCatalog.parse("Setting.SET_DRIVER_SEAT_HEATING_STATE=1335885835"), SeatGroup.DRIVER_VENT))
    }

    @Test
    fun `the catalog keeps the ventilation symbols, front state and the rear probe`() {
        val wanted = com.bydmate.app.data.nativestack.FidCatalogManager.wantedSymbols()
        for (s in listOf(
            "Setting.SET_DRIVER_SEAT_VENTILATING_STATE", "Setting.SET_PASSENGER_SEAT_VENTILATING_STATE",
            "Setting.SET_REAR_LEFT_SEAT_VENTILATING_STATE", "Setting.SET_REAR_RIGHT_SEAT_VENTILATING_STATE_SET",
        )) assertEquals(s, true, s in wanted)
    }
}
