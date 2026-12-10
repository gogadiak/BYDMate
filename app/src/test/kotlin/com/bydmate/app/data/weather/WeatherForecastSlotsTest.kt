package com.bydmate.app.data.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherForecastSlotsTest {
    private fun forecast(hours: List<Long>, days: List<Long>) = WeatherForecast(
        fetchedAtMs = 0, lat = 0.0, lon = 0.0, utcOffsetSec = 0, temp = 0.0, feelsLike = 0.0, code = 0,
        hours = hours.map { WeatherSlot(it, 0.0, 0) },
        days = days.map { WeatherSlot(it, 0.0, 0, 0.0) },
    )

    @Test fun `every second hour after now, five of them`() {
        val f = forecast((1L..20L).map { it * 3600 }, emptyList())
        assertEquals(listOf(2L, 4L, 6L, 8L, 10L).map { it * 3600 }, f.hoursAfter(0).map { it.epochSec })
    }

    @Test fun `hours that passed since the fetch are dropped`() {
        val f = forecast((1L..20L).map { it * 3600 }, emptyList())
        assertEquals(listOf(9L, 11L, 13L, 15L, 17L).map { it * 3600 }, f.hoursAfter(7 * 3600 + 60).map { it.epochSec })
    }

    @Test fun `days after the one now falls in`() {
        val day = 86_400L
        val f = forecast(emptyList(), (0L..6L).map { it * day })
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L).map { it * day }, f.daysAfter(day / 2).map { it.epochSec })
        assertEquals(listOf(3L, 4L, 5L, 6L).map { it * day }, f.daysAfter(2 * day + 10).map { it.epochSec })
    }
}
