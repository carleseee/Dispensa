package com.carlese.dispensa.app.data.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.carlese.dispensa.app.data.model.House
import com.carlese.dispensa.app.data.repository.GeminiKeyStore
import com.carlese.dispensa.app.data.security.HouseSecurity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed interface RecoverySyncOutcome {
    /** Number of houses restored (restore) or backed up (backup). */
    data class Success(val houses: Int) : RecoverySyncOutcome
    data object NoData : RecoverySyncOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : RecoverySyncOutcome
    data class Failed(val message: String) : RecoverySyncOutcome
}

/**
 * Keeps the per-house recovery phrases in the user's private Drive app data folder
 * so a reinstall can re-wrap every house key for the new device.
 *
 * The phrases are also cached locally for quick incremental backups; the Drive copy
 * is the source of truth and survives uninstalls.
 */
class RecoveryBackupManager(
    context: Context,
    private val db: FirebaseFirestore,
    private val security: HouseSecurity,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val mutex = Mutex()

    @Volatile
    private var accessToken: String? = null

    fun cachedPhrase(houseId: String): String? = phrases()[houseId]

    private fun phrases(): MutableMap<String, String> {
        val raw = prefs.getString(KEY_PHRASES, null) ?: return mutableMapOf()
        return runCatching {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            for (key in json.keys()) {
                val value = json.optString(key)
                if (value.isNotBlank()) map[key] = value
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    private fun storePhrase(houseId: String, phrase: String) {
        val map = phrases()
        map[houseId] = phrase
        prefs.edit().putString(KEY_PHRASES, JSONObject(map as Map<*, *>).toString()).apply()
    }

    private fun storePhrases(incoming: Map<String, String>) {
        if (incoming.isEmpty()) return
        val map = phrases()
        map.putAll(incoming)
        prefs.edit().putString(KEY_PHRASES, JSONObject(map as Map<*, *>).toString()).apply()
    }

    suspend fun completeConsent(data: Intent?): Boolean {
        val token = DriveRecoveryClient.extractTokenFromIntent(appContext, data).getOrNull()
            ?: return false
        accessToken = token
        return true
    }

    suspend fun restore(): RecoverySyncOutcome = mutex.withLock {
        val uid = auth.currentUser?.takeIf { !it.isAnonymous }?.uid
            ?: return@withLock RecoverySyncOutcome.Failed("Utente non autenticato.")
        when (val outcome = authorize()) {
            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(outcome.pendingIntent)
            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(outcome.message)
            is DriveAuthOutcome.Authorized -> {
                runCatching { restoreWithToken(outcome.accessToken, uid) }.getOrElse { error ->
                    if (error is DriveUnauthorizedException) {
                        DriveRecoveryClient.clearCachedToken(appContext, outcome.accessToken)
                        accessToken = null
                        when (val retry = authorize()) {
                            is DriveAuthOutcome.Authorized ->
                                runCatching { restoreWithToken(retry.accessToken, uid) }
                                    .getOrElse { RecoverySyncOutcome.Failed(it.localizedMessage ?: "Drive error") }
                            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(retry.pendingIntent)
                            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(retry.message)
                        }
                    } else {
                        RecoverySyncOutcome.Failed(error.localizedMessage ?: "Drive error")
                    }
                }
            }
        }
    }

    suspend fun backup(houses: List<House>): RecoverySyncOutcome = mutex.withLock {
        val uid = auth.currentUser?.takeIf { !it.isAnonymous }?.uid
            ?: return@withLock RecoverySyncOutcome.Failed("Utente non autenticato.")
        if (houses.isEmpty()) return@withLock RecoverySyncOutcome.NoData
        when (val outcome = authorize()) {
            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(outcome.pendingIntent)
            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(outcome.message)
            is DriveAuthOutcome.Authorized -> {
                runCatching { backupWithToken(outcome.accessToken, uid, houses) }.getOrElse { error ->
                    if (error is DriveUnauthorizedException) {
                        DriveRecoveryClient.clearCachedToken(appContext, outcome.accessToken)
                        accessToken = null
                        when (val retry = authorize()) {
                            is DriveAuthOutcome.Authorized ->
                                runCatching { backupWithToken(retry.accessToken, uid, houses) }
                                    .getOrElse { RecoverySyncOutcome.Failed(it.localizedMessage ?: "Drive error") }
                            is DriveAuthOutcome.NeedsConsent -> RecoverySyncOutcome.NeedsConsent(retry.pendingIntent)
                            is DriveAuthOutcome.Error -> RecoverySyncOutcome.Failed(retry.message)
                        }
                    } else {
                        RecoverySyncOutcome.Failed(error.localizedMessage ?: "Drive error")
                    }
                }
            }
        }
    }

    private suspend fun authorize(): DriveAuthOutcome {
        accessToken?.let { return DriveAuthOutcome.Authorized(it) }
        val outcome = DriveRecoveryClient.authorizeSilently(appContext)
        if (outcome is DriveAuthOutcome.Authorized) accessToken = outcome.accessToken
        return outcome
    }

    private suspend fun restoreWithToken(token: String, uid: String): RecoverySyncOutcome {
        val file = DriveRecoveryClient.read(token) ?: return RecoverySyncOutcome.NoData
        val payload = RecoveryBackupPayload.decode(file.content) ?: return RecoverySyncOutcome.NoData
        if (payload.uid != uid) {
            return RecoverySyncOutcome.Failed("Backup di un altro account Google.")
        }
        payload.geminiKey?.let { key -> runCatching { GeminiKeyStore.save(uid, key) } }
        var restored = 0
        val restoredPhrases = mutableMapOf<String, String>()
        for ((houseId, phrase) in payload.houses) {
            if (phrase.isBlank()) continue
            // The key is already on this device: nothing changed, so there is
            // no need to reload the dashboard with a second startup sync.
            if (security.cachedHouseKey(houseId) != null) continue
            val key = runCatching { security.recoverHouseKey(houseId, phrase) }.getOrNull()
            if (key != null) {
                restoredPhrases[houseId] = phrase
                restored++
            }
        }
        storePhrases(restoredPhrases)
        return RecoverySyncOutcome.Success(restored)
    }

    private suspend fun backupWithToken(
        token: String,
        uid: String,
        houses: List<House>
    ): RecoverySyncOutcome {
        val file = DriveRecoveryClient.read(token)
        val existing = file?.let { RecoveryBackupPayload.decode(it.content) }
        if (existing != null && existing.uid != uid) {
            return RecoverySyncOutcome.Failed("Backup di un altro account Google.")
        }
        val housesMap = existing?.houses?.toMutableMap() ?: mutableMapOf()
        val previous = housesMap.toMap()
        val previousGeminiKey = existing?.geminiKey.orEmpty()
        val loadedGeminiKey = runCatching {
            db.collection("users").document(uid).collection("private").document("gemini")
                .get().await().getString("apiKey")
        }.getOrNull()?.takeIf { it.isNotBlank() }
        // Never erase a previously backed-up key just because Firestore was unreachable.
        val geminiKey = loadedGeminiKey ?: previousGeminiKey.takeIf { it.isNotBlank() }

        for (house in houses) {
            val phrase = cachedPhrase(house.id) ?: runCatching {
                security.setupRecovery(house.id)
            }.getOrNull()
            if (phrase != null) {
                housesMap[house.id] = phrase
                storePhrase(house.id, phrase)
            }
        }
        if (housesMap.isEmpty()) return RecoverySyncOutcome.NoData
        if (housesMap == previous && geminiKey.orEmpty() == previousGeminiKey) {
            return RecoverySyncOutcome.Success(0)
        }

        val payload = RecoveryBackupPayload.encode(uid, housesMap, geminiKey)
        val newId = withContext(Dispatchers.IO) {
            DriveRecoveryClient.write(token, file?.id, payload)
        }
        prefs.edit().putString(KEY_FILE_ID, newId).apply()
        return RecoverySyncOutcome.Success(housesMap.size)
    }

    private companion object {
        const val PREFS = "dispensa_recovery_backup"
        const val KEY_PHRASES = "phrases_json"
        const val KEY_FILE_ID = "drive_file_id"
    }
}
