package com.carlese.dispensa.app.util

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import com.carlese.dispensa.app.data.AppearanceRepository
import java.util.Locale

/**
 * Resolves a string resource with the language chosen in the app settings,
 * even from an application context whose configuration follows the system locale.
 */
fun Context.localizedString(@StringRes resId: Int, vararg args: Any): String {
    val language = AppearanceRepository.getInstance(this).settings.value.language
    val locale = Locale.forLanguageTag(language.code)
    val current = resources.configuration.locales[0]
    if (current.language == locale.language) return getString(resId, *args)
    val config = Configuration(resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    return createConfigurationContext(config).getString(resId, *args)
}
