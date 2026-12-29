package com.bydmate.app.ui.home.graphite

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.glowTile
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.lit
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the Car dashboard (owner, 2026-12-29) */

/** The side columns; the car takes the rest. */
private const val SIDE_W = 578f
private const val GAP = 20f

private const val RANGE_H = 470f
private const val LOCATION_H = 262f
private const val MEDIA_H = 226f

/**
 * The Car layout: range, fuel and battery on the left, the car from above with its parts and buttons in the middle, on the
 * right the trip (a running route takes its place while «With route» is chosen), the compass with the altitude, and the player.
 */
@Composable
internal fun CarCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Row(modifier, Arrangement.spacedBy(px(GAP))) {
        val card = Modifier.fillMaxWidth()
        Column(Modifier.width(px(SIDE_W)).fillMaxHeight(), Arrangement.spacedBy(px(GAP))) {
            RangeCard(s.data, card.height(px(RANGE_H)))
            LevelsCard(s, card.weight(1f))
        }
        CarScene(s, Modifier.weight(1f).fillMaxHeight())
        Column(Modifier.width(px(SIDE_W)).fillMaxHeight(), Arrangement.spacedBy(px(GAP))) {
            if (s.guidance.active && GraphiteLookState.galleryMap) NavCard(s.guidance, card.weight(1f), narrow = true) else CardBody(card.weight(1f)) { TripBlock(s, Modifier.weight(1f)) }
            CardBody(card.height(px(LOCATION_H))) { LocationRow(Modifier.fillMaxSize()) }
            MediaCard(music, controls, card.height(px(MEDIA_H)))
        }
    }

/** The total range with the gear beside it, its split bar, then the odometer's three figures. */
@Composable
private fun RangeCard(data: HomeData, modifier: Modifier) = CardBody(modifier) {
    val p = LocalGr.current
    val total = data.totalRangeKm?.takeIf { it > 0 }
    Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
        Box(Modifier.fillMaxWidth()) {
            RangeTotal(total)
            GearBadge(data.gear, 86, Modifier.align(Alignment.TopEnd).offset(y = px(-10)))
        }
        RangeLadder(total, data.evRangeKm)
        Plate(odometers(data).map { (name, km) -> Triple(name, km, p.textPrimary) })
    }
}

/** The electric and the fuel share of [total] as a lit ladder over its km. */
@Composable
internal fun RangeLadder(total: Int?, ev: Int?, modifier: Modifier = Modifier) = Column(modifier) {
    val p = LocalGr.current
    val share by animatedValue(total?.let { ((ev ?: 0).toFloat() / it).coerceIn(0f, 1f) }, "rangeSplit")
    Ladder(if (total != null) listOf(Zone(0f, share, p.electric), Zone(share, 1f, p.fuel)) else emptyList(), Modifier.fillMaxWidth().height(px(26)))
    if (total != null) RangeScaleRow(rangeScale(total).ticks, total, Modifier.padding(top = px(8)))
}

/** [Cells] on the grey tile at the foot of a card. */
@Composable
private fun Plate(cells: List<Triple<String, String, Color>>) =
    Cells(cells, Alignment.CenterHorizontally, Modifier.fillMaxWidth().height(px(100)).grTile(LocalGr.current.textSecondary, grey = true).padding(horizontal = px(26)))

/** Figures side by side, each under its icon and name, a thin line between them. */
@Composable
internal fun Cells(cells: List<Triple<String, String, Color>>, align: Alignment.Horizontal, modifier: Modifier) {
    if (cells.isEmpty()) return
    val p = LocalGr.current
    Row(modifier, Arrangement.SpaceBetween, Alignment.CenterVertically) {
        cells.forEachIndexed { i, (name, value, color) ->
            if (i > 0) Box(Modifier.width(px(1)).height(px(52)).background(p.divider))
            Column(horizontalAlignment = align) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GrIcon(factIcon(name), 24f, p.textSecondary)
                    Caption(name, Modifier.padding(start = px(8)))
                }
                OneLine(value, grStyle(GrType.SMALL, GrType.W_SMALL, color = color))
            }
        }
    }
}

