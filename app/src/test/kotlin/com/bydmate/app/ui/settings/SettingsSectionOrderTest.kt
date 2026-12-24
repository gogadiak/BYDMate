package com.bydmate.app.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSectionOrderTest {
    /** Four tabs, each fits the car's screen without scrolling (owner, 2026-12-24). */
    @Test
    fun fourTabs() = assertEquals(listOf("CAR", "HUD", "APPEARANCE", "APP"), SettingsSection.entries.map { it.name })
}
