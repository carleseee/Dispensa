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
    fun matchesIngredientNamesByWholeWords() {
        val pantry = listOf(
            PantryItem(name = "Sale fino", expirationEpochDay = -1L),
            PantryItem(name = "Pepe nero", expirationEpochDay = -1L)
        )

        val (available, missing) = IngredientMatcher.classify(
            listOf("1 pizzico di sale", "3 pizzichi di pepe nero macinato", "Salmone"),
            pantry
        )

        assertEquals(listOf("1 pizzico di sale", "3 pizzichi di pepe nero macinato"), available)
        assertEquals(listOf("Salmone"), missing)
    }

    @Test
    fun matchesColonAndQuantitySuffixFormats() {
        val pantry = listOf(
            PantryItem(name = "Sale", expirationEpochDay = -1L),
            PantryItem(name = "Olio EVO", expirationEpochDay = -1L),
            PantryItem(name = "Uova", expirationEpochDay = -1L)
        )
        val (available, missing) = IngredientMatcher.classify(
            listOf(
                "Sale: 6 g",
                "Olio extra-vergine d'oliva: 30 ml",
                "6 uovo"
            ),
            pantry
        )
        assertEquals(3, available.size)
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun mergesRepeatedShoppingIngredientsByCanonicalNameAndUnit() {
        val merged = IngredientMatcher.mergeForShopping(
            listOf(
                "300 g di farina tipo 00",
                "100 g di farina tipo 00",
                "320 g di farina riso",
                "3 pizzichi di sale",
                "1 pizzico di sale"
            )
        )
        assertEquals(3, merged.size)
        assertEquals("Farina tipo 00", merged[0].name)
        assertEquals(400.0, merged[0].quantity, 0.001)
        assertEquals("g", merged[0].unit)
        assertEquals("Farina riso", merged[1].name)
        assertEquals(320.0, merged[1].quantity, 0.001)
        assertEquals("Sale", merged[2].name)
        assertEquals(4.0, merged[2].quantity, 0.001)
        assertEquals("pizzico", merged[2].unit)
    }

    @Test
    fun mergesCookidooRangeAndFractionIngredientsForShopping() {
        val merged = IngredientMatcher.mergeForShopping(
            listOf(
                "1 - 1 ½ cucchiaino di sale",
                "½ - 1 cucchiaino di pepe nero macinato"
            )
        )
        assertEquals(2, merged.size)
        assertEquals("Sale", merged[0].name)
        assertEquals(1.0, merged[0].quantity, 0.001)
        assertEquals("cucchiaino", merged[0].unit)
        assertEquals("Pepe nero macinato", merged[1].name)
        assertEquals(0.5, merged[1].quantity, 0.001)
        assertEquals("cucchiaino", merged[1].unit)
    }

    @Test
    fun matchesGarlicAgainstAglicInPantry() {
        val pantry = listOf(PantryItem(name = "Aglio", expirationEpochDay = -1L))
        val (available, missing) = IngredientMatcher.classify(
            listOf("3 cloves garlic, minced"),
            pantry
        )
        assertEquals(listOf("3 cloves garlic, minced"), available)
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun matchesCheeseWithNeutralQualifier() {
        val pantry = listOf(PantryItem(name = "Parmigiano", expirationEpochDay = -1L))
        val (available, missing) = IngredientMatcher.classify(
            listOf("250 g di Parmigiano Reggiano"),
            pantry
        )
        assertEquals(listOf("250 g di Parmigiano Reggiano"), available)
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun matchesCommonEnglishNames() {
        val pantry = listOf(
            PantryItem(name = "Uova", expirationEpochDay = -1L),
            PantryItem(name = "Sale", expirationEpochDay = -1L),
            PantryItem(name = "Farina", expirationEpochDay = -1L)
        )
        val (available, missing) = IngredientMatcher.classify(
            listOf(
                "4 large eggs, at room temperature",
                "1 1/4 teaspoons table salt",
                "2 cups all-purpose flour"
            ),
            pantry
        )
        assertEquals(3, available.size)
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun matchesGenericPantryNamesWithVarietyDescriptors() {
        val pantry = listOf(
            PantryItem(name = "Radicchio", expirationEpochDay = -1L),
            PantryItem(name = "Ricotta", expirationEpochDay = -1L)
        )
        val (available, missing) = IngredientMatcher.classify(
            listOf(
                "Radicchio lungo 500 g",
                "150 g di ricotta vaccina"
            ),
            pantry
        )
        assertEquals(
            listOf("Radicchio lungo 500 g", "150 g di ricotta vaccina"),
            available
        )
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun doesNotMatchDifferentProductsWithAnExtraWord() {
        val pantry = listOf(PantryItem(name = "Pasta", expirationEpochDay = -1L))
        val (available, missing) = IngredientMatcher.classify(
            listOf("Pasta sfoglia"),
            pantry
        )
        assertEquals(emptyList<String>(), available)
        assertEquals(listOf("Pasta sfoglia"), missing)
    }

    @Test
    fun matchesSaleAliasesFromEnglishAndItalianRecipes() {
        val pantry = listOf(PantryItem(name = "Sale", expirationEpochDay = -1L))
        val (available, missing) = IngredientMatcher.classify(
            listOf("1/8 tsp cooking salt / kosher salt", "1 pizzico di sale da cucina"),
            pantry
        )
        assertEquals(2, available.size)
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun doesNotMatchSaleInsideSalmone() {
        val pantry = listOf(PantryItem(name = "Salmone", expirationEpochDay = -1L))
        val (available, missing) = IngredientMatcher.classify(
            listOf("1 pizzico di sale"),
            pantry
        )
        assertEquals(emptyList<String>(), available)
        assertEquals(listOf("1 pizzico di sale"), missing)
    }

    @Test
    fun matchesOilAliasesAndLeavesDifferentProductsMissing() {
        val pantry = listOf(
            PantryItem(name = "Olio EVO", expirationEpochDay = -1L),
            PantryItem(name = "Farina di riso", expirationEpochDay = -1L),
            PantryItem(name = "Uovo", expirationEpochDay = -1L)
        )

        val (available, missing) = IngredientMatcher.classify(
            listOf("Olio extravergine di oliva", "Farina", "2 uova"),
            pantry
        )

        assertEquals(listOf("Olio extravergine di oliva", "2 uova"), available)
        assertEquals(listOf("Farina"), missing)
    }

    @Test
    fun ignoresPantryItemsWithZeroQuantity() {
        val pantry = listOf(
            PantryItem(name = "Sale", quantity = 0.0, expirationEpochDay = -1L)
        )
        val (available, missing) = IngredientMatcher.classify(listOf("Sale"), pantry)
        assertEquals(emptyList<String>(), available)
        assertEquals(listOf("Sale"), missing)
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
