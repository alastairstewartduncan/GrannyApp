package com.grannyapp.garden

import java.time.LocalDate
import java.time.Month

/** Something to sow or plant this month, for a garden in the North West. */
data class SowItem(val id: String, val emoji: String, val name: String, val how: String)

/**
 * What to sow and plant each month in a Lancashire garden. The North West is a little
 * later than the south, so these lean towards the later side of the usual advice.
 */
val SOWING: Map<Month, List<SowItem>> = mapOf(
    Month.JANUARY to listOf(
        SowItem("sweetpea", "🌸", "Sweet peas", "Sow indoors in deep pots or loo-roll tubes, on a cool windowsill."),
        SowItem("onionseed", "🧅", "Onions from seed", "Sow indoors in a tray for big onions later."),
        SowItem("chit", "🥔", "Seed potatoes", "Buy and stand them in egg boxes in a light, cool room to sprout (chit)."),
    ),
    Month.FEBRUARY to listOf(
        SowItem("sweetpea", "🌸", "Sweet peas", "Still time to sow indoors."),
        SowItem("chilli", "🌶", "Chillies and peppers", "Sow indoors somewhere warm. They need a long season."),
        SowItem("broadbean", "🫘", "Broad beans", "Sow in pots in a cold frame or greenhouse."),
        SowItem("snowdrop", "🤍", "Snowdrops 'in the green'", "Plant or split clumps just after flowering."),
    ),
    Month.MARCH to listOf(
        SowItem("tomato", "🍅", "Tomatoes", "Sow indoors on a warm windowsill."),
        SowItem("sweetpea-out", "🌸", "Sweet peas", "Pinch out the tops of young plants to make them bushy."),
        SowItem("onionset", "🧅", "Onion sets and shallots", "Plant outside, just poking out of the soil."),
        SowItem("lettuce", "🥬", "Lettuce", "Sow little and often under cover."),
        SowItem("lilies", "🌺", "Lily bulbs", "Plant in pots or borders."),
    ),
    Month.APRIL to listOf(
        SowItem("potatoes", "🥔", "Potatoes", "Plant first earlies outside, then main crop later in the month."),
        SowItem("carrot", "🥕", "Carrots", "Sow thinly outside once the soil warms up."),
        SowItem("beetroot", "🟣", "Beetroot", "Sow outside in rows."),
        SowItem("hardyannuals", "🌼", "Hardy annuals", "Sow cornflowers, marigolds and nasturtiums straight into the border."),
        SowItem("courgette", "🥒", "Courgettes", "Sow indoors, one seed per pot, on its edge."),
    ),
    Month.MAY to listOf(
        SowItem("runnerbean", "🫛", "Runner beans", "Sow in pots, or outside late in the month when frosts are over."),
        SowItem("bedding", "🌺", "Bedding plants", "Harden off, then plant out at the end of May. Watch for late frost."),
        SowItem("tomato-out", "🍅", "Tomatoes", "Move into the greenhouse or a sunny sheltered spot."),
        SowItem("salad", "🥗", "Salad leaves", "Sow a short row every two weeks."),
    ),
    Month.JUNE to listOf(
        SowItem("courgette-out", "🥒", "Courgettes and squash", "Plant out now the frosts have gone."),
        SowItem("biennials", "🌸", "Wallflowers and foxgloves", "Sow for flowers next spring."),
        SowItem("salad", "🥗", "Salad leaves", "Keep sowing little and often."),
        SowItem("peas", "🟢", "Peas", "Last sowing of the year outside."),
    ),
    Month.JULY to listOf(
        SowItem("spring-cabbage", "🥬", "Spring cabbage", "Sow now to plant out in the autumn."),
        SowItem("autumnbulbs", "🌸", "Autumn crocus and nerines", "Plant for autumn flowers."),
        SowItem("salad", "🥗", "Salad leaves", "Sow in light shade so they don't bolt."),
    ),
    Month.AUGUST to listOf(
        SowItem("hyacinth", "💜", "Hyacinths for Christmas", "Plant 'prepared' bulbs in bowls and keep cool and dark."),
        SowItem("daffodils", "🌼", "Daffodils", "Plant late in the month, three times deeper than the bulb."),
        SowItem("cuttings", "✂️", "Cuttings", "Take cuttings of lavender, fuchsias and geraniums."),
    ),
    Month.SEPTEMBER to listOf(
        SowItem("daffodils", "🌼", "Daffodils", "Plant now, pointy end up, three times as deep as the bulb is tall."),
        SowItem("crocus", "💜", "Crocus", "Plant in the lawn or in pots."),
        SowItem("garlic", "🧄", "Garlic", "Plant cloves outside, pointy end up."),
        SowItem("onion-autumn", "🧅", "Autumn onion sets", "Plant for an early crop next summer."),
    ),
    Month.OCTOBER to listOf(
        SowItem("alliums", "🟣", "Alliums", "Plant in borders for purple globes in early summer."),
        SowItem("broadbean-autumn", "🫘", "Broad beans", "Sow 'Aquadulce' outside for an early crop."),
        SowItem("wallflowers", "🌸", "Wallflowers and pansies", "Plant out for spring colour."),
        SowItem("daffodils", "🌼", "Daffodils and crocus", "Still time to plant."),
    ),
    Month.NOVEMBER to listOf(
        SowItem("tulips", "🌷", "Tulips", "Plant now. The cold helps stop tulip fire disease."),
        SowItem("bareroot", "🌹", "Bare-root roses and hedges", "Plant while the plants are dormant."),
        SowItem("garlic", "🧄", "Garlic", "Still time to plant outside."),
    ),
    Month.DECEMBER to listOf(
        SowItem("tulips", "🌷", "Tulips", "You can still plant tulips into early December."),
        SowItem("amaryllis", "🌺", "Amaryllis", "Pot up indoors for flowers in the New Year."),
        SowItem("bareroot", "🌳", "Bare-root trees and fruit bushes", "Plant when the ground isn't frozen or waterlogged."),
        SowItem("plan", "📋", "Seed catalogues", "Choose seeds for next year. A lovely job for a cold day."),
    ),
)

/** One line of her planting log: "2026-10-12|Daffodils|by the front door". */
data class Planted(val date: LocalDate, val name: String, val note: String) {
    fun encode() = "$date|${name.replace('|', ' ')}|${note.replace('|', ' ').replace('\n', ' ')}"

    companion object {
        fun parse(line: String): Planted? {
            val p = line.split('|')
            if (p.size < 2) return null
            val d = runCatching { LocalDate.parse(p[0]) }.getOrNull() ?: return null
            return Planted(d, p[1], p.getOrElse(2) { "" })
        }
    }
}
