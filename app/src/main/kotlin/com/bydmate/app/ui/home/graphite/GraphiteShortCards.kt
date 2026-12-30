package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.heroStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/** The trip without tiles: the distance, then electricity and fuel side by side. */
@Composable
internal fun TripShortCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier) {
    val p = LocalGr.current
    val w = LocalGrLang.current.words
    val t = tripTotals(s.trip, s.hasFuelTank, LocalGrLang.current)
    CardHeader(R.drawable.gr_ic_route, stringResource(R.string.home_gr_trip_tab)) {
        FitText("${t.time} · ${t.speed} ${w.kmh}", grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption), GrType.CAPTION, 18f, Modifier.widthIn(max = px(222)))
    }
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(20)), Arrangement.SpaceBetween) {
        Distance(t.km)
        Box(Modifier.fillMaxWidth().height(px(1)).background(p.divider))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Used(t.kwh, w.kwh, t.kwhPer100, p.electric, Alignment.Start)
            if (s.hasFuelTank) Used(t.litres, w.litre, t.litresPer100, p.fuel, Alignment.End)
        }
    }
}

@Composable
private fun Used(total: String, unit: String, per100: Double?, color: Color, side: Alignment.Horizontal) = Column(horizontalAlignment = side) {
    Measure(total, unit, color, size = GrType.VALUE)
    Per100(per100, unit)
}

/** The trip's km. */
@Composable
internal fun Distance(km: String) = MainFigure(km, LocalGrLang.current.words.km, LocalGr.current.textPrimary, LocalGr.current.textSecondary)

/** A card's main figure in [color] and in its [light]. */
@Composable
internal fun MainFigure(text: String, unit: String, color: Color, light: Color = color) = Row {
    val p = LocalGr.current
    OneLine(text, heroStyle(GrType.HERO, -3f, light).copy(color = color), Modifier.alignByBaseline())
    if (unit.isNotEmpty()) OneLine(unit, grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false), Modifier.padding(start = px(14)).alignByBaseline())
}

/** «16.9 kWh/100 km». */
@Composable
internal fun Per100(value: Double?, unit: String) =
    FitText(per100Text(value, unit), grStyle(GrType.CAPTION, GrType.W_CAPTION, color = LocalGr.current.caption), GrType.CAPTION, 18f, Modifier)

@Composable
internal fun per100Text(value: Double?, unit: String): String = LocalGrLang.current.let { lang ->
    "${value?.let { grDec(it, lang = lang) } ?: "—"} $unit${stringResource(R.string.home_gr_per100)} ${lang.words.km}"
}

/** The player: the track, its place, then previous, play and next; a tap on the track opens the player. */
@Composable
internal fun MediaShortCard(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) = CardBody(modifier) {
    val music = musicState.value
    val open = Modifier.grPress(music.hasTrack) { controls.openSource() }
    CardHeader(R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title), open)
    Track(music, Modifier.fillMaxWidth().weight(1f).then(open))
    Wave(music, controls::seekTo)
    Spacer(Modifier.height(px(14)))
    Controls(music, controls, extras = false)
}
