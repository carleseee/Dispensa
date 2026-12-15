package com.carlese.dispensa.app

import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.util.shoppingItemOrder
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingOrderTest {

    private fun item(
        name: String,
        checked: Boolean = false,
        seconds: Long? = null,
        nanos: Int = 0,
        sortIndex: Int = 0,
        position: Int? = null
    ) = ShoppingItem(
        id = name,
        name = name,
        checked = checked,
        sortIndex = sortIndex,
        position = position,
        createdAt = seconds?.let { Timestamp(it, nanos) }
    )

    @Test
    fun newItemsAreAppendedAfterOlderOnes() {
        val items = listOf(
            item("Pane", seconds = 200),
            item("Acqua", seconds = 100),
            item("Zucchero", seconds = 300)
        )

        val sorted = items.sortedWith(shoppingItemOrder)

        assertEquals(listOf("Acqua", "Pane", "Zucchero"), sorted.map { it.name })
    }

    @Test
    fun checkedItemsStayBelowActiveItems() {
        val items = listOf(
            item("Comprato", checked = true, seconds = 100),
            item("Dopo", seconds = 300),
            item("Prima", seconds = 200)
        )

        val sorted = items.sortedWith(shoppingItemOrder)

        assertEquals(listOf("Prima", "Dopo", "Comprato"), sorted.map { it.name })
    }

    @Test
    fun sameBatchKeepsIngredientOrder() {
        val items = listOf(
            item("Pomodori", seconds = 500, sortIndex = 2),
            item("Guanciale", seconds = 500, sortIndex = 0),
            item("Pecorino", seconds = 500, sortIndex = 1)
        )

        val sorted = items.sortedWith(shoppingItemOrder)

        assertEquals(listOf("Guanciale", "Pecorino", "Pomodori"), sorted.map { it.name })
    }

    @Test
    fun sameTimestampAndIndexFallsBackToName() {
        val items = listOf(
            item("Pane", seconds = 100),
            item("Acqua", seconds = 100)
        )

        val sorted = items.sortedWith(shoppingItemOrder)

        assertEquals(listOf("Acqua", "Pane"), sorted.map { it.name })
    }

    @Test
    fun legacyItemsWithoutDateComeBeforeDatedOnes() {
        val items = listOf(
            item("Nuovo", seconds = 100),
            item("Legacy")
        )

        val sorted = items.sortedWith(shoppingItemOrder)

        assertEquals(listOf("Legacy", "Nuovo"), sorted.map { it.name })
    }

    @Test
    fun manualPositionOverridesCreationTime() {
        val items = listOf(
            item("Prima", seconds = 100, position = 1),
            item("Seconda", seconds = 200, position = 0),
            item("Terza", seconds = 300, position = 2)
        )

        val sorted = items.sortedWith(shoppingItemOrder)

        assertEquals(listOf("Seconda", "Prima", "Terza"), sorted.map { it.name })
    }

    @Test
    fun newUnpositionedItemGoesAfterReorderedItems() {
        val items = listOf(
            item("Nuovo", seconds = 400),
            item("Vecchio", seconds = 100, position = 5)
        )

        val sorted = items.sortedWith(shoppingItemOrder)

        assertEquals(listOf("Vecchio", "Nuovo"), sorted.map { it.name })
    }
}
