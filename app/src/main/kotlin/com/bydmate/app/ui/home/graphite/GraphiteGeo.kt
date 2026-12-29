package com.bydmate.app.ui.home.graphite

import android.location.Location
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.bydmate.app.R
import com.bydmate.app.ui.design.CARD_HEADER_H
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.px
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- «Geography» (owner, 2026-12-01) */

/** The compass's side and the column it stands in, mockup px. */
internal const val COMPASS = 240f
private const val COMPASS_COL = 280f

/** The compass of [LocationRow]. */
private const val COMPASS_SMALL = 182f
private const val COMPASS_TITLED = 174f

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

/**
 * «Location» tab (owner, 2026-12-09): a compass rose with the heading's needle (red to it, blue
 * behind) and the direction under it (owner, 2026-12-10); beside it the altitude (the hero) over a faint ridge,
 * the coordinates and the GPS state.
 */
@Composable
internal fun LocationPane() {
    val p = LocalGr.current
    val place = rememberPlace()
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.width(px(COMPASS_COL)).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            CompassRose(place.heading?.bearing, COMPASS)
            Direction(place, Modifier.offset(y = px(TILE_DROP)))
        }
        Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = px(32))) {
            // The ridges as in 1.0.4–1.0.7 (owner, 2.0.1): lower than 2.0.0's, so the «m» stays clear.
            Mountains(Modifier.align(Alignment.TopEnd).padding(top = px(4)).size(px(200), px(92)))
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth().height(px(LOCATION_STACK)),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                AltitudeBlock(place) { LabelRow(R.drawable.gr_ic_mountain, GrTint.ALTITUDE, stringResource(R.string.home_gr_geo_altitude)) }
                // 2 px further in than the altitude: 34 from the divider, as the card's 34 on the right.
                CoordinatesBlock(place, Modifier.padding(start = px(2)).offset(y = px(TILE_DROP)))
            }
        }
    }
}

/**
 * The compass beside the altitude, the heading named over it. Under a card's own header ([titled]) the heading has its
 * degrees, and the figure the word «Altitude».
 */
@Composable
internal fun LocationRow(modifier: Modifier, titled: Boolean = false) {
    val place = rememberPlace()
    val altitude = stringResource(R.string.home_gr_geo_altitude)
    Row(modifier, Arrangement.spacedBy(px(26)), Alignment.CenterVertically) {
        CompassRose(place.heading?.bearing, if (titled) COMPASS_TITLED else COMPASS_SMALL)
        if (!titled) AltitudeBlock(place) { LabelRow(R.drawable.gr_ic_mountain, GrTint.ALTITUDE, place.heading?.direction ?: altitude) }
        else AltitudeBlock(place, altitude) {
            Row(Modifier.height(px(CARD_HEADER_H)), Arrangement.spacedBy(px(12)), Alignment.CenterVertically) {
                Label(place.heading?.direction ?: "—", color = LocalGr.current.textPrimary)
                place.heading?.degrees?.let { Label(it) }
            }
        }
    }
}

/**
 * The direction in a grey tile (owner, 2026-12-10): moving, the green arrow and the heading in white;
 * standing, the P and the last heading in grey; «Standing» while no heading is known.
 */
@Composable
private fun Direction(place: Place, modifier: Modifier) {
    val p = LocalGr.current
    val moving = place.moving
    Row(
        modifier.width(px(DIR_TILE_W)).height(px(DIR_TILE)).grTile(p.textSecondary, grey = true).padding(horizontal = px(TILE_PAD)),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        GrIcon(if (moving) R.drawable.gr_ic_navigation else R.drawable.gr_ic_parking, 24f, if (moving) p.electric else p.textSecondary)
        Spacer(Modifier.width(px(10)))
        FitText(
            place.heading?.direction ?: stringResource(R.string.home_gr_geo_parked),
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
private fun AltitudeBlock(place: Place, name: String? = null, title: @Composable () -> Unit) {
    val p = LocalGr.current
    Column {
        title()
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                place.altitude, maxLines = 1, softWrap = false,
                style = heroStyle(GrType.HERO, -3f, p.textSecondary),
                modifier = Modifier.cssLine(GrType.HERO),
            )
            Text(
                stringResource(R.string.home_gr_geo_m), maxLines = 1, softWrap = false,
                style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false),
                modifier = Modifier.padding(start = px(10), bottom = px(16)),
            )
            if (name != null) Caption(name, Modifier.padding(start = px(10), bottom = px(19)))
        }
        place.climb?.let { ClimbLine(it, GrType.LABEL) }
    }
}

/** The trip's metres up and down (owner, 2026-12-17): green up, blue down; no thousands separator, as the altitude. */
@Composable
internal fun ClimbLine(climb: Climb, size: Float) {
    val p = LocalGr.current
    val m = stringResource(R.string.home_gr_geo_m)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = p.electric)) { append("↑ ${climb.upM.roundToInt()} $m") }
        append("   ")
        withStyle(SpanStyle(color = p.cold)) { append("↓ ${climb.downM.roundToInt()} $m") }
    }
    FitText(text, grStyle(size, GrType.W_LABEL, color = p.textSecondary), size, 20f, Modifier)
}

/**
 * The coordinates in a grey tile across the column (owner, 2026-12-10): inside, the header and the
 * coordinates as one block as wide as the wider of them, centred, so «GPS · OK» ends on the last letter.
 */
@Composable
private fun CoordinatesBlock(place: Place, modifier: Modifier) {
    val p = LocalGr.current
    Box(
        modifier.fillMaxWidth().grTile(p.textSecondary, grey = true).padding(horizontal = px(16), vertical = px(TILE_PAD)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.width(IntrinsicSize.Max)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LabelRow(R.drawable.gr_ic_pin, GrTint.PIN, stringResource(R.string.home_gr_geo_coords), Modifier.weight(1f))
                Spacer(Modifier.width(px(12)))
                GpsState(place.fresh)
            }
            FitText(place.coordinates, grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, 22f, Modifier.padding(top = px(4)).cssLine(MOTION_LINE))
        }
    }
}

/** «GPS · OK». */
@Composable
internal fun GpsState(fresh: Boolean) = Row(Modifier, Arrangement.spacedBy(px(8)), Alignment.CenterVertically) {
    val p = LocalGr.current
    GrIcon(R.drawable.gr_ic_satellite, 24f, p.textSecondary)
    Text(
        buildAnnotatedString {
            append("GPS · ")
            withStyle(SpanStyle(color = if (fresh) p.electric else p.textTertiary)) { append(if (fresh) "OK" else "—") }
        },
        maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
    )
}
