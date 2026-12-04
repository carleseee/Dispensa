package com.carlese.dispensa.app

import com.carlese.dispensa.app.util.IngredientLineParser
import com.carlese.dispensa.app.util.Units
import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientLineParserTest {

    @Test
    fun `parses GialloZafferano quantity at the end`() {
        val parsed = IngredientLineParser.parse(
            "Fettine di vitello ( 4 fettine grandi oppure 8 piccole) 600 g"
        )
        assertEquals(600.0, parsed.quantity, 0.001)
        assertEquals("g", parsed.unit)
        assertEquals("Fettine di vitello", parsed.name)
    }

    @Test
    fun `parses GialloZafferano count and qb`() {
        val oranges = IngredientLineParser.parse("Arance 2")
        assertEquals(2.0, oranges.quantity, 0.001)
        assertEquals("pz", oranges.unit)
        assertEquals("Arance", oranges.name)

        val flour = IngredientLineParser.parse("Farina 00 q.b.")
        assertEquals("q.b.", flour.unit)
        assertEquals("Farina 00", flour.name)
    }

    @Test
    fun `parses Cookidoo quantity at the beginning`() {
        val flour = IngredientLineParser.parse("300 g di farina tipo 00")
        assertEquals(300.0, flour.quantity, 0.001)
        assertEquals("g", flour.unit)
        assertEquals("Farina tipo 00", flour.name)

        val salt = IngredientLineParser.parse("1 cucchiaino di sale")
        assertEquals(1.0, salt.quantity, 0.001)
        assertEquals("cucchiaino", salt.unit)
        assertEquals("Sale", salt.name)

        val pepper = IngredientLineParser.parse("3 pizzichi di pepe nero macinato")
        assertEquals(3.0, pepper.quantity, 0.001)
        assertEquals("pizzico", pepper.unit)
        assertEquals("Pepe nero macinato", pepper.name)
    }

    @Test
    fun `normalizes units and unit plurals`() {
        val wine = IngredientLineParser.parse("20 cl di vino")
        assertEquals(200.0, wine.quantity, 0.001)
        assertEquals("ml", wine.unit)
        assertEquals("Vino", wine.name)

        val ham = IngredientLineParser.parse("2 etti di prosciutto")
        assertEquals(200.0, ham.quantity, 0.001)
        assertEquals("g", ham.unit)
        assertEquals("Prosciutto", ham.name)

        val eggs = IngredientLineParser.parse("2 PZ di uova")
        assertEquals("pz", eggs.unit)
        assertEquals("Uova", eggs.name)

        assertEquals("pz", Units.canonical("PEZZI"))
        assertEquals("g", Units.canonical("grammi"))
        assertEquals("L", Units.canonical("litri"))
        assertEquals("ml", Units.canonical("CL"))
        assertEquals(listOf("pz", "g", "kg", "L", "ml"), Units.options("PZ"))
    }

    @Test
    fun `parses fractions and ranges`() {
        val wine = IngredientLineParser.parse("1/2 bicchiere di vino")
        assertEquals(0.5, wine.quantity, 0.001)
        assertEquals("bicchiere", wine.unit)
        assertEquals("Vino", wine.name)

        val garlic = IngredientLineParser.parse("2-3 spicchi d'aglio")
        assertEquals(2.0, garlic.quantity, 0.001)
        assertEquals("spicchio", garlic.unit)
        assertEquals("Aglio", garlic.name)
    }

    @Test
    fun `does not eat product names with trailing numbers`() {
        val flour = IngredientLineParser.parse("Farina 00")
        assertEquals(1.0, flour.quantity, 0.001)
        assertEquals("pz", flour.unit)
        assertEquals("Farina 00", flour.name)

        val biscuits = IngredientLineParser.parse("2 fette biscottate")
        assertEquals(2.0, biscuits.quantity, 0.001)
        assertEquals("pz", biscuits.unit)
        assertEquals("Fette biscottate", biscuits.name)
    }

    @Test
    fun `capitalizes only the first letter`() {
        assertEquals("Sale fino", IngredientLineParser.capitalizeName("SALE FINO"))
        assertEquals("Parmigiano Reggiano", IngredientLineParser.capitalizeName("parmigiano Reggiano"))
        assertEquals("Olio extravergine di oliva", IngredientLineParser.capitalizeName("olio extravergine di oliva"))
    }

    @Test
    fun `parses english count units without of`() {
        val garlic = IngredientLineParser.parse("3 cloves garlic, minced")
        assertEquals(3.0, garlic.quantity, 0.001)
        assertEquals("spicchio", garlic.unit)
        assertEquals("Garlic, minced", garlic.name)
    }

    @Test
    fun `parses Cookidoo range and fraction ingredients`() {
        val salt = IngredientLineParser.parse("1 - 1 ½ cucchiaino di sale")
        assertEquals(1.0, salt.quantity, 0.001)
        assertEquals("cucchiaino", salt.unit)
        assertEquals("Sale", salt.name)

        val pepper = IngredientLineParser.parse("½ - 1 cucchiaino di pepe nero macinato")
        assertEquals(0.5, pepper.quantity, 0.001)
        assertEquals("cucchiaino", pepper.unit)
        assertEquals("Pepe nero macinato", pepper.name)

        val nutmeg = IngredientLineParser.parse("1 - 2 pizzichi di noce moscata grattugiata")
        assertEquals(1.0, nutmeg.quantity, 0.001)
        assertEquals("pizzico", nutmeg.unit)
        assertEquals("Noce moscata grattugiata", nutmeg.name)
    }

    @Test
    fun `parses colon separated and no-connector Italian formats`() {
        val flour = IngredientLineParser.parse("Farina 0: 300 g")
        assertEquals(300.0, flour.quantity, 0.001)
        assertEquals("g", flour.unit)
        assertEquals("Farina 0", flour.name)

        val oil = IngredientLineParser.parse("Olio extra-vergine d'oliva: 30 ml")
        assertEquals(30.0, oil.quantity, 0.001)
        assertEquals("ml", oil.unit)
        assertEquals("Olio extra-vergine d'oliva", oil.name)

        val eggs = IngredientLineParser.parse("6 uovo")
        assertEquals(6.0, eggs.quantity, 0.001)
        assertEquals("pz", eggs.unit)
        assertEquals("Uovo", eggs.name)

        val riceFlour = IngredientLineParser.parse("320 g di farina riso")
        assertEquals("Farina riso", riceFlour.name)

        val apples = IngredientLineParser.parse("700 gr di mele")
        assertEquals(700.0, apples.quantity, 0.001)
        assertEquals("g", apples.unit)
        assertEquals("Mele", apples.name)
    }

    @Test
    fun `strips separator before di after the unit`() {
        val cheese = IngredientLineParser.parse(
            "250 g - di formaggio spalmabile tipo cream cheese"
        )
        assertEquals(250.0, cheese.quantity, 0.001)
        assertEquals("g", cheese.unit)
        assertEquals("Formaggio spalmabile tipo cream cheese", cheese.name)
    }

    @Test
    fun `strips nested parentheses from Recipetineats style lines`() {
        val pistachios = IngredientLineParser.parse(
            "3/4 cup (100g)   shelled pistachios (, toasted (optional) then roughly chopped (Note 1))"
        )
        assertEquals(0.75, pistachios.quantity, 0.001)
        assertEquals("tazza", pistachios.unit)
        assertEquals("Shelled pistachios", pistachios.name)

        val creamCheese = IngredientLineParser.parse(
            "250g/ 8 oz  cream cheese (, preferably block type, softened - see Note 3)"
        )
        assertEquals(250.0, creamCheese.quantity, 0.001)
        assertEquals("g", creamCheese.unit)
        assertEquals("Cream cheese", creamCheese.name)

        val cranberries = IngredientLineParser.parse(
            "1 cup (145g) dried cranberries (, chopped (Note 2))"
        )
        assertEquals(1.0, cranberries.quantity, 0.001)
        assertEquals("tazza", cranberries.unit)
        assertEquals("Dried cranberries", cranberries.name)
    }

    @Test
    fun `parses english units without losing the name`() {
        val cups = IngredientLineParser.parse("2 cups flour")
        assertEquals(2.0, cups.quantity, 0.001)
        assertEquals("tazza", cups.unit)
        assertEquals("Flour", cups.name)

        val spoons = IngredientLineParser.parse("2 tbsp olive oil")
        assertEquals(2.0, spoons.quantity, 0.001)
        assertEquals("cucchiaio", spoons.unit)
        assertEquals("Olive oil", spoons.name)

        val kingArthur = IngredientLineParser.parse(
            "2 cups (240g) King Arthur Unbleached All-Purpose Flour"
        )
        assertEquals(2.0, kingArthur.quantity, 0.001)
        assertEquals("tazza", kingArthur.unit)
        assertEquals("King Arthur Unbleached All-Purpose Flour", kingArthur.name)

        val salt = IngredientLineParser.parse("1 1/4 teaspoons table salt")
        assertEquals(1.25, salt.quantity, 0.001)
        assertEquals("cucchiaino", salt.unit)
        assertEquals("Table salt", salt.name)

        val eggs = IngredientLineParser.parse("4 large eggs, at room temperature")
        assertEquals(4.0, eggs.quantity, 0.001)
        assertEquals("pz", eggs.unit)
        assertEquals("Large eggs, at room temperature", eggs.name)
    }
}
