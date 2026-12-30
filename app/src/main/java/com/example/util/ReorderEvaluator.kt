package com.example.util

import com.example.data.local.db.ProductWithBatches
import com.example.data.local.db.ShoppingListItemEntity
import kotlin.math.ceil

data class ReorderSuggestion(
    val productId: String,
    val productName: String,
    val suggestedQuantity: Double,
    val reason: String, // "out" or "low"
    val note: String,
)

/**
 * Pure, testable evaluator that decides when a product should be added
 * automatically to the Shopping & Reorder List:
 * - Out of stock: product has at least one batch recorded and total quantity <= 0
 * - Below minimum: product has a minimum quantity > 0 and total quantity < minQuantity
 */
object ReorderEvaluator {
    const val REASON_OUT = "out"
    const val REASON_LOW = "low"

    fun findSuggestions(
        products: List<ProductWithBatches>,
        existingUncheckedProductIds: Set<String>,
    ): List<ReorderSuggestion> = products.mapNotNull { item ->
        val product = item.product
        if (product.id in existingUncheckedProductIds) return@mapNotNull null

        val totalQty = item.batches.sumOf { it.quantity }
        val minQty = product.minQuantity

        val reason = when {
            minQty != null && minQty > 0.0 && totalQty <= 0.0 -> REASON_OUT
            minQty != null && minQty > 0.0 && totalQty < minQty -> REASON_LOW
            item.batches.isNotEmpty() && totalQty <= 0.0 -> REASON_OUT
            else -> return@mapNotNull null
        }

        val suggestedQty = if (minQty != null && minQty > totalQty) {
            ceil(minQty - totalQty).coerceAtLeast(1.0)
        } else {
            1.0
        }

        ReorderSuggestion(
            productId = product.id,
            productName = product.name,
            suggestedQuantity = suggestedQty,
            reason = reason,
            note = product.supplier.trim(),
        )
    }

    fun formatShareText(
        title: String,
        items: List<ShoppingListItemEntity>,
        emptyHint: String,
    ): String {
        val pending = items.filter { !it.isChecked }
        if (pending.isEmpty()) return "$title\n$emptyHint"

        val lines = pending.mapIndexed { index, item ->
            val qty = StockFormatters.formatQuantity(item.quantityNeeded)
            val noteSuffix = if (item.note.isNotBlank()) " (${item.note.trim()})" else ""
            "${index + 1}. ${item.name} — Qty $qty$noteSuffix"
        }
        return (listOf(title, "") + lines).joinToString("\n")
    }
}
