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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.fork.range.kwhFromPercent
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import kotlin.math.abs

/* ---------------------------------------------------------------- the Pano dashboard (owner, 2026-12-29) */

private const val GAP = 20f

/** The cards' row; the picture takes the rest. */
private const val CARDS_H = 376f

/** The picture's width: it stands at the right edge and fades into the figures on the left. */
private const val PICTURE_W = 1840f

/** The figures' side margin over the picture and the block on the left. */
private const val SIDE = 52f
private const val LEFT_W = 1000f

/** The Pano layout: the range over a wide picture of the car, the drive's figures on it, then Temperature, Trip, Climate and Media. */
@Composable
internal fun PanoCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        Panorama(s, Modifier.fillMaxWidth().weight(1f))
        Row(Modifier.fillMaxWidth().height(px(CARDS_H)), Arrangement.spacedBy(px(GAP))) {
            TempsCard(s.data, s.power, Modifier.width(px(780)).fillMaxHeight())
            TripShortCard(s, Modifier.width(px(480)).fillMaxHeight())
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
            painterResource(R.drawable.gr_photo_river), null, Modifier.align(Alignment.CenterEnd).width(px(PICTURE_W)).fillMaxHeight(),
            contentScale = ContentScale.Crop, colorFilter = filter,
        )
        Canvas(Modifier.fillMaxSize()) {
            fun shade(a: Float) = p.bg.copy(alpha = a)
            drawRect(Brush.horizontalGradient(0.26f to p.bg, 0.4f to shade(0.72f), 0.6f to shade(0f)))
            drawRect(Brush.verticalGradient(0f to shade(0.7f), 0.24f to shade(0f), 0.6f to shade(0f), 1f to shade(0.92f)))
        }
        Range(s, Modifier.width(px(SIDE + LEFT_W)).fillMaxHeight().padding(start = px(SIDE), top = px(44), bottom = px(46)))
        Health(s, Modifier.align(Alignment.TopEnd).padding(top = px(40), end = px(SIDE)))
        gearLetter(s.data.gear)?.let {
            Text(it, Modifier.align(Alignment.TopEnd).padding(top = px(104), end = px(SIDE)).cssLine(120f), maxLines = 1, style = grStyle(120f, GrType.W_ACCENT, color = p.gearColor(s.data.gear), tnum = false))
        }
        // A running route stands on the picture, as it takes Basic's photo card.
        if (s.guidance.active && GraphiteLookState.galleryMap) NavCard(s.guidance, Modifier.align(Alignment.TopEnd).offset(px(-240), px(104)).size(px(1060), px(412)))
        Drive(s, Modifier.align(Alignment.BottomEnd).padding(end = px(SIDE), bottom = px(46)))
    }
}

/** The total and its split bar, then what the battery and the tank hold. */
@Composable
private fun Range(s: GraphiteCardsState, modifier: Modifier) = Column(modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val d = s.data
    val total = d.totalRangeKm?.takeIf { it > 0 }
    CardHeader(R.drawable.gr_ic_gauge, stringResource(R.string.home_gr_range_title))
    Row(Modifier.padding(top = px(18))) {
        Text(total?.let { grInt(it, lang) } ?: "—", Modifier.cssLine(236f).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(290f, GrType.W_HERO, -12f, p.textPrimary))
        Spacer(Modifier.width(px(24)))
        Text(lang.words.km, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(48f, 300, color = p.textSecondary, tnum = false))
    }
    Spacer(Modifier.weight(1f))
    RangeBar(total, d.evRangeKm, Modifier)
    Row(Modifier.padding(top = px(34)), Arrangement.spacedBy(px(84))) {
        val kwh = kwhFromPercent(d.socPercent, s.capacityKwh, s.soh?.toDouble())?.let { "${grInt(it, lang)} ${lang.words.kwh}" }
        Source(R.drawable.gr_ic_bolt, p.electric, stringResource(R.string.home_gr_battery), d.socPercent, d.evRangeKm, kwh)
        if (s.hasFuelTank) {
            val litres = litresFromPercent(d.fuelPercent, s.tankL)?.let { "${grInt(it, lang)} ${stringResource(R.string.home_gr_litres_long)}" }
            Source(R.drawable.gr_ic_fuel, p.fuel, stringResource(R.string.home_gr_fuel), d.fuelPercent, d.fuelRangeKm, litres)
        }
    }
}

