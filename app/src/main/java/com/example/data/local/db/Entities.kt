package com.example.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["phone_number"], unique = true),
        Index(value = ["shop"]),
    ],
)
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "phone_number") val phoneNumber: String,
    val role: String,
    val shop: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "products",
    indices = [
        Index(value = ["shop", "barcode"], unique = true),
        Index(value = ["shop", "name"]),
    ],
)
data class ProductEntity(
    @PrimaryKey val id: String,
    // Nullable so multiple products without a manual barcode do not violate the unique index in SQLite.
    val barcode: String? = null,
    val name: String,
    val category: String = "",
    val supplier: String = "",
    @ColumnInfo(name = "avg_daily_sales") val avgDailySales: Double = 0.0,
    @ColumnInfo(name = "min_quantity") val minQuantity: Double? = null,
    @ColumnInfo(name = "photo_uri") val photoUri: String? = null,
    val shop: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "batches",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["product_id", "expiry_date"]),
        Index(value = ["shop", "expiry_date"]),
    ],
)
data class BatchEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "batch_number") val batchNumber: String? = null,
    @ColumnInfo(name = "expiry_date") val expiryDate: String,
    val quantity: Double,
    val location: String = "",
    val cost: Double? = null,
    val shop: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "movements",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batch_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["recorded_by"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["batch_id", "created_at"]),
        Index(value = ["recorded_by"]),
        Index(value = ["shop", "created_at"]),
    ],
)
data class MovementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "batch_id") val batchId: String,
    val type: String,
    val quantity: Double,
    @ColumnInfo(name = "recorded_by") val recordedBy: String,
    val shop: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

data class ProductWithBatches(
    @Embedded val product: ProductEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "product_id",
    )
    val batches: List<BatchEntity>,
)

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["shop", "is_checked"]),
        Index(value = ["product_id"]),
    ],
)
data class ShoppingListItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "product_id") val productId: String? = null,
    val name: String,
    @ColumnInfo(name = "quantity_needed") val quantityNeeded: Double = 1.0,
    val note: String = "",
    @ColumnInfo(name = "is_checked") val isChecked: Boolean = false,
    @ColumnInfo(name = "is_auto_added") val isAutoAdded: Boolean = false,
    @ColumnInfo(name = "auto_reason") val autoReason: String? = null, // "out" or "low"
    val shop: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)
