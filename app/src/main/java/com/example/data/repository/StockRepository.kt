package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.db.BatchDao
import com.example.data.local.db.BatchEntity
import com.example.data.local.db.FreshShelfDatabase
import com.example.data.local.db.MovementDao
import com.example.data.local.db.MovementEntity
import com.example.data.local.db.ProductDao
import com.example.data.local.db.ProductEntity
import com.example.data.local.db.ProductWithBatches
import com.example.data.model.MovementType
import com.example.util.StockFormatters
import com.example.util.StockMovementEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

sealed interface DeleteSnapshot {
    val label: String

    data class Product(
        val product: ProductEntity,
        val batches: List<BatchEntity>,
        val movements: List<MovementEntity>,
    ) : DeleteSnapshot {
        override val label: String get() = product.name
    }

    data class Batch(
        val batch: BatchEntity,
        val movements: List<MovementEntity>,
        val productName: String,
    ) : DeleteSnapshot {
        override val label: String get() = productName
    }
}

class StockRepository(
    private val database: FreshShelfDatabase? = null,
    private val productDao: ProductDao,
    private val batchDao: BatchDao,
    private val movementDao: MovementDao? = null,
) {
    fun observeProductsWithBatches(shop: String): Flow<List<ProductWithBatches>> =
        productDao.observeProductsWithBatches(shop)

    fun observeProductWithBatches(productId: String): Flow<ProductWithBatches?> =
        productDao.observeProductWithBatches(productId)

    fun observeMovementsForProduct(productId: String): Flow<List<MovementEntity>>? =
        movementDao?.observeMovementsForProduct(productId)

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

    /**
     * Checks whether another batch for the same product already shares the same
     * batch number (when non-blank) or the same expiry date.
     */
    suspend fun findDuplicateBatch(
        productId: String,
        batchNumberInput: String,
        expiryDateIso: String,
        excludeBatchId: String? = null,
    ): BatchEntity? = withContext(Dispatchers.IO) {
        val normalizedNum = batchNumberInput.trim()
        val batches = batchDao.getBatchesForProduct(productId)
        batches.firstOrNull { batch ->
            if (batch.id == excludeBatchId) return@firstOrNull false
            val sameNumber = normalizedNum.isNotEmpty() &&
                !batch.batchNumber.isNullOrBlank() &&
                batch.batchNumber.trim().equals(normalizedNum, ignoreCase = true)
            val sameExpiry = expiryDateIso.isNotBlank() && batch.expiryDate == expiryDateIso.trim()
            sameNumber || (normalizedNum.isEmpty() && batch.batchNumber.isNullOrBlank() && sameExpiry)
        }
    }

    suspend fun saveQuickItemAndBatch(
        shop: String,
        nameInput: String,
        expiryDateIso: String,
        quantityInput: String,
        categoryInput: String,
        barcodeInput: String,
        supplierInput: String,
        batchNumberInput: String,
        locationInput: String,
        costInput: String,
        minQuantityInput: String = "",
        photoUri: String? = null,
        recordedByUserId: String = "",
    ): Result<ProductEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val name = nameInput.trim()
            if (name.isEmpty()) {
                throw IllegalArgumentException("Please enter a name for this item.")
            }
            val expiry = expiryDateIso.trim()
            if (!StockFormatters.isValidIsoDate(expiry)) {
                throw IllegalArgumentException("Please choose a valid calendar expiry date.")
            }
            val quantity = parseNonNegativeNumber(
                raw = quantityInput,
                emptyMsg = "Please enter a quantity.",
                negativeMsg = "Quantity cannot be less than 0.",
                invalidMsg = "Please type a number like 1, 2, or 5.",
            )
            val cost = parseOptionalNonNegativeNumber(
                raw = costInput,
                negativeMsg = "Cost cannot be less than 0.",
                invalidMsg = "Please type a valid amount like 50 or 12.50.",
            )
            val barcode = barcodeInput.trim().ifEmpty { null }
            if (barcode != null) {
                val existingWithBarcode = productDao.findByBarcode(shop, barcode)
                if (existingWithBarcode != null) {
                    throw IllegalArgumentException("Barcode \"$barcode\" is already saved for \"${existingWithBarcode.name}\".")
                }
            }
            val minQuantity = parseOptionalNonNegativeNumber(
                raw = minQuantityInput,
                negativeMsg = "Minimum stock cannot be less than 0.",
                invalidMsg = "Please type a number like 2, 5, or 10.",
            )

            val now = System.currentTimeMillis()
            val product = ProductEntity(
                id = UUID.randomUUID().toString(),
                barcode = barcode,
                name = name,
                category = categoryInput.trim(),
                supplier = supplierInput.trim(),
                minQuantity = minQuantity,
                photoUri = photoUri?.trim()?.ifEmpty { null },
                shop = shop,
                createdAt = now,
                updatedAt = now,
            )

            val initialMovements = if (quantity > 0.0 && recordedByUserId.isNotBlank() && movementDao != null) {
                listOf(
                    MovementEntity(
                        id = UUID.randomUUID().toString(),
                        batchId = "", // set below
                        type = MovementType.STOCK_IN.wireValue,
                        quantity = quantity,
                        recordedBy = recordedByUserId,
                        shop = shop,
                        createdAt = now,
                    )
                )
            } else {
                emptyList()
            }

            val batchId = UUID.randomUUID().toString()
            val movementsWithBatch = initialMovements.map { it.copy(batchId = batchId) }
            val computedQty = if (movementsWithBatch.isNotEmpty()) {
                StockMovementEngine.calculateQuantityFromMovements(movementsWithBatch)
            } else {
                quantity
            }

            val batch = BatchEntity(
                id = batchId,
                productId = product.id,
                batchNumber = batchNumberInput.trim().ifEmpty { null },
                expiryDate = expiry,
                quantity = computedQty,
                location = locationInput.trim(),
                cost = cost,
                shop = shop,
                createdAt = now,
                updatedAt = now,
            )

            val db = database
            val block: suspend () -> Unit = {
                productDao.insert(product)
                batchDao.insert(batch)
                if (movementsWithBatch.isNotEmpty() && movementDao != null) {
                    movementDao.insertAll(movementsWithBatch)
                }
            }
            if (db != null) db.withTransaction { block() } else block()
            product
        }
    }

    suspend fun saveProduct(
        existingId: String?,
        shop: String,
        barcodeInput: String,
        nameInput: String,
        categoryInput: String,
        supplierInput: String,
        minQuantityInput: String = "",
        photoUri: String? = null,
    ): Result<ProductEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val name = nameInput.trim()
            if (name.isEmpty()) {
                throw IllegalArgumentException("Please enter a name for this item.")
            }

            val barcode = barcodeInput.trim().ifEmpty { null }
            val category = categoryInput.trim()
            val supplier = supplierInput.trim()

            if (barcode != null) {
                val existingWithBarcode = productDao.findByBarcode(shop, barcode)
                if (existingWithBarcode != null && existingWithBarcode.id != existingId) {
                    throw IllegalArgumentException("Barcode \"$barcode\" is already saved for \"${existingWithBarcode.name}\".")
                }
            }

            val minQuantity = parseOptionalNonNegativeNumber(
                raw = minQuantityInput,
                negativeMsg = "Minimum stock cannot be less than 0.",
                invalidMsg = "Please type a number like 2, 5, or 10.",
            )

            val now = System.currentTimeMillis()
            if (existingId == null) {
                val entity = ProductEntity(
                    id = UUID.randomUUID().toString(),
                    barcode = barcode,
                    name = name,
                    category = category,
                    supplier = supplier,
                    minQuantity = minQuantity,
                    photoUri = photoUri?.trim()?.ifEmpty { null },
                    shop = shop,
                    createdAt = now,
                    updatedAt = now,
                )
                productDao.insert(entity)
                entity
            } else {
                val current = productDao.getById(existingId)
                    ?: throw IllegalStateException("Item was not found.")
                val updated = current.copy(
                    barcode = barcode,
                    name = name,
                    category = category,
                    supplier = supplier,
                    minQuantity = minQuantity,
                    photoUri = photoUri?.trim()?.ifEmpty { null },
                    updatedAt = now,
                )
                productDao.update(updated)
                updated
            }
        }
    }

    suspend fun deleteProductWithSnapshot(productId: String): Result<DeleteSnapshot.Product?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val product = productDao.getById(productId) ?: return@runCatching null
                val batches = batchDao.getBatchesForProduct(productId)
                val movements = if (batches.isNotEmpty() && movementDao != null) {
                    movementDao.getMovementsForBatches(batches.map { it.id })
                } else {
                    emptyList()
                }
                productDao.deleteById(productId)
                DeleteSnapshot.Product(product, batches, movements)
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
        recordedByUserId: String = "",
    ): Result<BatchEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val expiry = expiryDateIso.trim()
            if (!StockFormatters.isValidIsoDate(expiry)) {
                throw IllegalArgumentException("Please choose a valid calendar expiry date.")
            }

            val desiredQuantity = parseNonNegativeNumber(
                raw = quantityInput,
                emptyMsg = "Please enter a quantity.",
                negativeMsg = "Quantity cannot be less than 0.",
                invalidMsg = "Please type a number like 1, 2, or 5.",
            )

            val cost = parseOptionalNonNegativeNumber(
                raw = costInput,
                negativeMsg = "Cost cannot be less than 0.",
                invalidMsg = "Please type a valid amount like 50 or 12.50.",
            )

            val batchNumber = batchNumberInput.trim().ifEmpty { null }
            val location = locationInput.trim()
            val now = System.currentTimeMillis()

            val db = database
            val block: suspend () -> BatchEntity = {
                if (existingId == null) {
                    val batchId = UUID.randomUUID().toString()
                    val mDao = movementDao
                    val movements = if (desiredQuantity > 0.0 && recordedByUserId.isNotBlank() && mDao != null) {
                        listOf(
                            MovementEntity(
                                id = UUID.randomUUID().toString(),
                                batchId = batchId,
                                type = MovementType.STOCK_IN.wireValue,
                                quantity = desiredQuantity,
                                recordedBy = recordedByUserId,
                                shop = shop,
                                createdAt = now,
                            )
                        )
                    } else {
                        emptyList()
                    }
                    val computedQty = if (movements.isNotEmpty()) {
                        StockMovementEngine.calculateQuantityFromMovements(movements)
                    } else {
                        desiredQuantity
                    }
                    val entity = BatchEntity(
                        id = batchId,
                        productId = productId,
                        batchNumber = batchNumber,
                        expiryDate = expiry,
                        quantity = computedQty,
                        location = location,
                        cost = cost,
                        shop = shop,
                        createdAt = now,
                        updatedAt = now,
                    )
                    batchDao.insert(entity)
                    if (movements.isNotEmpty() && mDao != null) {
                        mDao.insertAll(movements)
                    }
                    entity
                } else {
                    val current = batchDao.getById(existingId)
                        ?: throw IllegalStateException("Batch was not found.")
                    val mDao = movementDao
                    val finalQty = if (mDao != null && recordedByUserId.isNotBlank()) {
                        // Seed legacy pre-movement batches with an opening stock_in row so balance always replays cleanly.
                        val existingMovements = mDao.getMovementsForBatch(existingId).toMutableList()
                        if (existingMovements.isEmpty() && current.quantity > 0.0) {
                            val opening = MovementEntity(
                                id = UUID.randomUUID().toString(),
                                batchId = existingId,
                                type = MovementType.STOCK_IN.wireValue,
                                quantity = current.quantity,
                                recordedBy = recordedByUserId,
                                shop = current.shop,
                                createdAt = current.createdAt,
                            )
                            mDao.insert(opening)
                            existingMovements.add(opening)
                        }
                        val currentBalance = StockMovementEngine.calculateQuantityFromMovements(existingMovements)
                        val delta = desiredQuantity - currentBalance
                        if (abs(delta) > 1e-6) {
                            val adjType = if (delta > 0) MovementType.ADJUSTMENT_IN else MovementType.ADJUSTMENT_OUT
                            val adjQty = abs(delta)
                            StockMovementEngine.validateMovementAddition(existingMovements, adjType, adjQty)
                                .getOrThrow()
                            val adj = MovementEntity(
                                id = UUID.randomUUID().toString(),
                                batchId = existingId,
                                type = adjType.wireValue,
                                quantity = adjQty,
                                recordedBy = recordedByUserId,
                                shop = current.shop,
                                createdAt = now,
                            )
                            mDao.insert(adj)
                            existingMovements.add(adj)
                        }
                        StockMovementEngine.calculateQuantityFromMovements(existingMovements)
                    } else {
                        desiredQuantity.coerceAtLeast(0.0)
                    }

                    val updated = current.copy(
                        batchNumber = batchNumber,
                        expiryDate = expiry,
                        quantity = finalQty,
                        location = location,
                        cost = cost,
                        updatedAt = now,
                    )
                    batchDao.update(updated)
                    updated
                }
            }
            if (db != null) db.withTransaction { block() } else block()
        }
    }

    /**
     * Records a stock movement (sold, used, returned, wasted, stock_in) inside a transaction
     * and recomputes the batch quantity strictly from recorded movements, never allowing < 0.
     */
    suspend fun recordMovement(
        shop: String,
        recordedByUserId: String,
        batchId: String,
        type: MovementType,
        quantityInput: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ): Result<BatchEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val mDao = movementDao ?: throw IllegalStateException("Movement storage is unavailable.")
            val qty = parseNonNegativeNumber(
                raw = quantityInput,
                emptyMsg = "Please enter a quantity.",
                negativeMsg = "Quantity cannot be less than 0.",
                invalidMsg = "Please type a valid number.",
            )
            if (qty <= 0.0) {
                throw IllegalArgumentException("Quantity must be greater than 0.")
            }

            val block: suspend () -> BatchEntity = {
                val batch = batchDao.getById(batchId)
                    ?: throw IllegalStateException("Batch was not found.")
                if (batch.shop != shop) {
                    throw IllegalStateException("Batch does not belong to this workspace.")
                }

                val existingMovements = mDao.getMovementsForBatch(batchId).toMutableList()
                if (existingMovements.isEmpty() && batch.quantity > 0.0) {
                    val opening = MovementEntity(
                        id = UUID.randomUUID().toString(),
                        batchId = batchId,
                        type = MovementType.STOCK_IN.wireValue,
                        quantity = batch.quantity,
                        recordedBy = recordedByUserId,
                        shop = shop,
                        createdAt = batch.createdAt,
                    )
                    mDao.insert(opening)
                    existingMovements.add(opening)
                }

                StockMovementEngine.validateMovementAddition(existingMovements, type, qty).getOrThrow()

                val newMovement = MovementEntity(
                    id = UUID.randomUUID().toString(),
                    batchId = batchId,
                    type = type.wireValue,
                    quantity = qty,
                    recordedBy = recordedByUserId,
                    shop = shop,
                    createdAt = timestampMillis,
                )
                mDao.insert(newMovement)
                existingMovements.add(newMovement)

                val newBalance = StockMovementEngine.calculateQuantityFromMovements(existingMovements)
                val updated = batch.copy(quantity = newBalance, updatedAt = System.currentTimeMillis())
                batchDao.update(updated)
                updated
            }

            val db = database
            if (db != null) db.withTransaction { block() } else block()
        }
    }

    suspend fun deleteBatchWithSnapshot(batchId: String): Result<DeleteSnapshot.Batch?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val batch = batchDao.getById(batchId) ?: return@runCatching null
                val productName = productDao.getById(batch.productId)?.name.orEmpty()
                val movements = movementDao?.getMovementsForBatch(batchId).orEmpty()
                batchDao.deleteById(batchId)
                DeleteSnapshot.Batch(batch, movements, productName)
            }
        }

    suspend fun deleteBatch(batchId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            batchDao.deleteById(batchId)
        }
    }

    suspend fun restoreSnapshot(snapshot: DeleteSnapshot): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val block: suspend () -> Unit = {
                    when (snapshot) {
                        is DeleteSnapshot.Product -> {
                            productDao.insert(snapshot.product)
                            if (snapshot.batches.isNotEmpty()) {
                                batchDao.insertAll(snapshot.batches)
                            }
                            if (snapshot.movements.isNotEmpty() && movementDao != null) {
                                movementDao.insertAll(snapshot.movements)
                            }
                        }

                        is DeleteSnapshot.Batch -> {
                            batchDao.insert(snapshot.batch)
                            if (snapshot.movements.isNotEmpty() && movementDao != null) {
                                movementDao.insertAll(snapshot.movements)
                            }
                        }
                    }
                }
                val db = database
                if (db != null) db.withTransaction { block() } else block()
            }
        }

    private fun parseNonNegativeNumber(
        raw: String,
        emptyMsg: String,
        negativeMsg: String,
        invalidMsg: String,
    ): Double {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException(emptyMsg)
        val parsed = trimmed.toDoubleOrNull() ?: throw IllegalArgumentException(invalidMsg)
        if (!parsed.isFinite()) throw IllegalArgumentException(invalidMsg)
        if (parsed < 0.0) throw IllegalArgumentException(negativeMsg)
        return parsed
    }

    private fun parseOptionalNonNegativeNumber(
        raw: String,
        negativeMsg: String,
        invalidMsg: String,
    ): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parsed = trimmed.toDoubleOrNull() ?: throw IllegalArgumentException(invalidMsg)
        if (!parsed.isFinite()) throw IllegalArgumentException(invalidMsg)
        if (parsed < 0.0) throw IllegalArgumentException(negativeMsg)
        return parsed
    }
}
