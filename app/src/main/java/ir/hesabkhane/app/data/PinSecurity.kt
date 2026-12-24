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
    private const val FAILED_ATTEMPTS_KEY="pin_failed_attempts"
    private const val LOCK_UNTIL_KEY="pin_lock_until"
    private const val BIOMETRIC_ENABLED_KEY="biometric_enabled"
    private const val BIOMETRIC_CHOICE_KEY="biometric_choice_set"
    private const val ITERATIONS=310_000
    private const val KEY_BITS=256

    fun isConfigured(context:Context):Boolean {
        val prefs=context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        return !prefs.getString(SALT_KEY,null).isNullOrBlank() && !prefs.getString(HASH_KEY,null).isNullOrBlank()
    }

    fun setPin(context:Context,pin:String) {
        val normalized=MoneyFormat.normalizeDigits(pin)
        require(normalized.length in 6..12 && normalized.all(Char::isDigit)) { "PIN باید ۶ تا ۱۲ رقم باشد." }
        val salt=ByteArray(16).also(SecureRandom()::nextBytes)
        val hash=derive(normalized,salt)
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
            .putString(SALT_KEY,Base64.encodeToString(salt,Base64.NO_WRAP))
            .putString(HASH_KEY,Base64.encodeToString(hash,Base64.NO_WRAP))
            .remove(FAILED_ATTEMPTS_KEY).remove(LOCK_UNTIL_KEY).commit()
    }

    fun isBiometricEnabled(context:Context):Boolean =
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
            .getBoolean(BIOMETRIC_ENABLED_KEY,false)

    fun hasBiometricPreference(context:Context):Boolean =
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
            .getBoolean(BIOMETRIC_CHOICE_KEY,false)

    fun setBiometricEnabled(context:Context,enabled:Boolean) {
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
            .putBoolean(BIOMETRIC_ENABLED_KEY,enabled)
            .putBoolean(BIOMETRIC_CHOICE_KEY,true).apply()
    }

    fun remainingLockMillis(context:Context):Long {
        val prefs=context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        return (prefs.getLong(LOCK_UNTIL_KEY,0L)-System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun verify(context:Context,pin:String):Boolean {
        val prefs=context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        if(remainingLockMillis(context)>0L) return false
        val saltEncoded=prefs.getString(SALT_KEY,null) ?: return false
        val expectedEncoded=prefs.getString(HASH_KEY,null) ?: return false
        val valid=runCatching {
            val salt=Base64.decode(saltEncoded,Base64.NO_WRAP)
            val expected=Base64.decode(expectedEncoded,Base64.NO_WRAP)
            val actual=derive(MoneyFormat.normalizeDigits(pin),salt)
            MessageDigest.isEqual(expected,actual)
        }.getOrDefault(false)
        if(valid) {
            prefs.edit().remove(FAILED_ATTEMPTS_KEY).remove(LOCK_UNTIL_KEY).apply()
            return true
        }
        val attempts=prefs.getInt(FAILED_ATTEMPTS_KEY,0)+1
        val editor=prefs.edit().putInt(FAILED_ATTEMPTS_KEY,attempts)
        if(attempts>=5) {
            val exponent=(attempts-5).coerceIn(0,5)
            val delay=(30_000L shl exponent).coerceAtMost(30L*60L*1000L)
            editor.putLong(LOCK_UNTIL_KEY,System.currentTimeMillis()+delay)
        }
        editor.apply()
        return false
    }

    fun clear(context:Context) {
        context.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit()
            .remove(SALT_KEY).remove(HASH_KEY).remove(FAILED_ATTEMPTS_KEY).remove(LOCK_UNTIL_KEY)
            .remove(BIOMETRIC_ENABLED_KEY).remove(BIOMETRIC_CHOICE_KEY).apply()
    }

    private fun derive(pin:String,salt:ByteArray):ByteArray {
        val spec=PBEKeySpec(pin.toCharArray(),salt,ITERATIONS,KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }
}
