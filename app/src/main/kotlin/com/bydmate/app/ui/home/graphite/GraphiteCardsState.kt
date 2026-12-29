package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bydmate.app.R
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.ui.design.CardBody
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.GrCenterBottom
import com.bydmate.app.ui.design.GrDashboard
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGlow
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.SIDE_COLUMN
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import com.bydmate.app.ui.home.cdrive.ChartPeriod
import kotlin.math.min

/** One tab: its icon (tinted like a card header's) and title; [alert] puts an amber dot by it, seen from the other tab. */
internal class GrTab(val icon: Int, val title: String, val tint: Color? = null, val alert: Boolean = false)

/** Everything the six cards show, gathered from the view model (and given by hand in the screenshot test). */
internal data class GraphiteCardsState(
    val data: HomeData,
    val period: ChartPeriod,
    val energy: EnergySeries?,
    val trip: TripCardModel,
    val soh: Float?,
    val tankL: Double?,
    val power: GrPowertrain,
    val guidance: NavGuidanceHub.Snapshot,
    val capacityKwh: Double?,
    val carName: String,
    /** The driver's usual consumption (kWh and litres per 100 km), the mark on the trip's bars; null = not known yet. */
    val tripAvg: TripAverages = TripAverages(null, null),
    /** The daily 12 V minimum was under 12.5 V on 3 of the last 5 days: the footer's 12 V turns red. */
    val v12Low: Boolean = false,
) {
    /** The petrol car's half of the figures shows. */
    val hasFuelTank get() = data.fuelPercent != null || tankL != null

    /** Minutes to a full battery on the charger. */
    fun fullInMinutes(): Int? =
        ChargeEta.minutesToFull(data.chargingStatus == 2, data.socPercent, data.liveCapacityKwh ?: capacityKwh, data.batteryPowerKw ?: data.powerKw, soh?.toDouble())
}

/** The «Total range» card (owner, 2026-12-09: split from «Battery & Fuel»). */
internal const val TOTAL_RANGE_H = 302f

/** The Location | Energy card under Engine: its height until the photo card would fall under [GALLERY_MIN_H]. */
internal const val CENTER_BOTTOM_H = 470f

/** The photo card never gets shorter than this; past it the card under Engine gives way. */
internal const val GALLERY_MIN_H = 404f

/** The Trip | Tyres and Climate pair under Temperature. */
internal const val RIGHT_BOTTOM_H = 640f

/** Temperature never gets shorter than this; past it the pair under it gives way. */
internal const val TEMPS_MIN_H = 372f

/** Width of each card of the right pair; the gap between them takes what is left of [SIDE_COLUMN]. */
internal const val RIGHT_PAIR_W = 392f

private const val GAP = 20f

/** The dashboard in the layout chosen in Settings. */
@Composable
internal fun GraphiteCards(
    s: GraphiteCardsState,
    music: State<NowPlaying>,
    controls: MusicControls,
    onPeriod: (ChartPeriod) -> Unit,
    modifier: Modifier,
) = GraphiteLookState.dashboard.let { board ->
    CompositionLocalProvider(LocalGlow provides board.glow) {
        when (board) {
            GrDashboard.BASIC -> BasicCards(s, music, controls, onPeriod, modifier)
            GrDashboard.CAR -> CarCards(s, music, controls, modifier)
            GrDashboard.PANO -> PanoCards(s, music, controls, modifier)
            GrDashboard.ARC -> ArcCards(s, music, controls, modifier)
            GrDashboard.DUO -> DuoCards(s, music, controls, modifier)
            GrDashboard.LEO -> LeoCards(s, music, controls, modifier)
        }
    }
}

/**
 * The cards' row (owner, 2026-12-09, BYD Friend 2.0.0). One card per column stretches with the
 * screen's height, the others keep theirs: left — Total range, Battery & Fuel (stretches), the
 * player; centre — photos (stretches), Engine, Location | Energy; right — Temperature (stretches),
 * then Trip | Tyres beside Climate. A tabbed card remembers its tab.
 */
