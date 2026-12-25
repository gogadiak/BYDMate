package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import com.bydmate.app.ui.tech.TyreIdsViewModel
import com.bydmate.app.ui.tech.TyreWindow

/** The Engine card under the photos (owner, 2026-12-09: 144 with the 40 px titles). */
internal const val ENGINE_CARD_H = 144f

/** The player under Battery & Fuel. */
internal const val MUSIC_CARD_H = 300f

/** The dashboard's page: the cards on the SPEC §2 grid; live values redraw at most once a second (RetroHome samples). */
@Composable
internal fun GraphiteHome(
    data: State<HomeData>,
    music: State<NowPlaying>, // read only inside the media card, so a track change recomposes just that card
    controls: MusicControls,
    vm: GraphiteViewModel,
    tyres: TyreIdsViewModel = hiltViewModel(),
) {
    val period by vm.period.collectAsStateWithLifecycle()
    val energy by vm.energy.collectAsStateWithLifecycle()
    val trip by vm.trip.collectAsStateWithLifecycle()
    val soh by vm.sohPercent.collectAsStateWithLifecycle()
    val lang = LocalGrLang.current
    // The week chart's day labels are built in the view model, in this language.
    LaunchedEffect(lang) { vm.setLang(lang) }
    val tankL by vm.tankCapacityL.collectAsStateWithLifecycle()
    val power by vm.powertrain.collectAsStateWithLifecycle()
    val capacityKwh by vm.batteryCapacityKwh.collectAsStateWithLifecycle()
    val carName by vm.carName.collectAsStateWithLifecycle()
    val tripAvg by vm.tripAverages.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalOpenTyres provides tyres::open) {
        GraphiteCards(
            GraphiteCardsState(data.value, period, energy, trip, soh, tankL, power, rememberGuidance(), capacityKwh, carName, tripAvg, vm.v12Low() != null),
            music, controls, vm::select, Modifier.fillMaxSize(),
        )
    }
    TyreWindow(tyres)
}
