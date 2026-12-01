package com.carlese.dispensa.app.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.carlese.dispensa.app.data.model.ExpirationStatus
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.StorageSpace
import com.google.firebase.Firebase
import com.carlese.dispensa.app.util.DateUtils
import com.carlese.dispensa.app.util.IngredientMatcher
import com.google.firebase.auth.auth
import java.security.MessageDigest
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
    private val context: Context? = null
) {

    private val androidPackage: String? = context?.packageName

    private val androidCertSha1: String? by lazy {
        val ctx = context ?: return@lazy null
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
     * The Gemini key belongs to the Dispensa Firebase project and is stored in
     * Firestore under config/gemini. Only authenticated non-anonymous users can
     * read it; local guest mode has no Firebase user and never gets a key.
     */
    private suspend fun resolveProjectKey(): String? {
        val user = Firebase.auth.currentUser
        if (user == null || user.isAnonymous) return null
        if (cachedApiKeyUid == user.uid) {
            cachedApiKey?.let { return it }
        }
        val localCache = context?.getSharedPreferences("dispensa_gemini_cache", Context.MODE_PRIVATE)
        localCache?.getString("key_${user.uid}", null)
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        val key = try {
            withTimeout(12_000L) { GeminiKeyStore.load(user.uid) }
                ?.takeIf { it.isNotBlank() }
        } catch (e: TimeoutCancellationException) {
            null
        }
        if (key != null) {
            localCache?.edit()?.putString("key_${user.uid}", key)?.apply()
        }
        cachedApiKeyUid = user.uid
        cachedApiKey = key
        return key
    }

    private suspend fun callGeminiApi(
        apiKey: String,
        prompt: String,
        recipeCount: Int = 3
    ): String = withContext(Dispatchers.IO) {
        // 3.8 Flash can stay queued for minutes; 3.5 Flash and 3.1 Flash-Lite
        // answer the same structured request in seconds on the free tier.
        val models = listOf("gemini-3.5-flash", "gemini-3.1-flash-lite")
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
                                "Sei uno chef italiano creativo e attento allo spreco alimentare. " +
                                    "Proponi ricette pratiche, gustose e realistiche usando prioritariamente " +
                                    "gli ingredienti presenti in casa, dando massima priorità ai prodotti in scadenza."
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
                        put("responseSchema", geminiResponseSchema(recipeCount))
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
                    lastError = "Il modello Gemini non ha restituito risultati."
                    continue
                }
                val apiMessage = runCatching {
                    JSONObject(responseText)
                        .optJSONObject("error")
                        ?.optString("message")
                }.getOrNull()
                if (response.code == 404) {
                    lastError = apiMessage ?: "Modello Gemini non disponibile."
                    continue
                }
                if (response.code == 429 || response.code == 503) {
                    lastError = apiMessage ?: "Gemini è molto richiesto in questo momento."
                    continue
                }
                val friendly = when (response.code) {
                    400, 403 -> "Chef AI non è autorizzato. Accedi con Google e riprova."
                    else -> apiMessage ?: "Errore Gemini (${response.code})."
                }
                throw IllegalStateException(friendly)
            }
        }
        throw IllegalStateException(lastError ?: "Gemini non è disponibile al momento.")
    }

    private fun geminiResponseSchema(recipeCount: Int = 3): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put(
                    "recipes",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("description", "Lista di $recipeCount ricette personalizzate in italiano")
                        put(
                            "items",
                            JSONObject().apply {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    JSONObject().apply {
                                        put("title", schemaField("STRING", "Titolo della ricetta in italiano"))
                                        put("description", schemaField("STRING", "Breve descrizione invitante"))
                                        put("prepTimeMinutes", schemaField("INTEGER", "Tempo totale in minuti"))
                                        put("servings", schemaField("INTEGER", "Numero di porzioni"))
                                        put(
                                            "difficulty",
                                            JSONObject().apply {
                                                put("type", "STRING")
                                                put("enum", JSONArray(listOf("Facile", "Media", "Elaborata")))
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
                IllegalStateException("Aggiungi prima qualche prodotto in Dispensa per generare ricette.")
            )
        }
        return try {
            val todayEpoch = DateUtils.todayEpochDay()
            val spaceMap = spaces.associateBy { it.id }

            val expiringLines = mutableListOf<String>()
            val regularLines = mutableListOf<String>()

            for (item in items) {
                val spaceName = spaceMap[item.spaceId]?.name ?: "Casa"
                val qtyStr = if (item.quantity % 1.0 == 0.0) {
                    item.quantity.toInt().toString()
                } else {
                    String.format("%.1f", item.quantity)
                }
                val status = expirationStatusFor(item.expirationEpochDay, todayEpoch)
                val line = "- ${item.name} ($qtyStr ${item.unit}, in $spaceName)"
                when (status) {
                    ExpirationStatus.EXPIRING_SOON -> {
                        val daysLeft = item.expirationEpochDay - todayEpoch
                        expiringLines.add("$line [SCADE TRA $daysLeft GIORNI!]")
                    }
                    ExpirationStatus.FRESH, ExpirationStatus.NO_DATE -> regularLines.add(line)
                    ExpirationStatus.EXPIRED -> Unit // Do not suggest already expired items
                }
            }

            if (expiringLines.isEmpty() && regularLines.isEmpty()) {
                return Result.failure(
                    IllegalStateException("Tutti i prodotti presenti risultano scaduti. Aggiorna la dispensa.")
                )
            }

            val safeCount = recipeCount.coerceIn(1, 5)
            val prompt = buildString {
                appendLine("Genera esattamente $safeCount ricette in italiano basate sull'inventario di casa.")
                appendLine("Categoria pasto richiesta: $mealFilter.")
                if (antiWasteOnly) {
                    appendLine("PRIORITÀ MASSIMA ANTI-SPRECO: usa il più possibile i prodotti in scadenza e riduci al minimo gli ingredienti mancanti.")
                }
                if (customPreference.isNotBlank()) {
                    appendLine("Preferenza o nota dell'utente: ${customPreference.trim()}")
                }
                if (excludeTitles.isNotEmpty()) {
                    appendLine("\nNON riproporre queste ricette già presenti: ${excludeTitles.distinct().joinToString(", ")}.")
                    appendLine("La nuova ricetta deve essere chiaramente diversa per piatto e ingredienti principali.")
                }
                if (expiringLines.isNotEmpty()) {
                    appendLine("\nPRODOTTI IN SCADENZA (usa per primi!):")
                    expiringLines.forEach { appendLine(it) }
                }
                if (regularLines.isNotEmpty()) {
                    appendLine("\nALTRI PRODOTTI DISPONIBILI IN CASA:")
                    regularLines.forEach { appendLine(it) }
                }
                appendLine("\nSpecifica chiaramente in availableIngredients ciò che è in casa e in missingIngredients solo gli eventuali ingredienti extra da acquistare (es. 'Basilico fresco').")
            }

            val apiKey = resolveProjectKey()
            if (apiKey.isNullOrBlank()) {
                return Result.failure(
                    IllegalStateException(
                        "Aggiungi la tua chiave Gemini gratuita in Opzioni → Chef AI. Ogni account Google usa la propria chiave."
                    )
                )
            }

            val jsonText = withTimeout(90_000L) {
                callGeminiApi(apiKey, prompt, safeCount)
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
                            title = obj.optString("title", "Ricetta #${i + 1}"),
                            description = obj.optString("description", ""),
                            prepTimeMinutes = obj.optInt("prepTimeMinutes", 20).coerceIn(1, 600),
                            servings = obj.optInt("servings", 2).coerceIn(1, 30),
                            difficulty = obj.optString("difficulty", "Facile"),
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
                Result.failure(IllegalStateException("Nessuna ricetta generata. Riprova."))
            } else {
                Result.success(parsed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Recipe generation timed out", e)
            Result.failure(IllegalStateException("La generazione delle ricette ha impiegato troppo tempo. Riprova."))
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
