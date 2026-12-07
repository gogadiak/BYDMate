package com.bydmate.app.ui.home.graphite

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

/**
 * Draws the whole Graphite home at the car's size (1280 × 540 dp at 2×: 2560 × 1080 px) with
 * realistic values and saves PNGs to build/screenshots; CI uploads them, so every layout change is
 * looked at before an APK goes out (owner, 2026-12-02: «всё проверяй»).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w1280dp-h540dp-xhdpi", application = Application::class)
class GraphiteScreenshotTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test fun weatherAndGeographyEn() {
        GraphiteLookState.selectRightBottom(app, GrRightBottom.WEATHER)
        GraphiteLookState.selectCenterBottom(app, GrCenterBottom.GEOGRAPHY)
        shoot("home_weather_geo_en", GrLang.EN)
    }

    @Test fun tiresAndEnergyRu() {
        GraphiteLookState.selectRightBottom(app, GrRightBottom.TIRES)
        GraphiteLookState.selectCenterBottom(app, GrCenterBottom.ENERGY)
        shoot("home_tires_energy_ru", GrLang.RU)
    }

    /** A long trip: 100,5 km must still fit the km cell (owner, 2026-12-02). */
    @Test fun longTripRu() {
        GraphiteLookState.selectRightBottom(app, GrRightBottom.WEATHER)
        GraphiteLookState.selectCenterBottom(app, GrCenterBottom.GEOGRAPHY)
        tripKm = 100.5
        altitude = 2_350.0
        shoot("home_trip_100_ru", GrLang.RU)
    }

    /** And a four-digit one. */
    @Test fun veryLongTripEn() {
        GraphiteLookState.selectRightBottom(app, GrRightBottom.WEATHER)
        GraphiteLookState.selectCenterBottom(app, GrCenterBottom.GEOGRAPHY)
        tripKm = 1_250.5
        shoot("home_trip_1250_en", GrLang.EN)
    }

    /** A full charge and a full tank: 100 % must fit both dials (owner, 2026-12-07). */
    @Test fun fullTankAndChargeRu() {
        GraphiteLookState.selectRightBottom(app, GrRightBottom.WEATHER)
        GraphiteLookState.selectCenterBottom(app, GrCenterBottom.GEOGRAPHY)
        full = true
        shoot("home_full_100_ru", GrLang.RU)
    }

    @Test fun fullTankAndChargeEn() {
        GraphiteLookState.selectRightBottom(app, GrRightBottom.TIRES)
        GraphiteLookState.selectCenterBottom(app, GrCenterBottom.ENERGY)
        full = true
        shoot("home_full_100_en", GrLang.EN)
    }

    /** The five materials of 1.0.7 (bolatbekb 000e93a4b), each on the whole dashboard. */
    @Test fun newMaterialsRu() {
        GraphiteLookState.selectRightBottom(app, GrRightBottom.WEATHER)
        GraphiteLookState.selectCenterBottom(app, GrCenterBottom.GEOGRAPHY)
        val new = listOf(GrMaterial.FROSTED_GLASS, GrMaterial.PIANO_BLACK, GrMaterial.TITANIUM, GrMaterial.HONEYCOMB, GrMaterial.DARK_WOOD)
        for (m in new) {
            GraphiteLookState.selectMaterial(app, m)
            shoot("material_${m.id}", GrLang.RU)
        }
        GraphiteLookState.selectMaterial(app, GrMaterial.SAND_FINE)
    }

    private var tripKm = 12.4
    private var altitude = 1_015.0
    private var full = false

    private fun shoot(name: String, lang: GrLang) {
        // The resources follow the language too, as on the car.
        RuntimeEnvironment.setQualifiers(if (lang == GrLang.RU) "+ru" else "+en")
        placeCar()
        val music = mutableStateOf(NowPlaying(artist = "Artist", title = "Track title", isPlaying = false, positionMs = 0, durationMs = 221_000))
        // Plain Robolectric rather than the Compose test rule: the home's endless animations (photo
        // drift, pulses) never let that rule call the UI idle.
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            Box(Modifier.size(1280.dp, 540.dp)) {
                GraphiteScreen(lang, state(lang), online = true, music, NoControls, onPeriod = {}, onWeatherTick = {})
            }
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(4))
        val view = activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun state(lang: GrLang): GraphiteCardsState {
        val w = lang.words
        val now = System.currentTimeMillis() / 1000
        return GraphiteCardsState(
            data = HomeData(
                socPercent = if (full) 100 else 57, fuelPercent = if (full) 100 else 64,
                evRangeKm = if (full) 125 else 55, fuelRangeKm = if (full) 1_010 else 752,
                totalRangeKm = if (full) 1_135 else 807,
                insideTemp = 13, outsideTemp = 10, batteryTemp = 12, speedKmh = 0, powerKw = 0.0, odometerKm = 13_815,
                driveMode = "HEV", driveProfile = "NORMAL", driveProfiles = emptyList(), frontShare = null,
                periodCost = "", periodKm = "", weekPer100 = emptyList(), events = emptyList(), currency = "₸",
                engineRpm = 0, gear = 1, powerState = 2, engineKm = 5_012, evKm = 8_802,
                tyreKpa = listOf(250, 250, 248, 249), tyreC = listOf(12, 12, 13, 13),
                voltage12v = 13.9, insulationKohm = 16_800, batteryTempMin = 11, batteryTempMax = 12,
            ),
            period = ChartPeriod.DAY,
            energy = EnergySeries(
                labels = listOf("06", "09", "12", "15", "18", "21"),
                kwh = listOf(0.0, 2.4, 1.1, 3.6, 0.8, 0.0), litres = listOf(0.0, 0.0, 0.6, 1.2, 0.0, 0.0), current = 4,
                totalKwh = 7.9, totalLitres = 1.8, totalKm = 86.4, kwhPer100 = 18.6, litresPer100 = 5.9,
                electricShare = 72, empty = false, period = ChartPeriod.DAY,
            ),
            trip = TripCardModel(TripCardMode.CURRENT, tripKm, 25, 3, 1.8, 0.9, 0.1, 0.0),
            soh = 98f,
            pmSides = listOf(Pm25Side(w.outside, 48, "", Tone.FUEL), Pm25Side(w.cabin, 14, "", Tone.ELECTRIC)),
            tankL = 83.0,
            power = GrPowertrain(MotorTemps(inverterFront = 19, motorFront = 21, inverterRear = 9, motorRear = 12), coolantC = 17),
            pressureUnit = "bar",
            guidance = NavGuidanceHub.Snapshot(),
            capacityKwh = 31.8,
            carName = "George Diakonashvili",
            weather = WeatherForecast(
                fetchedAtMs = System.currentTimeMillis(), lat = 43.25, lon = 76.95, utcOffsetSec = 18_000,
                temp = 9.0, feelsLike = 7.0, code = 53,
                hours = listOf(WeatherSlot(now + 7_200, 7.0, 61), WeatherSlot(now + 14_400, 4.0, 3), WeatherSlot(now + 21_600, 3.0, 2)),
                days = listOf(
                    WeatherSlot(now + 86_400, 1.0, 71, -4.0), WeatherSlot(now + 172_800, -14.0, 3, -18.0),
                    WeatherSlot(now + 259_200, -6.0, 0, -9.0),
                ),
            ),
        )
    }

    /** A fix over Almaty, set straight into TrackingService's flow (its only writer is the GPS listener). */
    @Suppress("UNCHECKED_CAST")
    private fun placeCar() {
        runCatching {
            val f = TrackingService::class.java.getDeclaredField("_lastLocation").apply { isAccessible = true }
            val flow = f.get(null) as MutableStateFlow<Location?>
            flow.value = Location("gps").apply {
                latitude = 43.2528
                longitude = 76.954
                altitude = this@GraphiteScreenshotTest.altitude
                accuracy = 4f
                bearing = 312f
                speed = 0f
                time = System.currentTimeMillis()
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
