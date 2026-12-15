package com.carlese.dispensa.app.util

import com.carlese.dispensa.app.data.model.ShoppingItem

/**
 * Shopping list display order: active items first, then bought items. Inside each group,
 * manually dragged items follow their [ShoppingItem.position]; the others keep the order
 * they were added in (oldest first, newest last). Items added together in the same batch
 * are ordered by [ShoppingItem.sortIndex].
 */
val shoppingItemOrder: Comparator<ShoppingItem> =
    compareBy<ShoppingItem> { it.checked }
        .thenBy { it.position ?: Int.MAX_VALUE }
        .thenBy { it.createdAt?.seconds ?: Long.MIN_VALUE }
        .thenBy { it.createdAt?.nanoseconds ?: Int.MIN_VALUE }
        .thenBy { it.sortIndex }
        .thenBy { it.name.lowercase() }
