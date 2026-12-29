package com.bydmate.app.ui.design

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/* The app's look, chosen in Settings: the colour scheme, the card material, how scales and the chart are drawn. */

/** A colour scheme; [id] is stored, [title] shown as is. */
enum class GrScheme(val id: String, val title: String, val palette: GrPalette) {
    DIAK("diak", "DIAK", GrDiak),
    ONYX("onyx", "Onyx", GrOnyx),
    SOFT("soft", "Soft", GrSoft),
    DARK("dark", "Dark", GrDark),
    SILVER("silver", "Silver", GrSilver),
    ;

    companion object {
        /** A fresh install and a saved scheme that is no longer offered start on Soft. */
        fun fromId(id: String?): GrScheme = entries.firstOrNull { it.id == id } ?: SOFT
    }
}

/** The texture over every card's fill. [id] is stored. */
enum class GrMaterial(val id: String) {
    NONE("none"),
    SAND_FINE("sand_fine"),
    HONEYCOMB("honeycomb"),

    /** Contour lines of a topographic map, as the DIAK brand's dark background (owner, 2026-12-14). */
    TOPO("topo"),
    ;

    /** The name shown in Settings, in [lang]. */
    fun title(lang: GrLang): String = lang.words.materials[ordinal]

    companion object {
        /** A saved material that is no longer offered reads as fine sand. */
        fun fromId(id: String?): GrMaterial = entries.firstOrNull { it.id == id } ?: SAND_FINE
    }
}

/** The tab of the Location | Energy card (2.0.0; before, the card under «Двигатель»). [id] is stored. */
enum class GrCenterBottom(val id: String) {
    ENERGY("energy"),
    GEOGRAPHY("geography"),
    ;

    companion object {
        fun fromId(id: String?): GrCenterBottom = entries.firstOrNull { it.id == id } ?: ENERGY
    }
}

/** How the scales are drawn (owner, 2026-12-16): a solid bar or rows of dots (after Device Status+). */
enum class GrScales(val id: String) {
    BARS("bars"),
    DOTS("dots"),
    ;

    companion object {
        fun fromId(id: String?): GrScales = entries.firstOrNull { it.id == id } ?: BARS
    }
}

/** How the «Расход» chart is drawn (owner, 2026-12-16): columns or lines with a fading fill. */
enum class GrChart(val id: String) {
    COLUMNS("columns"),
    LINES("lines"),
    ;

    companion object {
        fun fromId(id: String?): GrChart = entries.firstOrNull { it.id == id } ?: COLUMNS
    }
}

/** What the «Климат» card's seat buttons do (owner, 2026-12-22): heat, or ventilate in blue. */
enum class GrSeats(val id: String) {
    HEAT("heat"),
    VENT("vent"),
    ;

    companion object {
        fun fromId(id: String?): GrSeats = entries.firstOrNull { it.id == id } ?: HEAT
    }
}

/** The dashboard's layout (owner, 2026-12-29); [id] is stored, [title] shown as is; [glow]: it gives light, its big figures of this weight. */
enum class GrDashboard(val id: String, val title: String, internal val glow: Int? = null) {
    /** The six cards of 2.0.0. */
    BASIC("basic", "Basic"),

    /** The car from above in the middle, its parts and buttons in their places. */
    CAR("car", "Car", 500),

    /** The range over a wide picture of the car, four cards under it. */
    PANO("pano", "Pano", 250),

    /** One big instrument around the range: battery and fuel as rows of dots, power and rpm inside them. */
    ARC("arc", "Arc", 600),

    /** Two instruments, power and rpm, the car between them. */
    DUO("duo", "Duo", 400),

    /** The car standing on its wheels, a plate with a line to each of its parts. */
    LEO("leo", "LEO", 600),
    ;

    companion object {
        fun fromId(id: String?): GrDashboard = entries.firstOrNull { it.id == id } ?: BASIC
    }
}

/** The card material in use; GrLookProvider provides it. */
val LocalGrMaterial = staticCompositionLocalOf { GrMaterial.NONE }

/**
 * The saved look. Snapshot state, so the home redraws live when a setting changes.
 * Stored in `bydmate_home` next to the home style.
 */
