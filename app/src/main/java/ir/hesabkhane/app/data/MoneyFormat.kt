package ir.hesabkhane.app.data

import java.math.BigInteger

object MoneyFormat {
    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    @Volatile private var rialDisplay = false
    @Volatile private var concealAmounts = false

    fun configure(currencyUnit:String, hideAmounts:Boolean) {
        rialDisplay = currencyUnit == "rial"
        concealAmounts = hideAmounts
    }

    fun currencyLabel():String = if(rialDisplay) "ریال" else "تومان"

    fun normalizeDigits(value:String):String = buildString(value.length) {
        value.forEach { ch ->
            when {
                ch in '۰'..'۹' -> append(('0'.code+ch.code-'۰'.code).toChar())
                ch in '٠'..'٩' -> append(('0'.code+ch.code-'٠'.code).toChar())
                else -> append(ch)
            }
        }
    }

    fun parseToman(value:String):Long? {
        val normalized=normalizeDigits(value).filterNot { it.isWhitespace()||it==','||it=='٬' }
        val parsed=normalized.takeIf { it.isNotEmpty()&&it.all(Char::isDigit) }?.toLongOrNull() ?: return null
        if(!rialDisplay) return parsed
        if(parsed%10L!=0L) return null
        return parsed/10L
    }

    fun formatToman(value:Long):String {
        if(concealAmounts) return "••••"
        val displayValue=if(rialDisplay) BigInteger.valueOf(value).multiply(BigInteger.TEN).toString() else value.toString()
        val negative=displayValue.startsWith("-")
        val digits=displayValue.removePrefix("-")
        val grouped=digits.reversed().chunked(3).joinToString(",").reversed()
        val formatted=grouped.map { ch -> if(ch in '0'..'9') PERSIAN_DIGITS[ch-'0'] else ch }.joinToString("")
        return if(negative) "−$formatted" else formatted
    }
}
