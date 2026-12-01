package com.carlese.dispensa.app.data.backup

import org.json.JSONObject

data class RecoveryBackupData(
    val uid: String,
    val houses: Map<String, String>,
    val geminiKey: String?
)

/**
 * Encode/decode the private Drive app-data payload:
 * { version, uid, updatedAt, houses: {houseId: recoveryPhrase}, geminiKey? }
 */
object RecoveryBackupPayload {
    private const val VERSION = 1

    fun encode(
        uid: String,
        houses: Map<String, String>,
        geminiKey: String?,
        updatedAt: Long = System.currentTimeMillis()
    ): String = JSONObject().apply {
        put("version", VERSION)
        put("uid", uid)
        put("updatedAt", updatedAt)
        put("houses", JSONObject(houses as Map<*, *>))
        if (!geminiKey.isNullOrBlank()) put("geminiKey", geminiKey)
    }.toString()

    fun decode(raw: String?): RecoveryBackupData? {
        if (raw.isNullOrBlank()) return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val uid = json.optString("uid").takeIf { it.isNotBlank() } ?: return null
        val houses = mutableMapOf<String, String>()
        json.optJSONObject("houses")?.let { obj ->
            for (key in obj.keys()) {
                val phrase = obj.optString(key)
                if (phrase.isNotBlank()) houses[key] = phrase
            }
        }
        return RecoveryBackupData(
            uid = uid,
            houses = houses,
            geminiKey = json.optString("geminiKey").takeIf { it.isNotBlank() }
        )
    }
}
