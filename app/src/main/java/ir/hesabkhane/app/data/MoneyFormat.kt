package ir.hesabkhane.app.data

object MoneyFormat {
    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"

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
        val digits = normalizeDigits(value).filter(Char::isDigit)
        return digits.takeIf { it.isNotEmpty() }?.toLongOrNull()
    }

    fun formatToman(value: Long): String {
        val raw = value.toString()
        val negative = raw.startsWith("-")
        val digits = raw.removePrefix("-")
        val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
        val formatted = grouped.map { ch ->
            if (ch in '0'..'9') PERSIAN_DIGITS[ch - '0'] else ch
        }.joinToString("")
        return if (negative) "−$formatted" else formatted
    }
}
