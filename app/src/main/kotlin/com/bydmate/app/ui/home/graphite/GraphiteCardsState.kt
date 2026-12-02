package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import com.bydmate.app.data.weather.WeatherForecast
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import com.bydmate.app.ui.home.cdrive.ChartPeriod
import com.bydmate.app.ui.home.common.px

/** Everything the six cards show, gathered from the view model (and given by hand in the screenshot test). */
internal data class GraphiteCardsState(
    val data: HomeData,
    val period: ChartPeriod,
    val energy: EnergySeries?,
    val trip: TripCardModel,
    val soh: Float?,
    val pmSides: List<Pm25Side>?,
    val tankL: Double?,
    val power: GrPowertrain,
    val pressureUnit: String,
    val guidance: NavGuidanceHub.Snapshot,
    val capacityKwh: Double?,
    val carName: String,
    val weather: WeatherForecast?,
)

/**
 * The cards' row (owner, 2026-12-01/02): left — range over the compact player; centre — photos (or
 * the route), Engine, and Energy or Geography; right — Temperature, then Current trip and Tires or
 * Weather sharing the rest equally.
 */
@Composable
internal fun GraphiteCards(
    s: GraphiteCardsState,
    music: State<NowPlaying>,
    controls: MusicControls,
    onPeriod: (ChartPeriod) -> Unit,
    onWeatherTick: () -> Unit,
    modifier: Modifier,
) {
    val data = s.data
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(px(20))) {
        val hasFuelTank = data.fuelPercent != null || s.tankL != null
        val bottomH = px(BOTTOM_CARD_H)
        Column(Modifier.width(px(SIDE_COLUMN)).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(px(20))) {
            RangeCard(data, s.soh, s.tankL, s.capacityKwh, Modifier.fillMaxWidth().weight(1f))
            MediaCompactCard(music, controls, Modifier.fillMaxWidth().height(px(MUSIC_CARD_H)))
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(px(20))) {
            if (s.guidance.active && GraphiteLookState.galleryMap) {
                NavCard(s.guidance, Modifier.fillMaxWidth().weight(1f))
            } else {
                GalleryCard(Modifier.fillMaxWidth().weight(1f), s.carName, opensMaps = GraphiteLookState.galleryMap)
            }
            EngineCard(data, s.power, Modifier.fillMaxWidth().height(px(SMALL_CARD_H)))
            when (GraphiteLookState.centerBottom) {
                GrCenterBottom.ENERGY -> EnergyCard(s.energy, s.period, onPeriod, hasFuelTank, Modifier.fillMaxWidth().height(bottomH))
                GrCenterBottom.GEOGRAPHY -> GeographyCard(Modifier.fillMaxWidth().height(bottomH))
            }
        }
        Column(Modifier.width(px(SIDE_COLUMN)).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(px(20))) {
            TempsCard(data, s.power, Modifier.fillMaxWidth().height(px(TEMPS_CARD_H)))
            Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(px(20))) {
                TripCard(s.trip, hasFuelTank, tall = false, Modifier.fillMaxWidth().weight(1f))
                when (GraphiteLookState.rightBottom) {
                    GrRightBottom.TIRES -> TiresCard(data, s.pressureUnit, Modifier.fillMaxWidth().weight(1f))
                    GrRightBottom.WEATHER -> WeatherCard(s.weather, onWeatherTick, Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}
