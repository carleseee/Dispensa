package com.carlese.dispensa.app.util

import com.carlese.dispensa.app.data.model.ExpirationStatus
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import java.text.Normalizer
import java.util.Locale

/**
 * Matches recipe ingredient names with pantry product names.
 * Keeps the anti-waste and shopping list logic consistent everywhere.
 */
object IngredientMatcher {
    private val accents = Regex("\\p{Mn}+")
    private val nonAlphanumeric = Regex("[^a-z0-9 ]")
    private val whitespace = Regex("\\s+")

    fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(accents, "")
            .lowercase(Locale.ITALIAN)
            .replace(nonAlphanumeric, " ")
            .replace(whitespace, " ")
            .trim()

    fun pantryNames(items: List<PantryItem>, today: Long = DateUtils.todayEpochDay()): List<String> {
        return items.filter { item ->
            item.expirationEpochDay < 0L ||
                DateUtils.expirationStatus(item.expirationEpochDay, today) != ExpirationStatus.EXPIRED
        }.map { normalize(it.name) }.filter { it.isNotBlank() }
    }

    fun isAvailable(value: String, pantryNames: List<String>): Boolean {
        val normalized = normalize(value)
        if (normalized.isBlank()) return false
        return pantryNames.any { pantry ->
            pantry.isNotBlank() && (
                normalized == pantry ||
                    normalized.contains(pantry) ||
                    pantry.contains(normalized)
                )
        }
    }

    fun classify(
        ingredients: List<String>,
        pantry: List<PantryItem>
    ): Pair<List<String>, List<String>> {
        val names = pantryNames(pantry)
        val available = mutableListOf<String>()
        val missing = mutableListOf<String>()
        ingredients.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalize(it) }
            .forEach { ingredient ->
                if (isAvailable(ingredient, names)) available += ingredient
                else missing += ingredient
            }
        return available to missing
    }

    fun correctRecipe(
        recipe: GeneratedRecipeSuggestion,
        pantry: List<PantryItem>
    ): GeneratedRecipeSuggestion {
        val allIngredients = (recipe.availableIngredients + recipe.missingIngredients)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalize(it) }
        val (available, missing) = classify(allIngredients, pantry)
        return recipe.copy(
            availableIngredients = available,
            missingIngredients = missing
        )
    }
}
