package ir.hesabkhane.app

import ir.hesabkhane.app.data.MoneyFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun parsesPersianDigits() {
        assertEquals(1250000L, MoneyFormat.parseToman("۱,۲۵۰,۰۰۰"))
    }

    @Test
    fun parsesArabicIndicDigits() {
        assertEquals(9876L, MoneyFormat.parseToman("٩٬٨٧٦"))
    }

    @Test
    fun formatsPersianGroupedDigits() {
        assertEquals("۱,۲۳۴,۵۶۷", MoneyFormat.formatToman(1_234_567))
    }

    @Test
    fun rejectsTextWithoutDigits() {
        assertNull(MoneyFormat.parseToman("مبلغ"))
    }
}
