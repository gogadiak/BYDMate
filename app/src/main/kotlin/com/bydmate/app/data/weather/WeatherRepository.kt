package com.bydmate.app.data.weather

import android.content.Context
import android.location.Location
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale

/** One hour or one day of the forecast; [code] is the WMO weather code Open-Meteo returns. */
data class WeatherSlot(val epochSec: Long, val temp: Double, val code: Int, val tempMin: Double? = null)

/** The forecast shown on the home: now, the next hours, the next days. Times are local (utcOffsetSec). */
data class WeatherForecast(
    val fetchedAtMs: Long,
    val lat: Double,
    val lon: Double,
    val utcOffsetSec: Int,
    val temp: Double,
    val feelsLike: Double,
    val code: Int,
    val hours: List<WeatherSlot>,
    val days: List<WeatherSlot>,
) {
    /**
     * The next [HOURS_SHOWN] slots, every second hour after [nowSec]. Picked when drawn, not when
     * fetched (2.0.2 audit): a forecast kept from yesterday, or one fetched hours ago with no
     * network since, no longer shows hours that have passed.
     */
    fun hoursAfter(nowSec: Long): List<WeatherSlot> = hours.filter { it.epochSec > nowSec }
        .filterIndexed { i, _ -> i % HOUR_STEP == HOUR_STEP - 1 }
        .take(HOURS_SHOWN)

    /** The next [DAYS_SHOWN] days after the one [nowSec] falls in (a day slot is its local midnight). */
    fun daysAfter(nowSec: Long): List<WeatherSlot> = days.filter { it.epochSec > nowSec }.take(DAYS_SHOWN)

    private companion object {
        const val HOURS_SHOWN = 5 // BYD Friend 2.0.0: five rows in each forecast column
        const val HOUR_STEP = 2 // owner (2026-12-02): every second hour, 07:14 → 09:00, 11:00, 13:00
        const val DAYS_SHOWN = 5
    }
}

/**
 * The home's weather (owner, 2026-12-01): Open-Meteo, free and without a key or an account. Only the
 * car's position goes out, rounded to 0.01° (about 1 km). Asked again after [REFRESH_MS] or when the
 * car has moved [MOVE_M]; the last forecast is kept on disk so a cold start shows it at once.
 */
@Singleton
class WeatherRepository @Inject constructor(
    private val client: OkHttpClient,
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _forecast = MutableStateFlow(runCatching { prefs.getString(KEY_LAST, null)?.let { parse(it, 0L) } }.getOrNull())
    val forecast: StateFlow<WeatherForecast?> = _forecast.asStateFlow()
    private val lock = Mutex()
    private var lastTryMs = 0L

    /** Fetches a new forecast for [location] when the last one is stale or far away; failures keep the old one. */
    @Suppress("TooGenericExceptionCaught") // network and JSON: any failure keeps the forecast we have
    suspend fun refreshIfStale(location: Location?, nowMs: Long = System.currentTimeMillis()) {
        if (location == null) return
        lock.withLock {
            val old = _forecast.value
            if (!isStale(old, location.latitude, location.longitude, nowMs)) return
            if (nowMs - lastTryMs < RETRY_MS) return
            lastTryMs = nowMs
            try {
                val body = withContext(Dispatchers.IO) { fetch(location.latitude, location.longitude) } ?: return
                val parsed = parse(body, nowMs) ?: return
                _forecast.value = parsed
                prefs.edit().putString(KEY_LAST, body.withFetchedAt(nowMs)).apply()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "forecast failed", e)
            }
        }
    }

    private fun fetch(lat: Double, lon: Double): String? {
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f" +
                "&current=temperature_2m,apparent_temperature,weather_code" +
                "&hourly=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=6&timeformat=unixtime",
            lat, lon,
        )
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) {
                Log.w(TAG, "forecast HTTP ${r.code}")
                return null
            }
            return r.body?.string()
        }
    }

    companion object {
        private const val TAG = "WeatherRepository"
        private const val PREFS = "bydmate_weather"
        private const val KEY_LAST = "last_forecast"
        private const val KEY_FETCHED = "bydmate_fetched_at"
        const val REFRESH_MS = 30 * 60_000L
        const val MOVE_M = 20_000.0
        private const val RETRY_MS = 2 * 60_000L
        /** Hours kept from a fetch: two days, so the card can pick the next ones later. */
        private const val HOURS_KEPT = 48

        internal fun isStale(old: WeatherForecast?, lat: Double, lon: Double, nowMs: Long): Boolean {
            if (old == null) return true
            if (nowMs - old.fetchedAtMs >= REFRESH_MS) return true
            val d = FloatArray(1)
            Location.distanceBetween(old.lat, old.lon, lat, lon, d)
            return d[0] >= MOVE_M
        }

        private fun String.withFetchedAt(ms: Long): String =
            runCatching { JSONObject(this).put(KEY_FETCHED, ms).toString() }.getOrDefault(this)

        /** Open-Meteo's JSON (timeformat=unixtime) to the forecast: the next [HOURS] hours, today and the next days. */
        internal fun parse(json: String, nowMs: Long): WeatherForecast? = runCatching {
            val o = JSONObject(json)
            val cur = o.getJSONObject("current")
            val hourly = o.getJSONObject("hourly")
            val daily = o.getJSONObject("daily")
            val nowSec = cur.getLong("time")
            val hTime = hourly.getJSONArray("time")
            val hTemp = hourly.getJSONArray("temperature_2m")
            val hCode = hourly.getJSONArray("weather_code")
            // Every hour from now; [WeatherForecast.hoursAfter] picks every second one when drawn.
            val hours = (0 until hTime.length())
                .filter { hTime.getLong(it) > nowSec }
                .take(HOURS_KEPT)
                .map { WeatherSlot(hTime.getLong(it), hTemp.getDouble(it), hCode.getInt(it)) }
            val dTime = daily.getJSONArray("time")
            val dMax = daily.getJSONArray("temperature_2m_max")
            val dMin = daily.getJSONArray("temperature_2m_min")
            val dCode = daily.getJSONArray("weather_code")
            // every day of the forecast; [WeatherForecast.daysAfter] keeps the ones after today
            val days = (0 until dTime.length())
                .map { WeatherSlot(dTime.getLong(it), dMax.getDouble(it), dCode.getInt(it), dMin.getDouble(it)) }
            WeatherForecast(
                fetchedAtMs = if (nowMs > 0) nowMs else o.optLong(KEY_FETCHED, 0L),
                lat = o.getDouble("latitude"),
                lon = o.getDouble("longitude"),
                utcOffsetSec = o.optInt("utc_offset_seconds", 0),
                temp = cur.getDouble("temperature_2m"),
                feelsLike = cur.getDouble("apparent_temperature"),
                code = cur.getInt("weather_code"),
                hours = hours,
                days = days,
            )
        }.getOrNull()
    }
}

/** The kinds of weather the card draws, from the WMO code. */
enum class WeatherKind { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, SHOWERS, THUNDER }

fun weatherKind(code: Int): WeatherKind = when (code) {
    0 -> WeatherKind.CLEAR
    1, 2 -> WeatherKind.PARTLY
    3 -> WeatherKind.CLOUDY
    45, 48 -> WeatherKind.FOG
    in 51..57 -> WeatherKind.DRIZZLE
    in 61..67 -> WeatherKind.RAIN
    in 71..77, 85, 86 -> WeatherKind.SNOW
    in 80..82 -> WeatherKind.SHOWERS
    in 95..99 -> WeatherKind.THUNDER
    else -> WeatherKind.CLOUDY
}
