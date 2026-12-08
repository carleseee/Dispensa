package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.util.RecipeShoppingLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeShoppingLinksTest {

    private fun recipe(id: String, title: String, missing: List<String>) = SavedRecipe(
        id = id,
        title = title,
        missingIngredients = missing
    )

    private fun item(name: String, recipeIds: List<String> = emptyList(), source: String = "AI_RECIPE") =
        ShoppingItem(name = name, sourceReason = source, sourceRecipeIds = recipeIds)

    @Test
    fun explicitLinkWinsAndFallbackAddsOtherRecipes() {
        val carbonara = recipe("r1", "Carbonara", listOf("200 g guanciale", "4 uova"))
        val amatriciana = recipe("r2", "Amatriciana", listOf("150 g guanciale", "400 g pomodori"))
        val item = item("Guanciale", listOf("r1"))

        val result = RecipeShoppingLinks.candidates(item, listOf(carbonara, amatriciana))

        assertEquals(listOf("r1", "r2"), result.map { it.id })
    }

    @Test
    fun legacyItemFallsBackToIngredientName() {
        val recipe = recipe("r1", "Carbonara", listOf("200 g guanciale"))
        val result = RecipeShoppingLinks.candidates(item("Guanciale"), listOf(recipe))

        assertEquals(listOf("r1"), result.map { it.id })
    }

    @Test
    fun deletedExplicitRecipeIsIgnored() {
        val other = recipe("r2", "Amatriciana", listOf("150 g guanciale"))
        val result = RecipeShoppingLinks.candidates(item("Guanciale", listOf("r1")), listOf(other))

        assertEquals(listOf("r2"), result.map { it.id })
    }

    @Test
    fun noCandidateForUnknownIngredient() {
        val recipe = recipe("r1", "Carbonara", listOf("200 g guanciale"))
        assertTrue(RecipeShoppingLinks.candidates(item("Pane"), listOf(recipe)).isEmpty())
    }

    @Test
    fun manualItemNeverLinksToRecipes() {
        val recipe = recipe("r1", "Carbonara", listOf("200 g guanciale"))
        assertTrue(
            RecipeShoppingLinks.candidates(item("Guanciale", source = "MANUAL"), listOf(recipe)).isEmpty()
        )
    }

    @Test
    fun generatedItemsIgnoreItemsLinkedToAnotherRecipe() {
        val recipe = recipe("r1", "Carbonara", listOf("200 g guanciale"))
        val linkedToOther = item("Guanciale", listOf("r2"))
        val unlinked = item("Guanciale")
        val result = RecipeShoppingLinks.itemsGeneratedBy(recipe, listOf(linkedToOther, unlinked))

        assertEquals(listOf(unlinked), result)
    }
}
