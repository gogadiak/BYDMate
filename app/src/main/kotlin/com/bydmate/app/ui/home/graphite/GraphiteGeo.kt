package com.bydmate.app.ui.home.graphite

import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.R
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/* ---------------------------------------------------------------- «Geography» (owner, 2026-12-01) */

/** A heading is only trusted while moving: GPS bearing at a standstill is noise. */
private const val MOVING_MPS = 1.5f

/** A fix older than this counts as lost (the dot goes grey). */
private const val FIX_STALE_MS = 30_000L

/** The climb is the altitude now against the one about this long ago. */
internal const val CLIMB_WINDOW_MS = 5 * 60_000L

/**
 * Altitude samples of the last minutes and the last trusted heading, process-wide so leaving the home
 * keeps them. Fed by the card from TrackingService's GPS fixes (every 2 s / 8 m).
 */
internal object GeoTrail {
    private val samples = ArrayDeque<Pair<Long, Double>>()
    var lastBearing: Float? = null
        private set

    @Synchronized
    fun add(location: Location, nowMs: Long = SystemClock.elapsedRealtime()) {
        if (location.hasAltitude()) {
            samples.addLast(nowMs to location.altitude)
            while (samples.size > 1 && nowMs - samples[1].first >= CLIMB_WINDOW_MS) samples.removeFirst()
        }
        if (location.hasBearing() && location.hasSpeed() && location.speed >= MOVING_MPS) lastBearing = location.bearing
    }

    /** Metres gained (+) or lost (−) over the last [CLIMB_WINDOW_MS]; null until that much is known. */
    @Synchronized
    fun climb(nowMs: Long = SystemClock.elapsedRealtime()): Double? {
        val first = samples.firstOrNull() ?: return null
        if (nowMs - first.first < CLIMB_WINDOW_MS * 9 / 10) return null
        return samples.last().second - first.second
    }
}

/** Which of the eight directions [bearing] (0 = north, clockwise) points to: 0 = N … 7 = NW. */
internal fun compassPoint(bearing: Float): Int = (((bearing % 360f + 360f) % 360f + 22.5f) / 45f).toInt() % 8

private val DIRECTIONS = intArrayOf(
    R.string.home_gr_dir_n, R.string.home_gr_dir_ne, R.string.home_gr_dir_e, R.string.home_gr_dir_se,
    R.string.home_gr_dir_s, R.string.home_gr_dir_sw, R.string.home_gr_dir_w, R.string.home_gr_dir_nw,
)

/**
 * The card under «Двигатель» when Settings › Appearance picks geography: a compass with the heading,
 * the altitude (the card's hero) with its climb over 5 minutes, the coordinates live, and a faint
 * mountain line in the free corner.
 */
@Composable
internal fun GeographyCard(modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val location by TrackingService.lastLocation.collectAsStateWithLifecycle()
    LaunchedEffect(location) { location?.let { GeoTrail.add(it) } }
    val loc = location
    val fresh = loc != null && System.currentTimeMillis() - loc.time < FIX_STALE_MS
    CardBody(modifier, bottom = 26) {
        CardHeader(R.drawable.gr_ic_globe, stringResource(R.string.home_gr_geo_title)) {
            Box(Modifier.size(px(10)).clip(CircleShape).background(if (fresh) p.electric else p.textTertiary))
            Spacer(Modifier.width(px(10)))
            val m = stringResource(R.string.home_gr_geo_m)
            val gps = loc?.takeIf { fresh && it.hasAccuracy() }?.let { "GPS · ±${grInt(it.accuracy.roundToInt(), lang)} $m" } ?: "GPS"
            Text(gps, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false))
        }
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(10)), verticalAlignment = Alignment.CenterVertically) {
            CompassColumn(Modifier.width(px(250)).fillMaxHeight())
            Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                // Owner (2026-12-02): no dot on the ridge; larger altitude, coordinates centred under it.
                Mountains(Modifier.align(Alignment.TopEnd).padding(top = px(4)).size(px(200), px(92)))
                Column(Modifier.fillMaxSize().padding(start = px(32)), verticalArrangement = Arrangement.SpaceBetween) {
                    if (loc == null) {
                        Spacer(Modifier.weight(1f))
                        Text(stringResource(R.string.home_gr_geo_no_fix), maxLines = 1, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
                        Spacer(Modifier.weight(1f))
                    } else {
                        Column { AltitudeBlock(loc) }
                        CoordinatesBlock(loc, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelRow(icon: Int, tint: Color, text: String) {
    val p = LocalGr.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, 24f, tint)
        Spacer(Modifier.width(px(10)))
        Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, 0.1f, p.textSecondary, tnum = false))
    }
}

@Composable
private fun AltitudeBlock(loc: Location) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val m = stringResource(R.string.home_gr_geo_m)
    LabelRow(R.drawable.gr_ic_mountain, GrTint.ALTITUDE, stringResource(R.string.home_gr_geo_altitude))
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            // Owner (2026-12-02): no thousands separator, «1015» reads better next to the ridge than «1,015».
            if (loc.hasAltitude()) loc.altitude.roundToInt().toString() else "—", maxLines = 1, softWrap = false,
            style = grStyle(GrType.HERO, GrType.W_HERO, -4f, p.textPrimary).copy(lineHeight = fs(GrType.HERO)),
        )
        Text(m, maxLines = 1, softWrap = false, style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false),
            modifier = Modifier.padding(start = px(10), bottom = px(16)))
    }
    GeoTrail.climb()?.let { c ->
        val up = c >= 0
        val text = buildAnnotatedString {
            withStyle(SpanStyle(color = if (up) p.electric else p.cold, fontWeight = FontWeight(560))) {
                append(if (up) "↑ " else "↓ ")
                append("${grInt(abs(c).roundToInt(), lang)} $m")
            }
            append(" " + stringResource(R.string.home_gr_geo_climb))
        }
        Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
    }
}

