package com.bydmate.app.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSectionOrderTest {
    @Test
    fun appearanceComesRightBeforeApp() {
        val names = SettingsSection.values().map { it.name }
        assertEquals(names.indexOf("APP") - 1, names.indexOf("APPEARANCE"))
    }

    /** «Батарея» (cells, 12 V) sits under «Мой автомобиль»: both are about the car itself. */
    @Test
    fun batteryComesRightAfterMyCar() {
        val names = SettingsSection.values().map { it.name }
        assertEquals(names.indexOf("MY_CAR") + 1, names.indexOf("BATTERY"))
    }
}
