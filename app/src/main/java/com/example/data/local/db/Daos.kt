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

    @Query("SELECT * FROM batches WHERE product_id = :productId")
    suspend fun getBatchesForProduct(productId: String): List<BatchEntity>

    @Query("SELECT * FROM batches WHERE id = :batchId LIMIT 1")
    suspend fun getById(batchId: String): BatchEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(batch: BatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(batches: List<BatchEntity>)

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

    @Query("SELECT * FROM movements WHERE batch_id = :batchId ORDER BY created_at DESC")
    suspend fun getMovementsForBatch(batchId: String): List<MovementEntity>

    @Query("SELECT * FROM movements WHERE batch_id IN (:batchIds) ORDER BY created_at DESC")
    suspend fun getMovementsForBatches(batchIds: List<String>): List<MovementEntity>

    @Query(
        """
        SELECT m.* FROM movements m
        INNER JOIN batches b ON b.id = m.batch_id
        WHERE b.product_id = :productId
        ORDER BY m.created_at DESC
        """
    )
    fun observeMovementsForProduct(productId: String): Flow<List<MovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: MovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movements: List<MovementEntity>)
}

@Dao
interface ShoppingListDao {
    @Query("SELECT * FROM shopping_items WHERE shop = :shop ORDER BY is_checked ASC, updated_at DESC")
    fun observeByShop(shop: String): Flow<List<ShoppingListItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE shop = :shop")
    suspend fun getAllByShop(shop: String): List<ShoppingListItemEntity>

    @Query("SELECT * FROM shopping_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ShoppingListItemEntity?

    @Query("SELECT * FROM shopping_items WHERE shop = :shop AND product_id = :productId AND is_checked = 0 LIMIT 1")
    suspend fun findUncheckedByProduct(shop: String, productId: String): ShoppingListItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ShoppingListItemEntity)

    @Update
    suspend fun update(item: ShoppingListItemEntity)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM shopping_items WHERE shop = :shop AND is_checked = 1")
    suspend fun clearChecked(shop: String)
}
