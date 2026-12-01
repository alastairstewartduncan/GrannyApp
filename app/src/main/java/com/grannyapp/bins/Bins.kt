package com.grannyapp.bins

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * One of her bins. Family set the date of a collection they know and how
 * often it comes; the app works out the rest.
 */
data class Bin(val id: String, val name: String, val emoji: String, val knownDate: LocalDate?, val everyWeeks: Int)

object Bins {
    /** Starting set for family to fill in. Names and colours can be changed. */
    val DEFAULTS = listOf(
        Bin("rubbish", "Rubbish bin", "🗑", null, 2),
        Bin("recycling", "Recycling", "♻️", null, 2),
        Bin("garden", "Garden waste", "🍂", null, 2),
    )

    /** The next collection on or after [from], or null if family haven't set it. */
    fun next(bin: Bin, from: LocalDate): LocalDate? {
        val known = bin.knownDate ?: return null
        val step = bin.everyWeeks.coerceAtLeast(1) * 7L
        val diff = ChronoUnit.DAYS.between(known, from)
        if (diff <= 0) return known
        val steps = (diff + step - 1) / step
        return known.plusDays(steps * step)
    }

    /** Bins going out on [day]. */
    fun on(bins: List<Bin>, day: LocalDate): List<Bin> = bins.filter { next(it, day) == day }

    fun toJson(list: List<Bin>): String = JSONArray().apply {
        list.forEach { b ->
            put(
                JSONObject().put("id", b.id).put("name", b.name).put("emoji", b.emoji)
                    .put("known", b.knownDate?.toString() ?: "").put("every", b.everyWeeks)
            )
        }
    }.toString()

    fun fromJson(raw: String?): List<Bin> = try {
        if (raw.isNullOrBlank()) DEFAULTS else {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Bin(
                    o.optString("id"), o.optString("name"), o.optString("emoji", "🗑"),
                    o.optString("known").takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    o.optInt("every", 2),
                )
            }
        }
    } catch (e: Exception) {
        DEFAULTS
    }

    /** "Put the Rubbish bin and Recycling out tonight." */
    fun eveningLine(bins: List<Bin>): String? {
        if (bins.isEmpty()) return null
        val names = bins.map { it.name }
        val joined = if (names.size == 1) names[0] else names.dropLast(1).joinToString(", ") + " and " + names.last()
        return "Put the $joined out tonight."
    }
}
