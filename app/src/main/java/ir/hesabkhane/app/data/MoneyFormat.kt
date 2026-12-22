package ir.hesabkhane.app.data

import java.math.BigInteger

object MoneyFormat {
    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private val THOUSAND = BigInteger.valueOf(1000L)
    private val SCALES = listOf("", "هزار", "میلیون", "میلیارد", "تریلیون", "کوادریلیون", "کوینتیلیون", "سکستیلیون")
    private val ONES = listOf("صفر", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه")
    private val TEENS = listOf("ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده")
    private val TENS = listOf("", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود")
    private val HUNDREDS = listOf("", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد")
    @Volatile private var rialDisplay = false
    @Volatile private var concealAmounts = false

    fun configure(currencyUnit: String, hideAmounts: Boolean) {
        rialDisplay = currencyUnit == "rial"
        concealAmounts = hideAmounts
    }

    fun currencyLabel(): String = if (rialDisplay) "ریال" else "تومان"

    fun normalizeDigits(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when {
                ch in '۰'..'۹' -> append(('0'.code + ch.code - '۰'.code).toChar())
                ch in '٠'..'٩' -> append(('0'.code + ch.code - '٠'.code).toChar())
                else -> append(ch)
            }
        }
    }

    fun parseToman(value: String): Long? {
        val normalized = normalizeDigits(value).filterNot { it.isWhitespace() || it == ',' || it == '٬' }
        val parsed = normalized.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }?.toLongOrNull() ?: return null
        if (!rialDisplay) return parsed
        if (parsed % 10L != 0L) return null
        return parsed / 10L
    }

    fun formatToman(value: Long): String {
        if (concealAmounts) return "••••"
        return formatBigInteger(displayValue(value))
    }

    /** Two-line amount presentation used consistently across financial screens. */
    fun formatTomanWithWords(value: Long): String {
        if (concealAmounts) return "••••"
        val label = currencyLabel()
        return formatToman(value) + " " + label + "\n" +
            numberToPersianWords(displayValue(value)) + " " + label
    }

    /** Formats a raw amount whose unit is already known and must not be converted again. */
    fun formatRawAmountWithWords(value: Long, unitLabel: String): String {
        if (concealAmounts) return "••••"
        val amount = BigInteger.valueOf(value)
        return formatBigInteger(amount) + " " + unitLabel + "\n" +
            numberToPersianWords(amount) + " " + unitLabel
    }

    fun amountInWords(value: Long): String {
        if (concealAmounts) return "••••"
        return numberToPersianWords(displayValue(value))
    }

    private fun displayValue(value: Long): BigInteger {
        val amount = BigInteger.valueOf(value)
        return if (rialDisplay) amount.multiply(BigInteger.TEN) else amount
    }

    private fun formatBigInteger(value: BigInteger): String {
        val negative = value.signum() < 0
        val grouped = value.abs().toString().reversed().chunked(3).joinToString(",").reversed()
        val formatted = grouped.map { ch ->
            if (ch in '0'..'9') PERSIAN_DIGITS[ch - '0'] else ch
        }.joinToString("")
        return if (negative) "−" + formatted else formatted
    }

    private fun numberToPersianWords(input: BigInteger): String {
        if (input == BigInteger.ZERO) return "صفر"
        val negative = input.signum() < 0
        var remaining = input.abs()
        val parts = mutableListOf<String>()
        var groupIndex = 0
        while (remaining > BigInteger.ZERO && groupIndex < SCALES.size) {
            val divided = remaining.divideAndRemainder(THOUSAND)
            val group = divided[1].toInt()
            if (group > 0) {
                val words = triadToWords(group)
                val scale = SCALES[groupIndex]
                parts.add(if (scale.isEmpty()) words else words + " " + scale)
            }
            remaining = divided[0]
            groupIndex++
        }
        if (remaining > BigInteger.ZERO) return (if (negative) "منفی " else "") + formatBigInteger(input)
        val result = parts.asReversed().joinToString(" و ")
        return if (negative) "منفی " + result else result
    }

    private fun triadToWords(value: Int): String {
        val parts = mutableListOf<String>()
        val hundreds = value / 100
        val remainder = value % 100
        if (hundreds > 0) parts.add(HUNDREDS[hundreds])
        when {
            remainder in 10..19 -> parts.add(TEENS[remainder - 10])
            remainder >= 20 -> {
                parts.add(TENS[remainder / 10])
                if (remainder % 10 > 0) parts.add(ONES[remainder % 10])
            }
            remainder in 1..9 -> parts.add(ONES[remainder])
        }
        return parts.joinToString(" و ")
    }
}
