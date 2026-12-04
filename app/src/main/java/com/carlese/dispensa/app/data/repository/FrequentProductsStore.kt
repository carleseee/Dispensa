package com.carlese.dispensa.app.data.repository

import android.content.Context
import com.carlese.dispensa.app.util.IngredientLineParser
import com.carlese.dispensa.app.util.Units
import org.json.JSONObject

/**
 * Small local frequency index used by the shopping quick-add dialog: the most
 * frequently added products are offered as one-tap suggestions.
 */
object FrequentProductsStore {
    private const val PREFS = "dispensa_frequent_products"
    private const val KEY = "entries_json"

    data class FrequentProduct(
        val name: String,
        val quantity: Double,
        val unit: String,
        val packageSize: Double,
        val count: Int
    )

    fun record(context: Context?, name: String, quantity: Double, unit: String, packageSize: Double) {
        val appContext = context?.applicationContext ?: return
        val clean = IngredientLineParser.capitalizeName(name).take(80)
        if (clean.isBlank()) return
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY, "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        val key = clean.lowercase()
        val entry = root.optJSONObject(key) ?: JSONObject()
        entry.put("name", clean)
        entry.put("count", entry.optInt("count", 0) + 1)
        entry.put("quantity", quantity.coerceIn(0.1, 10000.0))
        entry.put("unit", Units.canonical(unit))
        entry.put("packageSize", packageSize.coerceIn(0.1, 10000.0))
        root.put(key, entry)
        prefs.edit().putString(KEY, root.toString()).apply()
    }

    fun top(context: Context, limit: Int = 5): List<FrequentProduct> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY, "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        val items = mutableListOf<FrequentProduct>()
        for (key in root.keys()) {
            val entry = root.optJSONObject(key) ?: continue
            val name = entry.optString("name").takeIf { it.isNotBlank() } ?: continue
            items += FrequentProduct(
                name = name,
                quantity = entry.optDouble("quantity", 1.0),
                unit = Units.canonical(entry.optString("unit", "pz")),
                packageSize = entry.optDouble("packageSize", 1.0),
                count = entry.optInt("count", 1)
            )
        }
        return items.sortedByDescending { it.count }.take(limit)
    }

    fun remove(context: Context?, name: String) {
        val appContext = context?.applicationContext ?: return
        val clean = IngredientLineParser.capitalizeName(name).take(80)
        if (clean.isBlank()) return
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY, "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        root.remove(clean.lowercase())
        prefs.edit().putString(KEY, root.toString()).apply()
    }
}
