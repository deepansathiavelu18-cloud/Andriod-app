package com.example.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class WasteEntryRow(
    @ColumnInfo(name = "movement_id") val movementId: String,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "product_name") val productName: String,
    @ColumnInfo(name = "batch_id") val batchId: String,
    @ColumnInfo(name = "batch_number") val batchNumber: String?,
    val quantity: Double,
    @ColumnInfo(name = "unit_cost") val unitCost: Double?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

data class ActiveBatchOption(
    @ColumnInfo(name = "batch_id") val batchId: String,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "product_name") val productName: String,
    @ColumnInfo(name = "batch_number") val batchNumber: String?,
    @ColumnInfo(name = "expiry_date") val expiryDate: String,
    val quantity: Double,
    val cost: Double?,
)

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE phone_number = :phoneNumber LIMIT 1")
    suspend fun getByPhone(phoneNumber: String): UserEntity?

    @Query("SELECT * FROM users WHERE shop = :shop ORDER BY name ASC")
    fun observeUsersByShop(shop: String): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)
}

@Dao
interface ProductDao {
    @Transaction
    @Query("SELECT * FROM products WHERE shop = :shop ORDER BY name COLLATE NOCASE ASC")
    fun observeProductsWithBatches(shop: String): Flow<List<ProductWithBatches>>

    @Transaction
    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    fun observeProductWithBatches(productId: String): Flow<ProductWithBatches?>

    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    suspend fun getById(productId: String): ProductEntity?

    @Query("SELECT * FROM products WHERE shop = :shop AND barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(shop: String, barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity)

    @Update
    suspend fun update(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteById(productId: String)
}

@Dao
interface BatchDao {
    @Query("SELECT * FROM batches WHERE product_id = :productId ORDER BY expiry_date ASC, created_at ASC")
    fun observeBatchesForProduct(productId: String): Flow<List<BatchEntity>>

    @Query(
        """
        SELECT
            b.id AS batch_id,
            p.id AS product_id,
            p.name AS product_name,
            b.batch_number,
            b.expiry_date,
            b.quantity,
            b.cost
        FROM batches b
        INNER JOIN products p ON p.id = b.product_id
        WHERE b.shop = :shop AND b.quantity > 0
        ORDER BY p.name COLLATE NOCASE ASC, b.expiry_date ASC
        """
    )
    fun observeAvailableBatches(shop: String): Flow<List<ActiveBatchOption>>

    @Query("SELECT * FROM batches WHERE id = :batchId LIMIT 1")
    suspend fun getById(batchId: String): BatchEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(batch: BatchEntity)

    @Update
    suspend fun update(batch: BatchEntity)

    @Query("DELETE FROM batches WHERE id = :batchId")
    suspend fun deleteById(batchId: String)
}

@Dao
interface MovementDao {
    @Query("SELECT * FROM movements WHERE shop = :shop ORDER BY created_at DESC")
    fun observeMovementsByShop(shop: String): Flow<List<MovementEntity>>

    @Query(
        """
        SELECT
            m.id AS movement_id,
            p.id AS product_id,
            p.name AS product_name,
            b.id AS batch_id,
            b.batch_number,
            m.quantity,
            b.cost AS unit_cost,
            m.created_at
        FROM movements m
        INNER JOIN batches b ON b.id = m.batch_id
        INNER JOIN products p ON p.id = b.product_id
        WHERE m.shop = :shop
          AND m.type = 'wasted'
          AND m.created_at >= :startMillis
          AND m.created_at < :endMillis
        ORDER BY m.created_at DESC
        """
    )
    fun observeWasteForRange(
        shop: String,
        startMillis: Long,
        endMillis: Long,
    ): Flow<List<WasteEntryRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: MovementEntity)
}