@Suppress("TooManyFunctions") // one setter per saved choice of the look
object GraphiteLookState {
    private const val PREFS = "bydmate_home"
    private const val KEY_DASHBOARD = "graphite_dashboard"
    private const val KEY_SCHEME = "graphite_scheme"
    private const val KEY_MATERIAL = "graphite_material"
    private const val KEY_SCALES = "graphite_scales"
    private const val KEY_CHART = "graphite_chart"
    private const val KEY_SEATS = "graphite_seats"
    private const val KEY_CENTER_BOTTOM = "graphite_center_bottom"
    private const val KEY_GALLERY_MAP = "graphite_gallery_map"
    private const val KEY_TRIP_TAB = "graphite_trip_tab"

    var dashboard: GrDashboard by mutableStateOf(GrDashboard.BASIC)
        private set
    var scheme: GrScheme by mutableStateOf(GrScheme.SOFT)
        private set
    var material: GrMaterial by mutableStateOf(GrMaterial.SAND_FINE)
        private set
    var scales: GrScales by mutableStateOf(GrScales.BARS)
        private set
    var chart: GrChart by mutableStateOf(GrChart.COLUMNS)
        private set
    var seats: GrSeats by mutableStateOf(GrSeats.HEAT)
        private set

    /** The scheme's palette with the chosen scales and chart, as the home and the cards read it. */
    val palette: GrPalette
        get() = scheme.palette.copy(dotMeters = scales == GrScales.DOTS, lineCharts = chart == GrChart.LINES)

    /** The card under «Двигатель»: energy use or geography. */
    var centerBottom: GrCenterBottom by mutableStateOf(GrCenterBottom.ENERGY)
        private set

    /** The Trip | Tyres card's tab: 0 Trip, 1 Tyres (owner, 2026-12-14). */
    var tripTab: Int by mutableStateOf(0)
        private set

    /** The photo card turns into the route guidance (and opens the navigator) while this is on. */
    var galleryMap: Boolean by mutableStateOf(true)
        private set

    /** Loads the saved look. */
    fun init(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            dashboard = GrDashboard.fromId(prefs.getString(KEY_DASHBOARD, null))
            scheme = GrScheme.fromId(prefs.getString(KEY_SCHEME, null))
            material = GrMaterial.fromId(prefs.getString(KEY_MATERIAL, null))
            scales = GrScales.fromId(prefs.getString(KEY_SCALES, null))
            chart = GrChart.fromId(prefs.getString(KEY_CHART, null))
            seats = GrSeats.fromId(prefs.getString(KEY_SEATS, null))
            centerBottom = GrCenterBottom.fromId(prefs.getString(KEY_CENTER_BOTTOM, null))
            galleryMap = prefs.getBoolean(KEY_GALLERY_MAP, true)
            tripTab = prefs.getInt(KEY_TRIP_TAB, 0).coerceIn(0, 1)
        }
    }

    fun selectDashboard(context: Context, value: GrDashboard) {
        dashboard = value
        prefs(context).edit().putString(KEY_DASHBOARD, value.id).apply()
    }

    fun selectScheme(context: Context, value: GrScheme) {
        scheme = value
        prefs(context).edit().putString(KEY_SCHEME, value.id).apply()
        // DIAK is the brand's map background: its contour lines come with it (another material stays choosable).
        if (value == GrScheme.DIAK) selectMaterial(context, GrMaterial.TOPO)
        // Onyx is drawn after Device Status+: its dots and lines come with it (bars stay choosable).
        if (value == GrScheme.ONYX) {
            selectScales(context, GrScales.DOTS)
            selectChart(context, GrChart.LINES)
        }
    }

    fun selectScales(context: Context, value: GrScales) {
        scales = value
        prefs(context).edit().putString(KEY_SCALES, value.id).apply()
    }

    fun selectChart(context: Context, value: GrChart) {
        chart = value
        prefs(context).edit().putString(KEY_CHART, value.id).apply()
    }

    fun selectSeats(context: Context, value: GrSeats) {
        seats = value
        prefs(context).edit().putString(KEY_SEATS, value.id).apply()
    }

    fun selectMaterial(context: Context, value: GrMaterial) {
        material = value
        prefs(context).edit().putString(KEY_MATERIAL, value.id).apply()
    }

    fun selectCenterBottom(context: Context, value: GrCenterBottom) {
        centerBottom = value
        prefs(context).edit().putString(KEY_CENTER_BOTTOM, value.id).apply()
    }

    fun selectTripTab(context: Context, tab: Int) {
        tripTab = tab.coerceIn(0, 1)
        prefs(context).edit().putInt(KEY_TRIP_TAB, tripTab).apply()
    }

    fun selectGalleryMap(context: Context, on: Boolean) {
        galleryMap = on
        prefs(context).edit().putBoolean(KEY_GALLERY_MAP, on).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
