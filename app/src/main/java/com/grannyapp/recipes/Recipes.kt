package com.grannyapp.recipes

import org.json.JSONArray
import org.json.JSONObject

/** A recipe card: ingredients, then one step at a time. */
data class Recipe(
    val id: String,
    val title: String,
    val emoji: String,
    val makes: String,
    val ingredients: List<String>,
    val steps: List<String>,
    val builtIn: Boolean = false,
)

/**
 * A few favourite bakes and jams to start the box off. Family can add her own
 * recipes on the phone (Recipe box, "Add a recipe"), or edit these here.
 */
val BUILT_IN_RECIPES = listOf(
    Recipe(
        "victoria-sponge", "Victoria sponge", "🍰", "One 20cm cake, about 8 slices",
        listOf(
            "200g butter, soft", "200g caster sugar", "4 eggs", "200g self-raising flour",
            "1 teaspoon baking powder", "2 tablespoons milk", "Strawberry or raspberry jam", "Icing or caster sugar to dust",
        ),
        listOf(
            "Heat the oven to 190°C (170°C fan, gas 5). Grease two 20cm sandwich tins and line the bottoms with baking paper.",
            "Beat the butter and sugar together until pale and fluffy.",
            "Beat in the eggs one at a time.",
            "Fold in the flour and baking powder, then the milk, until smooth.",
            "Share the mixture between the two tins and smooth the tops.",
            "Bake for about 20 minutes, until golden and springy when pressed.",
            "Leave in the tins for 5 minutes, then turn out onto a rack to cool completely.",
            "Spread jam on one cake, put the other on top, and dust with sugar.",
        ),
        builtIn = true,
    ),
    Recipe(
        "scones", "Fruit scones", "🧁", "About 8 scones",
        listOf(
            "350g self-raising flour", "1 teaspoon baking powder", "A pinch of salt", "85g butter, cold, in cubes",
            "3 tablespoons caster sugar", "A handful of sultanas", "175ml milk", "1 beaten egg, to glaze",
        ),
        listOf(
            "Heat the oven to 220°C (200°C fan, gas 7). Put a baking tray in to warm.",
            "Mix the flour, baking powder and salt in a bowl. Rub in the butter with your fingertips until it looks like breadcrumbs.",
            "Stir in the sugar and sultanas.",
            "Warm the milk a little, pour it in, and mix quickly with a knife to a soft dough. Don't overwork it.",
            "Tip onto a floured board and pat out to about 4cm thick.",
            "Cut out rounds with a cutter dipped in flour. Push straight down; don't twist.",
            "Brush the tops with beaten egg and put them on the hot tray.",
            "Bake for about 10 minutes, until risen and golden.",
            "Cool a little and serve with jam and cream.",
        ),
        builtIn = true,
    ),
    Recipe(
        "strawberry-jam", "Strawberry jam", "🍓", "About 4 jars",
        listOf("1kg strawberries, hulled", "1kg jam sugar (with pectin)", "Juice of 1 lemon", "A small knob of butter", "4 clean jam jars with lids"),
        listOf(
            "Put two saucers in the freezer for testing the set later.",
            "Wash the jars, then dry them in the oven at 140°C (120°C fan, gas 1) for 10 minutes.",
            "Put the strawberries in a large pan, halving any big ones, and crush lightly with a masher.",
            "Add the sugar and lemon juice. Heat gently, stirring, until all the sugar has dissolved.",
            "Turn up the heat and bring to a full rolling boil. Boil for 4 minutes.",
            "Test the set: put a little jam on a cold saucer, wait a minute, and push it with your finger. If it wrinkles, it's ready. If not, boil 2 minutes more and test again.",
            "Take off the heat and stir in the butter to clear the froth. Leave for 15 minutes so the fruit doesn't sink.",
            "Ladle into the warm jars. Take care: hot jam burns. Put the lids on straight away and label when cool.",
        ),
        builtIn = true,
    ),
    Recipe(
        "bramble-jelly", "Bramble jelly", "🍇", "About 3 jars",
        listOf("1kg blackberries", "1 cooking apple, chopped (skin and core too)", "Juice of 1 lemon", "300ml water", "Granulated sugar (see step 4)", "Clean jars with lids"),
        listOf(
            "Put the blackberries, apple, lemon juice and water in a large pan. Simmer gently for about 20 minutes, squashing the fruit now and then, until soft.",
            "Pour into a jelly bag (or a clean tea towel lined sieve) over a bowl, and leave to drip overnight. Don't squeeze it, or the jelly goes cloudy.",
            "Put two saucers in the freezer. Wash the jars and dry them in the oven at 140°C (120°C fan, gas 1) for 10 minutes.",
            "Measure the juice. For every 600ml, weigh out 450g sugar.",
            "Heat the juice and sugar gently, stirring, until the sugar has dissolved.",
            "Boil hard for about 10 minutes, then test on a cold saucer: if it wrinkles when pushed, it's ready.",
            "Skim off any froth and pour into the warm jars. Lid straight away.",
        ),
        builtIn = true,
    ),
    Recipe(
        "flapjack", "Flapjack", "🍯", "16 squares",
        listOf("250g butter", "250g light brown sugar", "3 tablespoons golden syrup", "425g porridge oats"),
        listOf(
            "Heat the oven to 180°C (160°C fan, gas 4). Line a 20cm by 30cm tin with baking paper.",
            "Melt the butter, sugar and syrup together in a large pan over a low heat.",
            "Take off the heat and stir in the oats until they're all coated.",
            "Press into the tin and smooth the top with the back of a spoon.",
            "Bake for 20 to 25 minutes, until golden at the edges but still a little soft in the middle.",
            "Leave to cool in the tin for 15 minutes, then mark into squares. Cut when completely cold.",
        ),
        builtIn = true,
    ),
    Recipe(
        "parkin", "Bonfire parkin", "🔥", "16 squares",
        listOf(
            "200g butter", "85g black treacle", "85g golden syrup", "85g light brown sugar", "100g medium oatmeal",
            "250g self-raising flour", "1 tablespoon ground ginger", "2 eggs, beaten", "4 tablespoons milk",
        ),
        listOf(
            "Heat the oven to 160°C (140°C fan, gas 3). Grease and line a 22cm square tin.",
            "Melt the butter, treacle, syrup and sugar together in a pan over a low heat.",
            "In a big bowl, mix the oatmeal, flour and ginger.",
            "Pour in the melted mixture with the eggs and milk, and stir until smooth.",
            "Pour into the tin and bake for about 50 minutes, until firm and a skewer comes out clean.",
            "Cool in the tin. Wrap and keep it for 3 to 5 days before eating: it gets stickier and better.",
        ),
        builtIn = true,
    ),
    Recipe(
        "eccles-cakes", "Eccles cakes", "🥧", "About 10",
        listOf(
            "320g ready-rolled puff pastry", "25g butter, melted", "50g light brown sugar", "150g currants",
            "1 teaspoon mixed spice", "Grated zest of 1 orange", "1 egg white, beaten", "Caster sugar, to sprinkle",
        ),
        listOf(
            "Heat the oven to 220°C (200°C fan, gas 7). Line a baking tray with baking paper.",
            "Mix the melted butter, brown sugar, currants, spice and orange zest.",
            "Cut the pastry into circles about 10cm across.",
            "Put a heaped teaspoon of filling in the middle of each. Gather the edges up over it and pinch together.",
            "Turn them over so the join is underneath, and press gently flat. Cut three small slits in the top.",
            "Brush with egg white and sprinkle with caster sugar.",
            "Bake for 15 minutes, until puffed and golden.",
        ),
        builtIn = true,
    ),
)

