package ir.hesabkhane.app.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.hardware.fingerprint.FingerprintManager
import android.os.Build
import android.os.CancellationSignal

object FingerprintAuthenticator {
    @SuppressLint("MissingPermission")
    fun isAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return runCatching {
            val manager = context.getSystemService(Context.FINGERPRINT_SERVICE) as? FingerprintManager
            manager != null && manager.isHardwareDetected && manager.hasEnrolledFingerprints()
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun authenticate(
        activity: Activity,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (!isAvailable(activity)) {
            onFailure("حسگر اثر انگشت در این دستگاه آماده نیست؛ با PIN وارد شو.")
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onFailure("ورود با اثر انگشت از Android 9 به بالا پشتیبانی می‌شود.")
            return
        }
        runCatching {
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle("ورود امن به حساب‌خانه")
                .setSubtitle("برای ورود، اثر انگشت ثبت‌شده را تأیید کن.")
                .setNegativeButton("ورود با PIN", activity.mainExecutor) { _, _ ->
                    onFailure("ورود با اثر انگشت لغو شد؛ از PIN استفاده کن.")
                }
                .build()

            prompt.authenticate(
                CancellationSignal(),
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationFailed() {
                        onFailure("اثر انگشت شناسایی نشد؛ دوباره امتحان کن یا PIN را وارد کن.")
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onFailure(errString?.toString()?.takeIf(String::isNotBlank)
                            ?: "تأیید اثر انگشت انجام نشد؛ با PIN وارد شو.")
                    }
                }
            )
        }.onFailure {
            onFailure("بازکردن قفل با اثر انگشت ممکن نشد؛ با PIN وارد شو.")
        }
    }
}