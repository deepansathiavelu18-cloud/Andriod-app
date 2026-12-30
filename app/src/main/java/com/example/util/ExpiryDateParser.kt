package com.example.util

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

sealed interface ExpiryParseResult {
    data class Clear(
        val isoDate: String,
        val explanation: String,
        val matchedText: String,
        val isMonthEndAssumed: Boolean = false,
    ) : ExpiryParseResult

    data class Unclear(
        val reason: String,
        val detectedSnippet: String? = null,
    ) : ExpiryParseResult
}

/**
 * Conservative, minSdk-24-safe parser for printed expiry labels.
 * Never guesses ambiguous, incomplete, or conflicting dates.
 */
object ExpiryDateParser {

    private val monthNames = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12,
    )

    private val relativeBestBeforeRegex = Regex(
        pattern = """(?:best\s*before|use\s*within|shelf\s*life)\s*(?:of\s*)?(\d{1,3})\s*(days?|months?|mos?|years?|yrs?)(?:\s+from\s+(?:date\s+of\s+)?(?:manufactur(?:e|ing)|mfg|mfd|packing|pkd|production))?""",
        option = RegexOption.IGNORE_CASE,
    )

    private val explicitFromManufactureRegex = Regex(
        pattern = """from\s+(?:date\s+of\s+)?(?:manufactur(?:e|ing)|mfg|mfd|packing|pkd|production)""",
        option = RegexOption.IGNORE_CASE,
    )

    private val mfgKeywordRegex = Regex(
        pattern = """\b(?:mfg|mfd|pkd|packed|manufactured|manufacture|prod(?:uction)?|dom)\b""",
        option = RegexOption.IGNORE_CASE,
    )

    private val expKeywordRegex = Regex(
        pattern = """\b(?:exp(?:iry|ires|iration)?|use\s*by|best\s*before|bb|bbe)\b""",
        option = RegexOption.IGNORE_CASE,
    )

    // YYYY-MM-DD or YYYY/MM/DD
    private val isoDateRegex = Regex("""\b(\d{4})\s*[-/.]\s*(\d{1,2})\s*[-/.]\s*(\d{1,2})\b""")

    // DD/MM/YYYY, DD-MM-YYYY, DD.MM.YYYY, DD/MM/YY
    private val dmyNumericRegex = Regex("""\b(\d{1,2})\s*[/\-.]\s*(\d{1,2})\s*[/\-.]\s*(\d{4}|\d{2})\b""")

    // DD MMM YYYY or DD MMM YY
    private val dmyNamedMonthRegex = Regex(
        """\b(\d{1,2})\s*[-/. ]?\s*(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sept?(?:ember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s*[-/., ]?\s*(\d{4}|\d{2})\b""",
        RegexOption.IGNORE_CASE,
    )

    // MMM YYYY or MMM YY (month/year only)
    private val myNamedMonthRegex = Regex(
        """\b(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sept?(?:ember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s*[-/., ]?\s*(\d{4}|\d{2})\b""",
        RegexOption.IGNORE_CASE,
    )

    // MM/YYYY or MM-YYYY or MM.YYYY or MM/YY
    private val myNumericRegex = Regex("""\b(\d{1,2})\s*[/\-.]\s*(\d{4}|\d{2})\b""")

    private data class CandidateDate(
        val isoDate: String,
        val matchedText: String,
        val formatDescription: String,
        val isMonthYearOnly: Boolean,
        val isInvalidCalendar: Boolean = false,
    )

    fun parse(rawText: String): ExpiryParseResult {
        val cleanedText = rawText.replace('\r', '\n').trim()
        if (cleanedText.isBlank()) {
            return ExpiryParseResult.Unclear(
                reason = "No text was detected. Hold steady and retry, or type the expiry date manually.",
            )
        }

        val snippet = cleanedText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(3)
            .joinToString(" · ")
            .take(140)

        // 1. Handle relative "Best before N months/days/years from manufacture" phrases.
        val relativeMatch = relativeBestBeforeRegex.find(cleanedText)
        if (relativeMatch != null) {
            val amount = relativeMatch.groupValues[1].toIntOrNull()
            val unitRaw = relativeMatch.groupValues[2].lowercase(Locale.US)
            val requiresManufacture = explicitFromManufactureRegex.containsMatchIn(cleanedText)
            val mfgCandidates = extractManufactureDates(cleanedText)

            if (amount == null || amount <= 0) {
                return ExpiryParseResult.Unclear(
                    reason = "The shelf-life duration was unclear. Please type the expiry date manually.",
                    detectedSnippet = snippet,
                )
            }

            if (mfgCandidates.isEmpty()) {
                return if (requiresManufacture) {
                    ExpiryParseResult.Unclear(
                        reason = "Found \"${relativeMatch.value.trim()}\", but no manufacture date was readable. Please type the expiry date manually.",
                        detectedSnippet = snippet,
                    )
                } else {
                    ExpiryParseResult.Unclear(
                        reason = "Found \"${relativeMatch.value.trim()}\", without a clear starting date. Please type the expiry date manually.",
                        detectedSnippet = snippet,
                    )
                }
            }

            val distinctMfg = mfgCandidates.distinctBy { it.isoDate }
            if (distinctMfg.size > 1) {
                return ExpiryParseResult.Unclear(
                    reason = "Multiple possible manufacture dates were found. Please type the expiry date manually.",
                    detectedSnippet = snippet,
                )
            }

            val mfg = distinctMfg.first()
            val computedIso = addDurationToIsoDate(mfg.isoDate, amount, unitRaw)
                ?: return ExpiryParseResult.Unclear(
                    reason = "Could not calculate expiry from the detected manufacture date. Please type it manually.",
                    detectedSnippet = snippet,
                )

            val unitLabel = when {
                unitRaw.startsWith("day") -> if (amount == 1) "day" else "days"
                unitRaw.startsWith("mo") -> if (amount == 1) "month" else "months"
                else -> if (amount == 1) "year" else "years"
            }
            val mfgDisplay = StockFormatters.formatDisplayDate(mfg.isoDate)
            val assumedNote = if (mfg.isMonthYearOnly) " (assumed end of month)" else ""
            return ExpiryParseResult.Clear(
                isoDate = computedIso,
                explanation = "Best before $amount $unitLabel from $mfgDisplay (MFG)$assumedNote",
                matchedText = "${relativeMatch.value.trim()} · ${mfg.matchedText}",
                isMonthEndAssumed = mfg.isMonthYearOnly,
            )
        }

        // 2. Look specifically for dates on lines labeled EXP / EXPIRY / USE BY / BEST BEFORE / BB / BBE.
        val lines = cleanedText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val expLineCandidates = lines
            .filter { expKeywordRegex.containsMatchIn(it) && !mfgKeywordRegex.containsMatchIn(it) }
            .flatMap { extractDatesFromSegment(it) }

        val allNonMfgCandidates = if (expLineCandidates.isNotEmpty()) {
            expLineCandidates
        } else {
            lines
                .filter { !mfgKeywordRegex.containsMatchIn(it) }
                .flatMap { extractDatesFromSegment(it) }
        }

        val validCandidates = allNonMfgCandidates.filter { !it.isInvalidCalendar }
        val distinctValid = validCandidates.distinctBy { it.isoDate }

        return when {
            distinctValid.size == 1 -> {
                val match = distinctValid.first()
                ExpiryParseResult.Clear(
                    isoDate = match.isoDate,
                    explanation = match.formatDescription,
                    matchedText = match.matchedText,
                    isMonthEndAssumed = match.isMonthYearOnly,
                )
            }
            distinctValid.size > 1 -> {
                ExpiryParseResult.Unclear(
                    reason = "Multiple dates were found (${distinctValid.joinToString { StockFormatters.formatDisplayDate(it.isoDate) }}). Please type the expiry date manually.",
                    detectedSnippet = snippet,
                )
            }
            allNonMfgCandidates.any { it.isInvalidCalendar } -> {
                ExpiryParseResult.Unclear(
                    reason = "The detected date does not appear to be valid. Please type the expiry date manually.",
                    detectedSnippet = snippet,
                )
            }
            else -> {
                ExpiryParseResult.Unclear(
                    reason = "No clear expiry date was found. Please type the expiry date manually.",
                    detectedSnippet = snippet,
                )
            }
        }
    }

    private fun extractManufactureDates(fullText: String): List<CandidateDate> {
        val lines = fullText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val labeled = mutableListOf<CandidateDate>()

        lines.forEachIndexed { index, line ->
            if (mfgKeywordRegex.containsMatchIn(line)) {
                val sameLine = extractDatesFromSegment(line).filter { !it.isInvalidCalendar }
                if (sameLine.isNotEmpty()) {
                    labeled.addAll(sameLine)
                } else if (index + 1 < lines.size) {
                    val nextLine = extractDatesFromSegment(lines[index + 1]).filter { !it.isInvalidCalendar }
                    labeled.addAll(nextLine)
                }
            }
        }
        return labeled
    }

    private fun extractDatesFromSegment(segment: String): List<CandidateDate> {
        val results = mutableListOf<CandidateDate>()
        val consumedRanges = mutableListOf<IntRange>()

        fun overlapsConsumed(range: IntRange): Boolean =
            consumedRanges.any { it.first <= range.last && range.first <= it.last }

        // YYYY-MM-DD
        isoDateRegex.findAll(segment).forEach { match ->
            if (overlapsConsumed(match.range)) return@forEach
            consumedRanges.add(match.range)
            val year = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            val day = match.groupValues[3].toIntOrNull()
            if (year != null && month != null && day != null && isValidDate(year, month, day)) {
                results.add(
                    CandidateDate(
                        isoDate = formatIso(year, month, day),
                        matchedText = match.value.trim(),
                        formatDescription = "YYYY-MM-DD format",
                        isMonthYearOnly = false,
                    )
                )
            } else {
                results.add(CandidateDate("", match.value.trim(), "", false, isInvalidCalendar = true))
            }
        }

        // DD MMM YYYY / DD MMM YY
        dmyNamedMonthRegex.findAll(segment).forEach { match ->
            if (overlapsConsumed(match.range)) return@forEach
            consumedRanges.add(match.range)
            val day = match.groupValues[1].toIntOrNull()
            val month = monthNames[match.groupValues[2].lowercase(Locale.US)]
            val year = normalizeYear(match.groupValues[3])
            if (year != null && month != null && day != null && isValidDate(year, month, day)) {
                results.add(
                    CandidateDate(
                        isoDate = formatIso(year, month, day),
                        matchedText = match.value.trim(),
                        formatDescription = "Day Month Year format",
                        isMonthYearOnly = false,
                    )
                )
            } else {
                results.add(CandidateDate("", match.value.trim(), "", false, isInvalidCalendar = true))
            }
        }

        // DD/MM/YYYY or DD/MM/YY
        dmyNumericRegex.findAll(segment).forEach { match ->
            if (overlapsConsumed(match.range)) return@forEach
            consumedRanges.add(match.range)
            val day = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            val year = normalizeYear(match.groupValues[3])
            if (year != null && month != null && day != null && isValidDate(year, month, day)) {
                results.add(
                    CandidateDate(
                        isoDate = formatIso(year, month, day),
                        matchedText = match.value.trim(),
                        formatDescription = "DD/MM/YYYY format — please verify day and month",
                        isMonthYearOnly = false,
                    )
                )
            } else {
                results.add(CandidateDate("", match.value.trim(), "", false, isInvalidCalendar = true))
            }
        }

        // MMM YYYY / MMM YY (Month/Year only -> last day of month)
        myNamedMonthRegex.findAll(segment).forEach { match ->
            if (overlapsConsumed(match.range)) return@forEach
            consumedRanges.add(match.range)
            val month = monthNames[match.groupValues[1].lowercase(Locale.US)]
            val year = normalizeYear(match.groupValues[2])
            if (year != null && month != null && year in 2000..2100) {
                val lastDay = lastDayOfMonth(year, month)
                results.add(
                    CandidateDate(
                        isoDate = formatIso(year, month, lastDay),
                        matchedText = match.value.trim(),
                        formatDescription = "Month/Year only — assumed last day of month",
                        isMonthYearOnly = true,
                    )
                )
            }
        }

        // MM/YYYY or MM/YY (Month/Year only -> last day of month)
        myNumericRegex.findAll(segment).forEach { match ->
            if (overlapsConsumed(match.range)) return@forEach
            consumedRanges.add(match.range)
            val month = match.groupValues[1].toIntOrNull()
            val year = normalizeYear(match.groupValues[2])
            if (year != null && month != null && month in 1..12 && year in 2000..2100) {
                val lastDay = lastDayOfMonth(year, month)
                results.add(
                    CandidateDate(
                        isoDate = formatIso(year, month, lastDay),
                        matchedText = match.value.trim(),
                        formatDescription = "MM/YYYY only — assumed last day of month",
                        isMonthYearOnly = true,
                    )
                )
            } else {
                results.add(CandidateDate("", match.value.trim(), "", true, isInvalidCalendar = true))
            }
        }

        return results
    }

    private fun normalizeYear(raw: String): Int? {
        val value = raw.toIntOrNull() ?: return null
        return when (raw.length) {
            2 -> 2000 + value
            4 -> if (value in 2000..2100) value else null
            else -> null
        }
    }

    private fun isValidDate(year: Int, month: Int, day: Int): Boolean {
        if (year !in 2000..2100 || month !in 1..12) return false
        return day in 1..lastDayOfMonth(year, month)
    }

    private fun lastDayOfMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    private fun addDurationToIsoDate(baseIso: String, amount: Int, unitRaw: String): String? {
        val parts = baseIso.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
        when {
            unitRaw.startsWith("day") -> cal.add(Calendar.DAY_OF_MONTH, amount)
            unitRaw.startsWith("mo") -> cal.add(Calendar.MONTH, amount)
            else -> cal.add(Calendar.YEAR, amount)
        }
        return formatIso(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    private fun formatIso(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
}
