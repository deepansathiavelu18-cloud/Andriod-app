package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object StockFormatters {
    private val qtyFormat = DecimalFormat("0.##")
    private val costFormat = DecimalFormat("0.00")
    private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun formatQuantity(value: Double): String = qtyFormat.format(value)

    fun formatCost(value: Double): String = costFormat.format(value)

    fun isValidIsoDate(isoDate: String): Boolean {
        val trimmed = isoDate.trim()
        if (!ISO_DATE_REGEX.matches(trimmed)) return false
        val year = trimmed.substring(0, 4).toIntOrNull() ?: return false
        if (year !in 1900..2100) return false
        return utcMillisFromIsoDate(trimmed) != null
    }

    fun isoDateFromUtcMillis(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }

    fun isoDateFromLocalMillis(
        millis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
        }
        return formatter.format(Date(millis))
    }

    fun utcMillisFromIsoDate(isoDate: String): Long? {
        val trimmed = isoDate.trim()
        if (!ISO_DATE_REGEX.matches(trimmed)) return null
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        return runCatching { parser.parse(trimmed)?.time }.getOrNull()
    }

    /**
     * Parses a strict DD/MM/YYYY string into ISO YYYY-MM-DD, rejecting impossible
     * calendar dates such as 29/02/2026 or 31/04/2027.
     */
    fun parseDmyToIso(dmyInput: String): String? {
        val trimmed = dmyInput.trim()
        val match = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$").matchEntire(trimmed) ?: return null
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val year = match.groupValues[3].toIntOrNull() ?: return null
        if (year !in 1900..2100 || month !in 1..12 || day !in 1..31) return null
        val candidateIso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return if (utcMillisFromIsoDate(candidateIso) != null) candidateIso else null
    }

    /**
     * Displays dates consistently in DD/MM/YYYY format across the entire app.
     */
    fun formatDisplayDate(isoDate: String): String {
        val millis = utcMillisFromIsoDate(isoDate) ?: return isoDate
        val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }
}
