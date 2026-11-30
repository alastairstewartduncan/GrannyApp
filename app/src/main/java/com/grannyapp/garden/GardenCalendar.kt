package com.grannyapp.garden

import java.time.Month

data class LawnMonth(val month: Month, val mowing: String, val jobs: List<String>)
data class GardenJob(val id: String, val text: String)

/** Lawn care through the year, for a lawn in the north-west of England. */
val LAWN_YEAR = listOf(
    LawnMonth(Month.JANUARY, "Resting: no mowing", listOf(
        "Keep off frozen or waterlogged grass.",
        "Get the mower serviced and the blades sharpened before spring.",
        "Brush off worm casts and clear any leaves on dry days.",
    )),
    LawnMonth(Month.FEBRUARY, "Resting: no mowing", listOf(
        "Brush off worm casts on dry days.",
        "Tidy the lawn edges with a half-moon edger.",
        "Check the mower starts, ready for March.",
    )),
    LawnMonth(Month.MARCH, "First trim when it's growing and dry, blades on the highest setting", listOf(
        "Rake out dead grass and moss.",
        "Use a moss killer if moss has taken over, then rake it out two weeks later.",
        "Re-cut the edges.",
    )),
    LawnMonth(Month.APRIL, "Once a week, lowering the blades a little", listOf(
        "Spring feed when the grass is growing and rain is forecast.",
        "Sow grass seed on bare patches and keep them watered.",
        "Light scarify if the lawn feels spongy.",
    )),
    LawnMonth(Month.MAY, "Once or twice a week", listOf(
        "Try \"No Mow May\" on a patch: the bees love the clover and daisies.",
        "Dig out dandelions with a daisy grubber.",
        "Water new seed in dry spells.",
    )),
    LawnMonth(Month.JUNE, "Once a week; raise the blades in hot, dry spells", listOf(
        "Don't feed during a drought.",
        "Leave clippings on in hot weather to keep moisture in.",
        "Trim edges after mowing for a neat finish.",
    )),
    LawnMonth(Month.JULY, "Once a week, a little longer in the heat", listOf(
        "Don't worry if it goes brown: it greens up when the rain comes back.",
        "Mow in the cool of the evening on hot days.",
        "Keep the mower blades sharp for a clean cut.",
    )),
    LawnMonth(Month.AUGUST, "Once a week", listOf(
        "A summer feed early in the month if the lawn is green and growing.",
        "Plan the autumn jobs: September is the big lawn month.",
        "Water only new turf or seed.",
    )),
    LawnMonth(Month.SEPTEMBER, "Once a week, starting to raise the blades", listOf(
        "Scarify: rake out the thatch and moss.",
        "Aerate: push a garden fork in every 6 inches and wiggle it.",
        "Autumn feed (the low-nitrogen kind).",
        "Overseed thin patches while the soil is still warm.",
    )),
    LawnMonth(Month.OCTOBER, "Every week or two, blades high", listOf(
        "Rake up fallen leaves: pile them in a bag to make leaf mould.",
        "Finish autumn feeding early in the month.",
        "Fill dips with a little top dressing.",
    )),
    LawnMonth(Month.NOVEMBER, "A last trim if it's mild and dry, blades high", listOf(
        "Keep raking leaves so the grass doesn't go yellow underneath.",
        "Keep off when it's frosty or soggy.",
        "Clean the mower and put it away for winter.",
    )),
    LawnMonth(Month.DECEMBER, "Resting: no mowing", listOf(
        "Keep off frosty grass, as footprints turn brown.",
        "Clear any last leaves.",
        "Put a mower service on the Christmas list!",
    )),
)

