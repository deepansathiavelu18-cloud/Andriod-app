package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object StockFormatters {
    private val qtyFormat = DecimalFormat("0.##")
    private val costFormat = DecimalFormat("0.00")

    fun formatQuantity(value: Double): String = qtyFormat.format(value)

    fun formatCost(value: Double): String = costFormat.format(value)

    fun isoDateFromUtcMillis(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }

    fun utcMillisFromIsoDate(isoDate: String): Long? {
        if (isoDate.isBlank()) return null
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        return runCatching { parser.parse(isoDate)?.time }.getOrNull()
    }

    fun formatDisplayDate(isoDate: String): String {
        val millis = utcMillisFromIsoDate(isoDate) ?: return isoDate
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }
}
