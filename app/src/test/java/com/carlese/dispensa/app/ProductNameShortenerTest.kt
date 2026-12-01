package com.carlese.dispensa.app

import com.carlese.dispensa.app.util.ProductNameShortener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductNameShortenerTest {

    @Test
    fun `shortens long milk description keeping dietary info`() {
        val result = ProductNameShortener.shorten(
            "Latte Accadi alta digeribilità senza lattosio, 1% di grassi"
        )
        assertEquals("Latte Accadi senza lattosio", result)
    }

    @Test
    fun `keeps short names unchanged`() {
        assertEquals("Frezzh Peppermint", ProductNameShortener.shorten("Frezzh Peppermint"))
        assertEquals("Latte", ProductNameShortener.shorten("Latte"))
    }

    @Test
    fun `cuts at first comma`() {
        assertEquals(
            "Parmigiano Reggiano DOP",
            ProductNameShortener.shorten("Parmigiano Reggiano DOP, 24 mesi, 1 kg")
        )
    }

    @Test
    fun `removes parenthetical notes`() {
        assertEquals(
            "Biscotti Integrali",
            ProductNameShortener.shorten("Biscotti Integrali (con farina di avena)")
        )
    }

    @Test
    fun `truncates at word boundary without dangling connectors`() {
        val result = ProductNameShortener.shorten(
            "Biscotti Mulino Bianco con gocce di cioccolato fondente"
        )
        assertEquals("Biscotti Mulino Bianco", result)
        assertTrue(result.length <= 36)
    }

    @Test
    fun `respects custom max length`() {
        val result = ProductNameShortener.shorten("Latte Parzialmente Scremato Fresco", maxLength = 20)
        assertTrue(result.length <= 20)
        assertEquals("Latte Parzialmente", result)
    }

    @Test
    fun `handles blank input`() {
        assertEquals("", ProductNameShortener.shorten(null))
        assertEquals("", ProductNameShortener.shorten("   "))
    }
}
