package com.example

import com.example.util.ExpiryDateParser
import com.example.util.ExpiryParseResult
import com.example.util.StockFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpiryDateParserTest {

    @Test
    fun parsesDmyFormat_notMonthEndAssumed() {
        val result = ExpiryDateParser.parse("EXP: 15/08/2027")
        assertTrue(result is ExpiryParseResult.Clear)
        val clear = result as ExpiryParseResult.Clear
        assertEquals("2027-08-15", clear.isoDate)
        assertFalse(clear.isMonthEndAssumed)
    }

    @Test
    fun parsesLeapYearFeb29_validIn2028() {
        val result = ExpiryDateParser.parse("USE BY 29/02/2028")
        assertTrue(result is ExpiryParseResult.Clear)
        val clear = result as ExpiryParseResult.Clear
        assertEquals("2028-02-29", clear.isoDate)
        assertFalse(clear.isMonthEndAssumed)
    }

    @Test
    fun rejectsLeapYearFeb29_invalidIn2026And2100() {
        assertTrue(ExpiryDateParser.parse("EXP 29/02/2026") is ExpiryParseResult.Unclear)
        assertTrue(ExpiryDateParser.parse("EXP 29/02/2100") is ExpiryParseResult.Unclear)
    }

    @Test
    fun parsesMonthYearToEndOfMonth_andMarksAssumed() {
        val leapFeb = ExpiryDateParser.parse("Best Before 02/2028")
        assertTrue(leapFeb is ExpiryParseResult.Clear)
        leapFeb as ExpiryParseResult.Clear
        assertEquals("2028-02-29", leapFeb.isoDate)
        assertTrue(leapFeb.isMonthEndAssumed)

        val nonLeapFeb = ExpiryDateParser.parse("EXP 02/2027")
        assertTrue(nonLeapFeb is ExpiryParseResult.Clear)
        nonLeapFeb as ExpiryParseResult.Clear
        assertEquals("2027-02-28", nonLeapFeb.isoDate)
        assertTrue(nonLeapFeb.isMonthEndAssumed)

        val thirtyDayMonth = ExpiryDateParser.parse("BB APR 2026")
        assertTrue(thirtyDayMonth is ExpiryParseResult.Clear)
        thirtyDayMonth as ExpiryParseResult.Clear
        assertEquals("2026-04-30", thirtyDayMonth.isoDate)
        assertTrue(thirtyDayMonth.isMonthEndAssumed)

        val thirtyOneDayMonth = ExpiryDateParser.parse("EXP 12/2026")
        assertTrue(thirtyOneDayMonth is ExpiryParseResult.Clear)
        thirtyOneDayMonth as ExpiryParseResult.Clear
        assertEquals("2026-12-31", thirtyOneDayMonth.isoDate)
        assertTrue(thirtyOneDayMonth.isMonthEndAssumed)
    }

    @Test
    fun parsesBestBeforeFromManufacture_withFullAndMonthOnlyMfg() {
        val fullMfg = ExpiryDateParser.parse("MFG: 10/01/2026\nBest before 6 months from manufacture")
        assertTrue(fullMfg is ExpiryParseResult.Clear)
        fullMfg as ExpiryParseResult.Clear
        assertEquals("2026-07-10", fullMfg.isoDate)
        assertFalse(fullMfg.isMonthEndAssumed)

        // Month-end clamping across non-leap February (31 Aug + 6 mo = 28 Feb)
        val monthEndMfg = ExpiryDateParser.parse("MFG: 08/2026\nBest before 6 months from manufacture")
        assertTrue(monthEndMfg is ExpiryParseResult.Clear)
        monthEndMfg as ExpiryParseResult.Clear
        assertEquals("2027-02-28", monthEndMfg.isoDate)
        assertTrue(monthEndMfg.isMonthEndAssumed)

        // Leap year clamping (31 Aug 2027 + 6 mo = 29 Feb 2028)
        val leapMonthEndMfg = ExpiryDateParser.parse("MFG: 08/2027\nBest before 6 months from manufacture")
        assertTrue(leapMonthEndMfg is ExpiryParseResult.Clear)
        leapMonthEndMfg as ExpiryParseResult.Clear
        assertEquals("2028-02-29", leapMonthEndMfg.isoDate)
        assertTrue(leapMonthEndMfg.isMonthEndAssumed)
    }

    @Test
    fun marksUnclearWhenBestBeforeHasNoManufactureDate() {
        val result = ExpiryDateParser.parse("Best before 6 months from manufacture")
        assertTrue(result is ExpiryParseResult.Unclear)
    }

    @Test
    fun marksUnclearOnImpossibleDates() {
        assertTrue(ExpiryDateParser.parse("EXP 32/13/2027") is ExpiryParseResult.Unclear)
        assertTrue(ExpiryDateParser.parse("EXP 31/04/2026") is ExpiryParseResult.Unclear)
        assertTrue(ExpiryDateParser.parse("EXP 32/01/2026") is ExpiryParseResult.Unclear)
        assertTrue(ExpiryDateParser.parse("EXP 13/2026") is ExpiryParseResult.Unclear)
    }

    @Test
    fun marksUnclearOnMultipleConflictingDates() {
        val result = ExpiryDateParser.parse("10/05/2027\n20/08/2027")
        assertTrue(result is ExpiryParseResult.Unclear)
    }

    @Test
    fun stockFormatters_formatsDmyAndValidatesStrictDates() {
        assertEquals("29/02/2028", StockFormatters.formatDisplayDate("2028-02-29"))
        assertEquals("05/01/2026", StockFormatters.formatDisplayDate("2026-01-05"))

        assertEquals("2028-02-29", StockFormatters.parseDmyToIso("29/02/2028"))
        assertEquals("2026-04-30", StockFormatters.parseDmyToIso("30/04/2026"))
        assertNull(StockFormatters.parseDmyToIso("29/02/2026"))
        assertNull(StockFormatters.parseDmyToIso("31/04/2026"))
        assertNull(StockFormatters.parseDmyToIso("00/05/2026"))
        assertNull(StockFormatters.parseDmyToIso("15/13/2026"))

        assertTrue(StockFormatters.isValidIsoDate("2028-02-29"))
        assertTrue(StockFormatters.isValidIsoDate("2026-12-31"))
        assertFalse(StockFormatters.isValidIsoDate("2026-02-29"))
        assertFalse(StockFormatters.isValidIsoDate("2026-04-31"))
        assertFalse(StockFormatters.isValidIsoDate("1899-12-31"))
        assertFalse(StockFormatters.isValidIsoDate("2101-01-01"))
    }
}
