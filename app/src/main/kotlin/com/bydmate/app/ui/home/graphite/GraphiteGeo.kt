package com.bydmate.app.ui.home.graphite

import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.runtime.remember
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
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

/** The compass's side and the column it stands in, mockup px. */
private const val COMPASS = 240f
private const val COMPASS_COL = 280f

/**
 * «Location» tab (owner, 2026-12-09): a compass rose with the heading's needle (red to it, blue
 * behind) and «Moving» / «Standing» under it; beside it the altitude (the hero) over a faint ridge,
 * the coordinates and the GPS state.
 */
@Composable
internal fun LocationPane() {
    val p = LocalGr.current
    val location by TrackingService.lastLocation.collectAsStateWithLifecycle()
    LaunchedEffect(location) { location?.let { GeoTrail.add(it) } }
    val loc = location
    val fresh = loc != null && System.currentTimeMillis() - loc.time < FIX_STALE_MS
    val moving = loc?.let { it.hasBearing() && it.hasSpeed() && it.speed >= MOVING_MPS } == true
    val bearing = if (moving) loc?.bearing else GeoTrail.lastBearing
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.width(px(COMPASS_COL)).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            CompassRose(bearing, Modifier.size(px(COMPASS)))
            Spacer(Modifier.height(px(16)))
            MotionPill(moving)
        }
        Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = px(32))) {
            Ridges(Modifier.align(Alignment.TopEnd).size(px(200), px(150)))
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(px(36), Alignment.CenterVertically)) {
                AltitudeBlock(loc)
                CoordinatesBlock(loc, fresh)
            }
        }
    }
}

