package com.carlese.dispensa.app

import com.carlese.dispensa.app.ui.components.formatQty
import org.junit.Assert.assertEquals
import org.junit.Test

class QuantityFormatTest {

    @Test
    fun keepsCommonKitchenFractions() {
        assertEquals("1/4 cucchiaino", formatQty(0.25, "cucchiaino"))
        assertEquals("1/2 tazza", formatQty(0.5, "tazza"))
        assertEquals("1/3 cucchiaino", formatQty(1.0 / 3.0, "cucchiaino"))
        assertEquals("1/8 cucchiaino", formatQty(0.125, "cucchiaino"))
        assertEquals("1 1/2 cucchiaio", formatQty(1.5, "cucchiaio"))
        assertEquals("3 pz", formatQty(3.0, "pz"))
    }
}
