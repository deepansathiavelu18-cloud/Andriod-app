package com.example.data.repository

import com.example.data.local.db.BatchDao
import com.example.data.local.db.BatchEntity
import com.example.data.local.db.ProductDao
import com.example.data.local.db.ProductEntity
import com.example.data.local.db.ProductWithBatches
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class StockRepository(
    private val productDao: ProductDao,
    private val batchDao: BatchDao,
) {
    fun observeProductsWithBatches(shop: String): Flow<List<ProductWithBatches>> =
        productDao.observeProductsWithBatches(shop)

    fun observeProductWithBatches(productId: String): Flow<ProductWithBatches?> =
        productDao.observeProductWithBatches(productId)

    suspend fun getProductById(productId: String): ProductEntity? = withContext(Dispatchers.IO) {
        productDao.getById(productId)
    }

    suspend fun getBatchById(batchId: String): BatchEntity? = withContext(Dispatchers.IO) {
        batchDao.getById(batchId)
    }

    suspend fun findProductByBarcode(shop: String, barcode: String): ProductEntity? =
        withContext(Dispatchers.IO) {
            val cleaned = barcode.trim()
            if (cleaned.isEmpty() || shop.isBlank()) null
            else productDao.findByBarcode(shop, cleaned)
        }

    suspend fun saveProduct(
        existingId: String?,
        shop: String,
        barcodeInput: String,
        nameInput: String,
        categoryInput: String,
        supplierInput: String,
    ): Result<ProductEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val name = nameInput.trim()
            if (name.isEmpty()) {
                throw IllegalArgumentException("Product name is required.")
            }

            val barcode = barcodeInput.trim().ifEmpty { null }
            val category = categoryInput.trim()
            val supplier = supplierInput.trim()

            if (barcode != null) {
                val existingWithBarcode = productDao.findByBarcode(shop, barcode)
                if (existingWithBarcode != null && existingWithBarcode.id != existingId) {
                    throw IllegalArgumentException("A product with barcode \"$barcode\" already exists in this shop.")
                }
            }

            val now = System.currentTimeMillis()
            if (existingId == null) {
                val entity = ProductEntity(
                    id = UUID.randomUUID().toString(),
                    barcode = barcode,
                    name = name,
                    category = category,
                    supplier = supplier,
                    shop = shop,
                    createdAt = now,
                    updatedAt = now,
                )
                productDao.insert(entity)
                entity
            } else {
                val current = productDao.getById(existingId)
                    ?: throw IllegalStateException("Product was not found.")
                val updated = current.copy(
                    barcode = barcode,
                    name = name,
                    category = category,
                    supplier = supplier,
                    updatedAt = now,
                )
                productDao.update(updated)
                updated
            }
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            productDao.deleteById(productId)
        }
    }

    suspend fun saveBatch(
        existingId: String?,
        productId: String,
        shop: String,
        batchNumberInput: String,
        expiryDateIso: String,
        quantityInput: String,
        locationInput: String,
        costInput: String,
    ): Result<BatchEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val expiry = expiryDateIso.trim()
            if (!ISO_DATE_REGEX.matches(expiry)) {
                throw IllegalArgumentException("Expiry date is required.")
            }

            val quantity = quantityInput.trim().toDoubleOrNull()
                ?: throw IllegalArgumentException("Enter a valid quantity.")
            if (quantity < 0.0) {
                throw IllegalArgumentException("Quantity cannot be negative.")
            }

            val costTrimmed = costInput.trim()
            val cost = if (costTrimmed.isEmpty()) {
                null
            } else {
                val parsed = costTrimmed.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Enter a valid cost amount.")
                if (parsed < 0.0) {
                    throw IllegalArgumentException("Cost cannot be negative.")
                }
                parsed
            }

            val batchNumber = batchNumberInput.trim().ifEmpty { null }
            val location = locationInput.trim()
            val now = System.currentTimeMillis()

            if (existingId == null) {
                val entity = BatchEntity(
                    id = UUID.randomUUID().toString(),
                    productId = productId,
                    batchNumber = batchNumber,
                    expiryDate = expiry,
                    quantity = quantity,
                    location = location,
                    cost = cost,
                    shop = shop,
                    createdAt = now,
                    updatedAt = now,
                )
                batchDao.insert(entity)
                entity
            } else {
                val current = batchDao.getById(existingId)
                    ?: throw IllegalStateException("Batch was not found.")
                val updated = current.copy(
                    batchNumber = batchNumber,
                    expiryDate = expiry,
                    quantity = quantity,
                    location = location,
                    cost = cost,
                    updatedAt = now,
                )
                batchDao.update(updated)
                updated
            }
        }
    }

    suspend fun deleteBatch(batchId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            batchDao.deleteById(batchId)
        }
    }

    companion object {
        private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    }
}
