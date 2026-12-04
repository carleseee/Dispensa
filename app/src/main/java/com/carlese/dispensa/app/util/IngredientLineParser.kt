package com.carlese.dispensa.app.util

import java.text.Normalizer
import java.util.Locale

data class ParsedIngredient(
    val quantity: Double,
    val unit: String,
    val name: String,
    val raw: String
)

/**
 * Parses the many ingredient formats found on recipe sites:
 *
 * - "300 g di farina tipo 00"          (Cookidoo, quantity first)
 * - "Fettine di vitello (...) 600 g"   (GialloZafferano, quantity last)
 * - "Arance 2"
 * - "Sale fino q.b."
 * - "1/2 bicchiere di vino"
 * - "2-3 spicchi d'aglio"
 */
object IngredientLineParser {
    private val whitespace = Regex("""\s+""")
    private val alternativeMeasurement = Regex(
        """^[/–-]?\s*\d+(?:[.,]\d+)?\s*(?:oz|ounce|ounces|g|kg|ml|l|lb|lbs|pound|pounds)\b\s*""",
        RegexOption.IGNORE_CASE
    )
    private val commaSpacing = Regex("""\s+,""")
    private val qbRegex = Regex(
        """(?i)(\bq\.?\s*b\.?|\bquanto\s+basta\b|\bas\s+needed\b|\bto\s+taste\b)"""
    )
    private val connectorRegex = Regex(
        """^(?:di|del|dello|della|dei|degli|delle|d['’]|of|de|du)\s*""",
        RegexOption.IGNORE_CASE
    )
    private val numberPattern =
        """(?:\d+\s+(?:\d+\s*/\s*\d+|[½¼¾⅓⅔⅛])|\d+\s*/\s*\d+|\d+(?:[.,]\d+)?|[½¼¾⅓⅔⅛])"""
    private val leadingQuantityRegex = Regex(
        """^\s*($numberPattern)(?:\s*[-–]\s*$numberPattern)?\s*(.*)$"""
    )
    private val trailingQuantityRegex = Regex(
        """^(.*?)[\s,;:]*($numberPattern)\s*([A-Za-zÀ-ÿ.]+)?\s*$"""
    )
    private val englishCountUnits = setOf(
        "clove", "cloves", "slice", "slices", "sprig", "sprigs", "pinch", "pinches",
        "can", "cans", "jar", "jars", "package", "packages", "pack", "packs",
        "sachet", "sachets", "packet", "packets", "bunch", "bunches",
        "stalk", "stalks", "stem", "stems", "leaf", "leaves"
    )
    private val unicodeFractions = mapOf(
        '½' to 0.5,
        '¼' to 0.25,
        '¾' to 0.75,
        '⅓' to 1.0 / 3.0,
        '⅔' to 2.0 / 3.0,
        '⅛' to 0.125
    )

    fun parse(raw: String): ParsedIngredient {
        val original = raw
        var working = raw.trim()
            .removePrefix("-")
            .removePrefix("•")
            .trim()
        working = stripParentheses(working)
        working = whitespace.replace(working, " ").trim()
        if (working.isBlank()) {
            return ParsedIngredient(1.0, Units.PIECE, "", original)
        }

        // "q.b." means "as needed": keep the name, but do not invent a quantity.
        if (qbRegex.containsMatchIn(working)) {
            val name = cleanName(qbRegex.replace(working, " "))
            return ParsedIngredient(
                quantity = 1.0,
                unit = Units.QB,
                name = name.ifBlank { capitalizeName(working) },
                raw = original
            )
        }

        parseLeading(working)?.let { return it.copy(raw = original) }
        parseTrailing(working)?.let { return it.copy(raw = original) }

        return ParsedIngredient(
            quantity = 1.0,
            unit = Units.PIECE,
            name = cleanName(working).ifBlank { capitalizeName(working) },
            raw = original
        )
    }

    private fun parseLeading(text: String): ParsedIngredient? {
        val match = leadingQuantityRegex.matchEntire(text) ?: return null
        val quantity = parseQuantity(match.groupValues[1]) ?: return null
        if (quantity <= 0.0) return null
        val rest = stripLeadingSeparators(match.groupValues[2])
        if (rest.isBlank()) return null

        val unitMatch = Units.matchPrefix(rest)
        if (unitMatch != null && unitMatch.rest.isNotBlank()) {
            val isPiece = unitMatch.canonical == Units.PIECE
            val isCount = Units.isCountUnit(unitMatch.canonical)
            val unitRest = stripLeadingSeparators(unitMatch.rest)
            val hasConnector = connectorRegex.containsMatchIn(unitRest)
            val isEnglishCount = unitMatch.rawAlias.lowercase(Locale.ROOT) in englishCountUnits
            val canUseUnit = !isCount || isPiece || hasConnector ||
                unitRest.isBlank() || isEnglishCount
            if (canUseUnit) {
                val name = cleanName(connectorRegex.replace(unitRest, ""))
                if (name.isNotBlank()) {
                    val (qty, unit) = Units.convert(quantity, unitMatch.rawAlias)
                    return ParsedIngredient(qty, unit, name, text)
                }
            }
        }

        val name = cleanName(connectorRegex.replace(rest, ""))
        if (name.isBlank()) return null
        return ParsedIngredient(quantity, Units.PIECE, name, text)
    }

