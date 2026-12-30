package com.example

import com.example.data.local.db.MovementEntity
import com.example.data.model.MovementType
import com.example.data.model.calculateLikelyLeftover
import com.example.util.StockMovementEngine
import com.example.util.WasteRiskPrediction
import com.example.util.WasteRiskPredictor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class StockMovementEngineTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, monthOneBased: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, monthOneBased - 1, day, hour, 0, 0)
        }.timeInMillis

    private fun movement(
        id: String,
        type: MovementType,
        qty: Double,
        createdAt: Long,
    ) = MovementEntity(
        id = id,
        batchId = "b1",
        type = type.wireValue,
        quantity = qty,
        recordedBy = "u1",
        shop = "Shop",
        createdAt = createdAt,
    )

    @Test
    fun calculateQuantity_replaysAllMovementTypesAccurately() {
        val movements = listOf(
            movement("m1", MovementType.STOCK_IN, 20.0, utcMillis(2026, 6, 1, 9)),
            movement("m2", MovementType.SOLD, 6.0, utcMillis(2026, 6, 2, 10)),
            movement("m3", MovementType.USED, 2.5, utcMillis(2026, 6, 3, 11)),
            movement("m4", MovementType.RETURNED, 1.5, utcMillis(2026, 6, 4, 12)),
            movement("m5", MovementType.WASTED, 3.0, utcMillis(2026, 6, 5, 13)),
            movement("m6", MovementType.ADJUSTMENT_IN, 2.0, utcMillis(2026, 6, 6, 14)),
            movement("m7", MovementType.ADJUSTMENT_OUT, 1.0, utcMillis(2026, 6, 7, 15)),
        )
        // 20 - 6 - 2.5 + 1.5 - 3 + 2 - 1 = 11.0
        assertEquals(11.0, StockMovementEngine.calculateQuantityStrict(movements), 1e-6)
        assertEquals(11.0, StockMovementEngine.calculateQuantityFromMovements(movements), 1e-6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun signedDelta_rejectsNegativeQuantity() {
        StockMovementEngine.signedDelta(MovementType.SOLD.wireValue, -1.0)
    }

    @Test(expected = IllegalStateException::class)
    fun calculateQuantityStrict_throwsWhenBalanceGoesBelowZero() {
        val movements = listOf(
            movement("m1", MovementType.STOCK_IN, 5.0, utcMillis(2026, 6, 1)),
            movement("m2", MovementType.SOLD, 6.0, utcMillis(2026, 6, 2)),
        )
        StockMovementEngine.calculateQuantityStrict(movements)
    }

    @Test
    fun calculateQuantityFromMovements_floorsTinyFloatDriftAndNeverNegative() {
        val movements = listOf(
            movement("m1", MovementType.STOCK_IN, 0.3, utcMillis(2026, 6, 1)),
            movement("m2", MovementType.SOLD, 0.1, utcMillis(2026, 6, 2)),
            movement("m3", MovementType.SOLD, 0.2, utcMillis(2026, 6, 3)),
        )
        assertEquals(0.0, StockMovementEngine.calculateQuantityFromMovements(movements), 0.0)
    }

    @Test
    fun validateMovementAddition_blocksZeroNegativeAndOversell() {
        val existing = listOf(
            movement("m1", MovementType.STOCK_IN, 10.0, utcMillis(2026, 6, 1)),
            movement("m2", MovementType.SOLD, 7.0, utcMillis(2026, 6, 2)),
        )
        assertTrue(StockMovementEngine.validateMovementAddition(existing, MovementType.SOLD, 0.0).isFailure)
        assertTrue(StockMovementEngine.validateMovementAddition(existing, MovementType.SOLD, -2.0).isFailure)
        assertTrue(StockMovementEngine.validateMovementAddition(existing, MovementType.SOLD, 4.0).isFailure)
        assertTrue(StockMovementEngine.validateMovementAddition(existing, MovementType.WASTED, 3.01).isFailure)

        val exact = StockMovementEngine.validateMovementAddition(existing, MovementType.SOLD, 3.0)
        assertTrue(exact.isSuccess)
        assertEquals(0.0, exact.getOrThrow(), 1e-6)

        val restock = StockMovementEngine.validateMovementAddition(existing, MovementType.STOCK_IN, 5.0)
        assertTrue(restock.isSuccess)
        assertEquals(8.0, restock.getOrThrow(), 1e-6)
    }

    @Test
    fun likelyLeftoverFormula_handlesNormalAndEdgeCases() {
        assertEquals(0.0, calculateLikelyLeftover(quantity = 10.0, averageDailySales = 2.0, daysToExpiry = 5), 1e-6)
        assertEquals(4.0, calculateLikelyLeftover(quantity = 10.0, averageDailySales = 2.0, daysToExpiry = 3), 1e-6)
        // Expired (negative days) treats remaining sellable days as 0 -> full quantity likely wasted
        assertEquals(10.0, calculateLikelyLeftover(quantity = 10.0, averageDailySales = 2.0, daysToExpiry = -4), 1e-6)
        // Zero sales -> full quantity leftover
        assertEquals(7.0, calculateLikelyLeftover(quantity = 7.0, averageDailySales = 0.0, daysToExpiry = 10), 1e-6)
    }

    @Test
    fun wasteRiskPredictor_returnsNotEnoughDataBelow14Days() {
        val today = "2026-06-15"

        val zeroDays = WasteRiskPredictor.predict(
            quantity = 10.0,
            expiryIso = "2026-06-20",
            movements = emptyList(),
            todayIso = today,
            timeZone = utc,
        )
        assertTrue(zeroDays is WasteRiskPrediction.NotEnoughData)
        assertEquals(0, (zeroDays as WasteRiskPrediction.NotEnoughData).observedDays)

        // Stock in does not count as sales history.
        val onlyStockIn = WasteRiskPredictor.predict(
            quantity = 10.0,
            expiryIso = "2026-06-20",
            movements = listOf(movement("m1", MovementType.STOCK_IN, 10.0, utcMillis(2026, 5, 1))),
            todayIso = today,
            timeZone = utc,
        )
        assertTrue(onlyStockIn is WasteRiskPrediction.NotEnoughData)
        assertEquals(0, (onlyStockIn as WasteRiskPrediction.NotEnoughData).observedDays)

        // Same day = 1 observed day
        val oneDay = WasteRiskPredictor.predict(
            quantity = 10.0,
            expiryIso = "2026-06-20",
            movements = listOf(movement("m1", MovementType.SOLD, 2.0, utcMillis(2026, 6, 15))),
            todayIso = today,
            timeZone = utc,
        )
        assertTrue(oneDay is WasteRiskPrediction.NotEnoughData)
        assertEquals(1, (oneDay as WasteRiskPrediction.NotEnoughData).observedDays)

        // 2026-06-03 to 2026-06-15 inclusive = 13 days (< 14)
        val thirteenDays = WasteRiskPredictor.predict(
            quantity = 10.0,
            expiryIso = "2026-06-20",
            movements = listOf(movement("m1", MovementType.SOLD, 13.0, utcMillis(2026, 6, 3))),
            todayIso = today,
            timeZone = utc,
        )
        assertTrue(thirteenDays is WasteRiskPrediction.NotEnoughData)
        assertEquals(13, (thirteenDays as WasteRiskPrediction.NotEnoughData).observedDays)
    }

    @Test
    fun wasteRiskPredictor_returnsEstimateAt14And28Days() {
        val today = "2026-06-15"

        // 2026-06-02 to 2026-06-15 inclusive = 14 days exactly.
        // Total sold/used = 14 -> avg = 1.0/day. Qty = 10, days to expiry = 4 -> leftover = 6, risk = 0.6.
        val fourteenDays = WasteRiskPredictor.predict(
            quantity = 10.0,
            expiryIso = "2026-06-19",
            movements = listOf(
                movement("m1", MovementType.SOLD, 10.0, utcMillis(2026, 6, 2)),
                movement("m2", MovementType.USED, 4.0, utcMillis(2026, 6, 10)),
                movement("m3", MovementType.WASTED, 5.0, utcMillis(2026, 6, 12)), // ignored in sales rate
            ),
            todayIso = today,
            timeZone = utc,
        )
        assertTrue(fourteenDays is WasteRiskPrediction.Estimate)
        fourteenDays as WasteRiskPrediction.Estimate
        assertTrue(fourteenDays.isEstimate)
        assertEquals(14, fourteenDays.observedDays)
        assertEquals(1.0, fourteenDays.averageDailySales, 1e-6)
        assertEquals(4L, fourteenDays.daysToExpiry)
        assertEquals(6.0, fourteenDays.estimatedLeftover, 1e-6)
        assertEquals(0.6, fourteenDays.riskScore, 1e-6)

        // 2026-05-19 to 2026-06-15 inclusive = 28 days.
        // Total sold = 56 -> avg = 2.0/day. Qty = 10, days = 10 -> leftover = 0, risk = 0.0.
        val twentyEightDays = WasteRiskPredictor.predict(
            quantity = 10.0,
            expiryIso = "2026-06-25",
            movements = listOf(
                movement("m1", MovementType.SOLD, 56.0, utcMillis(2026, 5, 19)),
            ),
            todayIso = today,
            timeZone = utc,
        )
        assertTrue(twentyEightDays is WasteRiskPrediction.Estimate)
        twentyEightDays as WasteRiskPrediction.Estimate
        assertEquals(28, twentyEightDays.observedDays)
        assertEquals(2.0, twentyEightDays.averageDailySales, 1e-6)
        assertEquals(0.0, twentyEightDays.estimatedLeftover, 1e-6)
        assertEquals(0.0, twentyEightDays.riskScore, 1e-6)
    }
}
