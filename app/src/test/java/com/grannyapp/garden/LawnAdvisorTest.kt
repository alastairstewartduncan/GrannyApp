package com.grannyapp.garden

import com.grannyapp.weather.DayWeather
import com.grannyapp.weather.HourWeather
import com.grannyapp.weather.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month

class LawnAdvisorTest {
    private val june = LocalDate.of(2026, 6, 10)

    /** Two days of hourly weather around [day]; [wet] marks hours with rain. */
    private fun weather(
        day: LocalDate,
        max: Double = 18.0,
        min: Double = 9.0,
        wet: (LocalDateTime) -> Boolean = { false },
        rainChance: (LocalDateTime) -> Int = { 10 },
    ): Weather {
        val hours = (0 until 72).map { h ->
            val t = day.minusDays(1).atStartOfDay().plusHours(h.toLong())
            HourWeather(t, 15.0, rainChance(t), if (wet(t)) 1.0 else 0.0)
        }
        val days = (-1..1).map { o ->
            DayWeather(day.plusDays(o.toLong()), 1, max, min, 0.0, 10, null, day.plusDays(o.toLong()).atTime(21, 0))
        }
        return Weather(15.0, 1, hours, days)
    }

    @Test
    fun dryJuneMorningIsGreen() {
        val v = LawnAdvisor.verdict(weather(june), june.atTime(11, 0), june.minusDays(7))
        assertEquals(Light.GREEN, v.light)
        assertEquals("Good day to mow", v.headline)
        assertTrue(v.detail, v.detail.contains("6pm"))
    }

    @Test
    fun recentRainIsRed() {
        val w = weather(june, wet = { it == june.atTime(9, 0) })
        assertEquals(Light.RED, LawnAdvisor.verdict(w, june.atTime(11, 0), null).light)
    }

    @Test
    fun showersThenDryMeansWait() {
        val w = weather(june, rainChance = { if (it.toLocalDate() == june && it.hour in 11..13) 80 else 10 })
        val v = LawnAdvisor.verdict(w, june.atTime(11, 0), null)
        assertEquals(Light.AMBER, v.light)
        assertTrue(v.detail, v.detail.startsWith("Wait until 2pm"))
    }

    @Test
    fun winterAndFrostAndJustMowed() {
        val dec = LocalDate.of(2026, 12, 3)
        assertEquals("No need to mow", LawnAdvisor.verdict(weather(dec, max = 6.0, min = 1.0), dec.atTime(12, 0), null).headline)
        val frosty = weather(june.withMonth(4), min = -1.0)
        assertEquals("Not this morning", LawnAdvisor.verdict(frosty, june.withMonth(4).atTime(10, 0), null).headline)
        assertEquals("No need yet", LawnAdvisor.verdict(weather(june), june.atTime(11, 0), june.minusDays(1)).headline)
        assertEquals("Too late today", LawnAdvisor.verdict(weather(june), june.atTime(19, 30), null).headline)
    }

    @Test
    fun calendarCoversEveryMonth() {
        assertEquals(Month.values().toSet(), LAWN_YEAR.map { it.month }.toSet())
        assertEquals(Month.values().toSet(), GARDEN_JOBS.keys)
        assertEquals(Month.values().toSet(), NATURE_NOTES.keys)
        val ids = GARDEN_JOBS.values.flatten().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}
