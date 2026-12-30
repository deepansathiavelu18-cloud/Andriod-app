package com.example.util

import com.example.data.local.db.MovementEntity
import com.example.data.model.MovementType
import com.example.data.model.calculateLikelyLeftover
import java.util.TimeZone
import kotlin.math.abs

/**
 * Pure, testable engine for movement-driven stock quantities.
 * Guarantees quantities are derived only from recorded movements and never drop below zero.
 */
object StockMovementEngine {
    private const val EPSILON = 1e-9

    fun signedDelta(typeWire: String, quantity: Double): Double {
        require(quantity.isFinite() && quantity >= 0.0) {
            "Movement quantity cannot be negative."
        }
        return when (MovementType.fromWire(typeWire)) {
            MovementType.STOCK_IN,
            MovementType.RETURNED,
            MovementType.ADJUSTMENT_IN -> quantity

            MovementType.SOLD,
            MovementType.USED,
            MovementType.WASTED,
            MovementType.ADJUSTMENT_OUT -> -quantity

            null -> throw IllegalArgumentException("Unknown movement type: $typeWire")
        }
    }

    /**
     * Replays all movements in chronological order and computes the batch balance.
     * Throws if any step would take the quantity below zero.
     */
    fun calculateQuantityStrict(movements: List<MovementEntity>): Double {
        var balance = 0.0
        val sorted = movements.sortedBy { it.createdAt }
        for (movement in sorted) {
            val delta = signedDelta(movement.type, movement.quantity)
            val next = balance + delta
            if (next < -EPSILON) {
                throw IllegalStateException(
                    "Stock cannot go below zero (available ${StockFormatters.formatQuantity(balance)})."
                )
            }
            balance = if (abs(next) < EPSILON) 0.0 else next
        }
        return balance
    }

    /**
     * Computes balance from movements, flooring tiny floating-point rounding drift to 0.
     */
    fun calculateQuantityFromMovements(movements: List<MovementEntity>): Double {
        var balance = 0.0
        for (movement in movements) {
            val delta = signedDelta(movement.type, movement.quantity)
            balance += delta
        }
        return if (balance <= EPSILON) 0.0 else balance
    }

    fun validateMovementAddition(
        existingMovements: List<MovementEntity>,
        type: MovementType,
        quantity: Double,
    ): Result<Double> = runCatching {
        if (!quantity.isFinite() || quantity <= 0.0) {
            throw IllegalArgumentException("Quantity must be greater than 0.")
        }
        val current = calculateQuantityFromMovements(existingMovements)
        val next = current + signedDelta(type.wireValue, quantity)
        if (next < -EPSILON) {
            throw IllegalArgumentException(
                "Only ${StockFormatters.formatQuantity(current)} available in this batch."
            )
        }
        if (abs(next) < EPSILON) 0.0 else next
    }
}

sealed interface WasteRiskPrediction {
    data class NotEnoughData(
        val observedDays: Int,
        val requiredDays: Int = WasteRiskPredictor.MIN_SALES_HISTORY_DAYS,
    ) : WasteRiskPrediction

    data class Estimate(
        val averageDailySales: Double,
        val daysToExpiry: Long,
        val estimatedLeftover: Double,
        val riskScore: Double, // 0.0 (low risk) to 1.0 (high risk)
        val observedDays: Int,
        val isEstimate: Boolean = true,
    ) : WasteRiskPrediction
}

/**
 * Predicts likely leftover stock as an explicit estimate, returning NotEnoughData
 * until at least 14 calendar days of recorded sales/usage history exist.
 */
object WasteRiskPredictor {
    const val MIN_SALES_HISTORY_DAYS = 14

    fun predict(
        quantity: Double,
        expiryIso: String,
        movements: List<MovementEntity>,
        todayIso: String = ExpiryStatusClassifier.todayIsoLocal(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): WasteRiskPrediction {
        val salesMovements = movements.filter {
            val type = MovementType.fromWire(it.type)
            (type == MovementType.SOLD || type == MovementType.USED) && it.quantity > 0.0
        }

        if (salesMovements.isEmpty()) {
            return WasteRiskPrediction.NotEnoughData(observedDays = 0)
        }

        val earliestLocalIso = salesMovements
            .map { StockFormatters.isoDateFromLocalMillis(it.createdAt, timeZone) }
            .minOrNull()
            ?: return WasteRiskPrediction.NotEnoughData(observedDays = 0)

        val spanDaysInclusive = (ExpiryStatusClassifier.daysUntilExpiry(todayIso, earliestLocalIso) ?: -1) + 1
        val observedDays = spanDaysInclusive.coerceAtLeast(0)

        if (observedDays < MIN_SALES_HISTORY_DAYS) {
            return WasteRiskPrediction.NotEnoughData(observedDays = observedDays)
        }

        val totalSold = salesMovements.sumOf { it.quantity }
        val avgDailySales = totalSold / observedDays.toDouble()
        val daysToExpiry = (ExpiryStatusClassifier.daysUntilExpiry(expiryIso, todayIso) ?: 0).toLong()
        val safeQty = quantity.coerceAtLeast(0.0)
        val likelyLeftover = calculateLikelyLeftover(
            quantity = safeQty,
            averageDailySales = avgDailySales,
            daysToExpiry = daysToExpiry,
        )
        val riskScore = if (safeQty <= 0.0) 0.0 else (likelyLeftover / safeQty).coerceIn(0.0, 1.0)

        return WasteRiskPrediction.Estimate(
            averageDailySales = avgDailySales,
            daysToExpiry = daysToExpiry.coerceAtLeast(0L),
            estimatedLeftover = likelyLeftover,
            riskScore = riskScore,
            observedDays = observedDays,
            isEstimate = true,
        )
    }
}
