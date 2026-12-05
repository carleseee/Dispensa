package com.carlese.dispensa.app.util

import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import kotlin.math.roundToInt

/**
 * Scales recipe ingredient amounts while preserving the original wording.
 *
 * The parser handles quantity-first and quantity-last lines, fractions and
 * ranges. This scaler only replaces the quantity token(s), so notes such as
 * "di farina tipo 00" or "(4 fettine)" stay untouched.
 */
object IngredientScaler {
    private val qbRegex = Regex(
        """(?i)(\bq\.?\s*b\.?|\bquanto\s+basta\b|\bas\s+needed\b|\bto\s+taste\b)"""
    )
    private val numberPattern =
        """(?:\d+\s+(?:\d+\s*/\s*\d+|[½¼¾⅓⅔⅛])|\d+\s*/\s*\d+|\d+(?:[.,]\d+)?|[½¼¾⅓⅔⅛])"""
    private val leadingRegex = Regex(
        """^([\s\-•]*)($numberPattern)(?:\s*[-–]\s*($numberPattern))?(.*)$"""
    )
    private val trailingRegex = Regex(
        """^(.*?)([\s,;:]+)($numberPattern)\s*([A-Za-zÀ-ÿ.]+)?\s*$"""
    )
    private val discreteUnits = setOf(
        "pizzico", "foglia", "rametto", "mazzo", "costa", "gambo"
    )

    fun scaleLines(lines: List<String>, factor: Double): List<String> =
        if (!factor.isFinite() || factor <= 0.0 || factor == 1.0) {
            lines
        } else {
            lines.map { scaleLine(it, factor) }
        }

    fun scaleLine(raw: String, factor: Double): String {
        if (!factor.isFinite() || factor <= 0.0 || factor == 1.0) return raw
        val trimmed = raw.trim()
        if (trimmed.isBlank() || qbRegex.containsMatchIn(trimmed)) return raw

        val prefix = raw.takeWhile { it.isWhitespace() || it == '-' || it == '•' }
        val body = raw.removePrefix(prefix)
        if (body.isBlank()) return raw

        leadingRegex.matchEntire(body)?.let { match ->
            val first = IngredientLineParser.parseQuantity(match.groupValues[2]) ?: return@let
            if (first <= 0.0) return@let
            val second = match.groupValues[3].takeIf { it.isNotBlank() }
                ?.let { IngredientLineParser.parseQuantity(it) }
            val rest = match.groupValues[4]
            if (rest.trimStart().startsWith("%")) return@let

            val unitMatch = Units.matchPrefix(rest.trimStart())
            val unit = unitMatch?.canonical ?: Units.PIECE
            val scaledFirst = first * factor
            val scaledSecond = second?.times(factor)
            val convert = (unit == "kg" || unit == "L") &&
                scaledFirst < 1.0 && (scaledSecond == null || scaledSecond < 1.0)
            val shownUnit = when {
                convert && unit == "kg" -> "g"
                convert && unit == "L" -> "ml"
                else -> unit
            }
            val convertedFirst = if (convert) scaledFirst * 1000.0 else scaledFirst
            val convertedSecond = scaledSecond?.let { if (convert) it * 1000.0 else it }
            val formatted = formatRange(convertedFirst, convertedSecond, shownUnit, body, match)

            if (unitMatch != null && convert) {
                val start = rest.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                val unitStart = rest.indexOf(unitMatch.rawAlias, start, ignoreCase = true)
                val restAfterUnit = if (unitStart >= 0) {
                    rest.substring(unitStart + unitMatch.rawAlias.length)
                } else {
                    rest
                }
                return prefix + formatted + " " + shownUnit + restAfterUnit
            }
            return prefix + formatted + rest
        }

        trailingRegex.matchEntire(body)?.let { match ->
            val quantity = IngredientLineParser.parseQuantity(match.groupValues[3]) ?: return@let
            if (quantity <= 0.0) return@let
            val namePart = match.groupValues[1]
            if (namePart.isBlank()) return@let
            val rawUnit = match.groupValues[4]
            val unit = if (rawUnit.isBlank()) Units.PIECE else Units.canonical(rawUnit)
            val scaled = quantity * factor
            val convert = (unit == "kg" || unit == "L") && scaled < 1.0
            val shownUnit = when {
                convert && unit == "kg" -> "g"
                convert && unit == "L" -> "ml"
                else -> unit
            }
            val converted = if (convert) scaled * 1000.0 else scaled
            val formatted = formatQuantity(converted, shownUnit)
            val separator = match.groupValues[2]
            return buildString {
                append(namePart)
                append(separator)
                append(formatted)
                if (convert) {
                    append(' ')
                    append(shownUnit)
                } else if (rawUnit.isNotBlank()) {
                    append(' ')
                    append(rawUnit)
                }
            }
        }

        return raw
    }

    fun scaledForPeople(
        recipe: GeneratedRecipeSuggestion,
        people: Int
    ): GeneratedRecipeSuggestion {
        val target = people.coerceIn(1, 20)
        val factor = if (recipe.servings > 0) {
            target.toDouble() / recipe.servings
        } else {
            1.0
        }
        return recipe.copy(
            servings = target,
            availableIngredients = scaleLines(recipe.availableIngredients, factor),
            missingIngredients = scaleLines(recipe.missingIngredients, factor),
            originalIngredients = scaleLines(recipe.originalIngredients, factor)
        )
    }

    private fun formatRange(
        first: Double,
        second: Double?,
        unit: String,
        body: String,
        match: MatchResult
    ): String {
        val firstText = formatQuantity(first, unit)
        if (second == null) return firstText
        val secondText = formatQuantity(second, unit)
        if (firstText == secondText) return firstText
        val firstRange = match.groups[2]!!.range
        val secondRange = match.groups[3]!!.range
        val separator = body.substring(firstRange.last + 1, secondRange.first).ifBlank { "-" }
        return "$firstText$separator$secondText"
    }

    private fun formatQuantity(value: Double, unit: String): String {
        if (unit == Units.QB) return Units.QB
        val canonical = Units.canonical(unit)
        val rounded = when {
            canonical == "g" || canonical == "ml" -> {
                val step = if (value < 10.0) 0.1 else 0.5
                ((value / step).roundToInt() * step).coerceAtLeast(0.1)
            }
            canonical == "kg" || canonical == "L" -> {
                (Math.round(value * 100.0) / 100.0).coerceAtLeast(0.01)
            }
            canonical == "cucchiaio" || canonical == "cucchiaino" -> {
                ((value * 4.0).roundToInt() / 4.0).coerceAtLeast(0.25)
            }
            canonical in discreteUnits -> {
                value.roundToInt().coerceAtLeast(1).toDouble()
            }
            canonical == Units.PIECE || Units.isCountUnit(canonical) -> {
                ((value * 2.0).roundToInt() / 2.0).coerceAtLeast(0.5)
            }
            else -> {
                ((value * 4.0).roundToInt() / 4.0).coerceAtLeast(0.25)
            }
        }
        return QuantityFormatter.format(rounded, canonical)
    }
}
