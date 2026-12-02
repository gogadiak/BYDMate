package com.bydmate.app.ui.home.graphite

import androidx.compose.ui.graphics.Color
import com.bydmate.app.R

/**
 * Every pictogram on the dashboard in a colour of its own (owner, 2026-12-02): battery green and fuel
 * orange come from the palette, the rest from here. Values keep their meaning colours (green normal,
 * orange raised, red critical); only the icons are tinted.
 */
internal object GrTint {
    val RANGE = Color(0xFF5EEAD4)
    val THERM = Color(0xFFFF7A59)
    val MOTOR = Color(0xFFA78BFA)
    val INVERTER = Color(0xFFE879F9)
    val TRIP = Color(0xFF60A5FA)
    val GEO = Color(0xFF38BDF8)
    val ALTITUDE = Color(0xFFF5B83D)
    val PIN = Color(0xFFFB7185)
    val WEATHER = Color(0xFF7DD3FC)
    val MUSIC = Color(0xFFF472B6)
    val VOLT = Color(0xFFFACC15)
    val INSULATION = Color(0xFF818CF8)
    val TIRES = Color(0xFF94E2D5)
    val OUTSIDE = Color(0xFFA3E635)
    val CABIN = Color(0xFF4CB8FF)

    /** The colour of a card header's icon; null leaves the theme's grey. */
    fun header(icon: Int): Color? = when (icon) {
        R.drawable.gr_ic_gauge -> RANGE
        R.drawable.gr_ic_therm -> THERM
        R.drawable.gr_ic_route -> TRIP
        R.drawable.gr_ic_globe -> GEO
        R.drawable.gr_ic_wx_cloud -> WEATHER
        R.drawable.gr_ic_note -> MUSIC
        R.drawable.gr_ic_wheel -> TIRES
        R.drawable.gr_ic_car -> CABIN
        else -> null
    }
}
