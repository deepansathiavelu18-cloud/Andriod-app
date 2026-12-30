package com.example.util

object PhoneValidation {
    private val tenDigitRegex = Regex("^\\d{10}$")
    private val otpRegex = Regex("^\\d{6}$")

    fun digitsOnly(raw: String): String = raw.filter { it.isDigit() }

    fun isValidTenDigitPhone(raw: String): Boolean = tenDigitRegex.matches(digitsOnly(raw))

    fun isValidOtp(code: String): Boolean = otpRegex.matches(code)

    fun formatTenDigit(raw: String): String {
        val d = digitsOnly(raw)
        if (d.length != 10) return raw
        return "${d.substring(0, 3)} ${d.substring(3, 6)} ${d.substring(6, 10)}"
    }

    fun maskTenDigit(raw: String): String {
        val d = digitsOnly(raw)
        if (d.length != 10) return raw
        return "${d.substring(0, 3)} ••• ${d.substring(6, 10)}"
    }
}
