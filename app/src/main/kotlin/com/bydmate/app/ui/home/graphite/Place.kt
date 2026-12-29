package com.bydmate.app.ui.home.graphite

import android.location.Location
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.design.LocalGrLang
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/* ---------------------------------------------------------------- where the car is, from GPS (owner, 2026-12-01) */

/** A heading is only trusted while moving: GPS bearing at a standstill is noise. */
private const val MOVING_MPS = 1.5f

/** A fix older than this counts as lost (the dot goes grey). */
private const val FIX_STALE_MS = 30_000L

/** GPS altitude jitters by several metres: a change counts once it passes this. */
internal const val CLIMB_DEAD_BAND_M = 10.0

/**
 * Metres up and down in the trip so far, from GPS altitudes; [refM] is the altitude the next change is measured from.
 * Standing, the reference follows the altitude without counting: a parked GPS drifts.
 */
internal data class Climb(val upM: Double = 0.0, val downM: Double = 0.0, val refM: Double? = null) {
    fun after(altM: Double, moving: Boolean): Climb {
        val ref = refM ?: return copy(refM = altM)
        val d = altM - ref
        return when {
            !moving -> copy(refM = altM)
            d >= CLIMB_DEAD_BAND_M -> copy(upM = upM + d, refM = altM)
            d <= -CLIMB_DEAD_BAND_M -> copy(downM = downM - d, refM = altM)
            else -> this
        }
    }
}

/**
 * The last trusted heading and the trip's climb, process-wide so leaving the home keeps them. Fed by [LiveTrip] from
 * TrackingService's GPS fixes (every 2 s / 8 m), whatever is on screen; a new trip ([tripKey]) starts the climb over.
 */
internal object GeoTrail {
    private var heading: Float? = null
    private var tripKey: Long? = null
    private val climb = MutableStateFlow<Climb?>(null)

    @Synchronized
    fun add(location: Location, tripKey: Long?) {
        val moving = location.moving()
        if (moving) heading = location.bearing
        if (tripKey != this.tripKey) {
            this.tripKey = tripKey
            climb.value = tripKey?.let { Climb() }
        }
        if (location.hasAltitude()) climb.value = climb.value?.after(location.altitude, moving)
    }

    /** The heading while moving last, null before the first. */
    @Synchronized
    fun lastHeading(): Float? = heading

    /** The open trip's climb; null with no trip open. */
    fun climbs(): StateFlow<Climb?> = climb
}

/** The heading to show: the fix's while [moving], else the last trusted one. */
private fun headingOf(loc: Location?): Float? = if (loc.moving()) loc?.bearing else GeoTrail.lastHeading()

private fun Location?.moving(): Boolean = this != null && hasBearing() && hasSpeed() && speed >= MOVING_MPS

/** Which of the eight directions [bearing] (0 = north, clockwise) points to: 0 = N … 7 = NW. */
internal fun compassPoint(bearing: Float): Int = (((bearing % 360f + 360f) % 360f + 22.5f) / 45f).toInt() % 8

/** Names of [compassPoint]'s eight directions. */
private val DIRECTIONS = intArrayOf(
    R.string.home_gr_dir_n, R.string.home_gr_dir_ne, R.string.home_gr_dir_e, R.string.home_gr_dir_se,
    R.string.home_gr_dir_s, R.string.home_gr_dir_sw, R.string.home_gr_dir_w, R.string.home_gr_dir_nw,
)

/** Where the car heads: the [bearing] a compass turns by, its [degrees], its name («Northeast») and [letters] («NE»). */
internal class Heading(val bearing: Float, val degrees: String, val direction: String, val letters: String)

/** Where the car is, ready to show: the [altitude] in metres; null = not known. [fresh]: the fix is not older than [FIX_STALE_MS]. */
internal class Place(val altitude: String, val climb: Climb?, val heading: Heading?, val moving: Boolean, val coordinates: String, val fresh: Boolean)

@Composable
internal fun rememberPlace(): Place {
    val location by TrackingService.lastLocation.collectAsStateWithLifecycle()
    val climb by GeoTrail.climbs().collectAsStateWithLifecycle()
    val loc = location
    val heading = headingOf(loc)?.let {
        val point = compassPoint(it)
        Heading(it, grDeg(it.roundToInt() % 360, LocalGrLang.current), stringResource(DIRECTIONS[point]), letters(point))
    }
    // Owner (2026-12-02): no thousands separator, «1015» reads better next to the ridge than «1,015».
    val altitude = loc?.takeIf { it.hasAltitude() }?.altitude?.roundToInt()?.toString() ?: "—"
    return Place(altitude, climb, heading, loc.moving(), coordinates(loc), fresh = loc != null && LocalGrClock.current() - loc.time < FIX_STALE_MS)
}

/** Between two sides north or south is named first. */
@Composable
private fun letters(point: Int): String {
    val names = listOf(R.string.home_gr_cmp_n, R.string.home_gr_cmp_e, R.string.home_gr_cmp_s, R.string.home_gr_cmp_w).map { stringResource(it) }
    return if (point % 2 == 0) names[point / 2] else names[if (point in 3..5) 2 else 0] + names[if (point < 4) 1 else 3]
}

@Composable
private fun coordinates(loc: Location?): String {
    if (loc == null) return stringResource(R.string.home_gr_geo_no_fix)
    val lang = LocalGrLang.current
    val lat = stringResource(if (loc.latitude >= 0) R.string.home_gr_lat_n else R.string.home_gr_lat_s, grDec(abs(loc.latitude), 4, lang))
    val lon = stringResource(if (loc.longitude >= 0) R.string.home_gr_lon_e else R.string.home_gr_lon_w, grDec(abs(loc.longitude), 4, lang))
    return "$lat · $lon"
}