@Composable
private fun CoordinatesBlock(loc: Location, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val lat = stringResource(if (loc.latitude >= 0) R.string.home_gr_lat_n else R.string.home_gr_lat_s, grDec(abs(loc.latitude), 4, lang))
    val lon = stringResource(if (loc.longitude >= 0) R.string.home_gr_lon_e else R.string.home_gr_lon_w, grDec(abs(loc.longitude), 4, lang))
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LabelRow(R.drawable.gr_ic_pin, GrTint.PIN, stringResource(R.string.home_gr_geo_coords))
        FitText("$lat · $lon", grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, 22f, Modifier.padding(top = px(4)))
    }
}

/** Compass rose with N in red and a green needle on the heading; standing, the last heading greys out. */
@Composable
private fun CompassColumn(modifier: Modifier) {
    val p = LocalGr.current
    val loc by TrackingService.lastLocation.collectAsStateWithLifecycle()
    val moving = loc?.let { it.hasBearing() && it.hasSpeed() && it.speed >= MOVING_MPS } == true
    val bearing = if (moving) loc?.bearing else GeoTrail.lastBearing
    val letters = listOf(
        stringResource(R.string.home_gr_cmp_n), stringResource(R.string.home_gr_cmp_e),
        stringResource(R.string.home_gr_cmp_s), stringResource(R.string.home_gr_cmp_w),
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(px(176)), contentAlignment = Alignment.Center) {
            CompassRose(bearing, if (moving) p.electric else p.textTertiary, Modifier.fillMaxSize())
            val letterStyle = grStyle(GrType.CAPTION, 600, color = p.textSecondary, tnum = false)
            Text(letters[0], style = letterStyle.copy(color = p.heat), modifier = Modifier.align(Alignment.TopCenter).padding(top = px(30)))
            Text(letters[1], style = letterStyle, modifier = Modifier.align(Alignment.CenterEnd).padding(end = px(32)))
            Text(letters[2], style = letterStyle, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = px(30)))
            Text(letters[3], style = letterStyle, modifier = Modifier.align(Alignment.CenterStart).padding(start = px(32)))
        }
        val text = buildAnnotatedString {
            if (bearing == null) {
                append(stringResource(R.string.home_gr_geo_standing))
            } else {
                withStyle(SpanStyle(color = if (moving) p.textPrimary else p.textSecondary, fontWeight = FontWeight(560))) {
                    append(stringResource(DIRECTIONS[compassPoint(bearing)]))
                }
                append(" · ${bearing.roundToInt() % 360}°")
            }
        }
        Text(text, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false),
            modifier = Modifier.padding(top = px(8)))
    }
}

@Composable
private fun CompassRose(bearing: Float?, needle: Color, modifier: Modifier) {
    val p = LocalGr.current
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 - px(2).toPx()
        drawCircle(p.track, r, c, style = Stroke(px(2).toPx()))
        for (i in 0 until 72) {
            val a = i * 5 * PI / 180
            val major = i % 18 == 0
            val mid = i % 6 == 0
            val inner = r - px(if (major) 14 else if (mid) 10 else 6).toPx()
            val s = sin(a).toFloat()
            val co = cos(a).toFloat()
            drawLine(
                p.textPrimary.copy(alpha = if (mid) 0.35f else 0.14f),
                Offset(c.x + inner * s, c.y - inner * co), Offset(c.x + (r - px(3).toPx()) * s, c.y - (r - px(3).toPx()) * co),
                strokeWidth = px(if (mid) 2 else 1).toPx(),
            )
        }
        if (bearing != null) {
            val len = r * 0.5f
            val w = px(9).toPx()
            rotate(bearing, c) {
                val head = Path().apply {
                    moveTo(c.x, c.y - len); lineTo(c.x + w, c.y); lineTo(c.x - w, c.y); close()
                }
                val tail = Path().apply {
                    moveTo(c.x, c.y + len); lineTo(c.x + w, c.y); lineTo(c.x - w, c.y); close()
                }
                drawPath(tail, p.textPrimary.copy(alpha = 0.22f))
                drawPath(head, needle)
            }
            drawCircle(p.inset, px(6).toPx(), c)
            drawCircle(needle, px(6).toPx(), c, style = Stroke(px(2).toPx()))
        }
    }
}
