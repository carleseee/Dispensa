package com.carlese.dispensa.app.util

import com.carlese.dispensa.app.data.model.ExpirationStatus
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import java.text.Normalizer
import java.util.Locale

/**
 * Matches recipe ingredient names with pantry product names.
 *
 * Matching is intentionally word-based: "sale" matches "Sale fino" but not
 * "Salmone". Quantities and units are ignored for availability; only presence
 * in the pantry matters.
 */
object IngredientMatcher {
    private val accents = Regex("\\p{Mn}+")
    private val nonAlphanumeric = Regex("[^a-z0-9 ]")
    private val whitespace = Regex("\\s+")

    private val neutralQualifiers = setOf(
        "di", "d", "del", "dello", "della", "dei", "degli", "delle", "of", "de", "du",
        "il", "lo", "la", "i", "gli", "le", "l", "un", "uno", "una",
        "fino", "fina", "grosso", "grossa", "grossi", "grosse",
        "00", "0", "tipo", "integrale", "integrali", "reggiano", "romano", "romana",
        "in", "polvere", "macinato", "macinata", "macinati",
        "macinate", "tritato", "tritata", "tritati", "tritate", "grattugiato",
        "grattugiata", "grattugiati", "grattugiate", "fresco", "fresca", "freschi",
        "fresche", "secco", "secca", "secchi", "secche", "fette", "fetta", "fettine",
        "fettina", "cubetti", "cubetto", "a", "al", "alla", "allo", "ai", "alle",
        "agli", "grande", "grandi", "piccolo", "piccola", "piccoli", "piccole",
        "maturo", "matura", "maturi", "mature", "medio", "media", "medi", "medie",
        "semolato", "semolata", "marino", "marina", "iodato", "iodata", "raffinato",
        "raffinata", "intero", "intera", "interi", "intere", "disossato", "disossata",
        "tagliato", "tagliata", "lungo", "lunga", "lunghi", "lunghe",
        "vaccino", "vaccina", "vaccini", "vaccine",
        "large", "small", "medium", "at", "room", "temperature", "chopped", "diced",
        "minced", "grated", "shredded", "sliced", "fresh", "frozen", "canned",
        "drained", "rinsed", "optional", "table", "sea", "ground", "plain",
        "all", "purpose", "unbleached", "virgin", "extra", "cooking", "kosher",
        "flaked", "slivered", "toasted", "roughly", "chopped", "softened", "freshly"
    )

    private val phraseAliases = listOf(
        "olio extravergine di oliva" to "olio",
        "olio extravergine d oliva" to "olio",
        "olio extra vergine di oliva" to "olio",
        "olio extra vergine d oliva" to "olio",
        "olio di oliva" to "olio",
        "olio evo" to "olio",
        "extra virgin olive oil" to "olio",
        "olive oil" to "olio",
        "all purpose flour" to "farina",
        "plain flour" to "farina",
        "granulated sugar" to "zucchero",
        "table salt" to "sale",
        "sea salt" to "sale",
        "cooking salt" to "sale",
        "kosher salt" to "sale",
        "sale da cucina" to "sale",
        "sale cucina" to "sale",
        "black pepper" to "pepe nero",
        "passata di pomodoro" to "pomodoro",
        "pomodori pelati" to "pomodoro",
        "pomodoro pelato" to "pomodoro",
        "pelati" to "pomodoro",
        "petti di pollo" to "pollo",
        "petto di pollo" to "pollo",
        "fette di pane" to "pane",
        "fettine di vitello" to "vitello",
        "uova" to "uovo",
        "tuorli" to "tuorlo",
        "albumi" to "albume"
    )

    private val singularAliases = mapOf(
        "uova" to "uovo",
        "arance" to "arancia",
        "noci" to "noce",
        "mele" to "mela",
        "pere" to "pera",
        "banane" to "banana",
        "fragole" to "fragola",
        "ciliegie" to "ciliegia",
        "pesche" to "pesca",
        "albicocche" to "albicocca",
        "patate" to "patata",
        "carote" to "carota",
        "cipolle" to "cipolla",
        "zucchine" to "zucchina",
        "melanzane" to "melanzana",
        "barbabietole" to "barbabietola",
        "rape" to "rapa",
        "coste" to "costa",
        "gambi" to "gambo",
        "funghi" to "fungo",
        "fagioli" to "fagiolo",
        "gamberi" to "gambero",
        "limoni" to "limone",
        "pomodori" to "pomodoro",
        "peperoni" to "peperone",
        "finocchi" to "finocchio",
        "carciofi" to "carciofo",
        "broccoli" to "broccolo",
        "spinaci" to "spinacio",
        "piselli" to "pisello",
        "ceci" to "cece",
        "lenticchie" to "lenticchia",
        "fagiolini" to "fagiolino",
        "olive" to "oliva",
        "capperi" to "cappero",
        "acciughe" to "acciuga",
        "alici" to "alice",
        "sarde" to "sarda",
        "vongole" to "vongola",
        "cozze" to "cozza",
        "calamari" to "calamaro",
        "seppie" to "seppia",
        "polpi" to "polpo",
        "salumi" to "salume",
        "salami" to "salame",
        "carni" to "carne",
        "pesci" to "pesce",
        "formaggi" to "formaggio",
        "latticini" to "latticino",
        "dolci" to "dolce",
        "biscotti" to "biscotto",
        "biscottate" to "biscottata",
        "fette biscottate" to "fetta biscottata",
        "fette" to "fetta",
        "mandorle" to "mandorla",
        "pistacchi" to "pistacchio",
        "nocciole" to "nocciola",
        "anacardi" to "anacardo",
        "arachidi" to "arachide",
        "mirtilli" to "mirtillo"
    )

