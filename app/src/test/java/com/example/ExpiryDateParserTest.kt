package com.example

import com.example.util.ExpiryDateParser
import com.example.util.ExpiryParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpiryDateParserTest {

    @Test
    fun parsesDmyFormat() {
        val result = ExpiryDateParser.parse("EXP: 15/08/2027")
        assertTrue(result is ExpiryParseResult.Clear)
        assertEquals("2027-08-15", (result as ExpiryParseResult.Clear).isoDate)
    }

    @Test
    fun parsesMonthYearToEndOfMonth() {
        val result = ExpiryDateParser.parse("Best Before 02/2028")
        assertTrue(result is ExpiryParseResult.Clear)
        assertEquals("2028-02-29", (result as ExpiryParseResult.Clear).isoDate)
    }

    @Test
    fun parsesBestBeforeFromManufactureWithMfgDate() {
        val text = "MFG: 10/01/2026\nBest before 6 months from manufacture"
        val result = ExpiryDateParser.parse(text)
        assertTrue(result is ExpiryParseResult.Clear)
        assertEquals("2026-07-10", (result as ExpiryParseResult.Clear).isoDate)
    }

    @Test
    fun marksUnclearWhenBestBeforeHasNoManufactureDate() {
        val result = ExpiryDateParser.parse("Best before 6 months from manufacture")
        assertTrue(result is ExpiryParseResult.Unclear)
    }

    @Test
    fun marksUnclearOnInvalidDate() {
        val result = ExpiryDateParser.parse("EXP 32/13/2027")
        assertTrue(result is ExpiryParseResult.Unclear)
    }

    @Test
    fun marksUnclearOnMultipleConflictingDates() {
        val result = ExpiryDateParser.parse("10/05/2027\n20/08/2027")
        assertTrue(result is ExpiryParseResult.Unclear)
    }
}
