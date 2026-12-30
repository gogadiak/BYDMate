package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the Pano dashboard (owner, 2026-12-29) */

private const val GAP = 20f

/** The cards' row; the picture takes the rest. */
private const val CARDS_H = 376f

/** The box of what stands over the picture, and the picture itself: at the right edge, fading into the figures on the left. */
private const val PANO_W = 2496f
private const val PANO_H = 680f
private const val PICTURE_W = 1840f

/** The figures' margins. */
private const val SIDE = 52

/** The Pano layout: the range over a wide picture of the car, the trip's figures on it, then Temperature, Engine, Climate and Media. */
@Composable
internal fun PanoCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        Panorama(s, Modifier.fillMaxWidth().weight(1f))
        Row(Modifier.fillMaxWidth().height(px(CARDS_H)), Arrangement.spacedBy(px(GAP))) {
            TempsCard(s.data, s.power, Modifier.width(px(780)).fillMaxHeight())
            EngineCard(s, Modifier.width(px(480)).fillMaxHeight())
            ClimateWideCard(Modifier.width(px(740)).fillMaxHeight())
            MediaShortCard(music, controls, Modifier.weight(1f).fillMaxHeight())
        }
    }

@Composable
private fun Panorama(s: GraphiteCardsState, modifier: Modifier) {
    val p = LocalGr.current
    val filter = remember(p.look, p.photoTint) { ColorFilter.colorMatrix(ColorMatrix(photoMatrix(p.look, p.photoTint))) }
    Box(modifier.grCard(p, photo = true)) {
        Image(
            painterResource(R.drawable.gr_pano), null, Modifier.align(Alignment.CenterEnd).width(px(PICTURE_W)).fillMaxHeight(),
            contentScale = ContentScale.Crop, colorFilter = filter,
        )
        Canvas(Modifier.fillMaxSize()) {
            fun shade(a: Float) = p.bg.copy(alpha = a)
            drawRect(Brush.horizontalGradient(0.263f to p.bg, 0.38f to shade(0.7f), 0.54f to shade(0f)))
            drawRect(Brush.verticalGradient(0f to shade(0.55f), 0.24f to shade(0f), 0.58f to shade(0f), 0.84f to shade(0.62f), 1f to shade(0.9f)))
        }
        FitScene(PANO_W, PANO_H, Modifier.fillMaxSize()) {
            Range(s)
            GearBadge(s.data.gear, 104, Modifier.offset(px(2340), px(104)))
            CompositionLocalProvider(LocalGr provides rememberPhotoPalette()) {
                Health(s, Modifier.at(1244, 38, 1200))
                Drive(s)
            }
            // A running route stands on the picture, as it takes Basic's photo card.
            if (s.guidance.active && GraphiteLookState.galleryMap) NavCard(s.guidance, Modifier.at(1196, 92, 1060, 384))
        }
    }
}

/** The total and its split bar, then what the battery and the tank hold. */
@Composable
private fun Range(s: GraphiteCardsState) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val total = s.data.totalRangeKm?.takeIf { it > 0 }
    CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_range_title), Modifier.at(SIDE, 40, 700))
    Row(Modifier.at(SIDE, 84, 900)) {
        OneLine(total?.let { grInt(it, lang) } ?: "—", heroStyle(290f, -12f, p.electric), Modifier.cssLine(246f).alignByBaseline())
        OneLine(lang.words.km, grStyle(48f, 300, color = p.textSecondary, tnum = false), Modifier.padding(start = px(30)).alignByBaseline())
    }
    RangeLadder(total, s.data.evRangeKm, Modifier.at(SIDE, 352, 888))
    Source(s.battery(), R.drawable.gr_ic_bolt, Modifier.at(SIDE, 454, 424))
    s.tank()?.let { Source(it, it.icon, Modifier.at(516, 454, 424)) }
}

@Composable
private fun Source(source: Store, icon: Int, modifier: Modifier) = Column(modifier) {
    val p = LocalGr.current
    val full by animatedValue(source.share, "panoSource")
    Ladder(listOf(Zone(0f, full, source.color)), Modifier.fillMaxWidth().height(px(22)))
    Row(Modifier.padding(top = px(18)), verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, 28f, source.color)
        Label(source.name, Modifier.padding(start = px(10)))
    }
    // «100% 820 km 83 liters» is a little wider than the bar.
    Row(Modifier.padding(top = px(14)).wrapContentWidth(Alignment.Start, unbounded = true), Arrangement.spacedBy(px(16))) {
        Measure(source.text, "", source.color, Modifier.alignByBaseline())
        source.km?.let { OneLine(it, grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), Modifier.alignByBaseline()) }
        source.left?.let { Caption(it, Modifier.alignByBaseline()) }
    }
}

/** SOH, 12 V and insulation in a line over the gear. */
@Composable
private fun Health(s: GraphiteCardsState, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(px(36), Alignment.End)) {
    healthCells(s.data, s.soh, s.v12Low).forEach { (name, value, color) ->
        Row {
            Caption(name, Modifier.alignByBaseline(), LocalGr.current.textSecondary)
            OneLine(value, grStyle(GrType.SMALL, GrType.W_SMALL, color = color).lit(Color.Black), Modifier.padding(start = px(10)).alignByBaseline())
        }
    }
}

/** The trip straight on the picture like the line over it (owner, 2026-12-30), then the altitude and the heading, under them where the car is. */
@Composable
private fun Drive(s: GraphiteCardsState) {
    val p = LocalGr.current
    val place = rememberPlace()
    val w = LocalGrLang.current.words
    val t = tripTotals(s.trip, s.hasFuelTank, LocalGrLang.current)
    Figure(Shown("${stringResource(R.string.home_gr_trip_tab)} · ${t.time} · ${t.speed} ${w.kmh}", t.km, w.km, p.textPrimary), Modifier.at(1230, 488, 378))
    Figure(Shown(per100Text(t.kwhPer100, w.kwh), t.kwh, w.kwh, p.electric), Modifier.at(1616, 488, 260))
    if (s.hasFuelTank) Figure(Shown(per100Text(t.litresPer100, w.litre), t.litres, w.litre, p.fuel), Modifier.at(1892, 488, 190))
    Figure(Shown(stringResource(R.string.home_gr_geo_altitude), place.altitude, stringResource(R.string.home_gr_geo_m), p.textPrimary), Modifier.at(2098, 488, 220))
    Figure(Shown(stringResource(R.string.home_gr_heading), place.heading?.letters ?: "—", "", p.textPrimary), Modifier.at(2324, 488, 140))
    Row(Modifier.at(1380, 602, 1064), Arrangement.End, Alignment.CenterVertically) {
        GpsState(place.fresh)
        Spacer(Modifier.width(px(48)))
        GrIcon(R.drawable.gr_ic_pin, 26f, GrTint.PIN)
        OneLine(place.coordinates, grStyle(GrType.TILE, GrType.W_SMALL, color = p.textPrimary).lit(Color.Black), Modifier.padding(start = px(10)))
    }
}

@Composable
private fun Figure(r: Shown, modifier: Modifier) = Column(modifier) {
    val p = LocalGr.current
    OneLine(r.title, grStyle(GrType.CAPTION, GrType.W_CHIP, color = p.textSecondary, tnum = false).lit(Color.Black))
    Measure(r.text, r.unit, r.color, Modifier.padding(top = px(5)), light = if (r.color == p.textPrimary) Color.Black else r.color)
}
