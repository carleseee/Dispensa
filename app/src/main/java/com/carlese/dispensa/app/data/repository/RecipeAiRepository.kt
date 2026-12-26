package com.carlese.dispensa.app.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.AppLanguage
import com.carlese.dispensa.app.data.AppearanceRepository
import com.carlese.dispensa.app.data.model.ExpirationStatus
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.data.recipeimport.RecipeTranslation
import com.google.firebase.Firebase
import com.carlese.dispensa.app.util.DateUtils
import com.carlese.dispensa.app.util.IngredientMatcher
import com.carlese.dispensa.app.util.localizedString
import com.google.firebase.auth.auth
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "RecipeAiRepository"

class RecipeAiRepository(
    private val context: Context
) {

    private val androidPackage: String? = context.packageName

    private val androidCertSha1: String? by lazy {
        val ctx = context
        runCatching {
            val pm = ctx.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo
                    ?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNATURES)
                    .signatures
            }
            val cert = signatures?.firstOrNull()?.toByteArray()
                ?: return@runCatching null
            MessageDigest.getInstance("SHA-1").digest(cert)
                .joinToString("") { byte -> "%02X".format(byte) }
        }.getOrNull()
    }

    @Volatile
    private var cachedApiKey: String? = null
    @Volatile
    private var cachedApiKeyUid: String? = null
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * Resolves the Gemini key stored for the signed-in user at
     * `users/{uid}/private/gemini`. Only that account can read it; local guest
     * mode has no Firebase user and never gets a key.
     */
    private suspend fun resolveProjectKey(): String? {
        val user = Firebase.auth.currentUser
        if (user == null || user.isAnonymous) return null
        if (cachedApiKeyUid == user.uid) {
            cachedApiKey?.let { return it }
        }
        val localCache = context.getSharedPreferences("dispensa_gemini_cache", Context.MODE_PRIVATE)
        localCache.getString("key_${user.uid}", null)
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        val key = try {
            withTimeout(12_000L) { GeminiKeyStore.load(user.uid) }
                ?.takeIf { it.isNotBlank() }
        } catch (e: TimeoutCancellationException) {
            null
        }
        if (key != null) {
            localCache.edit().putString("key_${user.uid}", key).apply()
        }
        cachedApiKeyUid = user.uid
        cachedApiKey = key
        return key
    }

    /**
     * Translates imported recipe fields, preserving ingredient/step counts and units.
     * Returns null when the user is offline, not signed in, or the AI response is unusable.
     */
    suspend fun translateImportedRecipe(
        title: String,
        description: String,
        ingredients: List<String>,
        steps: List<String>,
        targetLanguage: AppLanguage
    ): RecipeTranslation? {
        if (ingredients.isEmpty()) return null
        return try {
            val apiKey = resolveProjectKey() ?: return null
            val targetLanguageName = promptLanguageName(targetLanguage)
            val payload = JSONObject().apply {
                put("targetLanguage", targetLanguageName)
                put("title", title)
                put("description", description)
                put("ingredients", JSONArray(ingredients))
                put("steps", JSONArray(steps))
            }
            val raw = callGeminiTranslation(apiKey, payload, targetLanguageName) ?: return null
            val json = JSONObject(raw)
            val translatedTitle = json.optString("title").trim()
            val translatedDescription = json.optString("description").trim()
            val translatedIngredients = json.optJSONArray("ingredients")
                ?.let { array -> (0 until array.length()).map { array.optString(it) } }
                .orEmpty()
            val translatedSteps = json.optJSONArray("steps")
                ?.let { array -> (0 until array.length()).map { array.optString(it) } }
                .orEmpty()
            if (translatedTitle.isBlank()) return null
            if (translatedIngredients.size != ingredients.size) return null
            if (translatedSteps.size != steps.size) return null
            RecipeTranslation(
                title = translatedTitle,
                description = translatedDescription,
                ingredients = translatedIngredients,
                steps = translatedSteps
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Recipe translation failed: ${e.message}", e)
            null
        }
    }

    private suspend fun callGeminiTranslation(
        apiKey: String,
        payload: JSONObject,
        targetLanguageName: String
    ): String? = withContext(Dispatchers.IO) {
        val models = listOf("gemini-3.5-flash", "gemini-3.1-flash-lite")
        for (model in models) {
            val bodyJson = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put(
                                "text",
                                "You are a professional culinary translator. Translate the recipe " +
                                    "into $targetLanguageName. Keep exactly the same number and order " +
                                    "of ingredients and steps. Never add or remove ingredients. Keep " +
                                    "quantities, units, temperatures, times, brand names and proper " +
                                    "names unchanged. Return only JSON."
                            )
                        )
                    )
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", payload.toString()))
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.2)
                        put("responseMimeType", "application/json")
                        put("responseSchema", translationSchema())
                    }
                )
            }
            val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
            val requestBuilder = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$encodedKey")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            androidPackage?.let { requestBuilder.header("X-Android-Package", it) }
            androidCertSha1?.let { requestBuilder.header("X-Android-Cert", it) }
            val request = requestBuilder.build()
            httpClient.newCall(request).execute().use { response ->
                val responseText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    if (response.code == 404 || response.code == 429 || response.code == 503) continue
                    return@withContext null
                }
                val text = runCatching {
                    JSONObject(responseText)
                        .optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                }.getOrNull()
                if (!text.isNullOrBlank()) return@withContext text
            }
        }
        null
    }

    private fun translationSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put("title", schemaField("STRING", "Translated recipe title"))
                put("description", schemaField("STRING", "Translated short description"))
                put(
                    "ingredients",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("items", JSONObject().put("type", "STRING"))
                    }
                )
                put(
                    "steps",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("items", JSONObject().put("type", "STRING"))
                    }
                )
            }
        )
        put("required", JSONArray(listOf("title", "description", "ingredients", "steps")))
    }

    private fun appLanguage(): AppLanguage =
        AppearanceRepository.getInstance(context).settings.value.language

    private fun promptLanguageName(language: AppLanguage): String = when (language) {
        AppLanguage.IT -> "Italian"
        AppLanguage.EN -> "English"
        AppLanguage.FR -> "French"
        AppLanguage.DE -> "German"
        AppLanguage.ES -> "Spanish"
        AppLanguage.RU -> "Russian"
        AppLanguage.ZH -> "Simplified Chinese"
        AppLanguage.JA -> "Japanese"
        AppLanguage.PL -> "Polish"
    }

    private fun mealFilterPrompt(mealFilter: String): String = when (mealFilter.trim().uppercase(Locale.ROOT)) {
        "ALL", "TUTTO" -> "any meal"
        "BREAKFAST", "COLAZIONE" -> "breakfast"
        "LUNCH", "PRANZO" -> "lunch"
        "DINNER", "CENA" -> "dinner"
        "SNACK", "SPUNTINO" -> "snack"
        "DESSERT", "DOLCE" -> "dessert"
        else -> mealFilter.trim()
    }

    private fun difficultyOptions(language: AppLanguage): List<String> = when (language) {
        AppLanguage.IT -> listOf("Facile", "Media", "Elaborata")
        AppLanguage.EN -> listOf("Easy", "Medium", "Hard")
        AppLanguage.FR -> listOf("Facile", "Moyen", "Difficile")
        AppLanguage.DE -> listOf("Einfach", "Mittel", "Schwer")
        AppLanguage.ES -> listOf("Fácil", "Medio", "Difícil")
        AppLanguage.RU -> listOf("Легко", "Средне", "Сложно")
        AppLanguage.ZH -> listOf("简单", "中等", "困难")
        AppLanguage.JA -> listOf("簡単", "普通", "難しい")
        AppLanguage.PL -> listOf("Łatwe", "Średnie", "Trudne")
    }

    private suspend fun callGeminiApi(
        apiKey: String,
        prompt: String,
        recipeCount: Int = 3,
        language: AppLanguage = AppLanguage.IT
    ): String = withContext(Dispatchers.IO) {
        // 3.8 Flash can stay queued for minutes; 3.5 Flash and 3.1 Flash-Lite
        // answer the same structured request in seconds on the free tier.
        val models = listOf("gemini-3.5-flash", "gemini-3.1-flash-lite")
        val languageName = promptLanguageName(language)
        var lastError: String? = null
        for (model in models) {
            val bodyJson = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put(
                                "text",
                                "You are a creative chef focused on reducing food waste. " +
                                    "Suggest practical, tasty and realistic recipes using mainly " +
                                    "the ingredients available at home, prioritizing products that " +
                                    "are about to expire. Write every recipe field (title, description, " +
                                    "ingredient names, steps and difficulty) in $languageName."
                            )
                        )
                    )
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", prompt))
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.7)
                        put("responseMimeType", "application/json")
                        put("responseSchema", geminiResponseSchema(recipeCount, language))
                    }
                )
            }
            val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
            val requestBuilder = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$encodedKey")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            androidPackage?.let { requestBuilder.header("X-Android-Package", it) }
            androidCertSha1?.let { requestBuilder.header("X-Android-Cert", it) }
            val request = requestBuilder.build()
            httpClient.newCall(request).execute().use { response ->
                val responseText = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val root = JSONObject(responseText)
                    val text = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                    if (!text.isNullOrBlank()) return@withContext text
                    lastError = context.localizedString(R.string.ai_error_empty_response)
                    continue
                }
                val apiMessage = runCatching {
                    JSONObject(responseText)
                        .optJSONObject("error")
                        ?.optString("message")
                }.getOrNull()
                if (response.code == 404) {
                    lastError = apiMessage ?: context.localizedString(R.string.ai_error_model_unavailable)
                    continue
                }
                if (response.code == 429 || response.code == 503) {
                    lastError = apiMessage ?: context.localizedString(R.string.ai_error_overloaded)
                    continue
                }
                val friendly = when (response.code) {
                    400, 403 -> context.localizedString(R.string.ai_error_unauthorized)
                    else -> apiMessage ?: context.localizedString(R.string.ai_error_gemini_code, response.code)
                }
                throw IllegalStateException(friendly)
            }
        }
        throw IllegalStateException(lastError ?: context.localizedString(R.string.ai_error_unavailable))
    }

    private fun geminiResponseSchema(
        recipeCount: Int = 3,
        language: AppLanguage = AppLanguage.IT
    ): JSONObject {
        val languageName = promptLanguageName(language)
        val difficulties = difficultyOptions(language)
        return JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put(
                    "recipes",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("description", "List of $recipeCount personalized recipes in $languageName")
                        put(
                            "items",
                            JSONObject().apply {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    JSONObject().apply {
                                        put("title", schemaField("STRING", "Recipe title in $languageName"))
                                        put("description", schemaField("STRING", "Short inviting description in $languageName"))
                                        put("prepTimeMinutes", schemaField("INTEGER", "Total time in minutes"))
                                        put("servings", schemaField("INTEGER", "Number of servings"))
                                        put(
                                            "difficulty",
                                            JSONObject().apply {
                                                put("type", "STRING")
                                                put("enum", JSONArray(difficulties))
                                            }
                                        )
                                        put(
                                            "availableIngredients",
                                            JSONObject().apply {
                                                put("type", "ARRAY")
                                                put("items", JSONObject().put("type", "STRING"))
                                            }
                                        )
                                        put(
                                            "missingIngredients",
                                            JSONObject().apply {
                                                put("type", "ARRAY")
                                                put("items", JSONObject().put("type", "STRING"))
                                            }
                                        )
                                        put(
                                            "steps",
                                            JSONObject().apply {
                                                put("type", "ARRAY")
                                                put("items", JSONObject().put("type", "STRING"))
                                            }
                                        )
                                    }
                                )
                                put(
                                    "required",
                                    JSONArray(
                                        listOf(
                                            "title", "description", "prepTimeMinutes", "servings",
                                            "difficulty", "availableIngredients", "missingIngredients", "steps"
                                        )
                                    )
                                )
                            }
                        )
                    }
                )
            }
        )
        put("required", JSONArray(listOf("recipes")))
        }
    }

    private fun schemaField(type: String, description: String) = JSONObject().apply {
        put("type", type)
        put("description", description)
    }

    suspend fun generateRecipesFromPantry(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        mealFilter: String,
        antiWasteOnly: Boolean,
        customPreference: String,
        recipeCount: Int = 3,
        excludeTitles: List<String> = emptyList()
    ): Result<List<GeneratedRecipeSuggestion>> {
        if (items.isEmpty()) {
            return Result.failure(
                IllegalStateException(context.localizedString(R.string.ai_error_no_products))
            )
        }
        return try {
            val todayEpoch = DateUtils.todayEpochDay()
            val spaceMap = spaces.associateBy { it.id }
            val language = appLanguage()
            val languageName = promptLanguageName(language)

            val expiringLines = mutableListOf<String>()
            val regularLines = mutableListOf<String>()

            for (item in items) {
                val spaceName = spaceMap[item.spaceId]?.name ?: "Home"
                val qtyStr = if (item.quantity % 1.0 == 0.0) {
                    item.quantity.toInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", item.quantity)
                }
                val status = expirationStatusFor(item.expirationEpochDay, todayEpoch)
                val line = "- ${item.name} ($qtyStr ${item.unit}, in $spaceName)"
                when (status) {
                    ExpirationStatus.EXPIRING_SOON -> {
                        val daysLeft = item.expirationEpochDay - todayEpoch
                        expiringLines.add("$line [EXPIRES IN $daysLeft DAYS!]")
                    }
                    ExpirationStatus.FRESH, ExpirationStatus.NO_DATE -> regularLines.add(line)
                    ExpirationStatus.EXPIRED -> Unit // Do not suggest already expired items
                }
            }

            if (expiringLines.isEmpty() && regularLines.isEmpty()) {
                return Result.failure(
                    IllegalStateException(context.localizedString(R.string.ai_error_all_expired))
                )
            }

            val safeCount = recipeCount.coerceIn(1, 5)
            val prompt = buildString {
                appendLine("Generate exactly $safeCount recipes based on the home inventory.")
                appendLine("Write all recipe content (title, description, ingredients, steps, difficulty) in $languageName.")
                appendLine("Requested meal category: ${mealFilterPrompt(mealFilter)}.")
                if (antiWasteOnly) {
                    appendLine("MAXIMUM ANTI-WASTE PRIORITY: use as many expiring products as possible and keep missing ingredients to a minimum.")
                }
                if (customPreference.isNotBlank()) {
                    appendLine("User preference or note: ${customPreference.trim()}")
                }
                if (excludeTitles.isNotEmpty()) {
                    appendLine("\nDo NOT suggest these existing recipes again: ${excludeTitles.distinct().joinToString(", ")}.")
                    appendLine("The new recipe must be clearly different in dish and main ingredients.")
                }
                if (expiringLines.isNotEmpty()) {
                    appendLine("\nEXPIRING PRODUCTS (use first!):")
                    expiringLines.forEach { appendLine(it) }
                }
                if (regularLines.isNotEmpty()) {
                    appendLine("\nOTHER PRODUCTS AVAILABLE AT HOME:")
                    regularLines.forEach { appendLine(it) }
                }
                appendLine("\nClearly list what is already at home in availableIngredients and only the extra ingredients to buy in missingIngredients.")
            }

            val apiKey = resolveProjectKey()
            if (apiKey.isNullOrBlank()) {
                return Result.failure(
                    IllegalStateException(
                        context.localizedString(R.string.ai_error_missing_key)
                    )
                )
            }

            val jsonText = withTimeout(90_000L) {
                callGeminiApi(apiKey, prompt, safeCount, language)
            }

            val root = JSONObject(jsonText)
            val array = root.getJSONArray("recipes")
            val parsedRaw = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val availArr = obj.optJSONArray("availableIngredients")
                    val missArr = obj.optJSONArray("missingIngredients")
                    val stepsArr = obj.optJSONArray("steps")
                    add(
                        GeneratedRecipeSuggestion(
                            title = obj.optString("title", context.localizedString(R.string.ai_recipe_fallback_title, i + 1)),
                            description = obj.optString("description", ""),
                            prepTimeMinutes = obj.optInt("prepTimeMinutes", 20).coerceIn(1, 600),
                            servings = obj.optInt("servings", 2).coerceIn(1, 30),
                            difficulty = obj.optString("difficulty", difficultyOptions(language).first()),
                            availableIngredients = buildList {
                                if (availArr != null) {
                                    for (j in 0 until availArr.length()) {
                                        add(availArr.getString(j))
                                    }
                                }
                            },
                            missingIngredients = buildList {
                                if (missArr != null) {
                                    for (j in 0 until missArr.length()) {
                                        add(missArr.getString(j))
                                    }
                                }
                            },
                            steps = buildList {
                                if (stepsArr != null) {
                                    for (j in 0 until stepsArr.length()) {
                                        add(stepsArr.getString(j))
                                    }
                                }
                            }
                        )
                    )
                }
            }

            val parsed = parsedRaw.map { IngredientMatcher.correctRecipe(it, items) }

            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException(context.localizedString(R.string.ai_error_no_recipes)))
            } else {
                Result.success(parsed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Recipe generation timed out", e)
            Result.failure(IllegalStateException(context.localizedString(R.string.ai_error_timeout)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI recipe generation failed", e)
            Result.failure(e)
        }
    }
}

fun expirationStatusFor(epochDay: Long, todayEpoch: Long = DateUtils.todayEpochDay()): ExpirationStatus {
    return DateUtils.expirationStatus(epochDay, todayEpoch)
}
