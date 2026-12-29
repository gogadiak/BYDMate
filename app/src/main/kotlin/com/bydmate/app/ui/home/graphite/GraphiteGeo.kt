package com.bydmate.app.ui.home.graphite

import android.location.Location
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/* ---------------------------------------------------------------- «Geography» (owner, 2026-12-01) */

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

/** The compass's side and the column it stands in, mockup px. */
private const val COMPASS = 240f
private const val COMPASS_COL = 280f

/** The compass of [LocationRow]. */
private const val COMPASS_SMALL = 182f

/** The direction under the rose: a grey tile 248 wide (16 clear of the column's sides), 12 + 39 + 12. */
private const val MOTION_LINE = 39f
private const val TILE_PAD = 12f
private const val DIR_TILE_W = COMPASS_COL - 32f
private const val DIR_TILE = TILE_PAD + MOTION_LINE + TILE_PAD

/**
 * Both tiles hang this far below the stack (owner, 2026-12-10): the direction's tile starts 8 under the
 * rose, and the coordinates' tile ends level with it, their text lines on one line 4 above the stack's end.
 */
private const val TILE_DROP = 8f

/** The compass column's stack: rose and the direction's tile. The right column spans the same height, so
 * the altitude starts level with the rose and the coordinates sit on the direction's line (owner, 2.0.1). */
private const val LOCATION_STACK = COMPASS + DIR_TILE

/** Names of [compassPoint]'s eight directions. */
private val DIRECTIONS = intArrayOf(
    R.string.home_gr_dir_n, R.string.home_gr_dir_ne, R.string.home_gr_dir_e, R.string.home_gr_dir_se,
    R.string.home_gr_dir_s, R.string.home_gr_dir_sw, R.string.home_gr_dir_w, R.string.home_gr_dir_nw,
)

/**
 * «Location» tab (owner, 2026-12-09): a compass rose with the heading's needle (red to it, blue
 * behind) and the direction under it (owner, 2026-12-10); beside it the altitude (the hero) over a faint ridge,
 * the coordinates and the GPS state.
 */
@Composable
internal fun LocationPane() {
    val p = LocalGr.current
    val location by TrackingService.lastLocation.collectAsStateWithLifecycle()
    val climb by GeoTrail.climbs().collectAsStateWithLifecycle()
    val loc = location
    val fresh = loc != null && LocalGrClock.current() - loc.time < FIX_STALE_MS
    val moving = loc.moving()
    val bearing = headingOf(loc)
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.width(px(COMPASS_COL)).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            CompassRose(bearing, COMPASS)
            Direction(moving, bearing, Modifier.offset(y = px(TILE_DROP)))
        }
        Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = px(32))) {
            // The ridges as in 1.0.4–1.0.7 (owner, 2.0.1): lower than 2.0.0's, so the «m» stays clear.
            Mountains(Modifier.align(Alignment.TopEnd).padding(top = px(4)).size(px(200), px(92)))
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth().height(px(LOCATION_STACK)),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AltitudeBlock(loc, climb)
                // 2 px further in than the altitude: 34 from the divider, as the card's 34 on the right.
                CoordinatesBlock(loc, fresh, Modifier.padding(start = px(2)).offset(y = px(TILE_DROP)))
            }
        }
    }
}

/** Where the car is and heads: metres above the sea and the heading as letters («NE»); null = not known. */
internal class Place(val altitude: Int?, val heading: String?)

@Composable
internal fun rememberPlace(): Place {
    val location by TrackingService.lastLocation.collectAsStateWithLifecycle()
    val (n, e, s, w) = listOf(R.string.home_gr_cmp_n, R.string.home_gr_cmp_e, R.string.home_gr_cmp_s, R.string.home_gr_cmp_w).map { stringResource(it) }
    val points = listOf(n, n + e, e, s + e, s, s + w, w, n + w)
    return Place(location?.takeIf { it.hasAltitude() }?.altitude?.roundToInt(), headingOf(location)?.let { points[compassPoint(it)] })
}

/** The compass beside the altitude, the heading named over it (the Car dashboard's card). */
@Composable
internal fun LocationRow(modifier: Modifier) {
    val location by TrackingService.lastLocation.collectAsStateWithLifecycle()
    val climb by GeoTrail.climbs().collectAsStateWithLifecycle()
    val bearing = headingOf(location)
    val title = bearing?.let { stringResource(DIRECTIONS[compassPoint(it)]) } ?: stringResource(R.string.home_gr_geo_altitude)
    Row(modifier, Arrangement.spacedBy(px(26)), Alignment.CenterVertically) {
        CompassRose(bearing, COMPASS_SMALL)
        AltitudeBlock(location, climb, title)
    }
}

