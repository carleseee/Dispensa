package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.backup.RecoveryBackupPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecoveryBackupPayloadTest {

    @Test
    fun `round trips houses and gemini key`() {
        val houses = mapOf(
            "houseA" to "casa mela verde",
            "houseB" to "finestra blu tavolo"
        )
        val encoded = RecoveryBackupPayload.encode("uid-1", houses, "AIza-test", updatedAt = 42L)
        val decoded = RecoveryBackupPayload.decode(encoded)
        assertEquals("uid-1", decoded?.uid)
        assertEquals(houses, decoded?.houses)
        assertEquals("AIza-test", decoded?.geminiKey)
    }

    @Test
    fun `keeps houses when the gemini key is missing`() {
        val encoded = RecoveryBackupPayload.encode("uid-1", mapOf("houseA" to "frase"), null)
        val decoded = RecoveryBackupPayload.decode(encoded)
        assertEquals(1, decoded?.houses?.size)
        assertNull(decoded?.geminiKey)
    }

    @Test
    fun `rejects malformed payloads`() {
        assertNull(RecoveryBackupPayload.decode(null))
        assertNull(RecoveryBackupPayload.decode(""))
        assertNull(RecoveryBackupPayload.decode("not-json"))
        assertNull(RecoveryBackupPayload.decode("""{"houses":{}}"""))
    }

    @Test
    fun `ignores blank phrases`() {
        val encoded = """{"uid":"u","houses":{"a":"  ","b":"ok"}}"""
        val decoded = RecoveryBackupPayload.decode(encoded)
        assertEquals(mapOf("b" to "ok"), decoded?.houses)
        assertTrue(decoded!!.houses.containsKey("b"))
    }
}
