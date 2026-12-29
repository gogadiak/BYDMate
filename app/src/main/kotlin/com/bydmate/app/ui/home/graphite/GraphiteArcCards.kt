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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.grTile
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying

/* ---------------------------------------------------------------- the Arc dashboard (owner, 2026-12-29) */

private const val GAP = 20f
private const val SIDE_W = 668f

/** The climate's and the player's row, on Arc and Duo. */
internal const val KEYS_H = 256f
internal const val KEYS_W = 1560f

/** The compass with the altitude: its row, and its card while a route has the trip's place. */
private const val PLACE_ROW_H = 182f
private const val PLACE_CARD_H = 220f

/** The Arc layout: temperatures and the car's health on the left, the instrument in the middle, the trip and the altitude on the right, the keys below. */
@Composable
internal fun ArcCards(s: GraphiteCardsState, music: State<NowPlaying>, controls: MusicControls, modifier: Modifier) =
    Column(modifier, Arrangement.spacedBy(px(GAP))) {
        Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(px(GAP))) {
            val side = Modifier.width(px(SIDE_W)).fillMaxHeight()
            CarHealthCard(s, side)
            Dial(s, Modifier.weight(1f).fillMaxHeight())
            if (s.guidance.active && GraphiteLookState.galleryMap) {
                Column(side, Arrangement.spacedBy(px(GAP))) {
                    NavCard(s.guidance, Modifier.fillMaxWidth().weight(1f), narrow = true)
                    LocationRow(Modifier.fillMaxWidth().height(px(PLACE_CARD_H)).grCard(LocalGr.current).padding(horizontal = px(34)))
                }
            } else {
                CardBody(side) {
                    TripBlock(s, Modifier.weight(1f))
                    Box(Modifier.padding(vertical = px(28)).fillMaxWidth().height(px(1)).background(LocalGr.current.divider))
                    LocationRow(Modifier.fillMaxWidth().height(px(PLACE_ROW_H)))
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(px(KEYS_H)), Arrangement.spacedBy(px(GAP))) {
            ClimateKeys(Modifier.width(px(KEYS_W)).fillMaxHeight())
            MediaRow(music, controls, Modifier.weight(1f).fillMaxHeight())
        }
    }

/** Temperatures as Basic's card, the coolant, SOH · 12 V · insulation, the odometer. */
@Composable
private fun CarHealthCard(s: GraphiteCardsState, modifier: Modifier) = CardBody(modifier) {
    val p = LocalGr.current
    CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_temps_title))
    Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(12)), Arrangement.SpaceBetween) {
        TempsGrid(s.data, s.power, TempsColumns.NARROW, Modifier.fillMaxWidth().height(px(330)))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(stringResource(R.string.home_gr_coolant), maxLines = 1, softWrap = false, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
            TempValue(s.power.coolantC, p.warnColor(ThermoScale.COOLANT, s.power.coolantC) ?: p.textPrimary)
        }
        Cells(
            healthCells(s.data, s.soh, s.v12Low), Alignment.CenterHorizontally,
            Modifier.fillMaxWidth().height(px(100)).grTile(p.textSecondary, grey = true).padding(horizontal = px(30)),
        )
        Cells(odometers(s.data).map { (name, km) -> Triple(name, km, p.textPrimary) }, Alignment.Start, Modifier.fillMaxWidth())
    }
}
