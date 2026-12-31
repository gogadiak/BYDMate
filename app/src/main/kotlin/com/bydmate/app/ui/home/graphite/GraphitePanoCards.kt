package com.bydmate.app.ui.home.graphite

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the Pano dashboard (owner, 2026-12-29) */

private const val GAP = 20f

/** The cards' row; the range and the picture take the rest. */
private const val CARDS_H = 376f

/** The range card, and the trip's under the picture, mockup px. */
private const val RANGE_W = 1012f
private const val RANGE_H = 680f
private const val TRIP_H = 208f

/** The owner's six pictures (2026-12-31) in the size of the picture card. */
private val Pictures = intArrayOf(
    R.drawable.gr_pano_river, R.drawable.gr_pano_forest, R.drawable.gr_pano_snow,
    R.drawable.gr_pano_sunset, R.drawable.gr_pano_ford, R.drawable.gr_pano_mud,
)

/** The Pano layout (owner, 2026-12-31): the range beside a wide picture of the car with the trip under it, then Temperature, Engine, Climate and Media. */
@Composable
internal fun PanoCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        val p = LocalGr.current
        Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(GAP))) {
            FitScene(RANGE_W, RANGE_H, Modifier.width(px(RANGE_W)).fillMaxHeight().grCard(p)) { Range(s) }
            Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(px(GAP))) {
                Picture(s, Modifier.fillMaxWidth().weight(1f).grCard(p, photo = true))
                Box(Modifier.fillMaxWidth().height(px(TRIP_H)).grCard(p)) { Drive(s) }
            }
        }
        Row(Modifier.fillMaxWidth().height(px(CARDS_H)), Arrangement.spacedBy(px(GAP))) {
            TempsCard(s.data, s.power, Modifier.width(px(780)).fillMaxHeight())
            EngineCard(s, Modifier.width(px(480)).fillMaxHeight())
            ClimateWideCard(Modifier.width(px(740)).fillMaxHeight())
            MediaShortCard(music, controls, Modifier.weight(1f).fillMaxHeight())
        }
    }

/** The car; a running route stands on it, as it takes Basic's photo card. */
@Composable
private fun Picture(s: GraphiteCardsState, modifier: Modifier) = Box(modifier) {
    FadingPhoto(Pictures[rememberPhoto(Pictures.size)], Modifier.fillMaxSize())
    if (s.guidance.active && GraphiteLookState.galleryMap) NavCard(s.guidance, Modifier.padding(px(GAP)).width(px(1080)).fillMaxHeight())
    CompositionLocalProvider(LocalGr provides rememberPhotoPalette()) { Health(s, Modifier.align(Alignment.TopEnd).padding(px(GAP))) }
}

/** The total with the gear, its split bar, then what the battery and the tank hold. */
@Composable
private fun Range(s: GraphiteCardsState) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val total = s.data.totalRangeKm?.takeIf { it > 0 }
    CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_range_title), Modifier.at(34, 30, 700))
    GearBadge(s.data.gear, 104, Modifier.offset(px(874), px(30)))
    Row(Modifier.at(34, 84, 944)) {
        OneLine(total?.let { grInt(it, lang) } ?: "—", heroStyle(290f, -12f, p.electric), Modifier.cssLine(246f).alignByBaseline())
        OneLine(lang.words.km, grStyle(48f, 300, color = p.textSecondary, tnum = false), Modifier.padding(start = px(30)).alignByBaseline())
    }
    RangeLadder(total, s.data.evRangeKm, Modifier.at(34, 356, 944))
    Source(s.battery(), R.drawable.gr_ic_bolt, Modifier.at(34, 470, 452))
    s.tank()?.let { Source(it, it.icon, Modifier.at(526, 470, 452)) }
}

