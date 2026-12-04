package com.carlese.dispensa.app.data.recipeimport

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds a link received from an external share until the app is ready to import it.
 * It survives configuration changes and can wait for Google/guest sign-in.
 */
object RecipeImportInbox {
    private val _pendingUrl = MutableStateFlow<String?>(null)
    val pendingUrl: StateFlow<String?> = _pendingUrl.asStateFlow()

    fun offer(url: String?) {
        if (!url.isNullOrBlank()) _pendingUrl.value = url
    }

    fun consume() {
        _pendingUrl.value = null
    }
}
