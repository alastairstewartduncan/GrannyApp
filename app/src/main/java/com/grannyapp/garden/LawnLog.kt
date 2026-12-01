package com.grannyapp.garden

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Lawn health log: once a month she takes a photo of the lawn and answers three
 * quick questions (moss, bare patches, colour). She also taps when she feeds,
 * scarifies, spikes or treats it. From that the app works out how the lawn is
 * doing and what it needs next. Pure, so it can be tested.
 */
enum class Moss(val label: String) { NONE("No moss"), SOME("A bit of moss"), LOTS("Lots of moss") }
enum class Bare(val label: String) { NONE("No bare patches"), FEW("A few bare patches"), MANY("Lots of bare patches") }
enum class Colour(val label: String) { GREEN("Lush and green"), PATCHY("A bit patchy"), YELLOW("Yellow or brown") }

enum class LawnJob(val id: String, val label: String, val done: String, val emoji: String) {
    FEED("feed", "I fed the lawn", "Fed", "🌾"),
    MOSS("moss", "I treated the moss", "Moss treated", "🧪"),
    SCARIFY("scarify", "I scarified it", "Scarified", "🧹"),
    AERATE("aerate", "I spiked it with a fork", "Spiked", "🍴"),
    SEED("seed", "I sowed the bare patches", "Seeded", "🌱"),
}

data class LawnCheck(val date: LocalDate, val moss: Moss, val bare: Bare, val colour: Colour, val photo: String = "") {
    /** 0 is a perfect lawn, 6 is a poor one. */
    val score: Int get() = moss.ordinal + bare.ordinal + colour.ordinal

    fun line(): String = listOf(date.toString(), moss.name, bare.name, colour.name, photo.replace('|', ' ')).joinToString("|")

    companion object {
        fun parse(line: String): LawnCheck? {
            val p = line.split('|')
            if (p.size < 4) return null
            return runCatching {
                LawnCheck(LocalDate.parse(p[0]), Moss.valueOf(p[1]), Bare.valueOf(p[2]), Colour.valueOf(p[3]), p.getOrElse(4) { "" })
            }.getOrNull()
        }
    }
}

data class LawnTreatment(val date: LocalDate, val job: LawnJob) {
    fun line() = "$date|${job.id}"

    companion object {
        fun parse(line: String): LawnTreatment? {
            val p = line.split('|')
            if (p.size < 2) return null
            val job = LawnJob.entries.firstOrNull { it.id == p[1] } ?: return null
            return runCatching { LawnTreatment(LocalDate.parse(p[0]), job) }.getOrNull()
        }
    }
}

object LawnLog {
    fun checks(lines: List<String>) = lines.mapNotNull { LawnCheck.parse(it) }.sortedBy { it.date }
    fun treatments(lines: List<String>) = lines.mapNotNull { LawnTreatment.parse(it) }.sortedBy { it.date }

    fun last(treatments: List<LawnTreatment>, job: LawnJob): LocalDate? =
        treatments.filter { it.job == job }.maxOfOrNull { it.date }

    fun checkedThisMonth(checks: List<LawnCheck>, today: LocalDate) =
        checks.any { it.date.year == today.year && it.date.month == today.month }

    /** "Better than last time: less moss." or null if there's nothing to compare. */
    fun trend(checks: List<LawnCheck>): String? {
        if (checks.size < 2) return null
        val now = checks[checks.size - 1]
        val before = checks[checks.size - 2]
        val changes = buildList {
            if (now.moss < before.moss) add("less moss") else if (now.moss > before.moss) add("more moss")
            if (now.bare < before.bare) add("fewer bare patches") else if (now.bare > before.bare) add("more bare patches")
            if (now.colour < before.colour) add("greener") else if (now.colour > before.colour) add("less green")
        }
        return when {
            changes.isEmpty() -> "About the same as last time."
            now.score < before.score -> "Better than last time: ${changes.joinToString(", ")}."
            now.score > before.score -> "Not as good as last time: ${changes.joinToString(", ")}."
            else -> "Some things better, some worse: ${changes.joinToString(", ")}."
        }
    }

    /** What the lawn needs now, in plain words, for a north-west England lawn. */
    fun advice(checks: List<LawnCheck>, treatments: List<LawnTreatment>, today: LocalDate): List<String> = buildList {
        val m = today.monthValue
        val latest = checks.lastOrNull()
        fun doneThisYear(job: LawnJob) = treatments.any { it.job == job && it.date.year == today.year }
        fun daysSince(d: LocalDate?) = d?.let { ChronoUnit.DAYS.between(it, today) }

        if (!checkedThisMonth(checks, today)) add("📷 Time for this month's lawn photo and check.")

        // Feeding: spring to autumn, about every 8 to 10 weeks.
        if (m in 3..10) {
            val since = daysSince(last(treatments, LawnJob.FEED))
            if (since == null || since > 60) {
                add(
                    when (m) {
                        in 3..5 -> "🌾 Due a spring feed. Pick a damp day when rain is on the way."
                        in 6..8 -> "🌾 Due a summer feed, but skip it if it's very dry."
                        else -> "🌾 Give it an autumn feed (one low in nitrogen) to toughen it for winter."
                    }
                )
            }
        }

        latest?.let { c ->
            if (c.moss != Moss.NONE) {
                add(
                    if (m in 3..4 || m in 9..10) "🧪 Moss: treat it now, then rake out the dead moss about two weeks later when it's gone black."
                    else "🧪 Moss is best treated in spring (March, April) or early autumn (September, October)."
                )
                if (checks.takeLast(3).count { it.moss == Moss.LOTS } >= 2) {
                    add("💡 Moss keeps coming back. It likes shade, damp and short grass, so mow a little higher and spike the lawn in autumn.")
                }
            }
            if (c.bare != Bare.NONE) {
                add(
                    if (m in 4..5 || m == 9) "🌱 Good time to sow the bare patches: loosen the soil, sprinkle grass seed, and keep it damp."
                    else "🌱 Sow seed on the bare patches in April, May or September, when it's warm and damp."
                )
            }
            if (c.colour == Colour.YELLOW) {
                add(
                    if (m in 6..8) "☀️ Brown in a dry spell is normal. It greens up again after rain, so there's no need to water."
                    else "🟡 Yellow patches can mean it's hungry or waterlogged. A feed in spring helps, and spiking helps it drain."
                )
            }
        }

        if (m == 9 || m == 10) {
            if (!doneThisYear(LawnJob.SCARIFY)) add("🧹 Early autumn is the time to scarify: rake hard to pull out the dead thatch.")
            if (!doneThisYear(LawnJob.AERATE)) add("🍴 Spike the lawn with a garden fork every 15cm or so, to help it drain over winter.")
        }
        if (m in 11..12 || m in 1..2) add("❄️ Keep off the lawn when it's frosty or waterlogged.")
    }

    /** "Last fed 6 weeks ago" style lines for each job. */
    fun lastDoneLines(treatments: List<LawnTreatment>, today: LocalDate): List<String> =
        LawnJob.entries.mapNotNull { job -> last(treatments, job)?.let { "${job.emoji} ${job.done} ${ago(it, today)}" } }

    fun ago(d: LocalDate, today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(d, today)
        return when {
            days <= 0 -> "today"
            days == 1L -> "yesterday"
            days < 14 -> "$days days ago"
            days < 63 -> "${days / 7} weeks ago"
            else -> "${ChronoUnit.MONTHS.between(d.withDayOfMonth(1), today.withDayOfMonth(1))} months ago"
        }
    }
}