@Composable
private fun BasicCards(
    s: GraphiteCardsState,
    music: State<NowPlaying>,
    controls: MusicControls,
    onPeriod: (ChartPeriod) -> Unit,
    modifier: Modifier,
) {
    val data = s.data
    val hasFuelTank = s.hasFuelTank
    BoxWithConstraints(modifier) {
        // The row's height in mockup px (1080…1312 screens minus the top bar).
        val rowH = maxHeight.value / px(1).value
        val centerBottomH = min(CENTER_BOTTOM_H, rowH - GALLERY_MIN_H - ENGINE_CARD_H - 2 * GAP)
        val rightBottomH = min(RIGHT_BOTTOM_H, rowH - TEMPS_MIN_H - GAP)
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(px(GAP))) {
            Column(Modifier.width(px(SIDE_COLUMN)).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(px(GAP))) {
                TotalRangeCard(data, Modifier.fillMaxWidth().height(px(TOTAL_RANGE_H)))
                BatteryFuelCard(data, s.soh, s.tankL, s.capacityKwh, s.v12Low, Modifier.fillMaxWidth().weight(1f))
                MediaCompactCard(music, controls, Modifier.fillMaxWidth().height(px(MUSIC_CARD_H)))
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(px(GAP))) {
                if (s.guidance.active && GraphiteLookState.galleryMap) {
                    NavCard(s.guidance, Modifier.fillMaxWidth().weight(1f))
                } else {
                    GalleryCard(Modifier.fillMaxWidth().weight(1f), s.carName, opensMaps = GraphiteLookState.galleryMap)
                }
                EngineCard(data, s.power, s.fullInMinutes(), Modifier.fillMaxWidth().height(px(ENGINE_CARD_H)))
                LocationEnergyCard(s, onPeriod, hasFuelTank, Modifier.fillMaxWidth().height(px(centerBottomH)))
            }
            Column(Modifier.width(px(SIDE_COLUMN)).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(px(GAP))) {
                TempsCard(data, s.power, Modifier.fillMaxWidth().weight(1f))
                Row(Modifier.fillMaxWidth().height(px(rightBottomH)), horizontalArrangement = Arrangement.SpaceBetween) {
                    TripTyresCard(s, hasFuelTank, Modifier.width(px(RIGHT_PAIR_W)).fillMaxHeight())
                    ClimateCard(Modifier.width(px(RIGHT_PAIR_W)).fillMaxHeight())
                }
            }
        }
    }
}

/** Location | Energy (the tab is remembered: [GraphiteLookState.centerBottom]). */
@Composable
private fun LocationEnergyCard(s: GraphiteCardsState, onPeriod: (ChartPeriod) -> Unit, hasFuelTank: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val energy = GraphiteLookState.centerBottom == GrCenterBottom.ENERGY
    TabbedCard(
        modifier,
        GrTab(R.drawable.gr_ic_globe, stringResource(R.string.home_gr_geo_title)),
        GrTab(R.drawable.gr_ic_leaf, stringResource(R.string.home_gr_energy_tab), LocalGr.current.electric),
        selected = if (energy) 1 else 0,
        onSelect = { GraphiteLookState.selectCenterBottom(ctx, if (it == 1) GrCenterBottom.ENERGY else GrCenterBottom.GEOGRAPHY) },
    ) { tab ->
        if (tab == 0) LocationPane() else EnergyPane(s.energy, s.period, onPeriod, hasFuelTank)
    }
}

/** Trip | Tyres (owner, 2026-12-14; the tab is remembered: [GraphiteLookState.tripTab]). */
@Composable
private fun TripTyresCard(s: GraphiteCardsState, hasFuelTank: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    TabbedCard(
        modifier,
        GrTab(R.drawable.gr_ic_route, stringResource(R.string.home_gr_trip_tab)),
        GrTab(R.drawable.gr_ic_circle_dot, stringResource(R.string.home_gr_tyres_tab), alert = lowTyres(s.data.tyreKpa).any { it }),
        selected = GraphiteLookState.tripTab,
        onSelect = { GraphiteLookState.selectTripTab(ctx, it) },
    ) { tab ->
        if (tab == 0) TripPane(s.trip, s.tripAvg, hasFuelTank) else TyresPane(s.data)
    }
}

/** Climate: the only pane of its card since the owner took the weather out (2026-12-24); it starts level with Trip's. */
@Composable
private fun ClimateCard(modifier: Modifier) {
    CardBody(modifier, bottom = 24) {
        CardHeader(R.drawable.gr_ic_therm, stringResource(R.string.home_gr_climate_tab), iconTint = LocalGr.current.fuel)
        Column(Modifier.fillMaxWidth().weight(1f).padding(top = px(10))) { ClimatePane() }
    }
}
