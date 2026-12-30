package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.db.ActiveBatchOption
import com.example.data.local.db.BatchDao
import com.example.data.local.db.FreshShelfDatabase
import com.example.data.local.db.MovementDao
import com.example.data.local.db.MovementEntity
import com.example.data.local.db.WasteEntryRow
import com.example.data.model.MovementType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class ProductWasteSummary(
    val productId: String,
    val productName: String,
    val totalQuantity: Double,
    val totalCost: Double,
    val entryCount: Int,
)

data class MonthlyWasteReport(
    val totalQuantity: Double = 0.0,
    val totalCost: Double = 0.0,
    val hasMissingCost: Boolean = false,
    val topProducts: List<ProductWasteSummary> = emptyList(),
    val entries: List<WasteEntryRow> = emptyList(),
)

class WasteReportRepository(
    private val database: FreshShelfDatabase,
    private val batchDao: BatchDao = database.batchDao(),
    private val movementDao: MovementDao = database.movementDao(),
) {
    fun observeAvailableBatches(shop: String): Flow<List<ActiveBatchOption>> =
        batchDao.observeAvailableBatches(shop)

    fun observeMonthlyWasteReport(
        shop: String,
        startMillis: Long,
        endMillis: Long,
    ): Flow<MonthlyWasteReport> =
        movementDao.observeWasteForRange(shop, startMillis, endMillis).map { rows ->
            val totalQty = rows.sumOf { it.quantity }
            val totalCost = rows.sumOf { it.quantity * (it.unitCost ?: 0.0) }
            val hasMissingCost = rows.any { it.unitCost == null }

            val topProducts = rows
                .groupBy { it.productId }
                .map { (productId, items) ->
                    ProductWasteSummary(
                        productId = productId,
                        productName = items.first().productName,
                        totalQuantity = items.sumOf { it.quantity },
                        totalCost = items.sumOf { it.quantity * (it.unitCost ?: 0.0) },
                        entryCount = items.size,
                    )
                }
                .sortedWith(
                    compareByDescending<ProductWasteSummary> { it.totalCost }
                        .thenByDescending { it.totalQuantity }
                        .thenBy { it.productName.lowercase() }
                )
                .take(5)

            MonthlyWasteReport(
                totalQuantity = totalQty,
                totalCost = totalCost,
                hasMissingCost = hasMissingCost,
                topProducts = topProducts,
                entries = rows,
            )
        }

    suspend fun recordWaste(
        shop: String,
        recordedByUserId: String,
        batchId: String,
        quantityInput: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val quantity = quantityInput.trim().toDoubleOrNull()
                ?: throw IllegalArgumentException("Enter a valid quantity.")
            if (quantity <= 0.0) {
                throw IllegalArgumentException("Quantity wasted must be greater than zero.")
            }

            database.withTransaction {
                val batch = batchDao.getById(batchId)
                    ?: throw IllegalStateException("Selected batch was not found.")
                if (batch.shop != shop) {
                    throw IllegalStateException("Batch does not belong to this shop.")
                }

                val existingMovements = movementDao.getMovementsForBatch(batchId).toMutableList()
                if (existingMovements.isEmpty() && batch.quantity > 0.0) {
                    val opening = MovementEntity(
                        id = UUID.randomUUID().toString(),
                        batchId = batch.id,
                        type = MovementType.STOCK_IN.wireValue,
                        quantity = batch.quantity,
                        recordedBy = recordedByUserId,
                        shop = shop,
                        createdAt = batch.createdAt,
                    )
                    movementDao.insert(opening)
                    existingMovements.add(opening)
                }

                com.example.util.StockMovementEngine
                    .validateMovementAddition(existingMovements, MovementType.WASTED, quantity)
                    .getOrThrow()

                val wasteMovement = MovementEntity(
                    id = UUID.randomUUID().toString(),
                    batchId = batch.id,
                    type = MovementType.WASTED.wireValue,
                    quantity = quantity,
                    recordedBy = recordedByUserId,
                    shop = shop,
                    createdAt = timestampMillis,
                )
                movementDao.insert(wasteMovement)
                existingMovements.add(wasteMovement)

                val newBalance = com.example.util.StockMovementEngine
                    .calculateQuantityFromMovements(existingMovements)

                batchDao.update(
                    batch.copy(
                        quantity = newBalance,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }
}