/** Fuel over battery (owner, 2026-12-29), the pack's health under them. */
@Composable
private fun LevelsCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier) {
    Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
        s.tank()?.let { Level(it, it.icon) }
        Level(s.battery(), R.drawable.gr_ic_bolt)
        Plate(healthCells(s.data, s.soh, s.v12Low))
    }
}

/** One source: the percent, the km it gives and what is left, a bar under them. */
@Composable
private fun Level(source: Store, icon: Int) = Column {
    val p = LocalGr.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, 30f, source.color)
        Label(source.name, Modifier.padding(start = px(14)))
    }
    Row(Modifier.fillMaxWidth().padding(top = px(6), bottom = px(16)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row {
            OneLine(source.percent?.toString() ?: "—", heroStyle(GrType.HERO, -1f, source.color), Modifier.cssLine(GrType.HERO).alignByBaseline())
            if (source.percent != null) OneLine("%", grStyle(GrType.HERO_UNIT, 300, color = source.color, tnum = false), Modifier.padding(start = px(4)).alignByBaseline())
        }
        Column(horizontalAlignment = Alignment.End) {
            OneLine(source.km ?: "—", grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary).lit(source.color))
            source.left?.let { Caption(it) }
        }
    }
    val fill by animatedValue(source.share, "level")
    LevelBar(source.color, fill)
}

/** The trip: its time and average speed in the title's line, so a long distance has the row to itself, or in a line [below] the distance. */
@Composable
internal fun TripBlock(s: GraphiteCardsState, modifier: Modifier, below: Boolean = false) = Column(modifier) {
    val p = LocalGr.current
    val w = LocalGrLang.current.words
    val t = tripTotals(s.trip, s.hasFuelTank, LocalGrLang.current)
    CardHeader(R.drawable.gr_ic_route, stringResource(R.string.home_gr_trip_tab)) {
        if (below) return@CardHeader
        Caption("${t.speed} ${w.kmh}", Modifier.alignByBaseline())
        // «13 ч 12 мин» leaves the title its place.
        val size = if (t.time.length > 9) 34f else GrType.VALUE
        OneLine(t.time, grStyle(size, GrType.W_VALUE, color = p.textPrimary).lit(p.textSecondary), Modifier.padding(start = px(20)).cssLine(40f).alignByBaseline())
    }
    val tile = Modifier.fillMaxWidth().height(px(if (below) 106 else 116))
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(if (below) 6 else 16)), Arrangement.SpaceBetween) {
        Column {
            Distance(t.km)
            if (below) OneLine("${t.time} · ${t.speed} ${w.kmh}", grStyle(GrType.TILE, GrType.W_CHIP, color = p.textSecondary))
        }
        Spent(p.electric, stringResource(R.string.home_gr_trip_electricity), t.kwhPer100, t.kwh, w.kwh, tile)
        if (s.hasFuelTank) Spent(p.fuel, stringResource(R.string.home_gr_trip_fuel_tile), t.litresPer100, t.litres, w.litre, tile)
    }
}

@Composable
private fun Spent(color: Color, name: String, per100: Double?, total: String, unit: String, modifier: Modifier) =
    Row(modifier.glowTile(color).padding(horizontal = px(26)), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Label(name, color = LocalGr.current.textPrimary)
            Per100(per100, unit)
        }
        Measure(total, unit, color, Modifier.padding(start = px(12)))
    }

/** The track over the player's keys; a tap on the track opens the player. */
@Composable
private fun MediaCard(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) = CardBody(modifier, bottom = 16) {
    val music = musicState.value
    Row(Modifier.fillMaxWidth().weight(1f).grPress(music.hasTrack) { controls.openSource() }, verticalAlignment = Alignment.CenterVertically) {
        GrIcon(R.drawable.gr_ic_note, 30f, GrTint.MUSIC)
        Spacer(Modifier.width(px(14)))
        Track(music, Modifier.weight(1f))
    }
    Controls(music, controls)
}
