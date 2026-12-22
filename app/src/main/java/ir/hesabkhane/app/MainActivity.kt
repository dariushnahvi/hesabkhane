package ir.hesabkhane.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.hesabkhane.app.data.SmsShareReceiver
import ir.hesabkhane.app.ui.HesabKhaneApp

class MainActivity : ComponentActivity() {
    private var sharedMessage by mutableStateOf<SmsShareReceiver.SharedMessage?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sharedMessage = SmsShareReceiver.extract(this, intent)
        setContent {
            val current = sharedMessage
            HesabKhaneApp(
                sharedSmsSender = current?.sender,
                sharedSmsText = current?.body,
                onSharedSmsConsumed = { sharedMessage = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedMessage = SmsShareReceiver.extract(this, intent)
    }
}
