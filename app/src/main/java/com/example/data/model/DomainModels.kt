package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlin.math.max

enum class UserRole(val wireValue: String) {
    MANAGER("manager"),
    STAFF("staff");

    companion object {
        fun fromWire(value: String?): UserRole =
            if (value.equals("manager", ignoreCase = true)) MANAGER else STAFF
    }
}

enum class MovementType(val wireValue: String) {
    STOCK_IN("stock_in"),
    SOLD("sold"),
    USED("used"),
    RETURNED("returned"),
    WASTED("wasted"),
    ADJUSTMENT_IN("adjustment_in"),
    ADJUSTMENT_OUT("adjustment_out");

    companion object {
        fun fromWire(value: String?): MovementType? =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) }
    }
}

enum class ExpiryBucket(val wireValue: String) {
    EXPIRED("expired"),
    EXPIRING_7_DAYS("expiring_7_days"),
    EXPIRING_30_DAYS("expiring_30_days"),
    HEALTHY("healthy"),
}

@JsonClass(generateAdapter = true)
data class UserProfile(
    val id: String,
    val name: String = "",
    @Json(name = "phone_number") val phoneNumber: String,
    val role: String = UserRole.STAFF.wireValue,
    val shop: String = "",
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
) {
    val parsedRole: UserRole
        get() = UserRole.fromWire(role)

    val isProfileComplete: Boolean
        get() = name.isNotBlank() && shop.isNotBlank()
}

@JsonClass(generateAdapter = true)
data class Product(
    val id: String = "",
    val barcode: String,
    val name: String,
    val category: String,
    val supplier: String,
    @Json(name = "avg_daily_sales") val avgDailySales: Double = 0.0,
    val shop: String,
)

@JsonClass(generateAdapter = true)
data class Batch(
    val id: String = "",
    @Json(name = "product_id") val productId: String,
    @Json(name = "batch_number") val batchNumber: String,
    @Json(name = "expiry_date") val expiryDate: String,
    val quantity: Double,
    val location: String = "",
    val cost: Double = 0.0,
    val shop: String,
)

@JsonClass(generateAdapter = true)
data class Movement(
    val id: String = "",
    @Json(name = "batch_id") val batchId: String,
    val type: String,
    val quantity: Double,
    @Json(name = "recorded_by") val recordedBy: String,
    val shop: String,
    @Json(name = "created_at") val createdAt: String? = null,
)

/**
 * Risk score formula specified by the user:
 * likely leftover = max(0, quantity - average daily sales × days to expiry)
 */
fun calculateLikelyLeftover(
    quantity: Double,
    averageDailySales: Double,
    daysToExpiry: Long,
): Double {
    val effectiveDays = max(0L, daysToExpiry)
    return max(0.0, quantity - (averageDailySales * effectiveDays))
}
