package com.example

import com.example.data.local.db.BatchEntity
import com.example.data.model.ExpiryBucket
import com.example.util.ExpiryStatus
import com.example.util.ExpiryStatusClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExpiryStatusClassifierTest {

    private val today = "2026-06-15"

    @Test
    fun expiredDate_returnsExpiredBucketAndNegativeDays() {
        val info = ExpiryStatusClassifier.classifyDate("2026-06-14", today)
        assertEquals(ExpiryStatus.EXPIRED, info?.status)
        assertEquals(ExpiryBucket.EXPIRED, info?.bucket)
        assertEquals(-1, info?.daysDiff)
    }

    @Test
    fun todayAndSevenDays_returnExpiring7DaysBucket() {
        val day0 = ExpiryStatusClassifier.classifyDate("2026-06-15", today)
        assertEquals(ExpiryStatus.EXPIRING_SOON, day0?.status)
        assertEquals(ExpiryBucket.EXPIRING_7_DAYS, day0?.bucket)
        assertEquals(0, day0?.daysDiff)

        val day7 = ExpiryStatusClassifier.classifyDate("2026-06-22", today)
        assertEquals(ExpiryStatus.EXPIRING_SOON, day7?.status)
        assertEquals(ExpiryBucket.EXPIRING_7_DAYS, day7?.bucket)
        assertEquals(7, day7?.daysDiff)
    }

    @Test
    fun eightToThirtyDays_returnExpiring30DaysBucket_withoutOverlap() {
        val day8 = ExpiryStatusClassifier.classifyDate("2026-06-23", today)
        assertEquals(ExpiryStatus.SAFE, day8?.status)
        assertEquals(ExpiryBucket.EXPIRING_30_DAYS, day8?.bucket)
        assertEquals(8, day8?.daysDiff)

        val day30 = ExpiryStatusClassifier.classifyDate("2026-07-15", today)
        assertEquals(ExpiryStatus.SAFE, day30?.status)
        assertEquals(ExpiryBucket.EXPIRING_30_DAYS, day30?.bucket)
        assertEquals(30, day30?.daysDiff)
    }

    @Test
    fun thirtyOnePlusDays_returnHealthyBucket() {
        val day31 = ExpiryStatusClassifier.classifyDate("2026-07-16", today)
        assertEquals(ExpiryStatus.SAFE, day31?.status)
        assertEquals(ExpiryBucket.HEALTHY, day31?.bucket)
        assertEquals(31, day31?.daysDiff)
    }

    @Test
    fun allDayOffsets_mapToExactlyOneBucket() {
        for (offset in -40..60) {
            val bucket = ExpiryStatusClassifier.classifyBucket(offset)
            val matches = listOf(
                offset < 0 && bucket == ExpiryBucket.EXPIRED,
                offset in 0..7 && bucket == ExpiryBucket.EXPIRING_7_DAYS,
                offset in 8..30 && bucket == ExpiryBucket.EXPIRING_30_DAYS,
                offset > 30 && bucket == ExpiryBucket.HEALTHY,
            )
            assertEquals("Offset $offset should match exactly 1 bucket", 1, matches.count { it })
        }
    }

    @Test
    fun yearEndAndLeapYearSpans_countExactCalendarDays() {
        val yearEnd = ExpiryStatusClassifier.classifyDate("2027-01-02", "2026-12-30")
        assertEquals(3, yearEnd?.daysDiff)
        assertEquals(ExpiryBucket.EXPIRING_7_DAYS, yearEnd?.bucket)

        val leapSpan = ExpiryStatusClassifier.classifyDate("2028-03-01", "2028-02-28")
        assertEquals(2, leapSpan?.daysDiff)
        assertEquals(ExpiryBucket.EXPIRING_7_DAYS, leapSpan?.bucket)

        val nonLeapSpan = ExpiryStatusClassifier.classifyDate("2027-03-01", "2027-02-28")
        assertEquals(1, nonLeapSpan?.daysDiff)
        assertEquals(ExpiryBucket.EXPIRING_7_DAYS, nonLeapSpan?.bucket)
    }

    @Test
    fun impossibleDates_returnNull() {
        assertNull(ExpiryStatusClassifier.classifyDate("2026-02-29", today))
        assertNull(ExpiryStatusClassifier.classifyDate("2026-04-31", today))
        assertNull(ExpiryStatusClassifier.classifyDate("not-a-date", today))
    }

    @Test
    fun timezoneAndDstBoundary_countsByLocalCalendarDate() {
        // 2026-11-01 23:30 America/New_York (falls back 1 hour on DST day) is already 2026-11-02 in UTC.
        val nyTz = TimeZone.getTimeZone("America/New_York")
        val utcTz = TimeZone.getTimeZone("UTC")
        val instantMillis = Calendar.getInstance(nyTz).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 1, 23, 30, 0)
        }.timeInMillis

        // In New York it is still Nov 1 -> expiry Nov 2 is 1 day away.
        assertEquals(1, ExpiryStatusClassifier.daysUntilExpiryFromMillis("2026-11-02", instantMillis, nyTz))
        // In UTC it is already Nov 2 -> expiry Nov 2 is 0 days away.
        assertEquals(0, ExpiryStatusClassifier.daysUntilExpiryFromMillis("2026-11-02", instantMillis, utcTz))

        // Spring-forward DST jump in NY (2026-03-08 has 23 hours): Nov/Mar calendar diff must still be exact.
        val springMillis = Calendar.getInstance(nyTz).apply {
            clear()
            set(2026, Calendar.MARCH, 8, 12, 0, 0)
        }.timeInMillis
        assertEquals(1, ExpiryStatusClassifier.daysUntilExpiryFromMillis("2026-03-09", springMillis, nyTz))
        assertTrue((ExpiryStatusClassifier.daysUntilExpiryFromMillis("2026-03-15", springMillis, nyTz) ?: -1) == 7)
    }

    @Test
    fun productRollup_ignoresZeroQtyExpiredBatchWhenActiveExists() {
        val batches = listOf(
            BatchEntity(
                id = "b1",
                productId = "p1",
                expiryDate = "2026-06-01",
                quantity = 0.0,
                shop = "Shop",
            ),
            BatchEntity(
                id = "b2",
                productId = "p1",
                expiryDate = "2026-07-01",
                quantity = 4.0,
                shop = "Shop",
            ),
        )
        val info = ExpiryStatusClassifier.classifyProduct(batches, today)
        assertEquals(ExpiryStatus.SAFE, info?.status)
        assertEquals(ExpiryBucket.EXPIRING_30_DAYS, info?.bucket)
    }

    @Test
    fun productRollup_emptyReturnsNull() {
        assertNull(ExpiryStatusClassifier.classifyProduct(emptyList(), today))
    }
}
