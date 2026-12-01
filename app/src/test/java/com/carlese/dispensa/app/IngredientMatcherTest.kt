package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.util.IngredientMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientMatcherTest {

    @Test
    fun classifyUsesOnlyIngredientsActuallyInPantry() {
        val pantry = listOf(
            PantryItem(name = "Pasta", expirationEpochDay = -1L),
            PantryItem(name = "Olio EVO", expirationEpochDay = -1L)
        )

        val (available, missing) = IngredientMatcher.classify(
            listOf("Pasta", "Aglio", "Olio EVO"),
            pantry
        )

        assertEquals(listOf("Pasta", "Olio EVO"), available)
        assertEquals(listOf("Aglio"), missing)
    }

    @Test
    fun correctRecipeMovesHallucinatedIngredientsToMissing() {
        val recipe = GeneratedRecipeSuggestion(
            title = "Pasta e ceci",
            description = "Test",
            prepTimeMinutes = 40,
            servings = 4,
            difficulty = "Facile",
            availableIngredients = listOf("Pasta", "Aglio", "Olio EVO"),
            missingIngredients = listOf("Parmigiano"),
            steps = emptyList()
        )
        val pantry = listOf(PantryItem(name = "Pasta", expirationEpochDay = -1L))

        val corrected = IngredientMatcher.correctRecipe(recipe, pantry)

        assertEquals(listOf("Pasta"), corrected.availableIngredients)
        assertEquals(listOf("Aglio", "Olio EVO", "Parmigiano"), corrected.missingIngredients)
    }

    @Test
    fun expiredProductsAreNotConsideredAvailable() {
        val pantry = listOf(
            PantryItem(
                name = "Aglio",
                expirationEpochDay = 0L
            )
        )

        val (available, missing) = IngredientMatcher.classify(
            listOf("Aglio"),
            pantry
        )

        assertEquals(emptyList<String>(), available)
        assertEquals(listOf("Aglio"), missing)
    }
}
