package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.model.PlannedMeal
import com.carlese.dispensa.app.util.PlanningExport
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
class PlanningExportTest {

    private val labels = PlanningExport.Labels(
        planningSheet = "Planning",
        shoppingSheet = "Spesa",
        ingredientsHeader = "Ingredienti",
        mealLabels = listOf(
            "BREAKFAST" to "Colazione",
            "LUNCH" to "Pranzo",
            "DINNER" to "Cena"
        )
    )

    private val data = PlanningExport.Data(
        monthView = false,
        periodStart = 20454L,
        periodEnd = 20456L,
        meals = listOf(
            PlannedMeal(dateEpochDay = 20454L, mealType = "DINNER", title = "Pasta"),
            PlannedMeal(dateEpochDay = 20455L, mealType = "BREAKFAST", title = "Caffè")
        ),
        missingIngredients = listOf("Latte, intero", "Pane \"bio\""),
        exportedAtMillis = 0L
    )

    @Test
    fun `csv includes planning grid and ingredients`() {
        val csv = PlanningExport.csv(data, labels)

        assertTrue(csv.contains("Colazione"))
        assertTrue(csv.contains("Pranzo"))
        assertTrue(csv.contains("Cena"))
        assertTrue(csv.contains("Pasta"))
        assertTrue(csv.contains("Caffè"))
        assertTrue(csv.contains("Ingredienti"))
        assertTrue(csv.contains("\"Latte, intero\""))
        assertTrue(csv.contains("\"Pane \"\"bio\"\"\""))
    }

    @Test
    fun `json exports period days and ingredients`() {
        val root = JSONObject(PlanningExport.json(data, labels))

        assertEquals("1970-01-01T00:00:00Z", root.getString("exportedAt"))
        assertEquals("week", root.getString("view"))
        assertEquals("2026-01-01", root.getString("periodStart"))
        assertEquals("2026-01-03", root.getString("periodEnd"))
        val planning = root.getJSONArray("planning")
        assertEquals(3, planning.length())
        val firstDay = planning.getJSONObject(0)
        assertEquals("2026-01-01", firstDay.getString("date"))
        assertEquals(0, firstDay.getJSONArray("BREAKFAST").length())
        assertEquals("Pasta", firstDay.getJSONArray("DINNER").getString(0))
        val secondDay = planning.getJSONObject(1)
        assertEquals("Caffè", secondDay.getJSONArray("BREAKFAST").getString(0))
        val ingredients = root.getJSONArray("ingredients")
        assertEquals(2, ingredients.length())
        assertEquals("Latte, intero", ingredients.getString(0))
        assertEquals("Pane \"bio\"", ingredients.getString(1))
    }

    @Test
    fun `xlsx has planning and shopping sheets`() {
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(PlanningExport.xlsx(data, labels))).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }

        assertTrue(entries["xl/workbook.xml"].orEmpty().contains("Planning"))
        assertTrue(entries["xl/workbook.xml"].orEmpty().contains("Spesa"))
        assertTrue(entries["xl/worksheets/sheet1.xml"].orEmpty().contains("Pasta"))
        assertTrue(entries["xl/worksheets/sheet2.xml"].orEmpty().contains("Latte, intero"))
    }
}