@Composable
private fun Source(source: Store, icon: Int, modifier: Modifier) = Column(modifier) {
    val p = LocalGr.current
    val full by animatedValue(source.share, "panoSource")
    Ladder(listOf(Zone(0f, full, source.color)), Modifier.fillMaxWidth().height(px(22)))
    Row(Modifier.padding(top = px(20)), verticalAlignment = Alignment.CenterVertically) {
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

/** SOH, 12 V and insulation one under another on a dark pane. */
@Composable
private fun Health(s: GraphiteCardsState, modifier: Modifier) {
    val p = LocalGr.current
    val cells = healthCells(s.data, s.soh, s.v12Low).ifEmpty { return }
    Column(
        modifier.background(p.bg.copy(alpha = 0.76f), RoundedCornerShape(px(GR_TILE_R))).grTile()
            .padding(horizontal = px(22), vertical = px(12)).width(IntrinsicSize.Max),
    ) {
        cells.forEach { (name, value, color) ->
            Row(Modifier.fillMaxWidth().height(px(44)), Arrangement.SpaceBetween) {
                Caption(name, Modifier.alignByBaseline(), p.textSecondary)
                OneLine(value, grStyle(GrType.SMALL, GrType.W_SMALL, color = color), Modifier.padding(start = px(20)).alignByBaseline())
            }
        }
    }
}

/** The trip, the altitude and the heading; under them the odometer, and where the car is. */
@Composable
private fun Drive(s: GraphiteCardsState) {
    val p = LocalGr.current
    val place = rememberPlace()
    val w = LocalGrLang.current.words
    val t = tripTotals(s.trip, s.hasFuelTank, LocalGrLang.current)
    Figure(Shown("${stringResource(R.string.home_gr_trip_tab)} · ${t.time} · ${t.speed} ${w.kmh}", t.km, w.km, p.textPrimary), Modifier.at(42, 24, 390))
    Figure(Shown(per100Text(t.kwhPer100, w.kwh), t.kwh, w.kwh, p.electric), Modifier.at(442, 24, 270))
    if (s.hasFuelTank) Figure(Shown(per100Text(t.litresPer100, w.litre), t.litres, w.litre, p.fuel), Modifier.at(722, 24, 270))
    Figure(Shown(stringResource(R.string.home_gr_geo_altitude), place.altitude, stringResource(R.string.home_gr_geo_m), p.textPrimary), Modifier.at(1002, 24, 270))
    Figure(Shown(stringResource(R.string.home_gr_heading), place.heading?.letters ?: "—", "", p.textPrimary), Modifier.at(1282, 24, 140))
    val value = grStyle(GrType.TILE, GrType.W_SMALL, color = p.textPrimary)
    Row(Modifier.at(42, 144, 1380, 38), verticalAlignment = Alignment.CenterVertically) {
        odometers(s.data).forEach { (name, km) ->
            OneLine(name, grStyle(GrType.CAPTION, GrType.W_CHIP, color = p.textSecondary, tnum = false), Modifier.alignByBaseline())
            OneLine(km, value, Modifier.padding(start = px(10), end = px(36)).alignByBaseline())
        }
        Spacer(Modifier.weight(1f))
        GpsState(place.fresh)
        Spacer(Modifier.width(px(48)))
        GrIcon(R.drawable.gr_ic_pin, 26f, GrTint.PIN)
        FitText(place.coordinates, value, GrType.TILE, GrType.NOTE, Modifier.padding(start = px(10)))
    }
}

@Composable
private fun Figure(r: Shown, modifier: Modifier) = Column(modifier) {
    val p = LocalGr.current
    OneLine(r.title, grStyle(GrType.CAPTION, GrType.W_CHIP, color = p.textSecondary, tnum = false).lit(Color.Black))
    val plain = r.color == p.textPrimary
    Row(Modifier.padding(top = px(5)), Arrangement.spacedBy(px(10))) {
        Measure(r.text, "", r.color, Modifier.alignByBaseline(), light = if (plain) Color.Black else r.color)
        Caption(r.unit, Modifier.alignByBaseline(), if (plain) p.caption else r.color)
    }
}
