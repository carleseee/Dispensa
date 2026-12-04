package com.carlese.dispensa.app

import android.content.Context
import com.carlese.dispensa.app.data.repository.FrequentProductsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FrequentProductsStoreTest {

    private fun context(): Context = RuntimeEnvironment.getApplication()

    private fun clear() {
        context().getSharedPreferences("dispensa_frequent_products", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `top returns the most frequently added products`() {
        clear()
        val ctx = context()
        repeat(3) { FrequentProductsStore.record(ctx, "Latte", 1.0, "L", 1.0) }
        repeat(2) { FrequentProductsStore.record(ctx, "Pane", 2.0, "pz", 1.0) }
        FrequentProductsStore.record(ctx, "Uova", 6.0, "pz", 1.0)

        val top = FrequentProductsStore.top(ctx, 2)
        assertEquals(listOf("Latte", "Pane"), top.map { it.name })
        assertEquals(3, top.first().count)
        assertEquals("pz", top[1].unit)
        assertEquals(2.0, top[1].quantity, 0.001)
    }

    @Test
    fun `updating a product keeps a single entry with latest values`() {
        clear()
        val ctx = context()
        FrequentProductsStore.record(ctx, "Latte", 1.0, "L", 1.0)
        FrequentProductsStore.record(ctx, "latte", 2.0, "pz", 1.0)

        val top = FrequentProductsStore.top(ctx, 5)
        assertEquals(1, top.size)
        assertEquals("Latte", top.first().name)
        assertEquals(2, top.first().count)
        assertEquals("pz", top.first().unit)
    }

    @Test
    fun `blank names are ignored`() {
        clear()
        val ctx = context()
        FrequentProductsStore.record(ctx, "   ", 1.0, "pz", 1.0)
        assertTrue(FrequentProductsStore.top(ctx, 5).isEmpty())
    }

    @Test
    fun `remove deletes a frequent product case-insensitively`() {
        clear()
        val ctx = context()
        FrequentProductsStore.record(ctx, "Latte", 1.0, "L", 1.0)
        FrequentProductsStore.record(ctx, "Pane", 1.0, "pz", 1.0)

        FrequentProductsStore.remove(ctx, "LATTE")

        val top = FrequentProductsStore.top(ctx, 5)
        assertEquals(listOf("Pane"), top.map { it.name })
    }
}
