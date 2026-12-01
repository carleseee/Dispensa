package com.carlese.dispensa.app.data.security

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM envelope used for every sensitive content field stored in Firestore.
 * The serialized payload is a small JSON object so new fields can be added without
 * changing the Firestore schema or the encryption format.
 */
object ContentCrypto {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_BYTES = 32
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    data class Encrypted(val payload: String, val iv: String)

    fun newHouseKey(): ByteArray = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }

    fun encrypt(key: ByteArray, fields: Map<String, Any?>): Encrypted {
        val json = JSONObject()
        for ((name, value) in fields) {
            when (value) {
                null -> Unit
                is List<*> -> json.put(name, JSONArray(value))
                is Map<*, *> -> json.put(name, JSONObject(value))
                else -> json.put(name, value)
            }
        }

        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(TAG_BITS, iv)
        )
        val ciphertext = cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        return Encrypted(
            payload = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    fun decrypt(key: ByteArray, payload: String, iv: String): Map<String, Any?> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(TAG_BITS, Base64.decode(iv, Base64.NO_WRAP))
        )
        val plaintext = cipher.doFinal(Base64.decode(payload, Base64.NO_WRAP))
        val json = JSONObject(String(plaintext, Charsets.UTF_8))
        val result = mutableMapOf<String, Any?>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            when (val value = json.get(name)) {
                JSONObject.NULL -> result[name] = null
                is JSONArray -> result[name] = (0 until value.length()).map { value.get(it) }
                else -> result[name] = value
            }
        }
        return result
    }
}

fun Map<String, Any?>.contentString(name: String): String? = this[name] as? String

fun Map<String, Any?>.contentString(name: String, fallback: String): String =
    contentString(name) ?: fallback

fun Map<String, Any?>.contentDouble(name: String, fallback: Double): Double =
    (this[name] as? Number)?.toDouble() ?: fallback

fun Map<String, Any?>.contentLong(name: String, fallback: Long): Long =
    (this[name] as? Number)?.toLong() ?: fallback

fun Map<String, Any?>.contentInt(name: String, fallback: Int): Int =
    (this[name] as? Number)?.toInt() ?: fallback

fun Map<String, Any?>.contentStringList(name: String): List<String> =
    (this[name] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
