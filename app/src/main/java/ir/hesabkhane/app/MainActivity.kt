package ir.hesabkhane.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.hesabkhane.app.data.SmsShareReceiver
import ir.hesabkhane.app.ui.HesabKhaneApp
import java.io.File

class MainActivity : ComponentActivity() {
    private var sharedMessage by mutableStateOf<SmsShareReceiver.SharedMessage?>(null)
    private var startupCrashReport by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashReportHandler()
        startupCrashReport = readCrashReport()
        sharedMessage = runCatching { SmsShareReceiver.extract(this, intent) }.getOrNull()

        setContent {
            val report = startupCrashReport
            if (report != null) {
                StartupCrashReportScreen(
                    report = report,
                    onCopy = { copyCrashReport(report) },
                    onRetry = {
                        File(filesDir, CRASH_REPORT_FILE).delete()
                        startupCrashReport = null
                    }
                )
            } else {
                val current = sharedMessage
                HesabKhaneApp(
                    sharedSmsSender = current?.sender,
                    sharedSmsText = current?.body,
                    onSharedSmsConsumed = { sharedMessage = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedMessage = runCatching { SmsShareReceiver.extract(this, intent) }.getOrNull()
    }

    private fun installCrashReportHandler() {
        synchronized(MainActivity::class.java) {
            if (crashHandlerInstalled) return
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            val appContext = applicationContext
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                runCatching {
                    val report = buildCrashReport(error)
                    appContext.openFileOutput(CRASH_REPORT_FILE, MODE_PRIVATE).use {
                        it.write(report.toByteArray(Charsets.UTF_8))
                    }
                }
                if (previousHandler != null) {
                    previousHandler.uncaughtException(thread, error)
                } else {
                    android.os.Process.killProcess(android.os.Process.myPid())
                }
            }
            crashHandlerInstalled = true
        }
    }

    private fun readCrashReport(): String? = runCatching {
        File(filesDir, CRASH_REPORT_FILE)
            .takeIf { it.isFile }
            ?.readText(Charsets.UTF_8)
            ?.take(MAX_CRASH_REPORT_CHARS)
    }.getOrNull()?.takeIf(String::isNotBlank)

    private fun copyCrashReport(report: String) {
        runCatching {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("HesabKhane technical report", report))
            Toast.makeText(this, "گزارش فنی کپی شد؛ آن را در گفت‌وگو ارسال کن.", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(this, "کپی گزارش ممکن نشد.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildCrashReport(error: Throwable): String = buildString {
        appendLine("HesabKhane startup/runtime crash")
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 5) {
            val cause = current ?: break
            appendLine(if (depth == 0) cause.javaClass.name else "Caused by: ${cause.javaClass.name}")
            sanitizeCrashMessage(cause.message)?.let { appendLine("Message: $it") }
            cause.stackTrace.take(32).forEach { frame ->
                append("  at ")
                append(frame.className)
                append(".")
                append(frame.methodName)
                append("(")
                append(frame.fileName ?: "Unknown Source")
                if (frame.lineNumber >= 0) {
                    append(":")
                    append(frame.lineNumber)
                }
                appendLine(")")
            }
            current = cause.cause
            depth++
        }
    }.take(MAX_CRASH_REPORT_CHARS)

    private fun sanitizeCrashMessage(message: String?): String? {
        val safe = message
            ?.replace(Regex("""(?i)(token|password|pin|sms|message|body)\\s*[=:]\\s*[^,;\\s]+"""), "$1=[redacted]")
            ?.replace(Regex("""\\b\\d{4,}\\b"""), "[digits]")
            ?.replace(Regex("""[\\r\\n\\t]+"""), " ")
            ?.trim()
            ?.take(240)
        return safe?.takeIf(String::isNotBlank)
    }

    companion object {
        private const val CRASH_REPORT_FILE = "hesabkhane_last_crash.txt"
        private const val MAX_CRASH_REPORT_CHARS = 12_000

        @Volatile
        private var crashHandlerInstalled = false
    }
}

@Composable
private fun StartupCrashReportScreen(
    report: String,
    onCopy: () -> Unit,
    onRetry: () -> Unit
) {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "اجرای قبلی حساب‌خانه متوقف شد",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "برای پیدا کردن علت، گزارش فنی زیر ذخیره شده است. این گزارش نوع خطا، پیام فنی پالایش‌شده و مسیر کد را نشان می‌دهد. رشته‌های عددی بلند و فیلدهای حساس حذف می‌شوند؛ متن پیامک و اطلاعات تراکنش ذخیره نمی‌شود.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(report, style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = onCopy, modifier = Modifier.fillMaxWidth()) {
                    Text("کپی گزارش فنی")
                }
                OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Text("تلاش دوباره برای اجرای برنامه")
                }
            }
        }
    }
}
