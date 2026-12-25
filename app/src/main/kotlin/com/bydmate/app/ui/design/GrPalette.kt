package com.bydmate.app.ui.design

import androidx.compose.ui.graphics.Color
import com.bydmate.app.R

/** Photo colour grading applied to the car photo. */
data class PhotoLook(val saturation: Float, val brightness: Float, val contrast: Float)

/** A colour scheme, after the owner's design (tools/graphite/design/CarPalettes.kt). */
data class GrPalette(
    val bg: Color,
    val bgGlow: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardEdge: Color,
    val cardEdgeTop: Color,
    val cardOuterGlow: Color,
    val divider: Color,
    val track: Color,
    val chip: Color,
    val chipEdge: Color,
    val inset: Color,
    val tabActive: Color,
    val tabActiveEdge: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val electric: Color,
    val fuel: Color,
    val fuelDeep: Color,
    val heat: Color,
    val cold: Color,
    val coldDeep: Color,
    val progressStart: Color,
    val progressEnd: Color,
    val playTop: Color,
    val playBottom: Color,
    val photoTint: Color,
    val photoShade: Color,
    val photoShadeBottom: Color,
    val look: PhotoLook,
    /** Selection and progress colour (media progress, equalizer, active menu bar); null = [electric]. */
    val accent: Color? = null,
    /** Header icons sit in a rounded tile tinted by the icon's own colour (the Onyx scheme, 2026-12-16). */
    val iconTiles: Boolean = false,
    /** Scales drawn as rows of dots, as Device Status+ draws its battery; set from [GrScales], not by a scheme. */
    val dotMeters: Boolean = false,
    /** The «Расход» chart as lines with a fading fill instead of columns; set from [GrChart], not by a scheme. */
    val lineCharts: Boolean = false,
)

/** A card header's icon: its own colour ([GrTint]), the scheme's grey when it has none. */
internal fun GrPalette.headerTint(icon: Int): Color = GrTint.header(icon) ?: textTertiary

/** The colour of selection and progress: the scheme's accent, else the electric colour. */
val GrPalette.highlight: Color get() = accent ?: electric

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
    val MUSIC = Color(0xFFF472B6)
    val VOLT = Color(0xFFFACC15)
    val INSULATION = Color(0xFF818CF8)
    val TIRES = Color(0xFF94E2D5)
    val TYRE_CARE = Color(0xFF9A8CFF)
    val OUTSIDE = Color(0xFFA3E635)
    val CABIN = Color(0xFF4CB8FF)

    private val HEADERS = mapOf(
        R.drawable.gr_ic_gauge to RANGE,
        R.drawable.gr_ic_power to RANGE,
        R.drawable.gr_ic_therm to THERM,
        R.drawable.gr_ic_droplet to MOTOR,
        R.drawable.gr_ic_chip to INVERTER,
        R.drawable.gr_ic_route to TRIP,
        R.drawable.gr_ic_navigation to TRIP,
        R.drawable.gr_ic_globe to GEO,
        R.drawable.gr_ic_clock to ALTITUDE,
        R.drawable.gr_ic_pin to PIN,
        R.drawable.gr_ic_note to MUSIC,
        R.drawable.gr_ic_bolt to VOLT,
        R.drawable.gr_ic_plug to VOLT,
        R.drawable.gr_ic_shield to INSULATION,
        R.drawable.gr_ic_wheel to TIRES,
        R.drawable.gr_ic_circle_dot to TYRE_CARE,
        R.drawable.gr_ic_battery to OUTSIDE,
        R.drawable.gr_ic_car to CABIN,
    )

    /** The colour of a card header's icon; null leaves the theme's grey. */
    fun header(icon: Int): Color? = HEADERS[icon]
}
