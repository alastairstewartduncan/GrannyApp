package com.grannyapp.weather

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class WeatherTest {
    private val json = """
        {"latitude":53.83,"longitude":-2.6,
         "current":{"time":"2026-11-30T22:00","interval":900,"temperature_2m":4.2,"weather_code":3},
         "hourly":{"time":["2026-11-30T20:00","2026-11-30T21:00","2026-11-30T22:00"],
                   "temperature_2m":[5.0,4.6,4.2],
                   "precipitation_probability":[20,null,60],
                   "precipitation":[0.0,0.4,1.1]},
         "daily":{"time":["2026-11-30","2026-12-01"],
                  "weather_code":[61,3],
                  "temperature_2m_max":[8.1,6.0],
                  "temperature_2m_min":[2.0,-1.5],
                  "precipitation_sum":[3.2,0.0],
                  "precipitation_probability_max":[80,10],
                  "sunrise":["2026-11-30T08:01","2026-12-01T08:03"],
                  "sunset":["2026-11-30T15:53","2026-12-01T15:52"]}}
    """.trimIndent()

    @Test
    fun parsesOpenMeteo() {
        val w = WeatherApi.parse(json)
        assertEquals(4.2, w.nowTempC, 1e-9)
        assertEquals(3, w.hours.size)
        assertEquals(0, w.hours[1].rainChance)
        val tomorrow = w.day(LocalDate.of(2026, 12, 1))!!
        assertEquals(-1.5, tomorrow.minC, 1e-9)
        assertEquals(LocalDateTime.of(2026, 11, 30, 15, 53), w.day(LocalDate.of(2026, 11, 30))!!.sunset)
        assertEquals(1.5, w.rainInLast(2, LocalDateTime.of(2026, 11, 30, 22, 0)), 1e-9)
        assertEquals("Light rain", WeatherWords.words(61))
    }
}
