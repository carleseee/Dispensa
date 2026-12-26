package com.carlese.dispensa.app.data.recipeimport

import androidx.annotation.StringRes
import com.carlese.dispensa.app.data.AppLanguage
import java.text.Normalizer
import java.util.Locale

/** A recipe parsed from a web page, before it is saved in a house. */
data class ImportedRecipe(
    val sourceUrl: String,
    val sourceName: String,
    val sourceLanguage: String,
    val title: String,
    val description: String,
    val prepTimeMinutes: Int,
    val servings: Int,
    val difficulty: String,
    val ingredients: List<String>,
    val steps: List<String>,
    val dishType: String,
    val imageUrl: String,
    val originalTitle: String = "",
    val originalDescription: String = "",
    val originalIngredients: List<String> = emptyList(),
    val originalSteps: List<String> = emptyList()
) {
    val isTranslated: Boolean get() = originalTitle.isNotBlank()
}

/** Fields returned by the translation step. */
data class RecipeTranslation(
    val title: String,
    val description: String,
    val ingredients: List<String>,
    val steps: List<String>
)

open class RecipeImportException(
    @StringRes val messageRes: Int? = null,
    val formatArgs: List<Any> = emptyList()
) : Exception()

fun normalizedLanguage(raw: String?): String {
    val value = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (value.isBlank()) return ""
    return value.substringBefore('-').substringBefore('_')
}

fun localizedDifficulty(language: AppLanguage): String = when (language) {
    AppLanguage.IT -> "Facile"
    AppLanguage.EN -> "Easy"
    AppLanguage.FR -> "Facile"
    AppLanguage.DE -> "Einfach"
    AppLanguage.ES -> "Fácil"
    AppLanguage.RU -> "Легко"
    AppLanguage.ZH -> "简单"
    AppLanguage.JA -> "簡単"
    AppLanguage.PL -> "Łatwe"
}

fun mapDishType(rawCategory: String?): String {
    val category = normalizeForMatch(rawCategory.orEmpty())
    if (category.isBlank()) return "OTHER"
    fun has(vararg values: String) = values.any { category.contains(it) }
    return when {
        has("dessert", "dolc", "sweet", "baking", "backen", "postre", "deser", "słod", "slod", "dolce") -> "DESSERT"
        has("breakfast", "colazione", "frühstück", "fruhstuck", "desayuno", "petit dejeuner", "завтрак", "早餐", "朝食", "śniadanie", "sniadanie") -> "BREAKFAST"
        has("snack", "spuntino", "merenda", "закуск", "小吃", "おやつ", "przekask", "przekąsk") -> "SNACK"
        has("first", "primi", "primo", "pasta", "risotto", "soup", "zuppa", "minestra", "suppe", "soupe", "sopa", "суп", "汤", "スープ", "zupa") -> "FIRST"
        has("second", "secondi", "secondo", "main course", "meat", "fish", "carne", "pesce", "fleisch", "viande", "carne", "мясо", "рыба", "肉", "魚", "mięso", "mieso") -> "SECOND"
        has("side", "contorni", "contorno", "beilage", "accompagnement", "guarnicion", "гарнир", "配菜", "付け合わせ", "dodatek") -> "SIDE"
        else -> "OTHER"
    }
}

fun normalizeForMatch(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
