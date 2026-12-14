package com.bydmate.app.ui.home.graphite

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/*
 * The Graphite home in the app language. The cards' phrases are resources (strings_graphite.xml);
 * the short words, units and number / date rules the pure functions need are the tables below,
 * so the functions stay testable without Android. Russian is the default, as in the app.
 */

/** The app languages the Graphite home speaks. */
enum class GrLang { RU, EN }

/** The language of a locale tag ("en", "en-US", "ru"); anything else, or none, reads Russian. */
fun grLang(tag: String?): GrLang = when (tag?.trim()?.lowercase()?.substringBefore('-')?.substringBefore('_')) {
    "en" -> GrLang.EN
    else -> GrLang.RU
}

/** The Graphite home's language; GraphiteHome provides it from the app configuration. */
val LocalGrLang = staticCompositionLocalOf { GrLang.RU }

/** The app language as MainActivity sets it (LocalConfiguration follows a switch in place). */
@Composable
fun rememberGrLang(): GrLang {
    // The units and numbers follow the same Resources the titles (stringResource) come from, so one
    // card never mixes «Total range» with «км»; LocalConfiguration is read to recompose on a change.
    val config = LocalConfiguration.current
    val language = LocalContext.current.resources.configuration.locales[0].language
    return remember(language, config) { grLang(language) }
}

/** One language's words for the pure functions. Lists run Monday..Sunday and January..December. */
internal data class GrWords(
    val decimal: Char,
    val group: Char,
    /** Day labels of the week chart. */
    val weekdays: List<String>,
    /** Days and months as the top-bar date writes them. */
    val dateWeekdays: List<String>,
    val months: List<String>,
    val date: (weekday: String, day: Int, month: String, year: Int) -> String,
    val hour: String,
    val minute: String,
    /** Between a number and its unit in a duration ("1 ч", "1小时"). */
    val unitGap: String,
    val km: String,
    val kwh: String,
    val litre: String,
    val kmh: String,
    val rpm: String,
    val kohm: String,
    val mohm: String,
    val powerOn: String,
    val powerOff: String,
    val engineRunning: String,
    val acAuto: String,
    val climate: String,
    val ice: String,
    /** PM2.5 grades: excellent, good, fair, poor. */
    val pm25: List<String>,
    val cabin: String,
    val outside: String,
    val onTheRoad: String,
    val parked: String,
    val onDriveSuffix: String,
    val onParkSuffix: String,
    /** In GrMaterial order. */
    val materials: List<String>,
    /** In GrRelief order. */
    val reliefs: List<String>,
)

private const val NNBSP = ' '

private val WORDS_RU = GrWords(
    decimal = ',', group = NNBSP,
    weekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"),
    dateWeekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"),
    months = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    ),
    date = { w, d, m, y -> "$w, $d $m $y" },
    hour = "ч", minute = "мин", unitGap = " ",
    km = "км", kwh = "кВт·ч", litre = "л", kmh = "км/ч", rpm = "об/мин", kohm = "кОм", mohm = "МОм",
    powerOn = "Включен", powerOff = "Выключен", engineRunning = "Двигатель заведён",
    acAuto = "Авто", climate = "Климат", ice = "Гололёд",
    pm25 = listOf("отлично", "хорошо", "средне", "плохо"),
    cabin = "Салон", outside = "Снаружи",
    onTheRoad = "в пути", parked = "стоянка", onDriveSuffix = "в пути", onParkSuffix = "на стоянке",
    materials = listOf(
        "Без материала", "Стекло", "Матовое стекло", "Рояльный лак", "Металл", "Титан",
        "Песок мелкий", "Бетон", "Сота", "Тёмное дерево", "Топография",
    ),
    reliefs = listOf("Плоский", "Выпуклый", "Вогнутый"),
)

private val WORDS_EN = GrWords(
    decimal = '.', group = ',',
    weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    dateWeekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    ),
    date = { w, d, m, y -> "$w, $d $m $y" },
    hour = "h", minute = "min", unitGap = " ",
    km = "km", kwh = "kWh", litre = "L", kmh = "km/h", rpm = "rpm", kohm = "kΩ", mohm = "MΩ",
    powerOn = "On", powerOff = "Off", engineRunning = "Engine running",
    acAuto = "Auto", climate = "Climate", ice = "Ice risk",
    pm25 = listOf("excellent", "good", "moderate", "poor"),
    cabin = "Inside", outside = "Outside",
    onTheRoad = "on the road", parked = "parked", onDriveSuffix = "on the road", onParkSuffix = "parked",
    materials = listOf(
        "None", "Glass", "Frosted glass", "Piano black", "Metal", "Titanium",
        "Fine sand", "Concrete", "Honeycomb", "Dark wood", "Topography",
    ),
    reliefs = listOf("Flat", "Convex", "Concave"),
)

/** This language's words. */
internal val GrLang.words: GrWords
    get() = when (this) {
        GrLang.RU -> WORDS_RU
        GrLang.EN -> WORDS_EN
    }
