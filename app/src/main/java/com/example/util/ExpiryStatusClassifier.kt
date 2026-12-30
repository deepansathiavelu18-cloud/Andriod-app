package com.example.util

import com.example.data.local.db.BatchEntity
import com.example.data.model.ExpiryBucket
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class ExpiryStatus {
    EXPIRED,
    EXPIRING_SOON,
    SAFE,
}

data class ExpiryStatusInfo(
    val status: ExpiryStatus,
    val bucket: ExpiryBucket,
    val daysDiff: Int,
)

/**
 * Classifies batch and product expiry dates by calendar date in the phone's time zone.
 *
 * Non-overlapping buckets:
 * - days < 0: EXPIRED
 * - days in 0..7: EXPIRING_7_DAYS
 * - days in 8..30: EXPIRING_30_DAYS
 * - days > 30: HEALTHY
 *
 * Uses Calendar strictly (minSdk 24 compatible, no java.time) and UTC midnights
 * after extracting local calendar Y/M/D so Daylight Saving Time shifts never skew day counts.
 */
object ExpiryStatusClassifier {
    const val EXPIRING_SOON_DAYS = 7
    const val EXPIRING_30_DAYS = 30

    fun todayIsoLocal(timeZone: TimeZone = TimeZone.getDefault()): String {
        val now = Calendar.getInstance(timeZone)
        return formatIsoDate(
            year = now.get(Calendar.YEAR),
            monthOneBased = now.get(Calendar.MONTH) + 1,
            day = now.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun addDaysToTodayIso(days: Int, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply {
            add(Calendar.DAY_OF_YEAR, days)
        }
        return formatIsoDate(
            year = cal.get(Calendar.YEAR),
            monthOneBased = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun daysUntilExpiry(
        expiryIso: String,
        todayIso: String = todayIsoLocal(),
    ): Int? {
        val expiryMillis = StockFormatters.utcMillisFromIsoDate(expiryIso) ?: return null
        val todayMillis = StockFormatters.utcMillisFromIsoDate(todayIso) ?: return null
        val diffMillis = expiryMillis - todayMillis
        return (diffMillis / MILLIS_PER_DAY).toInt()
    }

    fun daysUntilExpiryFromMillis(
        expiryIso: String,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int? {
        val todayIso = StockFormatters.isoDateFromLocalMillis(nowMillis, timeZone)
        return daysUntilExpiry(expiryIso, todayIso)
    }

    fun classifyBucket(daysDiff: Int): ExpiryBucket = when {
        daysDiff < 0 -> ExpiryBucket.EXPIRED
        daysDiff <= EXPIRING_SOON_DAYS -> ExpiryBucket.EXPIRING_7_DAYS
        daysDiff <= EXPIRING_30_DAYS -> ExpiryBucket.EXPIRING_30_DAYS
        else -> ExpiryBucket.HEALTHY
    }

    fun classifyDate(
        expiryIso: String,
        todayIso: String = todayIsoLocal(),
    ): ExpiryStatusInfo? {
        val days = daysUntilExpiry(expiryIso, todayIso) ?: return null
        val bucket = classifyBucket(days)
        val status = when (bucket) {
            ExpiryBucket.EXPIRED -> ExpiryStatus.EXPIRED
            ExpiryBucket.EXPIRING_7_DAYS -> ExpiryStatus.EXPIRING_SOON
            ExpiryBucket.EXPIRING_30_DAYS,
            ExpiryBucket.HEALTHY -> ExpiryStatus.SAFE
        }
        return ExpiryStatusInfo(status = status, bucket = bucket, daysDiff = days)
    }

    /**
     * Rolls up a product's expiry status from its batches.
     * Ignores zero-quantity batches when at least one active batch exists so used-up stock
     * does not trigger false expiry warnings.
     */
    fun classifyProduct(
        batches: List<BatchEntity>,
        todayIso: String = todayIsoLocal(),
    ): ExpiryStatusInfo? {
        if (batches.isEmpty()) return null
        val activeBatches = batches.filter { it.quantity > 0.0 }
        val pool = activeBatches.ifEmpty { batches }
        val nearest = pool.minByOrNull { it.expiryDate } ?: return null
        return classifyDate(nearest.expiryDate, todayIso)
    }

    fun nearestBatch(batches: List<BatchEntity>): BatchEntity? {
        if (batches.isEmpty()) return null
        val activeBatches = batches.filter { it.quantity > 0.0 }
        val pool = activeBatches.ifEmpty { batches }
        return pool.minByOrNull { it.expiryDate }
    }

    private fun formatIsoDate(year: Int, monthOneBased: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthOneBased, day)

    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
}