@Composable
private fun Source(icon: Int, color: Color, name: String, percent: Int?, km: Int?, left: String?) = Column {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        GrIcon(icon, 28f, color)
        Spacer(Modifier.width(px(10)))
        Text(name, maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
    }
    Row(Modifier.padding(top = px(12)), Arrangement.spacedBy(px(18))) {
        Text(percent?.let { "$it%" } ?: "—", Modifier.cssLine(GrType.ACCENT).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, p.textPrimary))
        if (km != null) Text("${grInt(km, lang)} ${lang.words.km}", Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary))
        if (left != null) Text(left, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption))
    }
}

/** The greys over the picture go one step up. */
@Composable
private fun overPicture(): Color = LocalGr.current.let { lerp(it.textSecondary, it.textPrimary, 0.5f) }

/** SOH, 12 V and insulation in a line over the gear. */
@Composable
private fun Health(s: GraphiteCardsState, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(px(36))) {
    healthCells(s.data, s.soh, s.v12Low).forEach { (name, value, color) ->
        Row {
            Text(name, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = overPicture(), tnum = false))
            Spacer(Modifier.width(px(10)))
            Text(value, Modifier.alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = color))
        }
    }
}

/** What the drive does now: power (on the charger with the time to full), coolant, the engine while it runs, altitude, heading. */
@Composable
private fun Drive(s: GraphiteCardsState, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(px(56))) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val power = powerNow(s.data)
    val place = rememberPlace()
    val rpm = rememberQuantizedRpm(s.data.engineRpm?.let { abs(it) }) ?: 0
    val coolant = s.power.coolantC
    Figure(power.title, power.text, stringResource(R.string.home_gr_kw), power.color)
    if (s.data.chargingStatus == 2) fullIn(s.fullInMinutes()).let { (value, unit) -> Figure(stringResource(R.string.home_gr_full_title), value, unit, p.textPrimary) }
    Figure(stringResource(R.string.home_gr_coolant), grDeg(coolant, lang), "", p.warnColor(ThermoScale.COOLANT, coolant) ?: p.textPrimary)
    if (rpm > 0) Figure(stringResource(R.string.home_gr_engine_title), grInt(rpm, lang), "RPM", p.fuel)
    Figure(stringResource(R.string.home_gr_geo_altitude), place.altitude?.toString() ?: "—", stringResource(R.string.home_gr_geo_m), p.textPrimary)
    Figure(stringResource(R.string.home_gr_heading), place.heading ?: "—", "", p.textPrimary)
}

@Composable
private fun Figure(name: String, value: String, unit: String, color: Color) = Column {
    val small = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = overPicture(), tnum = false)
    Text(name, maxLines = 1, softWrap = false, style = small)
    Row(Modifier.padding(top = px(8))) {
        Text(value, Modifier.cssLine(GrType.ACCENT).alignByBaseline(), maxLines = 1, softWrap = false, style = grStyle(GrType.ACCENT, GrType.W_ACCENT, -1f, color))
        if (unit.isNotEmpty()) Text(unit, Modifier.padding(start = px(10)).alignByBaseline(), maxLines = 1, softWrap = false, style = small)
    }
}

/** The trip without tiles: the distance, then electricity and fuel side by side. */
@Composable
private fun TripShortCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier) {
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
private fun MediaShortCard(musicState: State<NowPlaying>, controls: MusicControls, modifier: Modifier) = CardBody(modifier) {
    val music = musicState.value
    val open = Modifier.grPress(music.hasTrack) { controls.openSource() }
    CardHeader(R.drawable.gr_ic_note, music.sourceLabel ?: stringResource(R.string.home_gr_media_title), open)
    Track(music, Modifier.fillMaxWidth().weight(1f).then(open))
    Controls(music, controls, extras = false)
}
