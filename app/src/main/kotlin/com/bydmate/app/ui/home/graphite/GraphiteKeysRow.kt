package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the climate's and the player's row (owner, 2026-12-29) */

private const val KEY_H = 128f

/** Front seats, rear seats (their sides lettered), the wheel, the glass, the wipers and the fan, each under its name. */
@Composable
internal fun ClimateKeys(modifier: Modifier) {
    val p = LocalGr.current
    val (c, act) = rememberClimate()
    Row(modifier.grCard(p).padding(horizontal = px(38)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        for (rear in 0..1) {
            Seats(rear, c, act, Modifier.size(px(140), px(KEY_H)), GrType.LABEL, 14)
            Line(172)
        }
        HeatKeys(c, act) { name, tile -> Named(name) { tile(Modifier.size(px(120), px(KEY_H))) } }
        Line(172)
        Named(R.string.home_gr_cl_fan) {
            Row(horizontalArrangement = Arrangement.spacedBy(px(10)), verticalAlignment = Alignment.CenterVertically) {
                val figure = grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary)
                GrTile(false, { act.fan(false) }, Modifier.size(px(104), px(KEY_H))) { Text("−", style = figure) }
                Box(Modifier.width(px(60)), Alignment.Center) { Text(c.fan?.takeIf { c.climateOn != false }?.toString() ?: "—", style = figure) }
                GrTile(false, { act.fan(true) }, Modifier.size(px(104), px(KEY_H))) { Text("+", style = figure) }
            }
        }
    }
}

/** The same in two rows, for a narrower card: the seats over the rest. */
@Composable
internal fun ClimateRows(modifier: Modifier) {
    val (c, act) = rememberClimate()
    Column(modifier.grCard(LocalGr.current).padding(horizontal = px(34), vertical = px(24)), Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
            Seats(0, c, act, Modifier.size(px(196), px(ROW_H)), GrType.CAPTION, 8)
            Line(ROW_H.toInt())
            Seats(1, c, act, Modifier.size(px(196), px(ROW_H)), GrType.CAPTION, 8)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            HeatKeys(c, act) { _, tile -> tile(Modifier.size(px(160), px(ROW_H))) }
            FanRow(c.fan.takeIf { c.climateOn != false }, act::fan, Modifier.size(px(372), px(ROW_H)), keyW = 104f)
        }
    }
}

private const val ROW_H = 112f

@Composable
private fun Line(h: Int) = Box(Modifier.size(px(1), px(h)).background(LocalGr.current.divider))

/** The front ([rear] 0) or the rear pair of seats under its name. */
@Composable
private fun Seats(rear: Int, c: ClimateState, act: ClimateActions, seat: Modifier, nameSize: Float, gap: Int) =
    Named(if (rear == 1) R.string.home_gr_seats_rear else R.string.home_gr_seats_front, nameSize, gap) {
        Row(horizontalArrangement = Arrangement.spacedBy(px(14))) {
            for (i in rear * 2..rear * 2 + 1) SidedSeat(c, i, seat) { act.cycleSeat(i) }
        }
    }

/** The wheel, the rear glass and the wipers: [place] gets each one's name and its tile. */
@Composable
private fun HeatKeys(c: ClimateState, act: ClimateActions, place: @Composable (Int, @Composable (Modifier) -> Unit) -> Unit) {
    val warm = LocalGr.current.fuel
    place(R.string.home_gr_cl_wheel) { GrTile(c.wheel == true, act::toggleWheel, it, accent = warm) { ink -> ClimateIcon(ClimateIcons.WHEEL, ink) } }
    place(R.string.home_gr_cl_glass) { GrTile(c.rearGlass == true, act::toggleRearGlass, it, accent = warm) { ink -> ClimateIcon(ClimateIcons.REAR, ink) } }
    place(R.string.home_gr_cl_wipers) { GrTile(c.wiperService == true, act::toggleWiper, it, accent = warm) { ink -> ClimateIcon(ClimateIcons.WIPER, ink) } }
}

@Composable
private fun Named(name: Int, size: Float = GrType.LABEL, gap: Int = 14, content: @Composable ColumnScope.() -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(px(gap))) {
    Text(stringResource(name), maxLines = 1, softWrap = false, style = grStyle(size, GrType.W_LABEL, color = LocalGr.current.textSecondary, tnum = false))
    content()
}

/** Seat [i] with its side's letter in the outer corner (owner, 2026-12-29). */
@Composable
private fun SidedSeat(c: ClimateState, i: Int, modifier: Modifier, onClick: () -> Unit) = Box(modifier) {
    val mode = GraphiteLookState.seats
    val left = i % 2 == 0
    SeatButton(c.seats.of(mode, i), i, mode, Modifier.fillMaxSize(), onClick)
    Text(
        stringResource(if (left) R.string.home_gr_side_left else R.string.home_gr_side_right),
        Modifier.align(if (left) Alignment.TopStart else Alignment.TopEnd).padding(horizontal = px(14), vertical = px(8)),
        style = grStyle(GrType.CAPTION, GrType.W_VALUE, color = LocalGr.current.textSecondary, tnum = false),
    )
}

/** The player in one line: the track, then its keys; a tap on the track opens the player. */
@Composable
internal fun MediaRow(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) {
    val music = musicState.value
    Row(modifier.grCard(LocalGr.current).padding(horizontal = px(34)), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).grPress(music.hasTrack) { controls.openSource() }) {
            CardHeader(R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title))
            Track(music, Modifier.fillMaxWidth().padding(top = px(10)))
        }
        Spacer(Modifier.width(px(30)))
        Box(Modifier.width(px(330))) { Controls(music, controls, extras = false) }
    }
}