/**
 * The direction in a grey tile (owner, 2026-12-10): moving, the green arrow and the heading in white;
 * standing, the P and the last heading in grey; «Standing» while no heading is known.
 */
@Composable
private fun Direction(moving: Boolean, bearing: Float?, modifier: Modifier) {
    val p = LocalGr.current
    Row(
        modifier.width(px(DIR_TILE_W)).height(px(DIR_TILE)).grTile(p.textSecondary, grey = true).padding(horizontal = px(TILE_PAD)),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        GrIcon(if (moving) R.drawable.gr_ic_navigation else R.drawable.gr_ic_parking, 24f, if (moving) p.electric else p.textSecondary)
        Spacer(Modifier.width(px(10)))
        FitText(
            stringResource(if (bearing != null) DIRECTIONS[compassPoint(bearing)] else R.string.home_gr_geo_parked),
            grStyle(GrType.LABEL, GrType.W_LABEL, color = if (moving) p.textPrimary else p.textSecondary, tnum = false),
            GrType.LABEL, 22f, Modifier.weight(1f, fill = false).cssLine(MOTION_LINE), lineBox = true,
        )
    }
}

@Composable
private fun LabelRow(icon: Int, tint: Color, text: String, modifier: Modifier = Modifier) {
    val p = LocalGr.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, 30f, tint)
        Spacer(Modifier.width(px(10)))
        Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
    }
}

@Composable
private fun AltitudeBlock(loc: Location?, climb: Climb?, title: String = stringResource(R.string.home_gr_geo_altitude)) {
    val p = LocalGr.current
    val m = stringResource(R.string.home_gr_geo_m)
    Column {
        LabelRow(R.drawable.gr_ic_mountain, GrTint.ALTITUDE, title)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                // Owner (2026-12-02): no thousands separator, «1015» reads better next to the ridge than «1,015».
                loc?.takeIf { it.hasAltitude() }?.altitude?.roundToInt()?.toString() ?: "—", maxLines = 1, softWrap = false,
                style = grStyle(GrType.HERO, GrType.W_HERO, -3f, p.textPrimary),
                modifier = Modifier.cssLine(GrType.HERO),
            )
            Text(
                stringResource(R.string.home_gr_geo_m), maxLines = 1, softWrap = false,
                style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false),
                modifier = Modifier.padding(start = px(10), bottom = px(16)),
            )
        }
        // The trip's metres up and down (owner, 2026-12-17), as the 1.0.x climb line: green up, blue down; no
        // thousands separator, as the altitude.
        climb?.let { c ->
            val text = buildAnnotatedString {
                withStyle(SpanStyle(color = p.electric)) { append("↑ ${c.upM.roundToInt()} $m") }
                append("   ")
                withStyle(SpanStyle(color = p.cold)) { append("↓ ${c.downM.roundToInt()} $m") }
            }
            FitText(text, grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary), GrType.LABEL, 22f, Modifier)
        }
    }
}

/**
 * The coordinates in a grey tile across the column (owner, 2026-12-10): inside, the header and the
 * coordinates as one block as wide as the wider of them, centred, so «GPS · OK» ends on the last letter.
 */
@Composable
private fun CoordinatesBlock(loc: Location?, fresh: Boolean, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val text = if (loc == null) stringResource(R.string.home_gr_geo_no_fix) else {
        val lat = stringResource(if (loc.latitude >= 0) R.string.home_gr_lat_n else R.string.home_gr_lat_s, grDec(abs(loc.latitude), 4, lang))
        val lon = stringResource(if (loc.longitude >= 0) R.string.home_gr_lon_e else R.string.home_gr_lon_w, grDec(abs(loc.longitude), 4, lang))
        "$lat · $lon"
    }
    Box(
        modifier.fillMaxWidth().grTile(p.textSecondary, grey = true).padding(horizontal = px(16), vertical = px(TILE_PAD)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.width(IntrinsicSize.Max)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LabelRow(R.drawable.gr_ic_pin, GrTint.PIN, stringResource(R.string.home_gr_geo_coords), Modifier.weight(1f))
                Spacer(Modifier.width(px(12)))
                GrIcon(R.drawable.gr_ic_satellite, 24f, p.textSecondary)
                Spacer(Modifier.width(px(8)))
                Text(
                    buildAnnotatedString {
                        append("GPS · ")
                        withStyle(SpanStyle(color = if (fresh) p.electric else p.textTertiary)) { append(if (fresh) "OK" else "—") }
                    },
                    maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
                )
            }
            FitText(text, grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, 22f, Modifier.padding(top = px(4)).cssLine(MOTION_LINE))
        }
    }
}

