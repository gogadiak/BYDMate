package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrTint
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the Arc dashboard (owner, 2026-12-29) */

private const val GAP = 20f
private const val SIDE_W = 668f

/** The climate's and the player's row, on Arc and Duo: its height and the keys' width. */
internal const val KEYS_H = 256f
internal const val KEYS_W = 1482f

/** The compass with the altitude under the trip. */
private const val PLACE_H = 280f

/** The Arc layout: temperatures and the car's health on the left, the instrument in the middle, the trip (or a running route) and the altitude on the right, the keys below. */
@Composable
internal fun ArcCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(GAP))) {
            val side = Modifier.width(px(SIDE_W)).fillMaxHeight()
            CarHealthCard(s, side)
            Dial(s, Modifier.weight(1f).fillMaxHeight())
            Column(side, Arrangement.spacedBy(px(GAP))) {
                val card = Modifier.fillMaxWidth().weight(1f)
                if (s.guidance.active && GraphiteLookState.galleryMap) NavCard(s.guidance, card, narrow = true)
                else CardBody(card, bottom = 26) { TripBlock(s, Modifier.weight(1f), below = true) }
                CardBody(Modifier.fillMaxWidth().height(px(PLACE_H)), bottom = 24) {
                    CardHeader(R.drawable.gr_ic_mountain, stringResource(R.string.home_gr_offroad), iconTint = GrTint.ALTITUDE)
                    LocationRow(Modifier.fillMaxWidth().weight(1f).padding(top = px(12)), titled = true)
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(px(KEYS_H)), Arrangement.spacedBy(px(GAP))) {
            val p = LocalGr.current
            Box(Modifier.fillMaxHeight().grCard(p).padding(horizontal = px(36)), Alignment.Center) { ClimateKeys(Modifier.width(px(KEYS_W))) }
            MediaRow(music, controls, Modifier.weight(1f).fillMaxHeight().grCard(p))
        }
    }

/** Temperatures as Basic's card, the coolant, SOH · 12 V · insulation, the odometer. */
@Composable
private fun CarHealthCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier, bottom = 34) {
    val p = LocalGr.current
    val coolant = s.power.coolantC
    CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title))
    TempsGrid(s.data, s.power, TempsColumns.NARROW, Modifier.fillMaxWidth().height(px(324)).padding(top = px(12)))
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(12)), Arrangement.SpaceBetween) {
        val line = @Composable { Box(Modifier.fillMaxWidth().height(px(1)).background(p.divider)) }
        line()
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(stringResource(R.string.home_gr_coolant))
            TempValue(coolant, p.warnColor(ThermoScale.COOLANT, coolant) ?: p.textPrimary, "°")
        }
        line()
        Cells(healthCells(s.data, s.soh, s.v12Low), Alignment.CenterHorizontally, Modifier.fillMaxWidth().height(px(100)).grTile(p.textSecondary, grey = true).padding(horizontal = px(30)))
        val mileage = odometers(s.data).map { (name, km) -> Triple(name, "$km ${LocalGrLang.current.words.km}", p.textPrimary) }
        if (mileage.isNotEmpty()) Label(stringResource(R.string.home_gr_mileage))
        Cells(mileage, Alignment.Start, Modifier.fillMaxWidth())
    }
}