/** Garden jobs by month for a Lancashire garden (frosts can last until mid-May). */
val GARDEN_JOBS: Map<Month, List<GardenJob>> = mapOf(
    Month.JANUARY to listOf(
        GardenJob("jan-birds", "Put out food and fresh water for the birds"),
        GardenJob("jan-seeds", "Look through seed catalogues and order seeds"),
        GardenJob("jan-apples", "Prune apple and pear trees"),
        GardenJob("jan-bulbs", "Check stored bulbs and tubers for rot"),
    ),
    Month.FEBRUARY to listOf(
        GardenJob("feb-chit", "Chit seed potatoes on a cool windowsill"),
        GardenJob("feb-grasses", "Cut back ornamental grasses and old perennial stems"),
        GardenJob("feb-sweetpeas", "Sow sweet peas indoors"),
        GardenJob("feb-pots", "Wash pots and seed trays ready for spring"),
    ),
    Month.MARCH to listOf(
        GardenJob("mar-onions", "Plant onion sets and shallots"),
        GardenJob("mar-roses", "Prune roses"),
        GardenJob("mar-divide", "Divide big clumps of perennials"),
        GardenJob("mar-tomatoes", "Sow tomatoes indoors"),
        GardenJob("mar-topdress", "Top up pots with fresh compost"),
    ),
    Month.APRIL to listOf(
        GardenJob("apr-potatoes", "Plant first early potatoes"),
        GardenJob("apr-annuals", "Sow hardy annuals outside"),
        GardenJob("apr-stakes", "Put supports in for tall perennials"),
        GardenJob("apr-slugs", "Watch out for slugs on new shoots"),
        GardenJob("apr-daffs", "Deadhead daffodils, but leave the leaves"),
    ),
    Month.MAY to listOf(
        GardenJob("may-harden", "Harden off young plants outside during the day"),
        GardenJob("may-wait", "Wait until late May to plant tender plants out"),
        GardenJob("may-earthup", "Earth up potatoes"),
        GardenJob("may-water", "Water pots and baskets regularly"),
    ),
    Month.JUNE to listOf(
        GardenJob("jun-plant", "Plant out bedding, tomatoes and beans"),
        GardenJob("jun-deadhead", "Deadhead roses to keep them flowering"),
        GardenJob("jun-sideshoots", "Pinch out tomato side shoots"),
        GardenJob("jun-feed", "Feed pots and baskets every week"),
    ),
    Month.JULY to listOf(
        GardenJob("jul-water", "Water in the evening in dry spells"),
        GardenJob("jul-lavender", "Trim lavender after flowering"),
        GardenJob("jul-tomfeed", "Feed tomatoes once a week"),
        GardenJob("jul-harvest", "Pick beans and courgettes while they're small"),
    ),
    Month.AUGUST to listOf(
        GardenJob("aug-cuttings", "Take cuttings of fuchsias and pelargoniums"),
        GardenJob("aug-seeds", "Collect seeds from favourite flowers"),
        GardenJob("aug-hedges", "Trim hedges (check for nesting birds first)"),
        GardenJob("aug-holiday", "Ask a neighbour to water if you're away"),
    ),
    Month.SEPTEMBER to listOf(
        GardenJob("sep-bulbs", "Plant daffodil and crocus bulbs"),
        GardenJob("sep-apples", "Pick apples and store the best ones"),
        GardenJob("sep-divide", "Divide perennials while the soil is warm"),
        GardenJob("sep-greenhouse", "Clean the greenhouse ready for winter"),
    ),
    Month.OCTOBER to listOf(
        GardenJob("oct-tender", "Bring tender plants indoors before the first frost"),
        GardenJob("oct-leaves", "Collect leaves for leaf mould"),
        GardenJob("oct-wallflowers", "Plant wallflowers and winter pansies"),
        GardenJob("oct-dahlias", "Lift dahlias after the first frost"),
    ),
    Month.NOVEMBER to listOf(
        GardenJob("nov-tulips", "Plant tulip bulbs"),
        GardenJob("nov-bareroot", "Plant bare-root roses, shrubs and trees"),
        GardenJob("nov-potfeet", "Raise pots on feet and wrap tender ones"),
        GardenJob("nov-tools", "Clean and oil garden tools"),
    ),
    Month.DECEMBER to listOf(
        GardenJob("dec-birds", "Feed the birds and break ice on the bird bath"),
        GardenJob("dec-holly", "Cut holly and ivy for Christmas decorations"),
        GardenJob("dec-soil", "Keep off wet soil"),
        GardenJob("dec-plan", "Plan next year's garden with a cup of tea"),
    ),
)

/** What to look out for on walks around Longridge and the Ribble Valley. */
val NATURE_NOTES: Map<Month, String> = mapOf(
    Month.JANUARY to "Look for the first snowdrops, hazel catkins, and fieldfares and redwings feeding in the fields.",
    Month.FEBRUARY to "Snowdrops are out in the churchyards, frogspawn is in the ponds, and lapwings are back on the fields.",
    Month.MARCH to "Lambs are in the fields, curlews are calling on the fells, and the daffodils are out.",
    Month.APRIL to "The swallows arrive, with primroses on the banks and white blackthorn blossom in the hedges.",
    Month.MAY to "The bluebell woods are at their best, the hawthorn is in blossom, and you might hear a cuckoo.",
    Month.JUNE to "There are foxgloves, wild roses and elderflower, and the hay meadows are full of flowers.",
    Month.JULY to "Butterflies are on the brambles, meadowsweet grows by the streams, and the heather starts to flower.",
    Month.AUGUST to "Purple heather covers Longridge Fell and Bowland, and the first blackberries are ripening.",
    Month.SEPTEMBER to "It's blackberrying time. Swallows line up on the wires before they fly south.",
    Month.OCTOBER to "Autumn colours, conkers and geese overhead. Salmon leap at the weirs on the Ribble and Hodder.",
    Month.NOVEMBER to "Watch for starling flocks at dusk, while the bare trees show off last summer's nests.",
    Month.DECEMBER to "Holly berries and robins singing, with early sunsets for a winter walk home.",
)
