package com.carlese.dispensa.app.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import javax.crypto.Cipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Keeps the per-device RSA key used to unwrap the house AES key.
 * The private key never leaves the Android Keystore; only the public key is published.
 */
class DeviceKeyManager(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("dispensa_device_key", Context.MODE_PRIVATE)
    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    val deviceId: String = prefs.getString(DEVICE_ID_KEY, null)
        ?: UUID.randomUUID().toString().also {
            prefs.edit().putString(DEVICE_ID_KEY, it).apply()
        }

    private fun alias(): String = "dispensa_device_$deviceId"

    suspend fun ensureKeyPair() = withContext(Dispatchers.IO) {
        if (keyStore.containsAlias(alias())) return@withContext
        val generator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_RSA,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            alias(),
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(2048)
            .setDigests(KeyProperties.DIGEST_SHA1, KeyProperties.DIGEST_SHA256)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
            .build()
        generator.initialize(spec, SecureRandom())
        generator.generateKeyPair()
    }

    suspend fun publicKeyBase64(): String = withContext(Dispatchers.IO) {
        ensureKeyPair()
        val certificate = keyStore.getCertificate(alias())
            ?: error("Chiave del dispositivo non disponibile.")
        Base64.encodeToString(certificate.publicKey.encoded, Base64.NO_WRAP)
    }

    suspend fun wrapKey(houseKey: ByteArray, publicKeyBase64: String): String =
        withContext(Dispatchers.IO) {
            val publicKey = KeyFactory.getInstance("RSA").generatePublic(
                X509EncodedKeySpec(Base64.decode(publicKeyBase64, Base64.NO_WRAP))
            )
            val cipher = Cipher.getInstance(WRAP_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, publicKey)
            Base64.encodeToString(cipher.doFinal(houseKey), Base64.NO_WRAP)
        }

    suspend fun unwrapKey(wrappedKeyBase64: String): ByteArray = withContext(Dispatchers.IO) {
        ensureKeyPair()
        val privateKey = keyStore.getKey(alias(), null) as? PrivateKey
            ?: error("Chiave privata del dispositivo non disponibile.")
        val cipher = Cipher.getInstance(WRAP_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        cipher.doFinal(Base64.decode(wrappedKeyBase64, Base64.NO_WRAP))
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val DEVICE_ID_KEY = "device_id"
        const val WRAP_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-1AndMGF1Padding"
    }
}
