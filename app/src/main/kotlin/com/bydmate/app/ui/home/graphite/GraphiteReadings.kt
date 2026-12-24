package com.bydmate.app.ui.home.graphite

import com.bydmate.app.data.autoservice.Pm25
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.words
import kotlin.math.roundToInt

/* The battery and air readings as the cards print them: PM2.5 grades, SOH, voltage, insulation. */

/**
 * The US AQI grades of PM2.5 by µg/m³ (EPA 2024; after bolatbekb 5.0.1.5): up to 9 good, 35 moderate, 55 unhealthy
 * for sensitive groups, 125 unhealthy, 225 very unhealthy, above that hazardous. The sensor gives whole µg/m³.
 */
internal enum class AqiGrade(val upTo: Int) {
    GOOD(9), MODERATE(35), SENSITIVE(55), UNHEALTHY(125), VERY_UNHEALTHY(225), HAZARDOUS(Int.MAX_VALUE);

    companion object {
        fun of(ugm3: Int): AqiGrade = entries.first { ugm3 <= it.upTo }
    }
}

internal data class Pm25Side(val label: String, val value: Int, val grade: AqiGrade)

/**
 * The sides of the PM2.5 line, cabin first. A side shows when the car's sensor serves it (its level 1..6) and gives a
 * value; the grade is the value's by US AQI, not the car's level. Null when none.
 */
internal fun pm25Sides(pm: Pm25?, lang: GrLang = GrLang.RU): List<Pm25Side>? {
    if (pm == null) return null
    val sides = listOfNotNull(
        pm25Side(lang.words.cabin, pm.inside, pm.levelIn),
        pm25Side(lang.words.outside, pm.outside, pm.levelOut),
    )
    return sides.ifEmpty { null }
}

private val SENSOR_LEVELS = 1..6

private fun pm25Side(label: String, value: Int?, level: Int?): Pm25Side? =
    if (value != null && level in SENSOR_LEVELS) Pm25Side(label, value, AqiGrade.of(value)) else null

internal fun sohText(soh: Float): String = "${soh.roundToInt()} %"

internal fun voltageText(volts: Double, lang: GrLang = GrLang.RU): String = grDec(volts, lang = lang)

/** From 1 000 kΩ (1 МОм) up, «12,8 МОм» — insulation normally reads 12–13 МОм; below that «500 кОм» for a degraded reading. */
internal fun insulationText(kohm: Int, lang: GrLang = GrLang.RU): String =
    if (kohm >= 1_000) grDec(kohm / 1000.0, lang = lang) + " " + lang.words.mohm else grInt(kohm, lang) + " " + lang.words.kohm
