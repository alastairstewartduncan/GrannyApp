package com.grannyapp.weather

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

data class HourWeather(val time: LocalDateTime, val tempC: Double, val rainChance: Int, val rainMm: Double)

data class DayWeather(
    val date: LocalDate,
    val code: Int,
    val maxC: Double,
    val minC: Double,
    val rainMm: Double,
    val rainChance: Int,
    val sunrise: LocalDateTime?,
    val sunset: LocalDateTime?,
)

data class Weather(
    val nowTempC: Double,
    val nowCode: Int,
    val hours: List<HourWeather>,
    val days: List<DayWeather>,
) {
    fun day(date: LocalDate) = days.firstOrNull { it.date == date }

    /** Rain that fell in the [hours] before [now]. */
    fun rainInLast(hours: Int, now: LocalDateTime): Double =
        this.hours.filter { it.time.isAfter(now.minusHours(hours.toLong())) && !it.time.isAfter(now) }.sumOf { it.rainMm }

    fun hoursBetween(from: LocalDateTime, to: LocalDateTime) =
        hours.filter { !it.time.isBefore(from) && it.time.isBefore(to) }
}

/**
 * Weather from Open-Meteo: free, no key, and it includes the last two days so
 * we know whether the grass is still wet.
 */
object WeatherApi {
    fun url(lat: Double, lon: Double) =
        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code" +
            "&hourly=temperature_2m,precipitation_probability,precipitation" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,sunrise,sunset" +
            "&past_days=2&forecast_days=4&timezone=Europe%2FLondon"

    fun parse(json: String): Weather {
        val o = JSONObject(json)
        val cur = o.getJSONObject("current")
        val h = o.getJSONObject("hourly")
        val hTimes = h.getJSONArray("time")
        val hours = (0 until hTimes.length()).map { i ->
            HourWeather(
                time = LocalDateTime.parse(hTimes.getString(i)),
                tempC = h.getJSONArray("temperature_2m").num(i),
                rainChance = h.optJSONArray("precipitation_probability")?.num(i)?.toInt() ?: 0,
                rainMm = h.optJSONArray("precipitation")?.num(i) ?: 0.0,
            )
        }
        val d = o.getJSONObject("daily")
        val dTimes = d.getJSONArray("time")
        val days = (0 until dTimes.length()).map { i ->
            DayWeather(
                date = LocalDate.parse(dTimes.getString(i)),
                code = d.getJSONArray("weather_code").num(i).toInt(),
                maxC = d.getJSONArray("temperature_2m_max").num(i),
                minC = d.getJSONArray("temperature_2m_min").num(i),
                rainMm = d.optJSONArray("precipitation_sum")?.num(i) ?: 0.0,
                rainChance = d.optJSONArray("precipitation_probability_max")?.num(i)?.toInt() ?: 0,
                sunrise = d.optJSONArray("sunrise")?.optString(i)?.takeIf { it.isNotBlank() }?.let { LocalDateTime.parse(it) },
                sunset = d.optJSONArray("sunset")?.optString(i)?.takeIf { it.isNotBlank() }?.let { LocalDateTime.parse(it) },
            )
        }
        return Weather(cur.getDouble("temperature_2m"), cur.getInt("weather_code"), hours, days)
    }

    private fun JSONArray.num(i: Int): Double = if (isNull(i)) 0.0 else getDouble(i)
}

/** WMO weather codes in plain words. */
object WeatherWords {
    fun emoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "🌤"
        3 -> "☁️"
        45, 48 -> "🌫"
        in 51..57 -> "🌦"
        in 61..67, in 80..82 -> "🌧"
        in 71..77, 85, 86 -> "❄️"
        in 95..99 -> "⛈"
        else -> "🌥"
    }

    fun words(code: Int): String = when (code) {
        0 -> "Sunny"
        1 -> "Mostly sunny"
        2 -> "Sunny spells"
        3 -> "Cloudy"
        45, 48 -> "Foggy"
        in 51..57 -> "Drizzle"
        61, 80 -> "Light rain"
        63, 81 -> "Rain"
        65, 82 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        in 71..77, 85, 86 -> "Snow"
        in 95..99 -> "Thunderstorms"
        else -> "Mixed"
    }
}
