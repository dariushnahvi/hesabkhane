package ir.hesabkhane.app.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinSecurity {
    private const val PREFS="hesabkhane_local"
    private const val SALT_KEY="pin_salt"
    private const val HASH_KEY="pin_hash"
    private const val ITERATIONS=310_000
    private const val KEY_BITS=256

    fun isConfigured(context:Context):Boolean {
        val prefs=context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        return !prefs.getString(SALT_KEY,null).isNullOrBlank() && !prefs.getString(HASH_KEY,null).isNullOrBlank()
    }

    fun setPin(context:Context,pin:String) {
        val normalized=MoneyFormat.normalizeDigits(pin)
        require(normalized.length in 4..12 && normalized.all(Char::isDigit)) { "PIN باید ۴ تا ۱۲ رقم باشد." }
        val salt=ByteArray(16).also(SecureRandom()::nextBytes)
        val hash=derive(normalized,salt)
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
            .putString(SALT_KEY,Base64.encodeToString(salt,Base64.NO_WRAP))
            .putString(HASH_KEY,Base64.encodeToString(hash,Base64.NO_WRAP)).commit()
    }

    fun verify(context:Context,pin:String):Boolean {
        val prefs=context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        val saltEncoded=prefs.getString(SALT_KEY,null) ?: return false
        val expectedEncoded=prefs.getString(HASH_KEY,null) ?: return false
        return runCatching {
            val salt=Base64.decode(saltEncoded,Base64.NO_WRAP)
            val expected=Base64.decode(expectedEncoded,Base64.NO_WRAP)
            val actual=derive(MoneyFormat.normalizeDigits(pin),salt)
            MessageDigest.isEqual(expected,actual)
        }.getOrDefault(false)
    }

    fun clear(context:Context) {
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
            .remove(SALT_KEY).remove(HASH_KEY).apply()
    }

    private fun derive(pin:String,salt:ByteArray):ByteArray {
        val spec=PBEKeySpec(pin.toCharArray(),salt,ITERATIONS,KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }
}