/** «Moving» (green arrow) or «Standing» (P), on a sunken pill. */
@Composable
private fun MotionPill(moving: Boolean) {
    val p = LocalGr.current
    Row(
        Modifier.clip(RoundedCornerShape(px(24))).background(p.inset)
            .border(px(1), p.textPrimary.copy(alpha = 0.06f), RoundedCornerShape(px(24)))
            .padding(horizontal = px(18), vertical = px(4)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GrIcon(if (moving) R.drawable.gr_ic_navigation else R.drawable.gr_ic_parking, 24f, if (moving) p.electric else p.textSecondary)
        Spacer(Modifier.width(px(10)))
        Text(
            stringResource(if (moving) R.string.home_gr_geo_moving else R.string.home_gr_geo_parked), maxLines = 1, softWrap = false,
            style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false),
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
private fun AltitudeBlock(loc: Location?) {
    val p = LocalGr.current
    Column {
        LabelRow(R.drawable.gr_ic_mountain, GrTint.ALTITUDE, stringResource(R.string.home_gr_geo_altitude))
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
    }
}

@Composable
private fun CoordinatesBlock(loc: Location?, fresh: Boolean) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LabelRow(R.drawable.gr_ic_pin, GrTint.PIN, stringResource(R.string.home_gr_geo_coords), Modifier.weight(1f))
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
        val text = if (loc == null) stringResource(R.string.home_gr_geo_no_fix) else {
            val lat = stringResource(if (loc.latitude >= 0) R.string.home_gr_lat_n else R.string.home_gr_lat_s, grDec(abs(loc.latitude), 4, lang))
            val lon = stringResource(if (loc.longitude >= 0) R.string.home_gr_lon_e else R.string.home_gr_lon_w, grDec(abs(loc.longitude), 4, lang))
            "$lat · $lon"
        }
        FitText(text, grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, 22f, Modifier.padding(top = px(4)))
    }
}

/**
 * The rose (240 × 240): a dark dial, 5° ticks (every 30° longer, N red), an eight-point star, the
 * letters, and the needle — red to [bearing], blue behind — with a hub; no bearing, no needle.
 */
@Composable
private fun CompassRose(bearing: Float?, modifier: Modifier) {
    val p = LocalGr.current
    val measurer = rememberTextMeasurer()
    val letters = listOf(
        stringResource(R.string.home_gr_cmp_n), stringResource(R.string.home_gr_cmp_e),
        stringResource(R.string.home_gr_cmp_s), stringResource(R.string.home_gr_cmp_w),
    )
    val north = grStyle(28f, 600, color = p.heat, tnum = false)
    val other = grStyle(26f, 600, color = p.textSecondary, tnum = false)
    val layouts = remember(letters, p, GraphiteLookState.font) {
        letters.mapIndexed { i, l -> measurer.measure(l, if (i == 0) north else other) }
    }
    val line = p.textSecondary
    Canvas(modifier) {
        val k = size.width / COMPASS
        fun pt(r: Float, a: Double) = Offset(120 * k + r * k * sin(a).toFloat(), 120 * k - r * k * cos(a).toFloat())
        val c = Offset(120 * k, 120 * k)
        drawCircle(p.inset, 116 * k, c)
        drawCircle(line.copy(alpha = 0.22f), 116 * k, c, style = Stroke(2.5f * k))
        drawCircle(line.copy(alpha = 0.10f), 96 * k, c, style = Stroke(1.5f * k))
        for (i in 0 until 72) {
            val a = i * 5 * PI / 180
            val major = i % 6 == 0
            val color = when {
                i == 0 -> p.heat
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
        // Letters by their baselines as the mockup sets them: N (120, 48), E (194, 129), S (120, 210), W (46, 129).
        val spots = listOf(Offset(120f, 48f), Offset(194f, 129f), Offset(120f, 210f), Offset(46f, 129f))
        layouts.forEachIndexed { i, l ->
            val s = spots[i]
            drawText(l, topLeft = Offset(s.x * k - l.size.width / 2f, s.y * k - l.firstBaseline))
        }
        if (bearing != null) {
            val a = bearing * PI / 180
            val head = Path().apply {
                val tip = pt(78f, a); val l = pt(10f, a + PI / 2); val r = pt(10f, a - PI / 2)
                moveTo(tip.x, tip.y); lineTo(l.x, l.y); lineTo(r.x, r.y); close()
            }
            val tail = Path().apply {
                val tip = pt(78f, a + PI); val l = pt(10f, a + PI / 2); val r = pt(10f, a - PI / 2)
                moveTo(tip.x, tip.y); lineTo(l.x, l.y); lineTo(r.x, r.y); close()
            }
            drawPath(tail, p.cold)
            drawPath(head, p.heat)
        }
        drawCircle(p.cardTop, 11 * k, c)
        drawCircle(line, 11 * k, c, style = Stroke(3 * k))
    }
}

/**
 * A faint range of hills in the free corner (200 × 150): four blue ridge lines over three gold
 * ones, the same every time.
 */
@Composable
private fun Ridges(modifier: Modifier) {
    val blue = Color(0xFF5AC8E8)
    val gold = Color(0xFFE0A84A)
    Canvas(modifier) {
        val k = size.width / 200f
        fun wave(base: Float, amp: Float, ph: Float): Path = Path().apply {
            var x = 0
            while (x <= 200) {
                fun g(c: Float, w: Float) = kotlin.math.exp(-((x - c) * (x - c)) / (2 * w * w))
                val y = base - amp * (g(128 + ph * 6, 26f) * 1.6f + g(62 + ph * 8, 24f) * 0.85f + g(182f, 18f) * 0.75f + sin(x / 9f + ph * 3) * 0.06f)
                if (x == 0) moveTo(x * k, y * k) else lineTo(x * k, y * k)
                x += 4
            }
        }
        for (i in 0 until 4) {
            drawPath(wave(92f + i * 9, 34f - i * 4, i * 0.6f), blue.copy(alpha = 0.75f - i * 0.17f), style = Stroke((if (i == 0) 2.2f else 1.4f) * k))
        }
        for (i in 0 until 3) {
            drawPath(wave(132f + i * 7, 18f - i * 3, 1.5f + i * 0.5f), gold.copy(alpha = 0.7f - i * 0.2f), style = Stroke((if (i == 0) 2f else 1.3f) * k))
        }
    }
}