    private val englishAliases = mapOf(
        "egg" to "uovo", "eggs" to "uovo",
        "tomato" to "pomodoro", "tomatoes" to "pomodoro",
        "onion" to "cipolla", "onions" to "cipolla",
        "garlic" to "aglio", "garlics" to "aglio",
        "potato" to "patata", "potatoes" to "patata",
        "carrot" to "carota", "carrots" to "carota",
        "milk" to "latte", "butter" to "burro", "flour" to "farina",
        "sugar" to "zucchero", "salt" to "sale", "pepper" to "pepe",
        "oil" to "olio", "water" to "acqua", "wine" to "vino",
        "vinegar" to "aceto", "rice" to "riso", "pasta" to "pasta",
        "cheese" to "formaggio", "parmesan" to "parmigiano",
        "chicken" to "pollo", "beef" to "manzo", "pork" to "maiale",
        "fish" to "pesce", "salmon" to "salmone", "tuna" to "tonno",
        "shrimp" to "gambero", "prawn" to "gambero",
        "cream" to "panna", "yogurt" to "yogurt", "honey" to "miele",
        "chocolate" to "cioccolato", "lemon" to "limone",
        "orange" to "arancia", "apple" to "mela", "banana" to "banana",
        "strawberry" to "fragola", "mushroom" to "fungo",
        "spinach" to "spinacio", "bean" to "fagiolo", "chickpea" to "cece",
        "lentil" to "lenticchia", "bread" to "pane", "ham" to "prosciutto",
        "almond" to "mandorla", "almonds" to "mandorla",
        "pistachio" to "pistacchio", "pistachios" to "pistacchio",
        "hazelnut" to "nocciola", "hazelnuts" to "nocciola",
        "cranberry" to "mirtillo", "cranberries" to "mirtillo",
        "cracker" to "cracker", "crackers" to "cracker"
    )

    fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(accents, "")
            .lowercase(Locale.ITALIAN)
            .replace(nonAlphanumeric, " ")
            .replace(whitespace, " ")
            .trim()

    /** Canonical comparison key: no quantities, units, neutral qualifiers or plurals. */
    fun canonicalName(value: String): String {
        if (value.isBlank()) return ""
        val parsed = IngredientLineParser.parse(value)
        var text = normalize(parsed.name)
        if (text.isBlank()) text = normalize(value)
        if (text.isBlank()) return ""
        phraseAliases.forEach { (from, to) ->
            text = text.replace(from, to)
        }
        val tokens = text.split(' ')
            .asSequence()
            .map { token -> englishAliases[token] ?: token }
            .map { token -> singularAliases[token] ?: singularize(token) }
            .filter { it.isNotBlank() && it !in neutralQualifiers }
            .toList()
        return tokens.joinToString(" ")
    }

    fun pantryNames(items: List<PantryItem>, today: Long = DateUtils.todayEpochDay()): List<String> {
        return items.asSequence()
            .filter { it.quantity > 0.0 }
            .filter { item ->
                item.expirationEpochDay < 0L ||
                    DateUtils.expirationStatus(item.expirationEpochDay, today) != ExpirationStatus.EXPIRED
            }
            .map { canonicalName(it.name) }
            .filter { it.isNotBlank() }
            .toList()
    }

    fun isAvailable(value: String, pantryNames: List<String>): Boolean {
        val candidate = canonicalName(value)
        if (candidate.isBlank()) return false
        val candidateTokens = candidate.split(' ').toSet()
        return pantryNames.any { pantry ->
            val pantryKey = canonicalName(pantry)
            if (pantryKey.isBlank()) return@any false
            pantryKey == candidate || pantryKey.split(' ').toSet() == candidateTokens
        }
    }

    /**
     * Merges repeated shopping ingredients using the same canonical name and
     * unit, so "300 g farina" + "100 g farina" becomes a single 400 g item.
     */
    fun mergeForShopping(ingredients: List<String>): List<ParsedIngredient> {
        val merged = linkedMapOf<String, ParsedIngredient>()
        for (line in ingredients) {
            val parsed = IngredientLineParser.parse(line)
            if (parsed.name.isBlank()) continue
            val keyName = canonicalName(parsed.name).ifBlank { normalize(parsed.name) }
            val key = "$keyName|${parsed.unit}"
            val current = merged[key]
            merged[key] = if (current == null) {
                parsed
            } else {
                val quantity = if (parsed.unit == Units.QB) {
                    current.quantity
                } else {
                    current.quantity + parsed.quantity
                }
                current.copy(quantity = quantity)
            }
        }
        return merged.values.toList()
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
            .distinct()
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
            .distinct()
        val (available, missing) = classify(allIngredients, pantry)
        return recipe.copy(
            availableIngredients = available,
            missingIngredients = missing
        )
    }

    private fun singularize(token: String): String {
        if (token.length <= 2) return token
        if (token.endsWith("ies") && token.length > 4) return token.dropLast(3) + "y"
        if (token.endsWith("oes")) return token.dropLast(2)
        if (token.endsWith("ses") || token.endsWith("ches") || token.endsWith("shes") ||
            token.endsWith("xes") || token.endsWith("zes")
        ) {
            return token.dropLast(2)
        }
        if (token.endsWith("s") && !token.endsWith("ss")) return token.dropLast(1)
        if (token.endsWith("i") && token.length > 3) return token.dropLast(1) + "o"
        return token
    }
}
