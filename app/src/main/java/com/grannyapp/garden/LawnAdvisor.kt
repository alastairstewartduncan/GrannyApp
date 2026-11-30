package com.grannyapp.garden

import com.grannyapp.weather.Weather
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class Light { GREEN, AMBER, RED }

data class MowVerdict(val light: Light, val headline: String, val detail: String)

/**
 * "Should I mow today?" Looks at recent rain, frost, the next few hours of
 * forecast, the time of year and when she last mowed.
 */
object LawnAdvisor {
    private const val EARLIEST_HOUR = 10 // let the dew dry off first
    private const val LATEST_HOUR = 18
    private val hourFmt = DateTimeFormatter.ofPattern("ha", Locale.UK)

    private fun clock(t: LocalDateTime) = t.format(hourFmt).lowercase(Locale.UK)

    fun verdict(w: Weather, now: LocalDateTime, lastMowed: LocalDate?): MowVerdict {
        val today = now.toLocalDate()
        val day = w.day(today)
        val month = today.month
        val winter = month == Month.DECEMBER || month == Month.JANUARY || month == Month.FEBRUARY
        val sinceMowed = lastMowed?.let { ChronoUnit.DAYS.between(it, today) }

        if (winter && (day == null || day.maxC < 8)) {
            return MowVerdict(Light.RED, "No need to mow", "The grass is resting for winter. Keep off it when it's frosty or soggy.")
        }
        if (day != null && day.minC <= 0.5 && now.hour < 12) {
            return MowVerdict(Light.RED, "Not this morning", "There's been a frost. Walking on frozen grass bruises it, so wait until it's thawed.")
        }
        if (w.rainInLast(6, now) >= 0.5) {
            return MowVerdict(Light.RED, "Not today", "It's rained in the last few hours, so the grass is wet. Wet grass clogs the mower and tears.")
        }
        if (w.rainInLast(24, now) >= 4.0) {
            return MowVerdict(Light.RED, "Not today", "There was a lot of rain yesterday, so the lawn will be soggy. Give it a dry day first.")
        }

        val endHour = minOf(LATEST_HOUR, (day?.sunset?.hour ?: LATEST_HOUR))
        val start = maxOf(now.withMinute(0).withSecond(0).withNano(0), today.atTime(EARLIEST_HOUR, 0))
        val end = today.atTime(endHour, 0)
        if (!start.isBefore(end)) {
            val tomorrow = w.day(today.plusDays(1))
            val tip = if (tomorrow != null && tomorrow.rainChance < 40) "Tomorrow looks dry, so try then." else "Check again tomorrow."
            return MowVerdict(Light.AMBER, "Too late today", tip)
        }
        val hours = w.hoursBetween(start, end)
        val dry = hours.map { it.rainChance < 40 && it.rainMm < 0.2 }
        // Longest run of dry hours from here to the end of the day.
        var bestStart = -1
        var bestLen = 0
        var i = 0
        while (i < dry.size) {
            if (dry[i]) {
                var j = i
                while (j < dry.size && dry[j]) j++
                if (j - i > bestLen) { bestLen = j - i; bestStart = i }
                i = j
            } else i++
        }
        if (bestLen < 2) {
            return MowVerdict(Light.RED, "Not today", "Showers are likely on and off for the rest of the day.")
        }
        val windowFrom = hours[bestStart].time
        val windowTo = hours[bestStart + bestLen - 1].time.plusHours(1)
        val windowText = if (bestStart == 0) "It should stay dry until ${clock(windowTo)}."
        else "Wait until ${clock(windowFrom)}, then it should be dry until ${clock(windowTo)}."

        if (sinceMowed != null && sinceMowed <= 2) {
            return MowVerdict(Light.AMBER, "No need yet", "You mowed ${if (sinceMowed == 0L) "today" else if (sinceMowed == 1L) "yesterday" else "2 days ago"}. It can wait a few days.")
        }
        if (day != null && day.maxC >= 27) {
            return MowVerdict(Light.AMBER, "Mow in the cool of the evening", "It's very hot. Set the blades higher and leave the clippings on to keep moisture in. $windowText")
        }
        if (winter) {
            return MowVerdict(Light.AMBER, "Only if it's growing", "It's mild and dry, so a light trim with the blades set high is fine. $windowText")
        }
        val gentle = month == Month.MARCH || month == Month.NOVEMBER
        val light = if (bestStart == 0) Light.GREEN else Light.AMBER
        val headline = if (bestStart == 0) "Good day to mow" else "Mow later today"
        return MowVerdict(light, headline, windowText + if (gentle) " Keep the blades high at this time of year." else "")
    }
}
