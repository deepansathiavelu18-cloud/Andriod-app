package com.example.util

import com.google.mlkit.vision.barcode.common.Barcode

sealed interface BarcodeValidationResult {
    data class Valid(
        val code: String,
        val formatLabel: String,
    ) : BarcodeValidationResult

    data class InvalidCheckDigit(
        val code: String,
        val formatLabel: String,
    ) : BarcodeValidationResult
}

/**
 * Verifies GS1 check digits for EAN-13, EAN-8, UPC-A, and UPC-E barcodes.
 * Code 128, QR, and DataMatrix are accepted without an EAN/UPC check digit.
 */
object BarcodeValidator {

    fun validate(rawValue: String, mlKitFormat: Int): BarcodeValidationResult {
        val code = rawValue.trimStart('\u001D').trim()
        return when (mlKitFormat) {
            Barcode.FORMAT_EAN_13 ->
                if (isValidEan13(code)) BarcodeValidationResult.Valid(code, "EAN-13")
                else BarcodeValidationResult.InvalidCheckDigit(code, "EAN-13")

            Barcode.FORMAT_EAN_8 ->
                if (isValidEan8(code)) BarcodeValidationResult.Valid(code, "EAN-8")
                else BarcodeValidationResult.InvalidCheckDigit(code, "EAN-8")

            Barcode.FORMAT_UPC_A ->
                if (isValidUpcA(code)) BarcodeValidationResult.Valid(code, "UPC-A")
                else BarcodeValidationResult.InvalidCheckDigit(code, "UPC-A")

            Barcode.FORMAT_UPC_E ->
                if (isValidUpcE(code)) BarcodeValidationResult.Valid(code, "UPC-E")
                else BarcodeValidationResult.InvalidCheckDigit(code, "UPC-E")

            Barcode.FORMAT_CODE_128 -> BarcodeValidationResult.Valid(code, "Code 128")
            Barcode.FORMAT_QR_CODE -> BarcodeValidationResult.Valid(code, "QR")
            Barcode.FORMAT_DATA_MATRIX -> BarcodeValidationResult.Valid(code, "GS1 DataMatrix")
            else -> BarcodeValidationResult.Valid(code, "Barcode")
        }
    }

    /**
     * Best-effort check for manually typed barcodes: only checks 8-, 12-, or 13-digit
     * all-numeric strings that match EAN/UPC lengths.
     */
    fun hasValidManualCheckDigit(input: String): Boolean {
        val code = input.trim()
        if (code.isEmpty() || !code.all { it.isDigit() }) return true
        return when (code.length) {
            13 -> isValidEan13(code)
            12 -> isValidUpcA(code)
            8 -> isValidEan8(code) || isValidUpcE(code)
            else -> true
        }
    }

    fun isValidEan13(code: String): Boolean =
        code.length == 13 && code.all { it.isDigit() } && hasValidMod10CheckDigit(code)

    fun isValidEan8(code: String): Boolean =
        code.length == 8 && code.all { it.isDigit() } && hasValidMod10CheckDigit(code)

    fun isValidUpcA(code: String): Boolean =
        code.length == 12 && code.all { it.isDigit() } && hasValidMod10CheckDigit(code)

    fun isValidUpcE(code: String): Boolean {
        if (code.length != 8 || !code.all { it.isDigit() }) return false
        val expanded = expandUpcEToUpcA(code) ?: return false
        return isValidUpcA(expanded)
    }

    /**
     * Expands an 8-digit UPC-E barcode (number system + 6 data digits + check digit)
     * into its canonical 12-digit UPC-A representation using the GS1 expansion rules.
     */
    fun expandUpcEToUpcA(upce: String): String? {
        if (upce.length != 8 || !upce.all { it.isDigit() }) return null
        val ns = upce[0]
        if (ns != '0' && ns != '1') return null
        val d1 = upce[1]
        val d2 = upce[2]
        val d3 = upce[3]
        val d4 = upce[4]
        val d5 = upce[5]
        val d6 = upce[6]
        val check = upce[7]

        val body = when (d6) {
            '0', '1', '2' -> "$d1$d2${d6}0000$d3$d4$d5"
            '3' -> "$d1$d2${d3}00000$d4$d5"
            '4' -> "$d1$d2$d3${d4}00000$d5"
            else -> "$d1$d2$d3$d4${d5}0000$d6"
        }
        return "$ns$body$check"
    }

    /**
     * GS1 Modulo-10 check digit algorithm:
     * Starting from the rightmost data digit (index length - 2) moving left,
     * multiply alternating digits by 3 and 1.
     */
    private fun hasValidMod10CheckDigit(digits: String): Boolean {
        val providedCheck = digits.last() - '0'
        var sum = 0
        var weight = 3
        for (i in digits.length - 2 downTo 0) {
            val d = digits[i] - '0'
            sum += d * weight
            weight = if (weight == 3) 1 else 3
        }
        val expectedCheck = (10 - (sum % 10)) % 10
        return providedCheck == expectedCheck
    }
}
