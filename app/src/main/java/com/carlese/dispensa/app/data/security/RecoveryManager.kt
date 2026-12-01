package com.carlese.dispensa.app.data.security

import android.util.Base64
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Recovery phrase for the house key: a human-readable phrase that derives a key (PBKDF2) used
 * to wrap the house AES key. Stored in Firestore as salt + IV + ciphertext, so the phrase itself
 * is never persisted.
 */
object RecoveryManager {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val ITERATIONS = 150_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    data class Wrapped(val salt: String, val iv: String, val wrappedKey: String)

    fun generatePhrase(): String {
        val random = SecureRandom()
        val raw = buildString {
            repeat(16) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }
        return raw.chunked(4).joinToString("-")
    }

    fun normalizePhrase(phrase: String): String =
        phrase.uppercase(Locale.ROOT).filter { it in 'A'..'Z' || it in '2'..'7' }

    fun wrap(houseKey: ByteArray, phrase: String): Wrapped {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = deriveKey(phrase, salt)
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(derived, "AES"), GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(houseKey)
        return Wrapped(
            salt = Base64.encodeToString(salt, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP),
            wrappedKey = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        )
    }

    fun unwrap(phrase: String, salt: String, iv: String, wrappedKey: String): ByteArray {
        val derived = deriveKey(phrase, Base64.decode(salt, Base64.NO_WRAP))
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(derived, "AES"),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
        )
        return cipher.doFinal(Base64.decode(wrappedKey, Base64.NO_WRAP))
    }

    private fun deriveKey(phrase: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(normalizePhrase(phrase).toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }
}
