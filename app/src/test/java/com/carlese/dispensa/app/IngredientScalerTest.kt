package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.util.IngredientScaler
import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientScalerTest {

    @Test
    fun `scales a leading measurement`() {
        assertEquals(
            "150 g di farina tipo 00",
            IngredientScaler.scaleLine("300 g di farina tipo 00", 0.5)
        )
    }

    @Test
    fun `scales a trailing measurement`() {
        assertEquals(
            "Fettine di vitello 300 g",
            IngredientScaler.scaleLine("Fettine di vitello 600 g", 0.5)
        )
    }

    @Test
    fun `scales a trailing count`() {
        assertEquals("Arance 1", IngredientScaler.scaleLine("Arance 2", 0.5))
    }

    @Test
    fun `scales a leading count`() {
        assertEquals("1 uova", IngredientScaler.scaleLine("2 uova", 0.5))
    }

    @Test
    fun `scales a fraction`() {
        assertEquals(
            "1 bicchiere di vino",
            IngredientScaler.scaleLine("1/2 bicchiere di vino", 2.0)
        )
    }

    @Test
    fun `scales kitchen spoons with fractions`() {
        assertEquals(
            "1/2 cucchiaio di olio",
            IngredientScaler.scaleLine("1 cucchiaio di olio", 0.5)
        )
    }

    @Test
    fun `converts kilograms to grams below one`() {
        assertEquals(
            "500 g di patate",
            IngredientScaler.scaleLine("1 kg di patate", 0.5)
        )
    }

    @Test
    fun `converts litres to millilitres below one`() {
        assertEquals(
            "500 ml di latte",
            IngredientScaler.scaleLine("1 L di latte", 0.5)
        )
    }

    @Test
    fun `scales a range`() {
        assertEquals(
            "1-1 1/2 spicchi d'aglio",
            IngredientScaler.scaleLine("2-3 spicchi d'aglio", 0.5)
        )
    }

    @Test
    fun `keeps qb and percentages unchanged`() {
        assertEquals("Sale fino q.b.", IngredientScaler.scaleLine("Sale fino q.b.", 0.5))
        assertEquals("2% milk", IngredientScaler.scaleLine("2% milk", 0.5))
    }

    @Test
    fun `scales a recipe for the selected people`() {
        val recipe = GeneratedRecipeSuggestion(
            title = "Test",
            description = "",
            prepTimeMinutes = 20,
            servings = 4,
            difficulty = "Facile",
            availableIngredients = listOf("300 g farina"),
            missingIngredients = listOf("1 kg patate"),
            steps = emptyList(),
            originalIngredients = listOf("1/2 bicchiere vino")
        )

        val scaled = IngredientScaler.scaledForPeople(recipe, 2)

        assertEquals(2, scaled.servings)
        assertEquals(listOf("150 g farina"), scaled.availableIngredients)
        assertEquals(listOf("500 g patate"), scaled.missingIngredients)
        assertEquals(listOf("1/4 bicchiere vino"), scaled.originalIngredients)
    }
}
