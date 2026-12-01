package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.security.ContentCrypto
import com.carlese.dispensa.app.data.security.RecoveryManager
import com.carlese.dispensa.app.data.security.contentDouble
import com.carlese.dispensa.app.data.security.contentLong
import com.carlese.dispensa.app.data.security.contentString
import com.carlese.dispensa.app.data.security.contentStringList
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ContentCryptoTest {

    @Test
    fun `round trips a house content payload`() {
        val key = ContentCrypto.newHouseKey()
        val original = mapOf(
            "name" to "Pomodori",
            "quantity" to 4.0,
            "expirationEpochDay" to 20_000L,
            "ingredients" to listOf("basilico", "olio")
        )

        val encrypted = ContentCrypto.encrypt(key, original)
        val decrypted = ContentCrypto.decrypt(key, encrypted.payload, encrypted.iv)

        assertEquals("Pomodori", decrypted.contentString("name"))
        assertEquals(4.0, decrypted.contentDouble("quantity", 0.0), 0.0)
        assertEquals(20_000L, decrypted.contentLong("expirationEpochDay", 0L))
        assertEquals(listOf("basilico", "olio"), decrypted.contentStringList("ingredients"))
    }

    @Test(expected = Exception::class)
    fun `rejects a tampered payload`() {
        val key = ContentCrypto.newHouseKey()
        val encrypted = ContentCrypto.encrypt(key, mapOf("name" to "Latte"))
        val tampered = encrypted.payload.dropLast(4) + "AAAA"
        ContentCrypto.decrypt(key, tampered, encrypted.iv)
    }

    @Test(expected = Exception::class)
    fun `rejects a payload encrypted with another house key`() {
        val encrypted = ContentCrypto.encrypt(
            ContentCrypto.newHouseKey(),
            mapOf("name" to "Latte")
        )
        ContentCrypto.decrypt(ContentCrypto.newHouseKey(), encrypted.payload, encrypted.iv)
    }

    @Test
    fun `recovery phrase wraps and unwraps the house key`() {
        val key = ContentCrypto.newHouseKey()
        val phrase = RecoveryManager.generatePhrase()
        val wrapped = RecoveryManager.wrap(key, phrase)
        val recovered = RecoveryManager.unwrap(
            phrase,
            wrapped.salt,
            wrapped.iv,
            wrapped.wrappedKey
        )
        assertArrayEquals(key, recovered)
    }

    @Test
    fun `recovery phrase normalization is forgiving`() {
        val key = ContentCrypto.newHouseKey()
        val phrase = RecoveryManager.generatePhrase()
        val wrapped = RecoveryManager.wrap(key, phrase)
        val recovered = RecoveryManager.unwrap(
            "  " + phrase.lowercase() + " ",
            wrapped.salt,
            wrapped.iv,
            wrapped.wrappedKey
        )
        assertArrayEquals(key, recovered)
    }
}
