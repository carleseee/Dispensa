package com.carlese.dispensa.app.util

/**
 * Produces a short, human-friendly pantry name from long product descriptions.
 *
 * Examples:
 *  - "Latte Accadi alta digeribilità senza lattosio, 1% di grassi" -> "Latte Accadi senza lattosio"
 *  - "Biscotti Mulino Bianco con gocce di cioccolato" -> "Biscotti Mulino Bianco"
 *  - "Frezzh Peppermint" -> "Frezzh Peppermint"
 */
object ProductNameShortener {

    private const val DEFAULT_MAX_LENGTH = 36

    /** Marketing/format wording that adds noise but no meaning in a pantry list. */
    private val noisePhrases = listOf(
        "ad alta digeribilità",
        "alta digeribilità",
        "a basso contenuto di grassi",
        "basso contenuto di grassi",
        "senza zuccheri aggiunti",
        "0% di grassi",
        "1% di grassi",
        "0,1% di grassi",
        "gusto intenso",
        "qualità superiore",
        "selezione speciale",
        "edizione limitata",
        "nuova ricetta",
        "nuovo gusto"
    )

    /** Words that should not remain dangling at the end after a truncation. */
    private val trailingConnectors = setOf(
        "con", "di", "e", "ed", "al", "allo", "alla", "ai", "agli", "alle",
        "del", "dello", "della", "dei", "degli", "delle", "da", "in", "per", "su"
    )

    fun shorten(raw: String?, maxLength: Int = DEFAULT_MAX_LENGTH): String {
        if (raw.isNullOrBlank()) return ""
        val limit = maxLength.coerceIn(12, 80)

        var text = raw.trim().replace(Regex("\\s+"), " ")
        text = text.replace(Regex("\\([^)]*\\)"), " ")
        text = text.replace(Regex("\\[[^]]*]"), " ")
        text = text.replace(Regex("\\s+"), " ").trim()

        // Keep the essential part: everything before the first comma/separator.
        text = text.substringBefore(',').substringBefore(';').substringBefore('|').trim()

        // Remove noisy marketing phrases (case-insensitive, whole phrase).
        for (phrase in noisePhrases) {
            text = text.replace(
                Regex("(?i)(^|\\s)" + Regex.escape(phrase) + "(?=\\s|$)"),
                " "
            )
        }
        text = text.replace(Regex("\\s+"), " ").trim().trim('-', '–', '—', ':', ' ')

        if (text.length > limit) {
            // Prefer cutting right before a connector word ("con", "di", ...) that
            // appears after the brand/core name, so long marketing tails disappear.
            val words = text.split(' ')
            val connectorIndex = words.indices
                .drop(2)
                .firstOrNull { index -> words[index].lowercase() in trailingConnectors }
            text = if (connectorIndex != null && connectorIndex >= 2) {
                val prefix = words.take(connectorIndex).joinToString(" ")
                if (prefix.length >= 10) prefix else text
            } else {
                text
            }
            if (text.length > limit) {
                val cut = text.take(limit)
                text = if (cut.contains(' ')) cut.substringBeforeLast(' ') else cut
            }
        }

        // Drop dangling connectors left by the truncation.
        var words = text.split(' ').filter { it.isNotBlank() }.toMutableList()
        while (words.size > 1 && words.last().lowercase() in trailingConnectors) {
            words = words.dropLast(1).toMutableList()
        }

        val result = words.joinToString(" ").trim().trim(',', ';', '-', ':', ' ')
        return result.ifBlank { raw.trim().take(limit) }
    }
}
