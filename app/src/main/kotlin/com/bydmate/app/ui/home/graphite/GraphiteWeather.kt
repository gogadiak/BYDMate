package com.bydmate.app.ui.home.graphite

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
 * The card under «Текущая поездка» when Settings › Appearance picks the weather: now on the left (the
 * temperature as the card's hero), the next hours over the next days on the right. [onTick] asks the
 * repository once a minute; it only goes to the network when the forecast is stale.
 */
@Composable
internal fun WeatherCard(forecast: WeatherForecast?, onTick: () -> Unit, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    LaunchedEffect(Unit) {
        while (true) {
            onTick()
            delay(WEATHER_TICK_MS)
        }
    }
    CardBody(modifier, bottom = 24) {
        CardHeader(R.drawable.gr_ic_wx_cloud, stringResource(R.string.home_gr_weather_title)) {
            forecast?.let {
                Text(clockText(it.fetchedAtMs), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption))
            }
        }
        if (forecast == null) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.home_gr_weather_wait), maxLines = 1, style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false))
            }
            return@CardBody
        }
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(8)), verticalAlignment = Alignment.CenterVertically) {
            WeatherNow(forecast, Modifier.width(px(240)))
            Box(Modifier.width(px(1)).fillMaxHeight().background(p.divider))
            Column(Modifier.weight(1f).fillMaxHeight().padding(start = px(14))) {
                SlotRow(forecast.hours, Modifier.weight(1f)) { hourLabel(it.epochSec, forecast.utcOffsetSec) }
                Box(Modifier.fillMaxWidth().height(px(1)).background(p.divider))
                SlotRow(forecast.days, Modifier.weight(1f)) { dayLabel(it.epochSec, forecast.utcOffsetSec, lang) }
            }
        }
    }
}

@Composable
private fun WeatherNow(f: WeatherForecast, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val kind = weatherKind(f.code)
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GrIcon(kind.icon(), 52f, p.weatherTint(kind))
            Spacer(Modifier.width(px(10)))
            // «−14°» at the hero size is wider than the column: it shrinks rather than clip.
            FitText(
                tempText(f.temp, lang), grStyle(GrType.HERO, GrType.W_HERO, -3f, p.textPrimary).copy(lineHeight = fs(GrType.HERO)),
                GrType.HERO, 56f, Modifier.weight(1f, fill = false),
            )
        }
        Text(
            stringResource(kind.title()), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
            style = grStyle(GrType.LABEL, GrType.W_LABEL, color = p.textSecondary, tnum = false), modifier = Modifier.padding(top = px(4)),
        )
        Text(
            stringResource(R.string.home_gr_weather_feels, tempText(f.feelsLike, lang)), maxLines = 1, softWrap = false,
            style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false),
        )
    }
}

/**
 * One line of three slots (owner, 2026-12-02), each centred in its share: the time or day with its
 * icon, then the temperature (a day adds its low, smaller and grey).
 */
@Composable
private fun SlotRow(slots: List<WeatherSlot>, modifier: Modifier, label: (WeatherSlot) -> String) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        for (s in slots) {
            val kind = weatherKind(s.code)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label(s), maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false))
                    Spacer(Modifier.width(px(8)))
                    GrIcon(kind.icon(), 28f, p.weatherTint(kind))
                }
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = px(2))) {
                    Text(tempText(s.temp, lang), maxLines = 1, softWrap = false, style = grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary))
                    s.tempMin?.let {
                        Text(
                            " " + tempText(it, lang), maxLines = 1, softWrap = false,
                            style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption),
                            modifier = Modifier.padding(bottom = px(3)),
                        )
                    }
                }
            }
        }
    }
}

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
    return String.format(java.util.Locale.ROOT, "%02d:00", t.hour)
}

private fun dayLabel(epochSec: Long, offsetSec: Int, lang: GrLang): String {
    val t = Instant.ofEpochSecond(epochSec).atOffset(ZoneOffset.ofTotalSeconds(offsetSec))
    return lang.words.weekdays[t.dayOfWeek.value - 1]
}

private fun clockText(ms: Long): String {
    val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    return String.format(java.util.Locale.ROOT, "%02d:%02d", t.hour, t.minute)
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
