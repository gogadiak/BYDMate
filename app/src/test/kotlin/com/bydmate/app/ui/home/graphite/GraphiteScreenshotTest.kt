package com.bydmate.app.ui.home.graphite

import androidx.compose.runtime.CompositionLocalProvider
import android.app.Application
import android.graphics.Bitmap
import android.location.Location
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.bydmate.app.data.weather.WeatherForecast
import com.bydmate.app.data.weather.WeatherSlot
import com.bydmate.app.fork.cells.motors.MotorTemps
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.NowPlaying
import com.bydmate.app.ui.home.cdrive.ChartPeriod
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import android.graphics.Canvas
import android.os.Looper
import java.time.Duration
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The screenshots' wall clock: 2027-01-15 13:00 in Almaty. */
private const val NOW = 1_800_000_000_000L

/**
 * Draws the whole Graphite home at the car's size (1280 × 604 dp at 2×: 2560 × 1208 px, the
 * Leopard 5's screen without the car's panels) with both tabs of every card and with extreme values,
 * and saves PNGs to build/screenshots; CI uploads them, so every layout change is compared with the
 * approved mockup before an APK goes out (owner: «никогда больше не делай на глаз»).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h604dp-xhdpi", application = Application::class)
class GraphiteScreenshotTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun tabs(second: Boolean) {
        GraphiteLookState.selectCenterBottom(app, if (second) GrCenterBottom.ENERGY else GrCenterBottom.GEOGRAPHY)
        GraphiteLookState.selectTripTab(app, if (second) 1 else 0)
        GraphiteLookState.selectClimateTab(app, if (second) 1 else 0)
    }

    @Test fun normalFirstTabsEn() { tabs(false); shoot("home_1_en", GrLang.EN) }
    @Test fun normalSecondTabsEn() { tabs(true); shoot("home_2_en", GrLang.EN) }
    @Test fun extremeFirstTabsEn() { tabs(false); extreme = true; shoot("home_1_extreme_en", GrLang.EN) }
    @Test fun extremeSecondTabsEn() { tabs(true); extreme = true; shoot("home_2_extreme_en", GrLang.EN) }
    @Test fun normalFirstTabsRu() { tabs(false); shoot("home_1_ru", GrLang.RU) }
    @Test fun normalSecondTabsRu() { tabs(true); shoot("home_2_ru", GrLang.RU) }
    @Test fun chargingEn() { tabs(false); charging = true; shoot("home_charging_en", GrLang.EN) }
    /** The daily 12 V minimum warns: the footer's 12 V in red (Settings › «Батарея»). */
    @Test fun v12LowRu() { tabs(false); v12Low = true; shoot("home_v12_low_ru", GrLang.RU) }
    /** The seat buttons in ventilation (owner, 2026-12-22): the front ones blue, the rear ones without a command. */
    @Test fun seatsVentRu() {
        tabs(false)
        val scheme = GraphiteLookState.scheme
        GraphiteLookState.selectSeats(app, GrSeats.VENT)
        try {
            shoot("home_seats_vent_ru", GrLang.RU)
            GraphiteLookState.selectScheme(app, GrScheme.SUEDE)
            shoot("home_seats_vent_suede_ru", GrLang.RU)
        } finally {
            GraphiteLookState.selectSeats(app, GrSeats.HEAT)
            GraphiteLookState.selectScheme(app, scheme)
        }
    }

    /** The other three schemes on the first tabs. */
    @Test fun schemesEn() {
        tabs(true)
        for (s in listOf(GrScheme.SOFT, GrScheme.EDGE, GrScheme.MOCHA)) {
            GraphiteLookState.selectScheme(app, s)
            shoot("scheme_${s.id}", GrLang.EN)
        }
        GraphiteLookState.selectScheme(app, GrScheme.DARK)
    }

    /**
     * Every look option for the owner's review of schemes and materials (2.0.2): the four schemes,
     * each material, each relief, edges off and the DiLink font, the others at their defaults.
     */
    @Test fun lookCatalog() {
        tabs(false)
        val m0 = GraphiteLookState.material
        for (sc in GrScheme.entries) {
            GraphiteLookState.selectScheme(app, sc)
            shoot("look_scheme_${sc.id}", GrLang.RU)
        }
        GraphiteLookState.selectScheme(app, GrScheme.DARK)
        for (m in GrMaterial.OFFERED) {
            GraphiteLookState.selectMaterial(app, m)
            shoot("look_material_${m.id}", GrLang.RU)
        }
        GraphiteLookState.selectMaterial(app, m0)
    }

    /** Suede, the light scheme (owner, 2026-12-17): both tabs, extreme values, RU and EN. */
    @Test fun suede() {
        GraphiteLookState.selectScheme(app, GrScheme.SUEDE)
        tabs(false); shoot("suede_1_ru", GrLang.RU)
        tabs(true); shoot("suede_2_ru", GrLang.RU)
        tabs(false); extreme = true; shoot("suede_1_extreme_en", GrLang.EN); extreme = false
        GraphiteLookState.selectScheme(app, GrScheme.DARK)
    }

    /** Onyx preview (owner, 2026-12-16): both tabs, extreme values, RU and EN. */
    @Test fun onyxPreview() {
        GraphiteLookState.selectScheme(app, GrScheme.ONYX)
        val m0 = GraphiteLookState.material
        GraphiteLookState.selectMaterial(app, GrMaterial.NONE)
        tabs(false); shoot("onyx_1_ru", GrLang.RU)
        tabs(true); shoot("onyx_2_ru", GrLang.RU)
        tabs(false); extreme = true; shoot("onyx_1_extreme_ru", GrLang.RU); extreme = false
        tabs(true); shoot("onyx_2_en", GrLang.EN)
        GraphiteLookState.selectMaterial(app, m0)
        GraphiteLookState.selectScheme(app, GrScheme.DARK)
        GraphiteLookState.selectScales(app, GrScales.BARS)
        GraphiteLookState.selectChart(app, GrChart.COLUMNS)
    }

    /** Dots and lines are options of every scheme (owner, 2026-12-16): Dark and Soft with them on. */
    @Test fun dotsAndLinesOtherSchemes() {
        GraphiteLookState.selectScales(app, GrScales.DOTS)
        GraphiteLookState.selectChart(app, GrChart.LINES)
        for (sc in listOf(GrScheme.DARK, GrScheme.SOFT)) {
            GraphiteLookState.selectScheme(app, sc)
            tabs(false); shoot("dots_${sc.id}_1_ru", GrLang.RU)
            tabs(true); shoot("dots_${sc.id}_2_ru", GrLang.RU)
        }
        tabs(false); extreme = true; shoot("dots_soft_1_extreme_ru", GrLang.RU); extreme = false
        GraphiteLookState.selectScales(app, GrScales.BARS)
        GraphiteLookState.selectChart(app, GrChart.COLUMNS)
        GraphiteLookState.selectScheme(app, GrScheme.DARK)
    }

    private var extreme = false
    private var charging = false
    private var v12Low = false

    private fun shoot(name: String, lang: GrLang) {
        if (GraphiteLookState.scheme !in GrScheme.entries) GraphiteLookState.selectScheme(app, GrScheme.DARK)
        // The resources follow the language too, as on the car.
        RuntimeEnvironment.setQualifiers(if (lang == GrLang.RU) "+ru" else "+en")
        placeCar()
        val music = mutableStateOf(
            if (extreme) NowPlaying(artist = "Queen · A Night at the Opera", title = "Bohemian Rhapsody (Remastered 2011)", isPlaying = true, positionMs = 61_000, durationMs = 354_000)
            else NowPlaying(artist = "Artist", title = "Track title", isPlaying = false, positionMs = 0, durationMs = 221_000),
        )
        // Plain Robolectric rather than the Compose test rule: the home's endless animations (photo
        // drift, pulses) never let that rule call the UI idle.
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val seats = GraphiteLookState.seats
        val climate = if (extreme) ClimateState(true, true, SeatLevels(seats, listOf(2, 2, 2, 2)), 7, true, true)
        else ClimateState(true, false, SeatLevels(seats, listOf(2, 1, 0, 0)), 3, true, false)
        activity.setContent {
            CompositionLocalProvider(LocalClimatePreview provides climate, LocalGrClock provides { NOW }) {
                Box(Modifier.size(1280.dp, 604.dp)) {
                    GraphiteScreen(lang, state(lang).copy(v12Low = v12Low), online = true, music, NoControls, onPeriod = {}, onWeatherTick = {})
                }
            }
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(4))
        val view = activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Suppress("CyclomaticComplexMethod") // normal or extreme values, field by field
    private fun state(lang: GrLang): GraphiteCardsState {
        val w = lang.words
        val now = NOW / 1000
        val x = extreme
        return GraphiteCardsState(
            data = HomeData(
                socPercent = if (x) 100 else 70, fuelPercent = if (x) 100 else 68,
                evRangeKm = if (x) 230 else 70, fuelRangeKm = if (x) 820 else 785,
                totalRangeKm = if (x) 1_050 else 855,
                insideTemp = -3, outsideTemp = -6, compressorKw = if (x) 2.4 else null, batteryTemp = if (x) -15 else -2, speedKmh = 0, powerKw = if (charging) -6.6 else 0.0,
                odometerKm = if (x) 213_972 else 13_972,
                driveMode = "HEV", driveProfile = "NORMAL", driveProfiles = emptyList(), frontShare = null,
                periodCost = "", periodKm = "", weekPer100 = emptyList(), events = emptyList(), currency = "₸",
                engineRpm = if (x) 5_850 else 1_404, gear = 1, powerState = 2, engineKm = if (x) 105_120 else 5_120,
                evKm = if (x) 108_852 else 8_852,
                chargingStatus = if (charging) 2 else null, batteryPowerKw = if (charging) -6.6 else null,
                tyreKpa = if (x) listOf(350, 350, 350, 105) else listOf(240, 242, 251, 192),
                tyreC = if (x) listOf(105, -15, 105, -15) else listOf(-3, -3, -2, -2),
                voltage12v = if (x) 14.8 else 13.7, insulationKohm = if (x) 10_000 else 16_300,
                batteryTempMin = if (x) -15 else -3, batteryTempMax = if (x) -14 else -2,
            ),
            period = ChartPeriod.DAY,
            energy = EnergySeries(
                labels = listOf("06", "09", "12", "15", "18", "21"),
                kwh = listOf(0.0, 1.6, 0.8, 3.9, 0.8, 0.0), litres = listOf(0.0, 0.0, 0.55, 1.3, 0.0, 0.0), current = 4,
                totalKwh = if (x) 128.4 else 7.9, totalLitres = if (x) 60.2 else 1.8, totalKm = if (x) 1_050.0 else 86.0,
                kwhPer100 = if (x) 28.5 else 18.6, litresPer100 = if (x) 12.4 else 5.9,
                electricShare = if (x) 100 else 72, empty = false, period = ChartPeriod.DAY,
            ),
            trip = if (x) TripCardModel(TripCardMode.CURRENT, 1_050.5, 792, 0, 131.8, 60.0, 0.0, 0.0)
            else TripCardModel(TripCardMode.CURRENT, 12.4, 27, 3, 2.1, 0.6, 0.0, 0.0),
            soh = if (x) 100f else 99f,
            pmSides = listOf(Pm25Side(w.outside, if (x) 188 else 48, AqiGrade.of(if (x) 188 else 48)), Pm25Side(w.cabin, if (x) 156 else 8, AqiGrade.of(if (x) 156 else 8))),
            tankL = 83.0,
            power = if (x) GrPowertrain(MotorTemps(inverterFront = 105, motorFront = -15, inverterRear = 105, motorRear = -15), coolantC = 108)
            else GrPowertrain(MotorTemps(inverterFront = -2, motorFront = -1, inverterRear = 0, motorRear = -4), coolantC = 58),
            pressureUnit = "bar",
            guidance = NavGuidanceHub.Snapshot(),
            capacityKwh = 31.8,
            carName = "George Diakonashvili",
            weather = WeatherForecast(
                fetchedAtMs = NOW, lat = 43.25, lon = 76.95, utcOffsetSec = 18_000,
                temp = if (x) -15.0 else -2.0, feelsLike = if (x) -23.0 else -5.0, code = if (x) 95 else 45,
                hours = (1..10).map { h -> val k = (h + 1) / 2; WeatherSlot(now + h * 3_600L, if (x) -15.0 - k else -4.0 - k / 2, if (x) 71 else 3) },
                days = (1..5).map { WeatherSlot(now + it * 86_400L, if (x) -15.0 + it else 6.0 - it, if (x) 71 else 0, -9.0) },
            ),
            tripAvg = TripAverages(20.5, 6.2),
        )
    }

    /** A fix over Almaty, set straight into TrackingService's flow (its only writer is the GPS listener). */
    @Suppress("UNCHECKED_CAST")
    private fun placeCar() {
        runCatching {
            val f = TrackingService::class.java.getDeclaredField("_lastLocation").apply { isAccessible = true }
            val flow = f.get(null) as MutableStateFlow<Location?>
            flow.value = Location("gps").apply {
                latitude = if (extreme) -43.2112 else 43.2112
                longitude = if (extreme) -176.9794 else 76.9794
                altitude = if (extreme) 4_655.0 else 1_031.0
                accuracy = 4f
                bearing = if (extreme) 250f else 38f
                speed = if (extreme) 20f else 0f
                time = NOW
            }
            // The trip so far: a pass up and down ending where the car is now (a new trip each shot).
            val now = if (extreme) 4_655.0 else 1_031.0
            val up = if (extreme) 2_380.0 else 420.0
            val down = if (extreme) 1_745.0 else 380.0
            GeoTrail.add(Location("gps"), tripKey = null)
            listOf(now - up + down, now + down, now).forEach { a ->
                GeoTrail.add(Location("gps").apply { altitude = a; bearing = 38f; speed = 10f }, tripKey = NOW)
            }
        }
    }

    private object NoControls : MusicControls {
        override fun playPause() = Unit
        override fun play() = Unit
        override fun pause() = Unit
        override fun stop() = Unit
        override fun next() = Unit
        override fun previous() = Unit
        override fun openSource() = Unit
    }
}
