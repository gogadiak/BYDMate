package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GR_TILE_R
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the Car dashboard (owner, 2026-12-29) */

/** The side columns; the car takes the rest. */
private const val SIDE_W = 578f
private const val GAP = 20f

private const val RANGE_H = 440f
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
            if (s.guidance.active && GraphiteLookState.galleryMap) NavCard(s.guidance, card.weight(1f), narrow = true) else TripCard(s, card.weight(1f))
            CardBody(card.height(px(LOCATION_H))) { LocationRow(Modifier.fillMaxSize()) }
            MediaCard(music, controls, card.height(px(MEDIA_H)))
        }
    }

/** The total range with the gear beside it, its split bar, then the odometer's three figures. */
@Composable
private fun RangeCard(data: HomeData, modifier: Modifier) = CardBody(modifier) {
    val total = data.totalRangeKm?.takeIf { it > 0 }
    Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
        Box(Modifier.fillMaxWidth()) {
            RangeTotal(total)
            GearBadge(data.gear, Modifier.align(Alignment.TopEnd).offset(y = px(-8)))
        }
        Column {
            RangeBar(total, data.evRangeKm, Modifier)
            if (total != null) RangeScaleRow(rangeScale(total).ticks, total, Modifier.padding(top = px(8)))
        }
        Cells(odometers(data).map { (name, km) -> Triple(name, km, LocalGr.current.textPrimary) }, Alignment.Start, Modifier.fillMaxWidth())
    }
}

@Composable
private fun GearBadge(gear: Int?, modifier: Modifier) {
    val letter = gearLetter(gear) ?: return
    val color = LocalGr.current.gearColor(gear)
    val shape = RoundedCornerShape(px(GR_TILE_R))
    Box(modifier.size(px(84)).background(color.copy(alpha = 0.10f), shape).border(px(3), color.copy(alpha = 0.7f), shape), Alignment.Center) {
        Text(letter, style = grStyle(56f, 700, color = color, tnum = false), maxLines = 1)
    }
}

/** Figures side by side, each under its name, a thin line between them. */
@Composable
internal fun Cells(cells: List<Triple<String, String, Color>>, align: Alignment.Horizontal, modifier: Modifier) {
    val p = LocalGr.current
    Row(modifier, Arrangement.SpaceBetween, Alignment.CenterVertically) {
        cells.forEachIndexed { i, (name, value, color) ->
            if (i > 0) Box(Modifier.width(px(1)).height(px(52)).background(p.divider))
            Column(horizontalAlignment = align) {
                Text(name, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false))
                Text(value, maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = color))
            }
        }
    }
}

/** Fuel over battery (owner, 2026-12-29), the pack's health under them. */
@Composable
private fun LevelsCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
        if (s.hasFuelTank) {
            val litres = litresFromPercent(d.fuelPercent, s.tankL)?.let { "${grInt(it, lang)} ${stringResource(R.string.home_gr_litres_long)}" }
            Level(R.drawable.gr_ic_fuel, p.fuel, stringResource(R.string.home_gr_fuel), d.fuelPercent, d.fuelRangeKm, litres)
        }
        val kwh = kwhFromPercent(d.socPercent, s.capacityKwh, s.soh?.toDouble())?.let { "${grInt(it, lang)} ${lang.words.kwh}" }
        Level(R.drawable.gr_ic_bolt, p.electric, stringResource(R.string.home_gr_battery), d.socPercent, d.evRangeKm, kwh)
        Cells(
            healthCells(d, s.soh, s.v12Low), Alignment.CenterHorizontally,
            Modifier.fillMaxWidth().height(px(100)).grTile(p.textSecondary, grey = true).padding(horizontal = px(30)),
        )
    }
}

/** One source: the percent, the km it gives and what is [left], a bar under them. */
@Composable
private fun Level(icon: Int, color: Color, name: String, percent: Int?, km: Int?, left: String?) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GrIcon(icon, 30f, color)
            Spacer(Modifier.width(px(14)))
            Text(name, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
        }
        Row(Modifier.fillMaxWidth().padding(top = px(6), bottom = px(16)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(percentText(percent, p), Modifier.cssLine(GrType.HERO), maxLines = 1, softWrap = false, style = grStyle(GrType.HERO, GrType.W_HERO, -1f, p.textPrimary))
            Column(horizontalAlignment = Alignment.End) {
                Text(km?.let { "${grInt(it, lang)} ${lang.words.km}" } ?: "—", maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary))
                if (left != null) Text(left, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption))
            }
        }
        UsageBar(color, percent?.let { it / 100f })
    }
}

/** The trip: its time and average speed in the title's line, so a long distance has the row to itself. */
@Composable
private fun TripCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier) { TripBlock(s, Modifier.weight(1f)) }

@Composable
internal fun TripBlock(s: GraphiteCardsState, modifier: Modifier) = Column(modifier) {
    val p = LocalGr.current
    val w = LocalGrLang.current.words
    val t = tripTotals(s.trip, s.hasFuelTank, LocalGrLang.current)
    CardHeader(R.drawable.gr_ic_route, stringResource(R.string.home_gr_trip_tab)) {
        Text("${t.speed} ${w.kmh}", Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption))
        Spacer(Modifier.width(px(20)))
        // «13 ч 12 мин» leaves the title its place.
        val size = if (t.time.length > 9) 34f else GrType.VALUE
        Text(t.time, Modifier.cssLine(40f).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(size, GrType.W_VALUE, color = p.textPrimary))
    }
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(16)), Arrangement.SpaceBetween) {
        Row {
            Text(t.km, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.HERO, GrType.W_HERO, -3f, p.textPrimary))
            Spacer(Modifier.width(px(14)))
            Text(w.km, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false))
        }
        Spent(p.electric, stringResource(R.string.home_gr_trip_electricity), t.kwhPer100, t.kwh, w.kwh)
        if (s.hasFuelTank) Spent(p.fuel, stringResource(R.string.home_gr_trip_fuel_tile), t.litresPer100, t.litres, w.litre)
    }
}

@Composable
private fun Spent(color: Color, name: String, per100: Double?, total: String, unit: String) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Row(Modifier.fillMaxWidth().height(px(116)).grTile(color).padding(horizontal = px(26)), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textPrimary, tnum = false))
            Text(
                "${per100?.let { grDec(it, lang = lang) } ?: "—"} ${stringResource(R.string.home_gr_per100)} ${lang.words.km}",
                maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption),
            )
        }
        Row {
            Text(total, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, color))
            Spacer(Modifier.width(px(8)))
            Text(unit, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = color, tnum = false))
        }
    }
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
