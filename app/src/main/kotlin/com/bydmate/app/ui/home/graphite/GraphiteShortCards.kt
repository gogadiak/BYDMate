package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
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
        FitText("${t.time} · ${t.speed} ${w.kmh}", grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption), GrType.CAPTION, 18f, Modifier.widthIn(max = px(236)))
    }
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(20)), Arrangement.SpaceBetween) {
        Row {
            Text(t.km, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.HERO, GrType.W_HERO, -3f, p.textPrimary))
            Text(w.km, Modifier.padding(start = px(14)).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary, tnum = false))
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Used(t.kwh, w.kwh, t.kwhPer100, p.electric)
            if (s.hasFuelTank) Used(t.litres, w.litre, t.litresPer100, p.fuel)
        }
    }
}

@Composable
private fun Used(total: String, unit: String, per100: Double?, color: Color) = Column {
    val lang = LocalGrLang.current
    val small = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = LocalGr.current.caption)
    Row {
        Text(total, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.VALUE, GrType.W_VALUE, color = color))
        Text(unit, Modifier.padding(start = px(8)).alignByBaseline(), maxLines = 1, softWrap = false, style = small)
    }
    Text("${per100?.let { grDec(it, lang = lang) } ?: "—"} ${stringResource(R.string.home_gr_per100)} ${lang.words.km}", maxLines = 1, softWrap = false, style = small)
}

/** The player: the track, then previous, play and next; a tap on the track opens the player. */
@Composable
internal fun MediaShortCard(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) = CardBody(modifier) {
    val music = musicState.value
    val open = Modifier.grPress(music.hasTrack) { controls.openSource() }
    CardHeader(R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title), open)
    Track(music, Modifier.fillMaxWidth().weight(1f).then(open))
    Controls(music, controls, extras = false)
}
