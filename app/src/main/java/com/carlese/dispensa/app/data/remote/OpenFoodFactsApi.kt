package com.carlese.dispensa.app.data.remote

import android.util.Log
import com.carlese.dispensa.app.util.ProductNameShortener
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

@JsonClass(generateAdapter = true)
data class OpenFoodFactsResponse(
    val status: Int = 0,
    val code: String? = null,
    val product: OpenFoodFactsProduct? = null
)

@JsonClass(generateAdapter = true)
data class OpenFoodFactsProduct(
    @Json(name = "product_name_it") val productNameIt: String? = null,
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "product_name_en") val productNameEn: String? = null,
    @Json(name = "product_name_fr") val productNameFr: String? = null,
    @Json(name = "product_name_nl") val productNameNl: String? = null,
    @Json(name = "product_name_de") val productNameDe: String? = null,
    @Json(name = "product_name_es") val productNameEs: String? = null,
    @Json(name = "generic_name") val genericName: String? = null,
    val brands: String? = null,
    val quantity: String? = null,
    @Json(name = "categories_tags") val categoriesTags: List<String>? = null,
    @Json(name = "image_front_small_url") val imageFrontSmallUrl: String? = null
)

interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProduct(
        @Path("barcode") barcode: String,
        @Header("User-Agent") userAgent: String = "DispensaAndroidApp/1.0"
    ): OpenFoodFactsResponse
}

data class ScannedProductLookup(
    val barcode: String,
    val found: Boolean,
    val name: String = "",
    val brand: String = "",
    val quantity: Double = 1.0,
    val unit: String = "pz",
    val category: String = "Dispensa",
    val suggestedSpaceIconKey: String = "pantry",
    val imageUrl: String? = null
)

object OpenFoodFactsClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val api: OpenFoodFactsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenFoodFactsApi::class.java)
    }

    private val upcClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun lookupBarcode(barcode: String): ScannedProductLookup {
        val cleanBarcode = barcode.trim().filter { it.isDigit() }
        if (cleanBarcode.isEmpty()) return ScannedProductLookup(barcode = "", found = false)

        // Try the barcode as scanned plus EAN-13/UPC-A normalization variants.
        for (variant in barcodeVariants(cleanBarcode)) {
            try {
                val response = api.getProduct(variant)
                val product = response.product
                if (response.status == 1 && product != null) {
                    val rawName = listOf(
                        product.productNameIt,
                        product.productName,
                        product.productNameEn,
                        product.productNameFr,
                        product.productNameNl,
                        product.productNameDe,
                        product.productNameEs,
                        product.genericName
                    ).firstOrNull { !it.isNullOrBlank() }
                        ?.let { prettifyProductName(it) }
                        .orEmpty()
                    if (rawName.isNotBlank()) {
                        val brand = product.brands?.split(",")?.firstOrNull()?.trim().orEmpty()
                        val (parsedQty, parsedUnit) = parseQuantity(product.quantity)
                        val (category, spaceKey) = inferCategoryAndSpace(
                            product.categoriesTags.orEmpty(),
                            rawName
                        )
                        return ScannedProductLookup(
                            barcode = cleanBarcode,
                            found = true,
                            name = ProductNameShortener.shorten(rawName, maxLength = 40),
                            brand = brand.take(60),
                            quantity = parsedQty,
                            unit = parsedUnit,
                            category = category,
                            suggestedSpaceIconKey = spaceKey,
                            imageUrl = product.imageFrontSmallUrl?.take(500)
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("OpenFoodFacts", "Lookup failed for barcode $variant: ${e.message}")
            }
        }

        // Fallback for products not covered by Open Food Facts (including several
        // Italian supermarket private labels).
        lookupUpcItemDb(cleanBarcode)?.let { return it }
        return ScannedProductLookup(barcode = cleanBarcode, found = false)
    }

    private fun barcodeVariants(barcode: String): List<String> = buildList {
        add(barcode)
        if (barcode.length in 8..12) add(barcode.padStart(13, '0'))
        if (barcode.length == 13 && barcode.startsWith("0")) add(barcode.drop(1))
        if (barcode.length > 13) add(barcode.takeLast(13))
    }.distinct()

    /**
     * OFF often stores names in the contributor's language (e.g. "frezzh peppermint"
     * in product_name_fr only) and in all lowercase. Capitalize full-lowercase names
     * so the prefilled product name looks presentable.
     */
    private fun prettifyProductName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return trimmed
        if (trimmed != trimmed.lowercase()) return trimmed
        return trimmed.split(' ').joinToString(" ") { word ->
            word.replaceFirstChar { ch -> ch.titlecaseChar() }
        }
    }

    private suspend fun lookupUpcItemDb(barcode: String): ScannedProductLookup? =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("https://api.upcitemdb.com/prod/trial/lookup?upc=$barcode")
                    .header("Accept", "application/json")
                    .header("User-Agent", "DispensaAndroidApp/1.0")
                    .build()
                upcClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string().orEmpty()
                    val item = JSONObject(body)
                        .optJSONArray("items")
                        ?.optJSONObject(0)
                        ?: return@withContext null
                    val title = item.optString("title").trim()
                    if (title.isBlank()) return@withContext null
                    val brand = item.optString("brand").trim()
                    val rawCategory = item.optString("category")
                    val image = item.optJSONArray("images")
                        ?.optString(0)
                        ?.takeIf { it.isNotBlank() }
                    val (parsedQty, parsedUnit) = parseQuantity(item.optString("size"))
                    val (category, spaceKey) = inferCategoryAndSpace(
                        listOf(rawCategory),
                        title
                    )
                    ScannedProductLookup(
                        barcode = barcode,
                        found = true,
                        name = ProductNameShortener.shorten(title, maxLength = 40),
                        brand = brand.take(60),
                        quantity = parsedQty,
                        unit = parsedUnit,
                        category = category,
                        suggestedSpaceIconKey = spaceKey,
                        imageUrl = image?.take(500)
                    )
                }
            }.getOrNull()
        }

    private fun parseQuantity(raw: String?): Pair<Double, String> {
        if (raw.isNullOrBlank()) return 1.0 to "pz"
        val match = Regex("""(\d+(?:[.,]\d+)?)\s*(kg|g|l|ml|cl|pz)?""", RegexOption.IGNORE_CASE)
            .find(raw.trim()) ?: return 1.0 to "pz"
        val num = match.groupValues[1].replace(',', '.').toDoubleOrNull()?.coerceIn(0.1, 9999.0) ?: 1.0
        val unit = when (match.groupValues[2].lowercase()) {
            "kg" -> "kg"
            "g" -> "g"
            "l" -> "L"
            "ml" -> "ml"
            "cl" -> return (num * 10.0) to "ml"
            else -> "pz"
        }
        return num to unit
    }

    private fun inferCategoryAndSpace(tags: List<String>, name: String): Pair<String, String> {
        val joined = (tags.joinToString(" ") + " " + name).lowercase()
        return when {
            listOf("frozen", "surgelat", "gelat", "ice-cream").any { it in joined } ->
                "Surgelati" to "freezer"
            listOf("dairy", "milk", "latte", "cheese", "formagg", "yogurt", "mozzarella", "butter", "burro", "meat", "carne", "fish", "pesce", "salumi", "uova", "egg").any { it in joined } ->
                "Freschi & Frigo" to "fridge"
            listOf("wine", "vino", "beer", "birra", "beverage", "acqua", "succo", "bibita").any { it in joined } ->
                "Bevande" to "cellar"
            listOf("fruit", "frutta", "vegetable", "verdura").any { it in joined } ->
                "Frutta & Verdura" to "fridge"
            else -> "Dispensa" to "pantry"
        }
    }
}
