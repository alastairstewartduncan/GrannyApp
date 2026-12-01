package com.grannyapp

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Builds the words for "Read it to me" from the parts of her day. Pure, so it can be tested. */
object ReadAloud {
    data class Day(
        val date: LocalDate,
        val hour: Int,
        val weather: String?,
        val events: List<String>,
        val doses: List<String>,
        val bins: String?,
        val townDays: List<String>,
        val messages: List<String>,
    )

    fun script(d: Day): String = buildString {
        val hello = when (d.hour) {
            in 0..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
        append("$hello. It's ${d.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK))}. ")
        d.weather?.let { append(sentence(it)) }
        if (d.events.isEmpty()) append("There's nothing in your diary today. ")
        else {
            append(if (d.events.size == 1) "Today you have one thing on. " else "Today you have ${d.events.size} things on. ")
            d.events.forEach { append(sentence(it)) }
        }
        d.townDays.forEach { append(sentence("In town today: $it")) }
        if (d.doses.isNotEmpty()) append(sentence("Still to take today: " + join(d.doses)))
        d.bins?.let { append(sentence(it)) }
        if (d.messages.isNotEmpty()) {
            append(if (d.messages.size == 1) "There's a message from family. " else "There are ${d.messages.size} messages from family. ")
            d.messages.forEach { append(sentence(it)) }
        }
        append("Have a lovely day.")
    }

    fun join(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        else -> items.dropLast(1).joinToString(", ") + " and " + items.last()
    }

    private fun sentence(s: String): String {
        val t = s.trim()
        if (t.isEmpty()) return ""
        return if (t.last() in ".!?") "$t " else "$t. "
    }
}
