package com.carlese.dispensa.app.data.recipeimport

import com.carlese.dispensa.app.BuildConfig
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * Downloads a recipe page on-device. No backend/proxy is involved.
 */
class RecipeUrlImporter {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun importRecipe(url: String, appLanguage: AppLanguage): ImportedRecipe =
        withContext(Dispatchers.IO) {
            val normalized = normalizeUrl(url)
                ?: throw RecipeImportException(R.string.recipe_import_error_invalid_link)
            val html = fetchWithFallback(normalized)
            RecipeImportParser.parse(html, normalized, appLanguage)
        }

    /**
     * Some sites answer bot requests with 401/402/403 even though the recipe is
     * publicly readable. In that case we retry once through Google's public
     * translate proxy, which returns the same HTML to normal users.
     */
    private fun fetchWithFallback(url: String): String {
        return try {
            fetch(url)
        } catch (error: RecipeImportHttpException) {
            if (error.code !in setOf(401, 402, 403)) throw error
            val proxy = translateProxyUrl(url) ?: throw error
            try {
                fetch(proxy)
            } catch (_: Exception) {
                throw error
            }
        }
    }

    private fun translateProxyUrl(raw: String): String? {
        val uri = runCatching { java.net.URI(raw) }.getOrNull() ?: return null
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
        if (host.endsWith(".translate.goog")) return null
        val proxyHost = host.replace('.', '-') + ".translate.goog"
        val path = uri.rawPath?.takeIf { it.isNotBlank() } ?: "/"
        val existingQuery = uri.rawQuery?.takeIf { it.isNotBlank() }
        val separator = if (existingQuery == null) "?" else "?$existingQuery&"
        return "https://$proxyHost$path${separator}_x_tr_sl=auto&_x_tr_tl=en&_x_tr_hl=en"
    }

    private fun normalizeUrl(raw: String): String? {
        val value = raw.trim()
        if (value.isBlank()) return null
        val withScheme = if (value.startsWith("http://", true) || value.startsWith("https://", true)) {
            value
        } else {
            "https://$value"
        }
        return SharedRecipeLink.sanitize(withScheme)
    }

    private fun fetch(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/125.0 Mobile Safari/537.36 Dispensa/${BuildConfig.VERSION_NAME}"
            )
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "it-IT,it;q=0.9,en;q=0.7")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val finalUrl = response.request.url.toString()
            if (SharedRecipeLink.sanitize(finalUrl) == null) {
                throw RecipeImportException(R.string.recipe_import_error_invalid_redirect)
            }
            if (!response.isSuccessful) {
                if (response.code in setOf(401, 402, 403)) {
                    throw RecipeImportHttpException(
                        response.code,
                        R.string.recipe_import_error_blocked
                    )
                }
                throw RecipeImportHttpException(
                    response.code,
                    R.string.recipe_import_error_http,
                    response.code
                )
            }
            val body = response.body
            val contentType = body.contentType()
            val mime = contentType?.type?.lowercase().orEmpty()
            val subtype = contentType?.subtype?.lowercase().orEmpty()
            val isHtml = mime == "text" && (subtype == "html" || subtype == "xml") ||
                mime == "application" && (subtype == "xhtml+xml" || subtype == "xml")
            if (!isHtml) {
                throw RecipeImportException(R.string.recipe_import_error_not_web)
            }
            val charset = runCatching { contentType?.charset() }.getOrNull() ?: Charsets.UTF_8
            val stream = body.byteStream()
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_BYTES) {
                    throw RecipeImportException(R.string.recipe_import_error_too_large)
                }
                out.write(buffer, 0, read)
            }
            return out.toByteArray().toString(charset)
        }
    }

    private class RecipeImportHttpException(
        val code: Int,
        messageRes: Int,
        vararg formatArgs: Any
    ) : RecipeImportException(messageRes, formatArgs.toList())

    private companion object {
        const val MAX_BYTES = 3 * 1024 * 1024
    }
}
