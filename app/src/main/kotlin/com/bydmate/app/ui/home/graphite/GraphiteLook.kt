package com.bydmate.app.ui.home.graphite

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/*
 * The Graphite home's own look, chosen in Settings › Приложение › «Главный экран» › Graphite:
 * the colour scheme, the card material, the relief and the 2.5D edges. The rest of the app keeps
 * the skin from «Цвета приложения».
 */

/** A colour scheme of the Graphite home; [id] is stored, [title] shown as is. */
enum class GrScheme(val id: String, val title: String, val palette: GrPalette) {
    SOFT("soft", "Soft", GrSoft),
    DARK("dark", "Dark", GrDark),
    EDGE("edge", "Edge", GrEdge),
    MOCHA("mocha", "Mocha", GrMocha),
    GREY("grey", "Grey", GrGrey),
    SILVER("silver", "Silver", GrSilver),
    DIAK("diak", "DIAK", GrDiak),
    ONYX("onyx", "Onyx", GrOnyx),
    SUEDE("suede", "Suede", GrSuede),
    ;

    companion object {
        /** Schemes of 1.0.x that BYD Friend 2.0.0 dropped (owner, 2026-12-09): a saved one becomes Dark. */
        private val REMOVED = setOf("hub", "one", "code", "dilink")

        // Owner (2026-12-02): a fresh install starts on Soft, fine sand, 2.5D edges on.
        fun fromId(id: String?): GrScheme = entries.firstOrNull { it.id == id } ?: if (id in REMOVED) DARK else SOFT
    }
}

/** The surface of every card: a texture over the fill (glass, frosted glass, piano black: a glare over the content). [id] is stored. */
enum class GrMaterial(val id: String) {
    NONE("none"),
    GLASS("glass"),
    FROSTED_GLASS("frosted_glass"),
    PIANO_BLACK("piano_black"),
    METAL("metal"),
    TITANIUM("titanium"),
    SAND_FINE("sand_fine"),
    CONCRETE("concrete"),
    HONEYCOMB("honeycomb"),
    DARK_WOOD("dark_wood"),

    /** Contour lines of a topographic map, as the DIAK brand's dark background (owner, 2026-12-14). */
    TOPO("topo"),
    ;

    /** The name shown in Settings, in [lang]. */
    fun title(lang: GrLang): String = lang.words.materials[ordinal]

    /** The Russian name. */
    val title: String get() = title(GrLang.RU)

    companion object {
        /** The materials offered in Settings (owner, 2.0.3: the other seven dropped). */
        val OFFERED: List<GrMaterial> = listOf(NONE, SAND_FINE, HONEYCOMB, TOPO)

        /** A saved material that is no longer offered (coarse sand of 1.0.x included) reads as fine sand. */
        fun fromId(id: String?): GrMaterial = OFFERED.firstOrNull { it.id == id } ?: SAND_FINE
    }
}

/** How the cards are shaped by light. [id] is stored. */
enum class GrRelief(val id: String) {
    FLAT("flat"),
    CONVEX("convex"),
    CONCAVE("concave"),
    ;

    /** The name shown in Settings, in [lang]. */
    fun title(lang: GrLang): String = lang.words.reliefs[ordinal]

    /** The Russian name. */
    val title: String get() = title(GrLang.RU)

    companion object {
        fun fromId(id: String?): GrRelief = entries.firstOrNull { it.id == id } ?: FLAT
    }
}

/** The Graphite home's type: Inter everywhere, or DiLink — Roboto text with Rajdhani numerals. [id] is stored. */
enum class GrFont(val id: String, val title: String) {
    INTER("inter", "Inter"),
    DILINK("dilink", "DiLink"),
    ;