/**
 * The rose, [side] mockup px, drawn in a 240 box: a dial with no fill of its own (owner, 2.0.1), 5° ticks (every 30° longer, N red), an eight-point star, the
 * letters, and the needle with a hub. Heading up (owner, 2.0.10): the needle stands still, red up to where the car goes, blue
 * behind, and the dial turns by [bearing] under it, its letters upright. No bearing: north up, no needle.
 */
@Composable
private fun CompassRose(bearing: Float?, side: Float) {
    val p = LocalGr.current
    val measurer = rememberTextMeasurer()
    val letters = listOf(
        stringResource(R.string.home_gr_cmp_n), stringResource(R.string.home_gr_cmp_e),
        stringResource(R.string.home_gr_cmp_s), stringResource(R.string.home_gr_cmp_w),
    )
    val north = grStyle(28f * side / COMPASS, 600, color = p.heat, tnum = false)
    val other = grStyle(26f * side / COMPASS, 600, color = p.textSecondary, tnum = false)
    val layouts = remember(letters, p) {
        letters.mapIndexed { i, l -> measurer.measure(l, if (i == 0) north else other) }
    }
    val line = p.textSecondary
    Canvas(Modifier.size(px(side))) {
        val k = size.width / COMPASS
        fun pt(r: Float, a: Double) = Offset(120 * k + r * k * sin(a).toFloat(), 120 * k - r * k * cos(a).toFloat())
        val c = Offset(120 * k, 120 * k)
        val turn = -(bearing ?: 0f)
        drawCircle(line.copy(alpha = 0.22f), 116 * k, c, style = Stroke(2.5f * k))
        rotate(turn, c) { dial(line, p.heat, ::pt, c, k) }
        // Letters by their baselines as the mockup sets them: N (120, 48), E (194, 129), S (120, 210), W (46, 129); each
        // goes round with the dial and stays upright.
        val spots = listOf(Offset(120f, 48f), Offset(194f, 129f), Offset(120f, 210f), Offset(46f, 129f))
        layouts.forEachIndexed { i, l ->
            val mid = Offset(spots[i].x * k, spots[i].y * k - l.firstBaseline + l.size.height / 2f)
            val at = c + (mid - c).turned(turn)
            drawText(l, topLeft = Offset(at.x - l.size.width / 2f, at.y - l.size.height / 2f))
        }
        if (bearing != null) {
            val head = Path().apply {
                val tip = pt(78f, 0.0); val l = pt(10f, PI / 2); val r = pt(10f, -PI / 2)
                moveTo(tip.x, tip.y); lineTo(l.x, l.y); lineTo(r.x, r.y); close()
            }
            val tail = Path().apply {
                val tip = pt(78f, PI); val l = pt(10f, PI / 2); val r = pt(10f, -PI / 2)
                moveTo(tip.x, tip.y); lineTo(l.x, l.y); lineTo(r.x, r.y); close()
            }
            drawPath(tail, p.cold)
            drawPath(head, p.heat)
        }
        drawCircle(p.cardTop, 11 * k, c)
        drawCircle(line, 11 * k, c, style = Stroke(3 * k))
    }
}

/** The turning part of the rose: rings, ticks (N red) and the star, north up. */
private fun DrawScope.dial(line: Color, north: Color, pt: (Float, Double) -> Offset, c: Offset, k: Float) {
    drawCircle(line.copy(alpha = 0.10f), 96 * k, c, style = Stroke(1.5f * k))
    for (i in 0 until 72) {
        val a = i * 5 * PI / 180
        val major = i % 6 == 0
        val color = when {
            i == 0 -> north
            major -> line
            else -> line.copy(alpha = 0.35f)
        }
        drawLine(color, pt(if (major) 100f else 104f, a), pt(110f, a), (if (major) 2.4f else 1.3f) * k)
    }
    drawCircle(line.copy(alpha = 0.12f), 54 * k, c, style = Stroke(1.5f * k))
    for (d in 0 until 360 step 45) {
        val a = d * PI / 180
        val len = if (d % 90 == 0) 62f else 40f
        val star = Path().apply {
            val tip = pt(len, a)
            val l = pt(9f, a + 0.35)
            val r = pt(9f, a - 0.35)
            moveTo(tip.x, tip.y); lineTo(l.x, l.y); lineTo(c.x, c.y); lineTo(r.x, r.y); close()
        }
        drawPath(star, line.copy(alpha = if (d % 90 == 0) 0.16f else 0.10f))
    }
}

/** This vector turned by [degrees] clockwise on screen (y down). */
internal fun Offset.turned(degrees: Float): Offset {
    val a = degrees * PI / 180
    val cs = cos(a).toFloat()
    val sn = sin(a).toFloat()
    return Offset(x * cs - y * sn, x * sn + y * cs)
}
