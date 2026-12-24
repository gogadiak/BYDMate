package com.bydmate.app.ui.home.graphite

import android.location.Location
import com.bydmate.app.fork.cells.motors.MotorTemps
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.service.TrackingService
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.MusicControls
import com.bydmate.app.ui.home.cdrive.ChartPeriod
import kotlinx.coroutines.flow.MutableStateFlow

/** The renders' wall clock: 2027-01-15 13:00 in Almaty. */
internal const val NOW = 1_800_000_000_000L

@Suppress("CyclomaticComplexMethod") // normal or extreme values, field by field
internal fun homeSample(x: Boolean = false, charging: Boolean = false, v12Low: Boolean = false): GraphiteCardsState {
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
        tankL = 83.0,
        power = if (x) GrPowertrain(MotorTemps(inverterFront = 105, motorFront = -15, inverterRear = 105, motorRear = -15), coolantC = 108)
        else GrPowertrain(MotorTemps(inverterFront = -2, motorFront = -1, inverterRear = 0, motorRear = -4), coolantC = 58),
        guidance = NavGuidanceHub.Snapshot(),
        capacityKwh = 31.8,
        carName = "George Diakonashvili",
        tripAvg = TripAverages(20.5, 6.2), v12Low = v12Low,
    )
}

/** The bar's «PM2.5»: a bad and a good day outside. */
internal fun pmSample(lang: GrLang, x: Boolean = false): List<Pm25Side> {
    val (out, cabin) = if (x) 188 to 156 else 48 to 8
    return listOf(Pm25Side(lang.words.outside, out, AqiGrade.of(out)), Pm25Side(lang.words.cabin, cabin, AqiGrade.of(cabin)))
}

/** A fix over Almaty, set straight into TrackingService's flow (its only writer is the GPS listener). */
@Suppress("UNCHECKED_CAST")
internal fun placeCar(extreme: Boolean = false) {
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

internal object NoControls : MusicControls {
    override fun playPause() = Unit
    override fun play() = Unit
    override fun pause() = Unit
    override fun stop() = Unit
    override fun next() = Unit
    override fun previous() = Unit
    override fun openSource() = Unit
}
