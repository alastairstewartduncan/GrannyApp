package com.grannyapp.care

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * "I'm OK today": one tap each morning texts the family that she's well.
 * A gentle reminder pops up mid-morning if she hasn't tapped. Family can also
 * choose to be texted if she still hasn't tapped by a set time (off by default).
 * The pure parts are in [OkPlan] so they can be tested.
 */
object OkPlan {
    private val CLOCK = DateTimeFormatter.ofPattern("h:mma", Locale.UK)
    fun clock(t: LocalTime): String = t.format(CLOCK).lowercase(Locale.UK)

    fun parseLast(s: String): Pair<LocalDate, LocalTime>? {
        val p = s.split('|')
        if (p.size < 2) return null
        return runCatching { LocalDate.parse(p[0]) to LocalTime.parse(p[1]) }.getOrNull()
    }

    fun tappedOn(last: String, date: LocalDate): LocalTime? = parseLast(last)?.takeIf { it.first == date }?.second

    fun message(at: LocalTime): String {
        val hello = when (at.hour) { in 0..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
        return "$hello! I'm OK today. 💚 (Sent from my Granny app at ${clock(at)})"
    }

    fun familyAlert(at: LocalTime): String =
        "Granny hasn't tapped \"I'm OK today\" on her phone yet (it's ${clock(at)}). " +
            "It's probably nothing, but you might like to give her a ring."

    /** What, if anything, is due now: "remind" her, "alert" family, or null. Each happens once a day. */
    fun due(now: LocalDateTime, last: String, remindAt: Int, alertAt: Int, sent: List<String>): String? {
        val today = now.toLocalDate()
        if (tappedOn(last, today) != null) return null
        val minutes = now.hour * 60 + now.minute
        if (alertAt >= 0 && minutes >= alertAt && "$today|alert" !in sent) return "alert"
        if (remindAt >= 0 && minutes >= remindAt && minutes < 20 * 60 && "$today|remind" !in sent) return "remind"
        return null
    }

    /** When the worker should next look: the next reminder or alert time today, or tomorrow's. */
    fun nextCheck(now: LocalDateTime, remindAt: Int, alertAt: Int): LocalDateTime {
        val times = listOf(remindAt, alertAt).filter { it >= 0 }.ifEmpty { listOf(10 * 60 + 30) }
        val today = now.toLocalDate()
        val candidates = times.map { today.atStartOfDay().plusMinutes(it.toLong()) } +
            times.map { today.plusDays(1).atStartOfDay().plusMinutes(it.toLong()) }
        return candidates.filter { it.isAfter(now) }.min()
    }
}