    companion object {
        fun fromId(id: String?): GrFont = entries.firstOrNull { it.id == id } ?: INTER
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

/** Material, relief and 2.5D edges of the cards; the default is the plain look. */
data class GrLook(
    val material: GrMaterial = GrMaterial.NONE,
    val relief: GrRelief = GrRelief.FLAT,
    val edges25d: Boolean = false,
)

/** The card look of the Graphite home; GraphiteHome provides it. */
val LocalGrLook = staticCompositionLocalOf { GrLook() }

/** The scheme for a saved app skin from 4.4.1.7–4.4.1.8, when the skin was one of the Graphite ones. */
fun schemeFromLegacySkin(skinId: String?): GrScheme? = when (skinId) {
    "graphite_soft" -> GrScheme.SOFT
    "graphite_dark" -> GrScheme.DARK
    "graphite_edge" -> GrScheme.EDGE
    "graphite_mocha" -> GrScheme.MOCHA
    "graphite_hub", "graphite_one", "graphite_code" -> GrScheme.DARK // schemes dropped in 2.0.0
    else -> null
}

/**
 * The saved Graphite look. Snapshot state, so the home redraws live when a setting changes.
 * Stored in `bydmate_home` next to the home style.
 */
@Suppress("TooManyFunctions") // one setter per saved choice of the look
object GraphiteLookState {
    private const val PREFS = "bydmate_home"
    private const val KEY_SCHEME = "graphite_scheme"
    private const val KEY_MATERIAL = "graphite_material"
    private const val KEY_RELIEF = "graphite_relief"
    private const val KEY_EDGES = "graphite_edges25d"
    private const val KEY_FONT = "graphite_font"
    private const val KEY_SCALES = "graphite_scales"
    private const val KEY_CHART = "graphite_chart"
    private const val KEY_SEATS = "graphite_seats"
    private const val KEY_CENTER_BOTTOM = "graphite_center_bottom"
    private const val KEY_GALLERY_MAP = "graphite_gallery_map"
    private const val KEY_TRIP_TAB = "graphite_trip_tab"
    private const val KEY_CLIMATE_TAB = "graphite_climate_tab"

    // The app skin's file (SkinState): read once here to move a Graphite skin over.
    private const val SKIN_PREFS = "bydmate_skin"
    private const val SKIN_KEY = "skin_id"
    private const val CLASSIC_SKIN = "classic"

    var scheme: GrScheme by mutableStateOf(GrScheme.SOFT)
        private set
    var material: GrMaterial by mutableStateOf(GrMaterial.SAND_FINE)
        private set
    var relief: GrRelief by mutableStateOf(GrRelief.FLAT)
        private set
    var edges25d: Boolean by mutableStateOf(false)
        private set
    var font: GrFont by mutableStateOf(GrFont.INTER)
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

    /** The Climate | Weather card's tab: 0 Climate, 1 Weather (owner, 2026-12-14). */
    var climateTab: Int by mutableStateOf(0)
        private set

    /** The photo card turns into the route guidance (and opens the navigator) while this is on. */
    var galleryMap: Boolean by mutableStateOf(true)
        private set

    val look: GrLook get() = GrLook(material, relief, edges25d)

    /**
     * Loads the saved look. A Graphite app skin saved by an older version becomes the Graphite
     * scheme, and the app skin is rewritten to Classic (SkinState already shows Classic for it).
     */
    fun init(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val skins = context.getSharedPreferences(SKIN_PREFS, Context.MODE_PRIVATE)
            schemeFromLegacySkin(skins.getString(SKIN_KEY, null))?.let { legacy ->
                prefs.edit().putString(KEY_SCHEME, legacy.id).apply()
                skins.edit().putString(SKIN_KEY, CLASSIC_SKIN).apply()
            }
            scheme = GrScheme.fromId(prefs.getString(KEY_SCHEME, null))
            material = GrMaterial.fromId(prefs.getString(KEY_MATERIAL, null))
            // Owner (2.0.3): flat cards, no 2.5D edges and Inter only; the choices left Settings.
            relief = GrRelief.FLAT
            edges25d = false
            font = GrFont.INTER
            scales = GrScales.fromId(prefs.getString(KEY_SCALES, null))
            chart = GrChart.fromId(prefs.getString(KEY_CHART, null))
            seats = GrSeats.fromId(prefs.getString(KEY_SEATS, null))
            centerBottom = GrCenterBottom.fromId(prefs.getString(KEY_CENTER_BOTTOM, null))
            galleryMap = prefs.getBoolean(KEY_GALLERY_MAP, true)
            tripTab = prefs.getInt(KEY_TRIP_TAB, 0).coerceIn(0, 1)
            climateTab = prefs.getInt(KEY_CLIMATE_TAB, 0).coerceIn(0, 1)
        }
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

    fun selectRelief(context: Context, value: GrRelief) {
        relief = value
        prefs(context).edit().putString(KEY_RELIEF, value.id).apply()
    }

    fun selectEdges25d(context: Context, on: Boolean) {
        edges25d = on
        prefs(context).edit().putBoolean(KEY_EDGES, on).apply()
    }

    fun selectCenterBottom(context: Context, value: GrCenterBottom) {
        centerBottom = value
        prefs(context).edit().putString(KEY_CENTER_BOTTOM, value.id).apply()
    }

    fun selectTripTab(context: Context, tab: Int) {
        tripTab = tab.coerceIn(0, 1)
        prefs(context).edit().putInt(KEY_TRIP_TAB, tripTab).apply()
    }

    fun selectClimateTab(context: Context, tab: Int) {
        climateTab = tab.coerceIn(0, 1)
        prefs(context).edit().putInt(KEY_CLIMATE_TAB, climateTab).apply()
    }

    fun selectGalleryMap(context: Context, on: Boolean) {
        galleryMap = on
        prefs(context).edit().putBoolean(KEY_GALLERY_MAP, on).apply()
    }

    fun selectFont(context: Context, value: GrFont) {
        font = value
        prefs(context).edit().putString(KEY_FONT, value.id).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
