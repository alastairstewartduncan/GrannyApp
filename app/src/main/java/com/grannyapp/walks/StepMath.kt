package com.grannyapp.walks

import java.time.LocalDate

/**
 * Counting today's steps from the phone's built-in step counter.
 *
 * The counter only gives "steps since the phone was switched on", so the app
 * keeps a note of the reading at the start of each day. It reads the counter
 * whenever the Walks screen is open, and about once an hour in the background.
 * Pure parts are in [StepMath] so they can be tested.
 */
object StepMath {
    /** [baseline] is the counter reading that counts as 0 today; [carried] holds steps from before a restart. */
    data class State(val date: LocalDate, val baseline: Long, val last: Long, val carried: Long) {
        val today: Long get() = carried + (last - baseline).coerceAtLeast(0)
        fun line() = "$date|$baseline|$last|$carried"
    }

    fun parse(s: String): State? {
        val p = s.split('|')
        if (p.size < 4) return null
        return runCatching { State(LocalDate.parse(p[0]), p[1].toLong(), p[2].toLong(), p[3].toLong()) }.getOrNull()
    }

    /**
     * Takes a new counter [reading]. On a new day, steps since the last reading
     * yesterday evening count towards today (only if that reading was yesterday).
     * If the reading went down, the phone restarted and the counter began again at 0.
     */
    fun update(old: State?, reading: Long, today: LocalDate): State = when {
        old == null -> State(today, reading, reading, 0)
        old.date != today -> {
            val base = if (old.date == today.minusDays(1) && reading >= old.last) old.last else reading
            State(today, base, reading, 0)
        }
        reading < old.last -> State(today, 0, reading, old.today)
        else -> old.copy(last = reading)
    }

    /** Keeps the last two weeks of daily totals, as "date|steps" lines. */
    fun history(lines: List<String>, date: LocalDate, steps: Long): List<String> {
        val kept = lines.filter { !it.startsWith("$date|") }
            .filter { l -> runCatching { LocalDate.parse(l.substringBefore('|')) }.getOrNull()?.isAfter(date.minusDays(14)) == true }
        return (kept + "$date|$steps").sorted()
    }

    fun daysMetGoal(lines: List<String>, goal: Int, today: LocalDate): Int = lines.count { l ->
        val d = runCatching { LocalDate.parse(l.substringBefore('|')) }.getOrNull() ?: return@count false
        val n = l.substringAfter('|').toLongOrNull() ?: 0
        !d.isBefore(today.minusDays(6)) && !d.isAfter(today) && n >= goal
    }

    fun cheer(steps: Long, goal: Int): String = when {
        steps >= goal * 2L -> "Double your goal. What a day!"
        steps >= goal -> "Goal reached. Well done!"
        steps >= goal * 3L / 4 -> "Nearly there. A little stroll would do it."
        steps >= goal / 2 -> "Halfway there."
        steps > 0 -> "Every step counts."
        else -> "A short walk round the garden is a good start."
    }
}

