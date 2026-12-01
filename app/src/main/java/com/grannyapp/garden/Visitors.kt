package com.grannyapp.garden

import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** Birds and animals she might see in a Longridge garden. */
data class Visitor(val id: String, val name: String, val emoji: String)

val GARDEN_VISITORS = listOf(
    Visitor("robin", "Robin", "🐦"),
    Visitor("blackbird", "Blackbird", "🐦"),
    Visitor("bluetit", "Blue tit", "🐦"),
    Visitor("greattit", "Great tit", "🐦"),
    Visitor("coaltit", "Coal tit", "🐦"),
    Visitor("longtailedtit", "Long-tailed tit", "🐦"),
    Visitor("sparrow", "House sparrow", "🐦"),
    Visitor("dunnock", "Dunnock", "🐦"),
    Visitor("chaffinch", "Chaffinch", "🐦"),
    Visitor("goldfinch", "Goldfinch", "🐦"),
    Visitor("greenfinch", "Greenfinch", "🐦"),
    Visitor("wren", "Wren", "🐦"),
    Visitor("starling", "Starling", "🐦"),
    Visitor("thrush", "Song thrush", "🐦"),
    Visitor("nuthatch", "Nuthatch", "🐦"),
    Visitor("woodpecker", "Woodpecker", "🐦"),
    Visitor("magpie", "Magpie", "🐦"),
    Visitor("jackdaw", "Jackdaw", "🐦"),
    Visitor("woodpigeon", "Wood pigeon", "🕊"),
    Visitor("collareddove", "Collared dove", "🕊"),
    Visitor("pheasant", "Pheasant", "🐓"),
    Visitor("hedgehog", "Hedgehog", "🦔"),
    Visitor("squirrel", "Squirrel", "🐿"),
    Visitor("fox", "Fox", "🦊"),
    Visitor("frog", "Frog or toad", "🐸"),
    Visitor("butterfly", "Butterfly", "🦋"),
    Visitor("bee", "Bumblebee", "🐝"),
    Visitor("bat", "Bat", "🦇"),
)

/** "Who came to tea": a tally of everything she spotted, by year. Pure, so it can be tested. */
object Visitors {
    data class Sighting(val date: LocalDate, val id: String)

    fun parse(lines: List<String>): List<Sighting> = lines.mapNotNull { l ->
        val p = l.split('|')
        if (p.size < 2) null else runCatching { Sighting(LocalDate.parse(p[0]), p[1]) }.getOrNull()
    }

    fun line(date: LocalDate, id: String) = "$date|$id"

    fun byId(id: String) = GARDEN_VISITORS.firstOrNull { it.id == id }

    fun countOn(log: List<Sighting>, date: LocalDate): Map<String, Int> =
        log.filter { it.date == date }.groupingBy { it.id }.eachCount()

    data class Summary(
        val year: Int,
        val total: Int,
        /** Most-seen first. */
        val ranking: List<Pair<Visitor, Int>>,
        /** First sighting of each visitor this year. */
        val firstSeen: Map<String, LocalDate>,
        /** Visitors never logged before this year. */
        val newThisYear: List<Visitor>,
        val busiestMonth: Month?,
        /** True if anything was logged in an earlier year, so "new this year" means something. */
        val hadEarlierYears: Boolean = false,
    )

    fun summary(log: List<Sighting>, year: Int): Summary {
        val thisYear = log.filter { it.date.year == year }
        val counts = thisYear.groupingBy { it.id }.eachCount()
        val ranking = counts.mapNotNull { (id, n) -> byId(id)?.let { it to n } }
            .sortedWith(compareByDescending<Pair<Visitor, Int>> { it.second }.thenBy { it.first.name })
        val before = log.filter { it.date.year < year }.map { it.id }.toSet()
        val newOnes = counts.keys.filter { it !in before }.mapNotNull { byId(it) }.sortedBy { it.name }
        val busiest = thisYear.groupingBy { it.date.month }.eachCount().maxByOrNull { it.value }?.key
        return Summary(
            year, thisYear.size, ranking,
            thisYear.groupBy { it.id }.mapValues { (_, s) -> s.minOf { it.date } },
            newOnes, busiest, before.isNotEmpty(),
        )
    }

    /** The year's story, for Read it to me. */
    fun speech(s: Summary): String = buildString {
        if (s.total == 0) {
            append("No visitors logged in ${s.year} yet. Tap a bird or animal whenever you spot one.")
            return@buildString
        }
        append("Who came to tea in ${s.year}. ")
        append("You logged ${s.total} visits from ${s.ranking.size} kinds of visitor. ")
        s.ranking.firstOrNull()?.let { (v, n) -> append("Your most regular guest was the ${v.name.lowercase()}, ${times(n)}. ") }
        val others = s.ranking.drop(1).take(3)
        if (others.isNotEmpty()) {
            append("Then " + others.joinToString(", ") { (v, n) -> "the ${v.name.lowercase()} ${times(n)}" } + ". ")
        }
        s.busiestMonth?.let { append("Your busiest month was ${it.getDisplayName(TextStyle.FULL, Locale.UK)}. ") }
        if (s.newThisYear.isNotEmpty() && s.hadEarlierYears) {
            append("New this year: " + s.newThisYear.joinToString(", ") { it.name.lowercase() } + ".")
        }
    }.trim()

    private fun times(n: Int) = if (n == 1) "once" else if (n == 2) "twice" else "$n times"
}
