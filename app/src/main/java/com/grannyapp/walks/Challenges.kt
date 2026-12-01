package com.grannyapp.walks

import java.time.LocalDate

/**
 * Seasonal walk challenges: little things to find on a walk at each time of
 * year, such as the first bluebells or ripe blackberries. Each one is open for
 * a few months; she taps "Found it!" and the date is kept.
 */
data class Challenge(val id: String, val emoji: String, val title: String, val months: Set<Int>, val tip: String)

val SEASONAL_CHALLENGES = listOf(
    Challenge("snowdrops", "🤍", "Find the first snowdrops", setOf(1, 2, 3), "Look in churchyards and under hedges and trees."),
    Challenge("frogspawn", "🐸", "Spot frogspawn", setOf(2, 3, 4), "Look in the shallow edges of ponds and ditches."),
    Challenge("daffodils", "🌼", "See wild daffodils", setOf(3, 4), "Look on verges and in old orchards."),
    Challenge("lambs", "🐑", "See the first lambs", setOf(3, 4, 5), "The fields around Longridge Fell are full of them in spring."),
    Challenge("bluebells", "🔵", "Find the first bluebells", setOf(4, 5), "Look in old woods and shady lanes, from mid April."),
    Challenge("cuckoo", "🎶", "Hear a cuckoo", setOf(4, 5, 6), "Listen on the edge of the fells and moors."),
    Challenge("hawthorn", "🌸", "See hawthorn blossom (May blossom)", setOf(5, 6), "The hedges turn white with it."),
    Challenge("swallows", "🐦", "See swallows swooping", setOf(5, 6, 7, 8), "Look over fields and farmyards."),
    Challenge("elderflower", "🌼", "Find elderflower", setOf(6), "Flat heads of creamy flowers in hedges."),
    Challenge("foxgloves", "🌺", "Find foxgloves", setOf(6, 7), "Tall pink spires at the edges of woods. Lovely to look at, but every part is poisonous, so leave them be."),
    Challenge("heather", "💜", "See the heather in flower", setOf(8, 9), "The tops of the fells turn purple."),
    Challenge("blackberries", "🍇", "Pick ripe blackberries", setOf(8, 9), "Pick from high up, away from paths and roads. Old tradition says stop by Michaelmas (29 September)."),
    Challenge("conkers", "🌰", "Find a conker", setOf(9, 10), "Look under horse chestnut trees."),
    Challenge("autumn", "🍁", "See trees turning red and gold", setOf(10, 11), "Beech, oak and cherry trees are lovely."),
    Challenge("fungi", "🍄", "Spot a toadstool", setOf(9, 10, 11), "Look, but don't pick or touch."),
    Challenge("holly", "🔴", "Find holly with berries", setOf(11, 12), "Only the female trees have berries."),
    Challenge("robinsong", "🐦", "Hear a robin singing", setOf(11, 12, 1), "Robins are among the few birds that sing all winter."),
    Challenge("frost", "❄️", "Walk on a frosty morning", setOf(12, 1, 2), "Wrap up, and watch for ice on the paths."),
)

object Challenges {
    fun open(today: LocalDate): List<Challenge> = SEASONAL_CHALLENGES.filter { today.monthValue in it.months }

    /** When each challenge was found this year. */
    fun found(lines: List<String>, year: Int): Map<String, LocalDate> = lines.mapNotNull { l ->
        val p = l.split('|')
        if (p.size < 2) null else runCatching { p[1] to LocalDate.parse(p[0]) }.getOrNull()
    }.filter { it.second.year == year }.groupBy({ it.first }, { it.second }).mapValues { (_, d) -> d.min() }

    fun line(date: LocalDate, id: String) = "$date|$id"
}
