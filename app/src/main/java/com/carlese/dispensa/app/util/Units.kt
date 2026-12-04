package com.carlese.dispensa.app.util

import java.util.Locale

/**
 * Single source of truth for units of measure.
 *
 * The app historically accepted free text, so values such as PZ, pz, pezzi and
 * unità could coexist. Everything written from now on uses these canonical
 * values, and the UI canonicalizes legacy values for display.
 */
object Units {
    const val PIECE = "pz"
    const val QB = "q.b."

    val common: List<String> = listOf(PIECE, "g", "kg", "L", "ml")

    private val aliases: Map<String, String> = buildMap {
        fun add(canonical: String, vararg names: String) {
            names.forEach { put(it.lowercase(Locale.ROOT), canonical) }
        }
        add(PIECE, "pz", "pezzo", "pezzi", "pezza", "pezze", "unità", "unita", "pcs", "pc", "piece", "pieces")
        add(
            "g", "g", "gr", "grammo", "grammi", "gram", "grams", "etto", "etti",
            "hg", "ettogrammo", "ettogrammi", "oz", "ounce", "ounces", "lb", "lbs",
            "pound", "pounds"
        )
        add("kg", "kg", "kgs", "chilo", "chili", "chilogrammo", "chilogrammi", "kilogram", "kilograms")
        add("ml", "ml", "millilitro", "millilitri", "milliliter", "milliliters", "cc", "cl", "centilitro", "centilitri")
        add("L", "l", "lt", "litro", "litri", "liter", "liters", "litre", "litres")
        add(QB, "q.b.", "q.b", "qb", "quanto basta", "as needed", "to taste")
        add("cucchiaio", "cucchiaio", "cucchiai", "tbsp", "tablespoon", "tablespoons")
        add("cucchiaino", "cucchiaino", "cucchiaini", "tsp", "teaspoon", "teaspoons")
        add("pizzico", "pizzico", "pizzichi", "pinch", "pinches")
        add("spicchio", "spicchio", "spicchi", "clove", "cloves")
        add("fetta", "fetta", "fette", "slice", "slices")
        add("foglia", "foglia", "foglie", "leaf", "leaves")
        add("rametto", "rametto", "rametti", "sprig", "sprigs")
        add("confezione", "confezione", "confezioni", "package", "packages", "pack", "packs")
        add("barattolo", "barattolo", "barattoli", "jar", "jars", "can", "cans")
        add("bustina", "bustina", "bustine", "sachet", "sachets", "packet", "packets")
        add("vasetto", "vasetto", "vasetti", "tub", "tubs")
        add("tazza", "tazza", "tazze", "cup", "cups")
        add("bicchiere", "bicchiere", "bicchieri", "glass", "glasses")
        add("mazzo", "mazzo", "mazzi", "bunch", "bunches")
        add("costa", "costa", "coste", "stalk", "stalks")
        add("gambo", "gambo", "gambi", "stem", "stems")
    }

    /** Ordered longest-first so "cucchiaino" wins over "cucchiai", etc. */
    internal val prefixAliases: List<Pair<String, String>> = aliases.entries
        .sortedByDescending { it.key.length }
        .map { it.key to it.value }

    private val countUnits = setOf(
        PIECE, "pizzico", "spicchio", "fetta", "foglia", "rametto",
        "confezione", "barattolo", "bustina", "vasetto", "mazzo", "costa", "gambo", QB
    )

    fun canonical(raw: String): String {
        val clean = raw.trim().lowercase(Locale.ROOT)
        if (clean.isBlank()) return PIECE
        return aliases[clean] ?: clean
    }

    fun options(current: String): List<String> {
        val canonical = canonical(current)
        return if (canonical in common) common else common + canonical
    }

    fun isPiece(raw: String): Boolean = canonical(raw) == PIECE

    fun isCountUnit(raw: String): Boolean = canonical(raw) in countUnits

    fun isMeasurement(raw: String): Boolean =
        canonical(raw) in setOf("g", "kg", "ml", "L")

    /**
     * Pantry items store "number of packages × size of one package".
     * A shopping item such as 600 g becomes 1 package of 600 g, not 600 × 1 g.
     */
    fun pantryPackaging(quantity: Double, packageSize: Double, unit: String): Pair<Double, Double> {
        val canonical = canonical(unit)
        return if (
            canonical != PIECE &&
            canonical != QB &&
            packageSize == 1.0 &&
            quantity != 1.0
        ) {
            1.0 to quantity
        } else {
            quantity to packageSize
        }
    }

    /** Converts cl/etti/hg to ml/g and returns the canonical unit. */
    fun convert(quantity: Double, rawUnit: String): Pair<Double, String> {
        val clean = rawUnit.trim().lowercase(Locale.ROOT)
        return when (clean) {
            "cl", "centilitro", "centilitri" -> quantity * 10.0 to "ml"
            "etto", "etti", "hg", "ettogrammo", "ettogrammi" -> quantity * 100.0 to "g"
            "oz", "ounce", "ounces" -> quantity * 28.3495 to "g"
            "lb", "lbs", "pound", "pounds" -> quantity * 453.592 to "g"
            else -> quantity to canonical(rawUnit)
        }
    }

    internal data class PrefixMatch(
        val canonical: String,
        val rawAlias: String,
        val rest: String
    )

    /** Matches a unit at the beginning of [text], respecting word boundaries. */
    internal fun matchPrefix(text: String): PrefixMatch? {
        val lower = text.lowercase(Locale.ROOT)
        for ((alias, canonical) in prefixAliases) {
            if (!lower.startsWith(alias)) continue
            if (lower.length > alias.length && lower[alias.length].isLetterOrDigit()) continue
            val rest = text.substring(alias.length).trimStart()
            return PrefixMatch(canonical, alias, rest)
        }
        return null
    }
}
