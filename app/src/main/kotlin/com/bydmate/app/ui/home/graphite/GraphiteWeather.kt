package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.bydmate.app.R
import com.bydmate.app.data.weather.WeatherForecast
import com.bydmate.app.data.weather.WeatherKind
import com.bydmate.app.data.weather.WeatherSlot
import com.bydmate.app.data.weather.weatherKind
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/* ---------------------------------------------------------------- «Weather» (owner, 2026-12-01) */

private const val WEATHER_TICK_MS = 60_000L

/**
 * «Weather» tab (owner, 2026-12-09): now on top — the temperature as the hero, the weather's name and
 * «feels like» under it, its picture on the right; under a divider two columns of five, the next
 * hours on the left and the next days on the right. [onTick] asks the repository once a minute; it
 * only goes to the network when the forecast is stale.
 */
@Composable
internal fun WeatherPane(forecast: WeatherForecast?, onTick: () -> Unit) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    // The clock the forecast slots are picked by: moved on with every tick (once a minute).
    var nowSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            nowSec = System.currentTimeMillis() / 1000
            onTick()
            delay(WEATHER_TICK_MS)
        }
    }
    if (forecast == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            FitText(stringResource(R.string.home_gr_weather_wait), grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.CAPTION, 18f, Modifier)
        }
        return
    }
    val kind = weatherKind(forecast.code)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                FitText(
                    tempText(forecast.temp, lang), grStyle(GrType.HERO, GrType.W_HERO, -3f, p.textPrimary).copy(lineHeight = fs(GrType.HERO)),
                    GrType.HERO, 56f, Modifier.cssLine(GrType.HERO),
                )
                FitText(
                    stringResource(kind.title()), grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), GrType.LABEL, 24f,
                    Modifier.padding(top = px(4)), lineBox = true,
                )
                FitText(
                    stringResource(R.string.home_gr_weather_feels, tempText(forecast.feelsLike, lang)),
                    grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false), GrType.CAPTION, 20f, Modifier, lineBox = true,
                )
            }
            Spacer(Modifier.width(px(12)))
            GrIcon(kind.icon(), 104f, p.weatherTint(kind))
        }
        Box(Modifier.padding(vertical = px(20)).fillMaxWidth().height(px(1)).background(p.divider))
        Row(Modifier.fillMaxWidth().weight(1f)) {
            SlotColumn(forecast.hoursAfter(nowSec), Modifier.weight(1f)) { hourLabel(it.epochSec, forecast.utcOffsetSec) }
            Spacer(Modifier.width(px(16)))
            Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
            Spacer(Modifier.width(px(16)))
            SlotColumn(forecast.daysAfter(nowSec), Modifier.weight(1f)) { dayLabel(it.epochSec, forecast.utcOffsetSec, lang) }
        }
    }
}

/** Up to five rows spread over the column: the time or day, its icon, the temperature on the right. */
@Composable
private fun SlotColumn(slots: List<WeatherSlot>, modifier: Modifier, label: (WeatherSlot) -> String) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Column(modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
        for (s in slots.take(FORECAST_ROWS)) {
            val kind = weatherKind(s.code)
            Row(Modifier.fillMaxWidth().height(px(40)), verticalAlignment = Alignment.CenterVertically) {
                Text(label(s), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = true))
                Spacer(Modifier.weight(1f))
                GrIcon(kind.icon(), 24f, p.weatherTint(kind))
                Spacer(Modifier.weight(1f))
                Text(tempText(s.temp, lang), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary))
            }
        }
    }
}

/** Rows in each forecast column. */
private const val FORECAST_ROWS = 5

/** "−3°", "+2°", "0°": whole degrees with the sign, as forecasts write them. */
internal fun tempText(t: Double, lang: GrLang): String {
    val v = t.roundToInt()
    return when {
        v > 0 -> "+" + grInt(v, lang) + "°"
        else -> grInt(v, lang) + "°"
    }
}

private fun hourLabel(epochSec: Long, offsetSec: Int): String {
    val t = Instant.ofEpochSecond(epochSec).atOffset(ZoneOffset.ofTotalSeconds(offsetSec))
    // Owner (2026-12-09): the hour alone, «18», as the forecast column is narrow.
    return String.format(java.util.Locale.ROOT, "%02d", t.hour)
}

private fun dayLabel(epochSec: Long, offsetSec: Int, lang: GrLang): String {
    val t = Instant.ofEpochSecond(epochSec).atOffset(ZoneOffset.ofTotalSeconds(offsetSec))
    return lang.words.weekdays[t.dayOfWeek.value - 1].take(2)
}

private fun WeatherKind.icon(): Int = when (this) {
    WeatherKind.CLEAR -> R.drawable.gr_ic_wx_sun
    WeatherKind.PARTLY -> R.drawable.gr_ic_wx_partly
    WeatherKind.CLOUDY -> R.drawable.gr_ic_wx_cloud
    WeatherKind.FOG -> R.drawable.gr_ic_wx_fog
    WeatherKind.DRIZZLE, WeatherKind.RAIN, WeatherKind.SHOWERS -> R.drawable.gr_ic_wx_rain
    WeatherKind.SNOW -> R.drawable.gr_ic_wx_snow
    WeatherKind.THUNDER -> R.drawable.gr_ic_wx_thunder
}

private fun WeatherKind.title(): Int = when (this) {
    WeatherKind.CLEAR -> R.string.home_gr_wx_clear
    WeatherKind.PARTLY -> R.string.home_gr_wx_partly
    WeatherKind.CLOUDY -> R.string.home_gr_wx_cloudy
    WeatherKind.FOG -> R.string.home_gr_wx_fog
    WeatherKind.DRIZZLE -> R.string.home_gr_wx_drizzle
    WeatherKind.RAIN -> R.string.home_gr_wx_rain
    WeatherKind.SNOW -> R.string.home_gr_wx_snow
    WeatherKind.SHOWERS -> R.string.home_gr_wx_showers
    WeatherKind.THUNDER -> R.string.home_gr_wx_thunder
}

/** Sun in the fuel orange, rain and snow in the cold blue, clouds grey. */
private fun GrPalette.weatherTint(kind: WeatherKind): Color = when (kind) {
    WeatherKind.CLEAR, WeatherKind.PARTLY -> fuel
    WeatherKind.RAIN, WeatherKind.DRIZZLE, WeatherKind.SHOWERS, WeatherKind.THUNDER -> cold
    WeatherKind.SNOW -> textPrimary
    WeatherKind.CLOUDY, WeatherKind.FOG -> textSecondary
}