    private fun parseTrailing(text: String): ParsedIngredient? {
        val match = trailingQuantityRegex.matchEntire(text) ?: return null
        val quantity = parseQuantity(match.groupValues[2]) ?: return null
        if (quantity <= 0.0) return null
        val namePart = match.groupValues[1].trim()
        if (namePart.isBlank()) return null
        val rawUnit = match.groupValues[3].trim()
        val canonicalUnit = if (rawUnit.isBlank()) Units.PIECE else Units.canonical(rawUnit)

        // "Farina 00" must not become "Farina" with quantity 0; the parser
        // already rejects 0. For a unit-less trailing number, only accept a
        // compact name such as "Arance 2" to avoid eating product names.
        if (rawUnit.isBlank()) {
            val words = namePart.split(' ').filter { it.isNotBlank() }
            if (words.size > 2) return null
            if (namePart.any(Char::isDigit)) return null
        } else if (canonicalUnit == rawUnit.lowercase(Locale.ROOT)) {
            // Unknown unit word: it belongs to the name, not to the unit.
            if (rawUnit.lowercase(Locale.ROOT) !in Units.prefixAliases.map { it.first }) return null
        }

        val name = cleanName(
            connectorRegex.replace(stripLeadingSeparators(namePart), "")
        )
        if (name.isBlank()) return null
        val (qty, unit) = Units.convert(quantity, rawUnit.ifBlank { Units.PIECE })
        return ParsedIngredient(qty, unit, name, text)
    }

    private fun stripLeadingSeparators(value: String): String =
        value.trimStart(' ', '-', '–', ':', '/', ',', ';')

    fun parseQuantity(raw: String): Double? {
        val value = raw.trim()
        unicodeFractions[value.firstOrNull()]?.let { fraction ->
            if (value.length == 1) return fraction
        }
        val mixed = Regex("""^(\d+)\s+(\d+)\s*/\s*(\d+)$""").matchEntire(value)
        if (mixed != null) {
            val whole = mixed.groupValues[1].toDoubleOrNull() ?: return null
            val numerator = mixed.groupValues[2].toDoubleOrNull() ?: return null
            val denominator = mixed.groupValues[3].toDoubleOrNull() ?: return null
            if (denominator == 0.0) return null
            return whole + numerator / denominator
        }
        val mixedUnicode = Regex("""^(\d+)\s+([½¼¾⅓⅔⅛])$""").matchEntire(value)
        if (mixedUnicode != null) {
            val whole = mixedUnicode.groupValues[1].toDoubleOrNull() ?: return null
            val fraction = unicodeFractions[mixedUnicode.groupValues[2].first()] ?: return null
            return whole + fraction
        }
        val fraction = Regex("""^(\d+)\s*/\s*(\d+)$""").matchEntire(value)
        if (fraction != null) {
            val numerator = fraction.groupValues[1].toDoubleOrNull() ?: return null
            val denominator = fraction.groupValues[2].toDoubleOrNull() ?: return null
            if (denominator == 0.0) return null
            return numerator / denominator
        }
        val range = Regex("""^(\d+(?:[.,]\d+)?)\s*[-–]\s*(\d+(?:[.,]\d+)?)$""").matchEntire(value)
        if (range != null) {
            return range.groupValues[1].replace(',', '.').toDoubleOrNull()
        }
        val single = unicodeFractions[value.firstOrNull()]
        if (single != null && value.length > 1) {
            val tail = value.substring(1).trim()
            return tail.toDoubleOrNull()?.let { single + it }
        }
        return value.replace(',', '.').toDoubleOrNull()
    }

    fun capitalizeName(raw: String): String {
        val clean = whitespace.replace(raw.trim(), " ")
        if (clean.isBlank()) return ""
        val sentence = if (clean == clean.uppercase(Locale.ROOT)) {
            clean.lowercase(Locale.ROOT)
        } else {
            clean
        }
        return sentence.replaceFirstChar { first ->
            if (first.isLowerCase()) first.titlecase(Locale.getDefault()) else first.toString()
        }
    }

    private fun cleanName(raw: String): String {
        var value = stripParentheses(raw)
        value = alternativeMeasurement.replace(value, "")
        value = commaSpacing.replace(value, ",")
        value = whitespace.replace(value, " ").trim()
        value = value.trim(' ', ',', ';', ':', '-', '–', '.')
        return capitalizeName(value)
    }

    /**
     * Removes balanced (and nested) parentheses/brackets. Recipe sites often
     * include notes such as "cream cheese (, softened (Note 1))".
     */
    private fun stripParentheses(raw: String): String {
        val out = StringBuilder(raw.length)
        var depth = 0
        for (ch in raw) {
            when (ch) {
                '(', '[' -> depth++
                ')', ']' -> if (depth > 0) depth-- else out.append(ch)
                else -> if (depth == 0) out.append(ch)
            }
        }
        return out.toString()
    }
}
