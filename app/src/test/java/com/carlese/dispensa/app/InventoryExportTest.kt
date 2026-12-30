package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.util.InventoryExport
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InventoryExportTest {

    private val headers = InventoryExport.CsvHeaders(
        space = "Spazio",
        name = "Nome",
        brand = "Marca",
        category = "Categoria",
        quantity = "Quantità",
        unit = "Unità",
        packageSize = "Formato confezione",
        minQuantity = "Quantità minima",
        expirationDate = "Scadenza",
        expiryAlertDays = "Avviso scadenza (giorni)",
        barcode = "Codice a barre",
        notes = "Note"
    )

    private val spaces = listOf(
        StorageSpace(
            id = "space-1",
            houseId = "house-1",
            name = "Frigorifero, alto",
            description = "Ripiano superiore",
            iconKey = "fridge",
            sortOrder = 1
        )
    )

    @Test
    fun `csv exports headers and escapes cells`() {
        val items = listOf(
            PantryItem(
                id = "item-1",
                houseId = "house-1",
                spaceId = "space-1",
                name = "Latte \"Alta\"\nQualità",
                brand = "Marca, Bianca",
                barcode = "123456",
                category = "Latticini",
                quantity = 1.5,
                unit = "L",
                packageSize = 1.0,
                minQuantity = 0.0,
                expirationEpochDay = 20454L,
                expiryAlertDays = 3,
                notes = "Nota \"speciale\""
            ),
            PantryItem(
                id = "item-2",
                houseId = "house-1",
                spaceId = "unknown",
                name = "Pane",
                category = "Altro",
                quantity = 2.0,
                unit = "pz",
                packageSize = 500.0,
                minQuantity = 0.0,
                expirationEpochDay = -1L,
                expiryAlertDays = -1
            )
        )

        val csv = InventoryExport.csv(items, spaces, headers)

        val expected = "Spazio,Nome,Marca,Categoria,Quantità,Unità,Formato confezione," +
            "Quantità minima,Scadenza,Avviso scadenza (giorni),Codice a barre,Note\r\n" +
            "\"Frigorifero, alto\",\"Latte \"\"Alta\"\"\nQualità\",\"Marca, Bianca\"," +
            "Latticini,1.5,L,1,0,2026-01-01,3,123456,\"Nota \"\"speciale\"\"\"\r\n" +
            ",Pane,,Altro,2,pz,500,0,,,,\r\n"
        assertEquals(expected, csv)
    }

    @Test
    fun `json exports full inventory with stable keys`() {
        val item = PantryItem(
            id = "item-1",
            houseId = "house-1",
            spaceId = "space-1",
            addedByUid = "user-1",
            name = "Latte \"Alta\"\nQualità",
            brand = null,
            barcode = "123456",
            category = "Latticini",
            quantity = 1.5,
            unit = "L",
            packageSize = 1.0,
            minQuantity = 0.25,
            expirationEpochDay = 20454L,
            expiryAlertDays = -1,
            notes = "Nota con \\ e \"virgolette\"",
            imageUrl = null
        )

        val json = InventoryExport.json(
            items = listOf(item),
            spaces = spaces,
            houseName = "Casa \"Mia\"",
            exportedAtMillis = 0L
        )

        val root = JSONObject(json)
        assertEquals("1970-01-01T00:00:00Z", root.getString("exportedAt"))
        assertEquals("Casa \"Mia\"", root.getString("house"))
        assertEquals(1, root.getJSONArray("spaces").length())
        val spaceJson = root.getJSONArray("spaces").getJSONObject(0)
        assertEquals("space-1", spaceJson.getString("id"))
        assertEquals("Frigorifero, alto", spaceJson.getString("name"))

        val itemJson = root.getJSONArray("items").getJSONObject(0)
        assertEquals("item-1", itemJson.getString("id"))
        assertEquals("Latte \"Alta\"\nQualità", itemJson.getString("name"))
        assertTrue(itemJson.isNull("brand"))
        assertEquals("123456", itemJson.getString("barcode"))
        assertEquals("Latticini", itemJson.getString("category"))
        assertEquals(1.5, itemJson.getDouble("quantity"), 0.0001)
        assertEquals("L", itemJson.getString("unit"))
        assertEquals(1.0, itemJson.getDouble("packageSize"), 0.0001)
        assertEquals(0.25, itemJson.getDouble("minQuantity"), 0.0001)
        assertEquals("2026-01-01", itemJson.getString("expirationDate"))
        assertEquals(20454L, itemJson.getLong("expirationEpochDay"))
        assertEquals(-1, itemJson.getInt("expiryAlertDays"))
        assertEquals("Nota con \\ e \"virgolette\"", itemJson.getString("notes"))
        assertEquals("Frigorifero, alto", itemJson.getString("spaceName"))
        assertTrue(itemJson.isNull("imageUrl"))
        assertTrue(itemJson.isNull("createdAt"))
        assertTrue(itemJson.isNull("updatedAt"))
    }

    @Test
    fun `json exports empty inventory arrays`() {
        val json = InventoryExport.json(
            items = emptyList(),
            spaces = emptyList(),
            houseName = null,
            exportedAtMillis = 0L
        )

        val root = JSONObject(json)
        assertTrue(root.isNull("house"))
        assertEquals(0, root.getJSONArray("spaces").length())
        assertEquals(0, root.getJSONArray("items").length())
    }

    @Test
    fun `dated file name uses iso date and extension`() {
        assertEquals("Dispensa-1970-01-01.csv", InventoryExport.datedFileName("csv", 0L))
        assertEquals("Dispensa-1970-01-01.json", InventoryExport.datedFileName("json", 0L))
    }

    @Test
    fun `xlsx contains the inventory sheet`() {
        val item = PantryItem(
            id = "item-1",
            spaceId = "space-1",
            name = "Latte",
            category = "Latticini",
            quantity = 2.0,
            unit = "L"
        )
        val bytes = InventoryExport.xlsx(
            items = listOf(item),
            spaces = spaces,
            headers = headers,
            sheetName = "Dispensa"
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries["xl/workbook.xml"].orEmpty().contains("Dispensa"))
        val sheet = entries["xl/worksheets/sheet1.xml"].orEmpty()
        assertTrue(sheet.contains("Latte"))
        assertTrue(sheet.contains("Spazio"))
        assertTrue(sheet.contains("Frigorifero, alto"))
    }
}
