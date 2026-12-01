package com.grannyapp.recipes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipesTest {
    @Test fun timerFromStep() {
        assertEquals(20, Recipes.timerMinutes("Bake for about 20 minutes, until golden."))
        assertEquals(20, Recipes.timerMinutes("Bake for 20 to 25 minutes, until golden at the edges."))
        assertEquals(50, Recipes.timerMinutes("bake for about 50 minutes"))
        assertEquals(60, Recipes.timerMinutes("Simmer for 1 hour"))
        assertEquals(60, Recipes.timerMinutes("Leave it for an hour"))
        assertEquals(10, Recipes.timerMinutes("Bake 10 mins"))
        assertNull(Recipes.timerMinutes("Beat the butter and sugar together."))
        assertNull(Recipes.timerMinutes("Wait a minute and push it."))
        assertNull(Recipes.timerMinutes("Keep it for 3 to 5 days."))
    }

    @Test fun ownRecipesRoundTrip() {
        val r = Recipe("own-1", "Mum's shortbread", "📝", "12 fingers", listOf("150g butter"), listOf("Mix", "Bake 20 minutes"))
        val all = BUILT_IN_RECIPES + r
        assertEquals(listOf(r), Recipes.fromJson(Recipes.toJson(all)))
        assertEquals(emptyList<Recipe>(), Recipes.fromJson("not json"))
    }

    @Test fun typedLines() {
        assertEquals(listOf("Flour", "Sugar", "Eggs", "Milk"), Recipes.linesOf("1. Flour\n2) Sugar\n\n- Eggs\n• Milk  "))
    }

    @Test fun builtInsAreComplete() {
        BUILT_IN_RECIPES.forEach {
            assertTrue(it.title, it.ingredients.isNotEmpty() && it.steps.size >= 4)
        }
        assertEquals(BUILT_IN_RECIPES.size, BUILT_IN_RECIPES.map { it.id }.toSet().size)
        assertTrue(Recipes.shareText(BUILT_IN_RECIPES[0]).contains("1. Heat the oven"))
    }
}
