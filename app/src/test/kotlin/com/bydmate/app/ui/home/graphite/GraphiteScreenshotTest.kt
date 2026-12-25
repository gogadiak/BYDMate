package com.bydmate.app.ui.home.graphite

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.navdata.NavManeuverCodes
import com.bydmate.app.ui.design.GrCenterBottom
import com.bydmate.app.ui.design.GrChart
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrMaterial
import com.bydmate.app.ui.design.GrScales
import com.bydmate.app.ui.design.GrScheme
import com.bydmate.app.ui.design.GrSeats
import com.bydmate.app.ui.design.GraphiteLookState
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.NowPlaying
import com.bydmate.app.ui.shootPage
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the dashboard at the car's size (1280 × 604 dp, xhdpi) into build/screenshots with ordinary and extreme
 * values; CI prints the files into the log, so the look is checked before an APK goes out.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class GraphiteScreenshotTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val look = GraphiteLookState

    @After fun ownLook() {
        look.selectScheme(app, GrScheme.SOFT)
        look.selectMaterial(app, GrMaterial.SAND_FINE)
        look.selectScales(app, GrScales.BARS)
        look.selectChart(app, GrChart.COLUMNS)
        look.selectSeats(app, GrSeats.HEAT)
        tabs(second = false)
    }

    /** The first or the second tab of the cards that have two. */
    private fun tabs(second: Boolean) {
        look.selectCenterBottom(app, if (second) GrCenterBottom.ENERGY else GrCenterBottom.GEOGRAPHY)
        look.selectTripTab(app, if (second) 1 else 0)
    }

    /** Both tabs in both languages, with ordinary and extreme values. */
    @Test fun values() = listOf(GrLang.RU, GrLang.EN).forEach { lang ->
        listOf(false, true).forEach { extreme ->
            listOf(false, true).forEach { second ->
                tabs(second)
                home("home_${if (extreme) "extreme_" else ""}${if (second) 2 else 1}_${lang.name.lowercase()}", lang, extreme)
            }
        }
    }

    @Test fun charging() = home("home_charging_en", GrLang.EN, state = homeSample(charging = true))

    /** The daily 12 V minimum warns: the footer's 12 V in red. */
    @Test fun v12Low() = home("home_v12_low_ru", GrLang.RU, state = homeSample(v12Low = true))

    /** The owner's junction of 2026-12-25 07:36: right in 40 m, whatever the lanes are. */
    @Test fun route() = home("home_route_en", GrLang.EN, state = homeSample().copy(
        guidance = NavGuidanceHub.Snapshot(
            active = true, maneuverGaode = NavManeuverCodes.GAODE_RIGHT, distanceMeters = 40, road = "просп. Назарбаева",
            etaSeconds = 230, totalDistMeters = 1_300, speedLimit = 60, cameraDistanceMeters = 250,
        ),
    ))

    /** The widest texts of the route card: a street of two lines, kilometres everywhere, hours to go. */
    @Test fun routeLong() = home("home_route_long_ru", GrLang.RU, state = homeSample().copy(
        guidance = NavGuidanceHub.Snapshot(
            active = true, maneuverGaode = NavManeuverCodes.GAODE_RIGHT, distanceMeters = 12_800, road = "улица Бауыржана Момышулы, съезд на Кульджинский тракт",
            etaSeconds = 41_000, totalDistMeters = 1_024_000, speedLimit = 110, cameraDistanceMeters = 1_200,
        ),
    ))

    /** Every maneuver of the route card, an unknown one last. */
    @Test fun maneuvers() = shootPage("home_maneuvers", GrLang.EN, "dashboard") {
        Column(verticalArrangement = Arrangement.spacedBy(px(24))) {
            listOf(11, 2, 1, 4, 3, 8, 7, 10, 9, 13, 27, 34, 48, 0).chunked(7).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(px(24))) {
                    row.forEach { Box(Modifier.size(px(176)).grCard(LocalGr.current), contentAlignment = Alignment.Center) { Maneuver(it) } }
                }
            }
        }
    }

    /** The seat buttons in ventilation (owner, 2026-12-22): the front ones blue, the rear ones off. */
    @Test fun seatsVent() {
        look.selectSeats(app, GrSeats.VENT)
        home("home_seats_vent_ru", GrLang.RU)
    }

    @Test fun schemes() = GrScheme.entries.forEach {
        look.selectScheme(app, it)
        home("home_scheme_${it.id}", GrLang.EN)
    }

    @Test fun materials() = GrMaterial.entries.forEach {
        look.selectMaterial(app, it)
        home("home_material_${it.id}", GrLang.EN)
    }

    /** Dots and lines are options of every scheme (owner, 2026-12-16). */
    @Test fun dotsAndLines() = listOf(false, true).forEach { second ->
        look.selectScales(app, GrScales.DOTS)
        look.selectChart(app, GrChart.LINES)
        tabs(second)
        home("home_dots_${if (second) 2 else 1}_ru", GrLang.RU)
    }

    private fun home(name: String, lang: GrLang, extreme: Boolean = false, state: GraphiteCardsState = homeSample(extreme)) {
        placeCar(extreme)
        val music = mutableStateOf(
            if (extreme) NowPlaying(artist = "Queen · A Night at the Opera", title = "Bohemian Rhapsody (Remastered 2011)", isPlaying = true, positionMs = 61_000, durationMs = 354_000)
            else NowPlaying(artist = "Artist", title = "Track title", isPlaying = false, positionMs = 0, durationMs = 221_000),
        )
        val seats = look.seats
        val climate = if (extreme) ClimateState(true, true, SeatLevels(seats, listOf(2, 2, 2, 2)), 7, true, true)
        else ClimateState(true, false, SeatLevels(seats, listOf(2, 1, 0, 0)), 3, true, false)
        shootPage(name, lang, "dashboard", extreme) {
            CompositionLocalProvider(LocalClimatePreview provides climate, LocalGrClock provides { NOW }) {
                GraphiteCards(state, music, NoControls, onPeriod = {}, Modifier.fillMaxSize())
            }
        }
    }
}
