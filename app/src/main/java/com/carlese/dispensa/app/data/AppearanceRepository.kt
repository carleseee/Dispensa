package com.carlese.dispensa.app.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import com.carlese.dispensa.app.ui.theme.AppAccentColor
import com.carlese.dispensa.app.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class AppearanceSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentColor: AppAccentColor = AppAccentColor.BLUE,
    val amoledPureBlack: Boolean = false,
    val language: AppLanguage = AppLanguage.IT,
    val autoCheckUpdates: Boolean = true,
    val expiryAlertsEnabled: Boolean = true,
    val expiryAlertDays: Int = 3,
    val lastSyncTime: String? = null
)

/**
 * Lightweight, dependency-free settings store for the appearance options.
 * Mirrors the Simple Proxy settings pattern: a singleton exposing a StateFlow and an
 * immutable update function backed by SharedPreferences.
 */
class AppearanceRepository private constructor(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("dispensa_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppearanceSettings> = _settings.asStateFlow()

    @Synchronized
    fun update(transform: (AppearanceSettings) -> AppearanceSettings) {
        val next = transform(_settings.value)
        if (next == _settings.value) return
        _settings.value = next
        save(next)
    }

    private fun load(): AppearanceSettings {
        val theme = prefs.getString("theme_mode", null)
            ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.SYSTEM
        val accent = prefs.getString("accent_color", null)
            ?.let { runCatching { AppAccentColor.valueOf(it) }.getOrNull() }
            ?: AppAccentColor.BLUE
        val language = prefs.getString("language", null)
            ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.IT

        return AppearanceSettings(
            themeMode = theme,
            accentColor = accent,
            amoledPureBlack = prefs.getBoolean("amoled_pure_black", false),
            language = language,
            autoCheckUpdates = prefs.getBoolean("auto_check_updates", true),
            expiryAlertsEnabled = prefs.getBoolean("expiry_alerts_enabled", true),
            expiryAlertDays = prefs.getInt("expiry_alert_days", 3),
            lastSyncTime = prefs.getString("last_sync_time", null)
        )
    }

    private fun save(settings: AppearanceSettings) {
        prefs.edit {
            putString("theme_mode", settings.themeMode.name)
            putString("accent_color", settings.accentColor.name)
            putBoolean("amoled_pure_black", settings.amoledPureBlack)
            putString("language", settings.language.name)
            putBoolean("auto_check_updates", settings.autoCheckUpdates)
            putBoolean("expiry_alerts_enabled", settings.expiryAlertsEnabled)
            putInt("expiry_alert_days", settings.expiryAlertDays)
            putString("last_sync_time", settings.lastSyncTime)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppearanceRepository? = null

        fun getInstance(context: Context): AppearanceRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppearanceRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
