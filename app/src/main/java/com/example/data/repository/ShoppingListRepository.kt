package com.example.data.repository

import com.example.data.local.db.ProductWithBatches
import com.example.data.local.db.ShoppingListDao
import com.example.data.local.db.ShoppingListItemEntity
import com.example.util.ReorderEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class ShoppingListRepository(
    private val shoppingListDao: ShoppingListDao,
) {
    fun observeByShop(shop: String): Flow<List<ShoppingListItemEntity>> =
        shoppingListDao.observeByShop(shop)

    /**
     * Automatically adds products whose stock is finished or below their set minimum quantity.
     * Skips products that already have an unchecked entry on the shopping list to avoid duplicates.
     */
    suspend fun syncAutoReorderItems(
        shop: String,
        products: List<ProductWithBatches>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            if (shop.isBlank() || products.isEmpty()) return@runCatching 0

            val existingUnchecked = shoppingListDao.getAllByShop(shop)
                .filter { !it.isChecked && it.productId != null }
                .mapNotNull { it.productId }
                .toSet()

            val suggestions = ReorderEvaluator.findSuggestions(
                products = products,
                existingUncheckedProductIds = existingUnchecked,
            )

            val now = System.currentTimeMillis()
            suggestions.forEach { suggestion ->
                shoppingListDao.insert(
                    ShoppingListItemEntity(
                        id = UUID.randomUUID().toString(),
                        productId = suggestion.productId,
                        name = suggestion.productName,
                        quantityNeeded = suggestion.suggestedQuantity,
                        note = suggestion.note,
                        isChecked = false,
                        isAutoAdded = true,
                        autoReason = suggestion.reason,
                        shop = shop,
                        createdAt = now,
                        updatedAt = now,
                    )
                )
            }
            suggestions.size
        }
    }

    suspend fun saveItem(
        existingId: String?,
        shop: String,
        nameInput: String,
        quantityInput: String,
        noteInput: String,
    ): Result<ShoppingListItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val name = nameInput.trim()
            if (name.isEmpty()) {
                throw IllegalArgumentException("Please enter an item name.")
            }
            val qty = quantityInput.trim().toDoubleOrNull()
                ?: throw IllegalArgumentException("Please type a number like 1, 2, or 5.")
            if (qty <= 0.0) {
                throw IllegalArgumentException("Quantity must be more than 0.")
            }
            val note = noteInput.trim()
            val now = System.currentTimeMillis()

            if (existingId == null) {
                val entity = ShoppingListItemEntity(
                    id = UUID.randomUUID().toString(),
                    productId = null,
                    name = name,
                    quantityNeeded = qty,
                    note = note,
                    isChecked = false,
                    isAutoAdded = false,
                    autoReason = null,
                    shop = shop,
                    createdAt = now,
                    updatedAt = now,
                )
                shoppingListDao.insert(entity)
                entity
            } else {
                val existing = shoppingListDao.getById(existingId)
                    ?: throw IllegalStateException("Shopping item not found.")
                val updated = existing.copy(
                    name = name,
                    quantityNeeded = qty,
                    note = note,
                    updatedAt = now,
                )
                shoppingListDao.update(updated)
                updated
            }
        }
    }

    suspend fun toggleChecked(item: ShoppingListItemEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                shoppingListDao.update(
                    item.copy(
                        isChecked = !item.isChecked,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
        }

    suspend fun deleteItem(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            shoppingListDao.deleteById(id)
        }
    }

    suspend fun clearChecked(shop: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            shoppingListDao.clearChecked(shop)
        }
    }
}
