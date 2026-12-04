package com.carlese.dispensa.app.data.recipeimport

import android.content.Intent
import android.net.Uri

/**
 * Extracts a recipe URL from an Android share intent.
 *
 * Browsers usually send "Title\nhttps://..." in EXTRA_TEXT; some send only HTML.
 * Only http/https links are accepted, and local/private hosts are rejected.
 */
object SharedRecipeLink {
    private val urlRegex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    fun extract(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val raw = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getStringExtra(Intent.EXTRA_HTML_TEXT)
            ?: return null
        val candidate = urlRegex.find(raw)?.value ?: return null
        return sanitize(candidate)
    }

    fun sanitize(raw: String): String? {
        val trimmed = raw.trim().trimEnd('.', ',', ')', ']', '}', ';', '\'', '"')
        if (trimmed.isEmpty() || trimmed.length > 2048) return null
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase()?.removePrefix("[")?.removeSuffix("]").orEmpty()
        if (host.isBlank() || isPrivateHost(host)) return null
        return trimmed
    }

    private fun isPrivateHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".localhost") || host == "::1") return true
        if (!ipv4.matches(host)) return false
        val parts = host.split('.').map { it.toIntOrNull() ?: return false }
        return when {
            parts[0] == 10 -> true
            parts[0] == 127 -> true
            parts[0] == 169 && parts[1] == 254 -> true
            parts[0] == 192 && parts[1] == 168 -> true
            parts[0] == 172 && parts[1] in 16..31 -> true
            else -> false
        }
    }
}
