package com.example

import com.example.data.local.db.BatchEntity
import com.example.data.local.db.ProductEntity
import com.example.data.local.db.ProductWithBatches
import com.example.data.local.db.ShoppingListItemEntity
import com.example.util.ReorderEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListReorderTest {

    private fun product(
        id: String,
        name: String,
        minQty: Double? = null,
        batchesQty: List<Double> = emptyList(),
        supplier: String = "",
    ) = ProductWithBatches(
        product = ProductEntity(
            id = id,
            name = name,
            supplier = supplier,
            minQuantity = minQty,
            shop = "Shop",
        ),
        batches = batchesQty.mapIndexed { idx, q ->
            BatchEntity(
                id = "${id}_b$idx",
                productId = id,
                expiryDate = "2026-12-31",
                quantity = q,
                shop = "Shop",
            )
        },
    )

    @Test
    fun stockFinishedWithNoMinimum_autoAddsOne() {
        val suggestions = ReorderEvaluator.findSuggestions(
            products = listOf(product("p1", "Milk 1L", minQty = null, batchesQty = listOf(0.0))),
            existingUncheckedProductIds = emptySet(),
        )
        assertEquals(1, suggestions.size)
        assertEquals(ReorderEvaluator.REASON_OUT, suggestions.first().reason)
        assertEquals(1.0, suggestions.first().suggestedQuantity, 0.001)
    }

    @Test
    fun stockBelowMinimum_suggestsMissingAmount() {
        val suggestions = ReorderEvaluator.findSuggestions(
            products = listOf(product("p1", "Rice 1kg", minQty = 10.0, batchesQty = listOf(3.0, 2.0), supplier = "Metro")),
            existingUncheckedProductIds = emptySet(),
        )
        assertEquals(1, suggestions.size)
        assertEquals(ReorderEvaluator.REASON_LOW, suggestions.first().reason)
        assertEquals(5.0, suggestions.first().suggestedQuantity, 0.001)
        assertEquals("Metro", suggestions.first().note)
    }

    @Test
    fun stockAtOrAboveMinimum_doesNotAutoAdd() {
        val suggestions = ReorderEvaluator.findSuggestions(
            products = listOf(
                product("p1", "Sugar", minQty = 5.0, batchesQty = listOf(5.0)),
                product("p2", "Tea", minQty = 3.0, batchesQty = listOf(6.0)),
            ),
            existingUncheckedProductIds = emptySet(),
        )
        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun noBatchesAndNoMinimum_doesNotAutoAdd() {
        val suggestions = ReorderEvaluator.findSuggestions(
            products = listOf(product("p1", "New Item", minQty = null, batchesQty = emptyList())),
            existingUncheckedProductIds = emptySet(),
        )
        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun existingUncheckedItem_isNotDuplicated() {
        val suggestions = ReorderEvaluator.findSuggestions(
            products = listOf(product("p1", "Milk 1L", minQty = 5.0, batchesQty = listOf(0.0))),
            existingUncheckedProductIds = setOf("p1"),
        )
        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun formatShareText_includesOnlyPendingItems() {
        val text = ReorderEvaluator.formatShareText(
            title = "Shopping list",
            items = listOf(
                ShoppingListItemEntity(id = "1", name = "Milk", quantityNeeded = 2.0, note = "Dairy", isChecked = false, shop = "Shop"),
                ShoppingListItemEntity(id = "2", name = "Bread", quantityNeeded = 1.0, isChecked = true, shop = "Shop"),
            ),
            emptyHint = "Nothing to buy",
        )
        assertTrue(text.contains("1. Milk — Qty 2 (Dairy)"))
        assertTrue(!text.contains("Bread"))
    }
}
