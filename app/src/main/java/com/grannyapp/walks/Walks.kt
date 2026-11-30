package com.grannyapp.walks

/**
 * Local walks around Longridge. Distances and start points are approximate;
 * family should check them and edit this list to suit Granny.
 */
data class Walk(
    val emoji: String,
    val name: String,
    val distance: String,
    val terrain: String,
    val about: String,
    val start: String,
    val lat: Double,
    val lon: Double,
    val gettingThere: String,
    /** Rough miles, used for her walk log. */
    val miles: Double,
)

val LOCAL_WALKS = listOf(
    Walk(
        emoji = "🏘",
        name = "Longridge town loop",
        distance = "About 1 to 2 miles",
        terrain = "Pavements, gentle slopes",
        about = "An easy stroll round town: Berry Lane, the old Club Row cottages and the park. Plenty of benches and cafés.",
        start = "Berry Lane, Longridge",
        lat = 53.8306, lon = -2.6006,
        miles = 1.5,
        gettingThere = "Start from home or the town centre bus stops.",
    ),
    Walk(
        emoji = "💧",
        name = "Alston Reservoirs",
        distance = "About 2 miles",
        terrain = "Mostly flat",
        about = "A quiet walk past the reservoirs just west of Longridge, good for birdwatching.",
        start = "Alston, near Grimsargh",
        lat = 53.8215, lon = -2.6270,
        miles = 2.0,
        gettingThere = "Close to the Preston road out of Longridge. Check the Buses screen for buses that way.",
    ),
    Walk(
        emoji = "⛰",
        name = "Longridge Fell from Jeffrey Hill",
        distance = "About 2 to 4 miles",
        terrain = "Hilly and can be boggy",
        about = "Big views over the Ribble Valley, Bowland and Pendle. Paths along the top of the fell through moor and forest.",
        start = "Jeffrey Hill car park",
        lat = 53.8440, lon = -2.5600,
        miles = 3.0,
        gettingThere = "No bus goes up the fell road, so a lift is best.",
    ),
    Walk(
        emoji = "⛪",
        name = "Chipping village",
        distance = "About 2 to 3 miles",
        terrain = "Field paths, some stiles",
        about = "A pretty Bowland village with a church, tea rooms and riverside field paths.",
        start = "Chipping village centre",
        lat = 53.8836, lon = -2.5770,
        miles = 2.5,
        gettingThere = "Bus 5 runs between Longridge and Chipping. Check the Times button on the Buses screen.",
    ),
    Walk(
        emoji = "🏛",
        name = "Ribchester and the River Ribble",
        distance = "About 2 to 3 miles",
        terrain = "Riverside paths, mostly flat",
        about = "See the Roman fort remains and museum, then walk along the River Ribble.",
        start = "Ribchester village",
        lat = 53.8125, lon = -2.5300,
        miles = 2.5,
        gettingThere = "Check the Buses screen or ask family for a lift.",
    ),
    Walk(
        emoji = "🌲",
        name = "Beacon Fell Country Park",
        distance = "About 1 to 3 miles",
        terrain = "Good paths, a short climb to the top",
        about = "Woodland paths, a sculpture trail and a café at the visitor centre, with views to the coast on a clear day.",
        start = "Beacon Fell visitor centre",
        lat = 53.8790, lon = -2.6540,
        miles = 2.0,
        gettingThere = "No regular bus, so a lift is best.",
    ),
    Walk(
        emoji = "📖",
        name = "Tolkien Trail, Hurst Green",
        distance = "About 5.5 miles",
        terrain = "Field and woodland paths, some hills",
        about = "A well-known circular walk past Stonyhurst College and along the Ribble and Hodder rivers.",
        start = "Hurst Green village",
        lat = 53.8380, lon = -2.4810,
        miles = 5.5,
        gettingThere = "Check the Buses screen or ask family for a lift.",
    ),
)
