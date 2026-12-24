package com.bydmate.app.ui.home.graphite

import com.bydmate.app.data.autoservice.Pm25
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrMaterial
import com.bydmate.app.ui.design.grLang
import com.bydmate.app.ui.design.words
import com.bydmate.app.ui.home.cdrive.ChartPeriod
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** The pure functions of the Graphite home in each app language; RU is what the home shows today. */
class GraphiteLocaleTest {
    private val nnbsp = ' '

    // 2026-11-16 is a Monday; the week window runs Tuesday..Monday.
    private val monday = ZonedDateTime.of(2026, 11, 16, 18, 42, 0, 0, ZoneId.of("Europe/Moscow"))

    @Test fun languageTags() {
        assertEquals(GrLang.RU, grLang("ru"))
        assertEquals(GrLang.EN, grLang("en"))
        assertEquals(GrLang.EN, grLang("en-US"))
        assertEquals(GrLang.RU, grLang(null))
        assertEquals(GrLang.RU, grLang(""))
        assertEquals(GrLang.RU, grLang("de"))
    }

    @Test fun decimals() {
        assertEquals("1234,5", grDec(1234.5, lang = GrLang.RU))
        assertEquals("12${nnbsp}345,5", grDec(12345.5, lang = GrLang.RU))
        assertEquals("1234.5", grDec(1234.5, lang = GrLang.EN))
        assertEquals("12,345.5", grDec(12345.5, lang = GrLang.EN))
        assertEquals("−0.5", grDec(-0.5, lang = GrLang.EN))
        assertEquals("0.0", grDec(-0.01, lang = GrLang.EN))
        assertEquals(grDec(1234.5), grDec(1234.5, lang = GrLang.RU))
    }

    @Test fun ints() {
        for (lang in GrLang.entries) assertEquals(lang.name, "−7", grInt(-7, lang))
        assertEquals("−1240", grInt(-1240, GrLang.RU))
        assertEquals("−12${nnbsp}400", grInt(-12400, GrLang.RU))
        assertEquals("−1240", grInt(-1240, GrLang.EN))
        assertEquals("−12,400", grInt(-12400, GrLang.EN))
        assertEquals("−7°", grDeg(-7, GrLang.EN))
    }

    @Test fun durations() {
        assertEquals("1 ч 12 мин", grDuration(72, GrLang.RU))
        assertEquals("1 h 12 min", grDuration(72, GrLang.EN))
        assertEquals("2 h", grDuration(120, GrLang.EN))
        assertEquals("45 min", grDuration(45, GrLang.EN))
    }

    @Test fun dates() {
        val d = LocalDate.of(2026, 11, 16)
        assertEquals("Пн, 16 ноября 2026", grDate(d, GrLang.RU))
        assertEquals("Mon, 16 November 2026", grDate(d, GrLang.EN))
        val sunday = LocalDate.of(2026, 3, 1)
        assertEquals("Sun, 1 March 2026", grDate(sunday, GrLang.EN))
    }

    @Test fun powerChips() {
        assertEquals("Включен · Ready", powerChip(2, GrLang.RU))
        assertEquals("On · Ready", powerChip(2, GrLang.EN))
        assertEquals("Off", powerChip(0, GrLang.EN))
        assertEquals("Engine running", engineChip(1240, GrLang.EN))
    }

    @Test fun weekLabels() {
        fun week(lang: GrLang) = EnergyBuckets.build(emptyList(), ChartPeriod.WEEK, monday, lang).labels
        assertEquals(listOf("Вт", "Ср", "Чт", "Пт", "Сб", "Вс", "Пн"), week(GrLang.RU))
        assertEquals(listOf("Tue", "Wed", "Thu", "Fri", "Sat", "Sun", "Mon"), week(GrLang.EN))
        assertEquals(week(GrLang.RU), EnergyBuckets.build(emptyList(), ChartPeriod.WEEK, monday).labels)
    }

    @Test fun pm25InEnglish() {
        assertEquals(
            listOf(Pm25Side("Inside", 12, AqiGrade.MODERATE), Pm25Side("Outside", 35, AqiGrade.MODERATE)),
            pm25Sides(Pm25(inside = 12, outside = 35, levelIn = 1, levelOut = 2), GrLang.EN),
        )
    }

    @Test fun footerUnits() {
        assertEquals("3.5 MΩ", insulationText(3_500, GrLang.EN))
        assertEquals("12.5 MΩ", insulationText(12_480, GrLang.EN))
        assertEquals("13.8", voltageText(13.84, GrLang.EN))
    }

    @Test fun materialNames() {
        assertEquals(listOf("Нет", "Песок", "Соты", "Топо"), GrMaterial.entries.map { it.title(GrLang.RU) })
        assertEquals(listOf("None", "Sand", "Comb", "Topo"), GrMaterial.entries.map { it.title(GrLang.EN) })
    }

    @Test fun englishHasNoCyrillic() {
        fun String.cyrillic() = any { it in 'Ѐ'..'ӿ' }
        for (lang in listOf(GrLang.EN)) {
            val d = LocalDate.of(2026, 11, 16)
            val texts = listOfNotNull(
                grDate(d, lang), grDuration(72, lang), powerChip(2, lang), powerChip(0, lang), engineChip(1, lang),
                insulationText(3_500, lang), insulationText(12_000, lang),
            ) +
                GrMaterial.entries.map { it.title(lang) } +
                lang.words.let { listOf(it.km, it.kwh, it.litre, it.kmh, it.rpm, it.cabin, it.outside) }
            for (t in texts) assertEquals("$lang: $t", false, t.cyrillic())
        }
    }
}