/** Saving her own recipes, and reading cooking times out of steps. Pure, so it can be tested. */
object Recipes {
    fun fromJson(json: String): List<Recipe> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Recipe(
                o.optString("id"), o.optString("title"), o.optString("emoji", "📝"), o.optString("makes"),
                o.optJSONArray("ingredients").strings(), o.optJSONArray("steps").strings(),
            )
        }
    }.getOrDefault(emptyList())

    fun toJson(list: List<Recipe>): String {
        val arr = JSONArray()
        list.filter { !it.builtIn }.forEach { r ->
            arr.put(
                JSONObject().put("id", r.id).put("title", r.title).put("emoji", r.emoji).put("makes", r.makes)
                    .put("ingredients", JSONArray(r.ingredients)).put("steps", JSONArray(r.steps))
            )
        }
        return arr.toString()
    }

    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }

    /** Turns typed text (one item per line, with or without numbers or bullets) into a list. */
    fun linesOf(text: String): List<String> =
        text.split('\n').map { it.trim().replace(Regex("^(\\d+[.)]|[-•*])\\s*"), "").trim() }.filter { it.isNotBlank() }

    /**
     * The cooking time in a step, in minutes, for the timer button. "20 to 25 minutes"
     * gives 20 (better to check early). "about 50 minutes" gives 50. "1 hour" gives 60.
     */
    fun timerMinutes(step: String): Int? {
        val s = step.lowercase()
        Regex("(\\d+)\\s*(?:to|-|–)?\\s*(?:\\d+\\s*)?(?:minutes|minute|mins|min)\\b").find(s)?.let { m ->
            // Leave out short "leave for a minute" style pauses and resting times over days.
            val n = m.groupValues[1].toInt()
            if (n in 2..240) return n
        }
        Regex("(\\d+)\\s*(?:hours|hour|hrs|hr)\\b").find(s)?.let { return it.groupValues[1].toInt().takeIf { n -> n in 1..4 }?.times(60) }
        if (Regex("\\ban hour\\b").containsMatchIn(s)) return 60
        return null
    }

    fun shareText(r: Recipe): String = buildString {
        append("${r.title}\n")
        if (r.makes.isNotBlank()) append("Makes: ${r.makes}\n")
        append("\nYou need:\n")
        r.ingredients.forEach { append("• $it\n") }
        append("\nMethod:\n")
        r.steps.forEachIndexed { i, s -> append("${i + 1}. $s\n") }
    }.trim()
}
