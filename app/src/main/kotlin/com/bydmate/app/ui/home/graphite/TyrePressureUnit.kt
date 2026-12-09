package com.bydmate.app.ui.home.graphite

/**
 * Display unit for tyre pressure readings (bar vs psi).
 * Car sensors report pressure in kPa; callers convert kPa -> bar before calling [convert].
 */
object TyrePressureUnit {
    enum class Unit { BAR, PSI }

    const val SETTING_BAR = "bar"
    const val SETTING_PSI = "psi"
    private const val PSI_PER_BAR = 14.503773773

    /** BYD Friend 2.0.0: the unit choice left Settings, pressures are always in bar (a saved «psi» is ignored). */
    @Suppress("UNUSED_PARAMETER")
    fun fromSetting(value: String?): Unit = Unit.BAR

    fun convert(bar: Double, unit: Unit): Double = when (unit) {
        Unit.BAR -> bar
        Unit.PSI -> bar * PSI_PER_BAR
    }
}
