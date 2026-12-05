package com.carlese.dispensa.app.util

import java.util.Locale

/**
 * Uppercases the first letter of a user-entered value while preserving the
 * rest of the text. Leading spaces, quotes and punctuation are kept as-is.
 */
fun String.withCapitalInitial(): String {
    val index = indexOfFirst { it.isLetter() }
    if (index < 0) return this
    val first = this[index]
    if (!first.isLowerCase()) return this
    return substring(0, index) +
        first.titlecase(Locale.getDefault()) +
        substring(index + 1)
}
