package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrTile
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.litInk
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the climate's and the player's row (owner, 2026-12-29) */

private const val KEY_H = 130f
private const val ROW_H = 112f

/** Front seats, rear seats (their sides lettered), the wheel, the glass and the wipers, the fan: keys under the names of their groups. */
@Composable
internal fun ClimateKeys(modifier: Modifier) {
    val (c, act) = rememberClimate()
    Row(modifier, Arrangement.SpaceBetween, Alignment.CenterVertically) {
        for (rear in 0..1) {
            Group(if (rear == 1) R.string.home_gr_seats_rear else R.string.home_gr_seats_front) {
                for (i in rear * 2..rear * 2 + 1) SidedSeat(c, i, Modifier.size(px(142), px(KEY_H))) { act.cycleSeat(i) }
            }
            Line(176)
        }
        Group(R.string.home_gr_controls) { HeatKeys(c, act, Modifier.size(px(130), px(KEY_H))) }
        Line(176)
        Group(R.string.home_gr_cl_fan) { FanTile(c.fan.takeIf { c.climateOn != false }, act::fan, Modifier.size(px(306), px(KEY_H))) }
    }
}

/** A card with the same in two rows, each key with its own name: the seats as they stand in the car, beside them the wheel, the glass and the wipers over the fan. */
@Composable
internal fun ClimateRows(modifier: Modifier) = CardBody(modifier, bottom = 20) {
    val (c, act) = rememberClimate()
    val mode = GraphiteLookState.seats
    CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_climate_tab), iconTint = LocalGr.current.fuel)
    Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(14)), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        val gap = Arrangement.spacedBy(px(12))
        Column(verticalArrangement = gap) {
            for (row in SEATS.chunked(2)) Row(horizontalArrangement = gap) {
                for (name in row) {
                    val i = SEATS.indexOf(name)
                    val level = c.seats.of(mode, i)
                    NamedKey((level ?: 0) > 0, { act.cycleSeat(i) }, name, Modifier.size(px(206), px(ROW_H)), mode.accent(LocalGr.current)) { SeatFace(level, i, mode, it, gap = 12f, dot = 9f) }
                }
            }
        }
        Line(236)
        Column(Modifier.width(px(412)), gap) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { HeatKeys(c, act, Modifier.size(px(132), px(ROW_H))) }
            FanRow(c.fan.takeIf { c.climateOn != false }, act::fan, Modifier.fillMaxWidth().height(px(ROW_H)), keyW = 110f, tiled = true)
        }
    }
}

/** The seats' names, front left first. */
private val SEATS = listOf(R.string.home_gr_seat_fl, R.string.home_gr_seat_fr, R.string.home_gr_seat_rl, R.string.home_gr_seat_rr)

@Composable
private fun Line(h: Int) = Box(Modifier.size(px(1), px(h)).background(LocalGr.current.divider))

@Composable
private fun Group(name: Int, keys: @Composable RowScope.() -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(px(16))) {
    Label(stringResource(name))
    Row(horizontalArrangement = Arrangement.spacedBy(px(14)), content = keys)
}

@Composable
private fun HeatKeys(c: ClimateState, act: ClimateActions, key: Modifier) {
    val warm = LocalGr.current.fuel
    NamedKey(c.wheel == true, act::toggleWheel, R.string.home_gr_cl_wheel, key, warm) { ClimateIcon(ClimateIcons.WHEEL, it) }
    NamedKey(c.rearGlass == true, act::toggleRearGlass, R.string.home_gr_cl_glass, key, warm) { ClimateIcon(ClimateIcons.REAR, it) }
    NamedKey(c.wiperService == true, act::toggleWiper, R.string.home_gr_cl_wipers, key, warm) { ClimateIcon(ClimateIcons.WIPER, it) }
}

/** A key: its pictogram over its name. */
@Composable
private fun NamedKey(on: Boolean, onClick: () -> Unit, name: Int, modifier: Modifier, accent: Color, face: @Composable (Color) -> Unit) =
    GrTile(on, onClick, modifier, accent = accent) { ink ->
        Column(verticalArrangement = Arrangement.spacedBy(px(4)), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) { face(ink) }
            val word = grStyle(GrType.CAPTION, GrType.W_LABEL, color = if (on) ink else LocalGr.current.textPrimary, tnum = false)
            FitText(stringResource(name), word, GrType.CAPTION, 17f, Modifier.padding(horizontal = px(8)))
        }
    }

/** Seat [i] with its side's letter in the outer corner (owner, 2026-12-29). */
@Composable
internal fun SidedSeat(c: ClimateState, i: Int, modifier: Modifier, onClick: () -> Unit) = Box(modifier) {
    val mode = GraphiteLookState.seats
    val left = i % 2 == 0
    val level = c.seats.of(mode, i)
    SeatButton(level, i, mode, Modifier.fillMaxSize(), onClick)
    Caption(
        stringResource(if (left) R.string.home_gr_side_left else R.string.home_gr_side_right),
        Modifier.align(if (left) Alignment.TopStart else Alignment.TopEnd).padding(horizontal = px(14), vertical = px(8)),
        if ((level ?: 0) > 0) litInk(mode.accent(LocalGr.current)) else LocalGr.current.textSecondary,
    )
}

/** The player in one line: the track, then its keys; a tap on the track opens the player. */
@Composable
internal fun MediaRow(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) {
    val music = musicState.value
    Row(modifier.padding(horizontal = px(34)), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).grPress(music.hasTrack) { controls.openSource() }) {
            CardHeader(R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title))
            Track(music, Modifier.fillMaxWidth().padding(top = px(10)))
        }
        Spacer(Modifier.width(px(30)))
        Box(Modifier.width(px(330))) { Controls(music, controls, extras = false) }
    }
}
