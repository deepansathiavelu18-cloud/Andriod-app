package com.example

import com.example.util.BarcodeValidationResult
import com.example.util.BarcodeValidator
import com.google.mlkit.vision.barcode.common.Barcode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidatorTest {

    @Test
    fun ean13_validAndInvalidCheckDigits() {
        assertTrue(BarcodeValidator.isValidEan13("4006381333931"))
        assertTrue(BarcodeValidator.isValidEan13("8901030895296"))
        assertFalse(BarcodeValidator.isValidEan13("4006381333932"))
        assertFalse(BarcodeValidator.isValidEan13("400638133393"))
        assertFalse(BarcodeValidator.isValidEan13("400638133393A"))

        val validResult = BarcodeValidator.validate("4006381333931", Barcode.FORMAT_EAN_13)
        assertTrue(validResult is BarcodeValidationResult.Valid)
        assertEquals("EAN-13", (validResult as BarcodeValidationResult.Valid).formatLabel)

        val invalidResult = BarcodeValidator.validate("4006381333930", Barcode.FORMAT_EAN_13)
        assertTrue(invalidResult is BarcodeValidationResult.InvalidCheckDigit)
        assertEquals("EAN-13", (invalidResult as BarcodeValidationResult.InvalidCheckDigit).formatLabel)
    }

    @Test
    fun ean8_validAndInvalidCheckDigits() {
        assertTrue(BarcodeValidator.isValidEan8("96385074"))
        assertFalse(BarcodeValidator.isValidEan8("96385075"))
        assertFalse(BarcodeValidator.isValidEan8("9638507"))

        val valid = BarcodeValidator.validate("96385074", Barcode.FORMAT_EAN_8)
        assertTrue(valid is BarcodeValidationResult.Valid)
        assertEquals("EAN-8", (valid as BarcodeValidationResult.Valid).formatLabel)

        val invalid = BarcodeValidator.validate("96385070", Barcode.FORMAT_EAN_8)
        assertTrue(invalid is BarcodeValidationResult.InvalidCheckDigit)
    }

    @Test
    fun upcA_validAndInvalidCheckDigits() {
        assertTrue(BarcodeValidator.isValidUpcA("036000291452"))
        assertTrue(BarcodeValidator.isValidUpcA("012345678905"))
        assertFalse(BarcodeValidator.isValidUpcA("036000291453"))
        assertFalse(BarcodeValidator.isValidUpcA("03600029145"))

        val valid = BarcodeValidator.validate("036000291452", Barcode.FORMAT_UPC_A)
        assertTrue(valid is BarcodeValidationResult.Valid)
        assertEquals("UPC-A", (valid as BarcodeValidationResult.Valid).formatLabel)

        val invalid = BarcodeValidator.validate("036000291459", Barcode.FORMAT_UPC_A)
        assertTrue(invalid is BarcodeValidationResult.InvalidCheckDigit)
    }

    @Test
    fun upcE_expansionAndCheckDigits() {
        // 042100005264 <-> 04252614
        assertEquals("042100005264", BarcodeValidator.expandUpcEToUpcA("04252614"))
        // 012300000455 (d6 == '3') <-> 0123453? Wait verify rule: 0123453 -> ns=0, d1=1,d2=2,d3=3,00000,d4=4,d5=5 -> 012300000458
        assertEquals("012300000458", BarcodeValidator.expandUpcEToUpcA("01234538"))
        // d6 == '4': 0123454x -> 01234000005x
        assertEquals("012340000057", BarcodeValidator.expandUpcEToUpcA("01234547"))
        // d6 in 5..9: 0123459x -> 01234500009x
        assertEquals("012345000092", BarcodeValidator.expandUpcEToUpcA("01234592"))
        // Invalid number system
        assertNull(BarcodeValidator.expandUpcEToUpcA("24252614"))

        assertTrue(BarcodeValidator.isValidUpcE("04252614"))
        assertFalse(BarcodeValidator.isValidUpcE("04252615"))

        val valid = BarcodeValidator.validate("04252614", Barcode.FORMAT_UPC_E)
        assertTrue(valid is BarcodeValidationResult.Valid)
        val invalid = BarcodeValidator.validate("04252610", Barcode.FORMAT_UPC_E)
        assertTrue(invalid is BarcodeValidationResult.InvalidCheckDigit)
    }

    @Test
    fun nonEanUpcFormats_passThroughAndStripGs1Prefix() {
        val code128 = BarcodeValidator.validate("BATCH-ABC-123", Barcode.FORMAT_CODE_128)
        assertTrue(code128 is BarcodeValidationResult.Valid)
        assertEquals("Code 128", (code128 as BarcodeValidationResult.Valid).formatLabel)

        val qr = BarcodeValidator.validate("https://example.com/item/42", Barcode.FORMAT_QR_CODE)
        assertTrue(qr is BarcodeValidationResult.Valid)
        assertEquals("QR", (qr as BarcodeValidationResult.Valid).formatLabel)

        val gs1 = BarcodeValidator.validate("\u001D0104006381333931", Barcode.FORMAT_DATA_MATRIX)
        assertTrue(gs1 is BarcodeValidationResult.Valid)
        assertEquals("0104006381333931", (gs1 as BarcodeValidationResult.Valid).code)
        assertEquals("GS1 DataMatrix", gs1.formatLabel)
    }

    @Test
    fun manualCheckDigitHelper_checksEanUpcLengthsOnly() {
        assertTrue(BarcodeValidator.hasValidManualCheckDigit(""))
        assertTrue(BarcodeValidator.hasValidManualCheckDigit("INTERNAL-99"))
        assertTrue(BarcodeValidator.hasValidManualCheckDigit("12345"))
        assertTrue(BarcodeValidator.hasValidManualCheckDigit("4006381333931"))
        assertFalse(BarcodeValidator.hasValidManualCheckDigit("4006381333932"))
        assertTrue(BarcodeValidator.hasValidManualCheckDigit("036000291452"))
        assertFalse(BarcodeValidator.hasValidManualCheckDigit("036000291453"))
        assertTrue(BarcodeValidator.hasValidManualCheckDigit("96385074"))
        assertTrue(BarcodeValidator.hasValidManualCheckDigit("04252614"))
        assertFalse(BarcodeValidator.hasValidManualCheckDigit("96385070"))
    }
}
