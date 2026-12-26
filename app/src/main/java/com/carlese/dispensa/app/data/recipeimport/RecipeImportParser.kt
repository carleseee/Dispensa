package com.carlese.dispensa.app.data.recipeimport

import android.net.Uri
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses schema.org Recipe data from JSON-LD, which is the format used by most
 * recipe sites (including Cookidoo). Falls back to basic page metadata only for
 * source information; title/ingredients are required.
 */
object RecipeImportParser {
    private val jsonLdRegex = Regex(
        """<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val htmlLangRegex = Regex(
        """<html[^>]*\blang\s*=\s*["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val tagRegex = Regex("<[^>]+>")
    private val spacesRegex = Regex("\\s+")
    private val namedEntities = mapOf(
        "frac12" to "½", "frac14" to "¼", "frac34" to "¾", "frac13" to "⅓",
        "frac23" to "⅔", "frac18" to "⅛", "frac15" to "⅕", "frac25" to "⅖",
        "frac35" to "⅗", "frac45" to "⅘", "frac16" to "⅙", "frac56" to "⅚",
        "frac38" to "⅜", "frac58" to "⅝", "frac78" to "⅞",
        "ndash" to "–", "mdash" to "—", "hellip" to "…",
        "rsquo" to "'", "lsquo" to "'", "ldquo" to "\"", "rdquo" to "\"",
        "deg" to "°", "eacute" to "é", "egrave" to "è", "agrave" to "à",
        "igrave" to "ì", "ograve" to "ò", "ugrave" to "ù", "ccedil" to "ç",
        "auml" to "ä", "ouml" to "ö", "uuml" to "ü", "szlig" to "ß"
    )

    fun parse(html: String, sourceUrl: String, appLanguage: AppLanguage): ImportedRecipe {
        val candidates = jsonLdRegex.findAll(html).mapNotNull { match ->
            parseJsonRoot(match.groupValues[1].trim())
        }.toList()

        val recipeNode = candidates.firstNotNullOfOrNull { findRecipeNode(it) }
            ?: throw RecipeImportException(R.string.recipe_import_error_no_data)

        val title = cleanText(recipeNode.optString("name")).take(120)
        val ingredients = readStringList(recipeNode.opt("recipeIngredient"))
            .map { cleanText(it) }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeForMatch(it) }
            .take(40)
        if (title.isBlank() || ingredients.isEmpty()) {
            throw RecipeImportException(R.string.recipe_import_error_no_ingredients)
        }

        val steps = readInstructions(recipeNode.opt("recipeInstructions"))
            .map { cleanText(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(60)

        val description = cleanText(recipeNode.optString("description")).take(400)
        val host = Uri.parse(sourceUrl).host?.removePrefix("www.").orEmpty()
        val sourceName = when {
            host.contains("cookidoo", ignoreCase = true) -> "Cookidoo"
            host.isNotBlank() -> host.take(80)
            else -> readName(recipeNode.opt("author")).take(80)
        }
        val language = firstString(recipeNode.opt("inLanguage"))
            .ifBlank { htmlLangRegex.find(html)?.groupValues?.getOrNull(1).orEmpty() }
            .let(::normalizedLanguage)

        val category = readStringList(recipeNode.opt("recipeCategory")).firstOrNull()

        return ImportedRecipe(
            sourceUrl = sourceUrl,
            sourceName = sourceName,
            sourceLanguage = language,
            title = title,
            description = description,
            prepTimeMinutes = parseMinutes(recipeNode.optString("prepTime"))
                .takeIf { it > 0 }
                ?: parseMinutes(recipeNode.optString("totalTime")).takeIf { it > 0 }
                ?: parseMinutes(recipeNode.optString("cookTime")).takeIf { it > 0 }
                ?: 20,
            servings = parseServings(recipeNode.opt("recipeYield")),
            difficulty = localizedDifficulty(appLanguage),
            ingredients = ingredients,
            steps = steps,
            dishType = mapDishType(category),
            imageUrl = readImage(recipeNode.opt("image"))
        )
    }

    private fun parseJsonRoot(raw: String): Any? = runCatching {
        if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw)
    }.getOrNull()

    private fun findRecipeNode(value: Any?): JSONObject? {
        return when (value) {
            is JSONObject -> {
                val types = readStringList(value.opt("@type"))
                if (types.any { it.equals("Recipe", ignoreCase = true) }) {
                    value
                } else {
                    findRecipeNode(value.opt("@graph"))
                        ?: findRecipeNode(value.opt("mainEntity"))
                        ?: findRecipeNode(value.opt("itemListElement"))
                }
            }
            is JSONArray -> (0 until value.length()).firstNotNullOfOrNull { index ->
                findRecipeNode(value.opt(index))
            }
            else -> null
        }
    }

    private fun readInstructions(value: Any?): List<String> = when (value) {
        is String -> cleanText(value)
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotBlank() }
        is JSONArray -> (0 until value.length()).flatMap { readInstructions(value.opt(it)) }
        is JSONObject -> {
            val nested = value.opt("itemListElement")
            when {
                nested != null && nested != JSONObject.NULL -> readInstructions(nested)
                value.has("text") -> listOf(cleanText(value.optString("text")))
                value.has("name") -> listOf(cleanText(value.optString("name")))
                value.has("description") -> listOf(cleanText(value.optString("description")))
                else -> emptyList()
            }
        }
        else -> emptyList()
    }

    private fun readStringList(value: Any?): List<String> = when (value) {
        is JSONArray -> (0 until value.length()).mapNotNull { index ->
            when (val item = value.opt(index)) {
                is String -> item
                is Number -> item.toString()
                is JSONObject -> item.optString("name").ifBlank { item.optString("text") }
                else -> null
            }
        }
        is String -> listOf(value)
        is Number -> listOf(value.toString())
        else -> emptyList()
    }

    private fun firstString(value: Any?): String = when (value) {
        is String -> value
        is JSONArray -> (0 until value.length()).firstNotNullOfOrNull { index ->
            value.opt(index) as? String
        }.orEmpty()
        else -> ""
    }

    private fun readName(value: Any?): String = when (value) {
        is String -> value
        is JSONObject -> value.optString("name")
        is JSONArray -> (0 until value.length()).firstNotNullOfOrNull { index ->
            readName(value.opt(index)).takeIf { it.isNotBlank() }
        }.orEmpty()
        else -> ""
    }

    private fun readImage(value: Any?): String = when (value) {
        is String -> value
        is JSONObject -> value.optString("url")
        is JSONArray -> (0 until value.length()).firstNotNullOfOrNull { index ->
            readImage(value.opt(index)).takeIf { it.isNotBlank() }
        }.orEmpty()
        else -> ""
    }.let { it.take(2048) }

    private fun parseServings(value: Any?): Int {
        val text = when (value) {
            is Number -> value.toString()
            is String -> value
            is JSONArray -> (0 until value.length()).firstNotNullOfOrNull { index ->
                value.opt(index)?.toString()
            }.orEmpty()
            else -> ""
        }
        return Regex("\\d+").find(text)?.value?.toIntOrNull()?.coerceIn(1, 30) ?: 2
    }

    /** Parses ISO-8601 durations such as PT1H30M and returns minutes. */
    fun parseMinutes(raw: String): Int {
        if (raw.isBlank()) return 0
        val match = Regex(
            "^P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?)?$",
            RegexOption.IGNORE_CASE
        ).matchEntire(raw.trim()) ?: return 0
        val days = match.groupValues[1].toIntOrNull() ?: 0
        val hours = match.groupValues[2].toIntOrNull() ?: 0
        val minutes = match.groupValues[3].toIntOrNull() ?: 0
        return (days * 24 * 60 + hours * 60 + minutes).coerceIn(0, 10_000)
    }

    private fun cleanText(raw: String): String {
        if (raw.isBlank()) return ""
        return decodeEntities(raw)
            .replace(tagRegex, " ")
            .replace(spacesRegex, " ")
            .trim()
    }

    private fun decodeEntities(raw: String): String {
        var text = raw
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        text = Regex("&([a-zA-Z][a-zA-Z0-9]+);").replace(text) { match ->
            namedEntities[match.groupValues[1].lowercase()] ?: match.value
        }
        text = Regex("&#(\\d+);").replace(text) { match ->
            match.groupValues[1].toIntOrNull()?.let { code ->
                runCatching { String(Character.toChars(code)) }.getOrDefault(match.value)
            } ?: match.value
        }
        text = Regex("&#x([0-9a-fA-F]+);").replace(text) { match ->
            match.groupValues[1].toIntOrNull(16)?.let { code ->
                runCatching { String(Character.toChars(code)) }.getOrDefault(match.value)
            } ?: match.value
        }
        return text
    }
}
