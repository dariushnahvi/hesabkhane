package ir.hesabkhane.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import ir.hesabkhane.app.data.MoneyFormat
import kotlin.math.roundToLong

/**
 * Counts financial amounts into view while delegating the final presentation to
 * MoneyFormat so the app's amount-concealment setting is always respected.
 */
@Composable
fun AnimatedMoneyText(
    value: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    includeCurrencyLabel: Boolean = false,
    includeWords: Boolean = false,
    wordsOnly: Boolean = false,
    durationMillis: Int = 680
) {
    val animation = remember { Animatable(0.0) }
    val supportsPreciseCounting = value in -9_007_199_254_740_991L..9_007_199_254_740_991L

    LaunchedEffect(value) {
        if (supportsPreciseCounting) {
            animation.animateTo(
                targetValue = value.toDouble(),
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            animation.snapTo(value.toDouble())
        }
    }

    // Above Double's exact-integer range, show the original Long instead of a
    // rounded approximation. This keeps unusually large balances accurate.
    val displayedValue = if (supportsPreciseCounting) animation.value.roundToLong() else value
    val amountText = when {
        includeWords -> MoneyFormat.formatTomanWithWords(displayedValue)
        wordsOnly -> MoneyFormat.amountInWords(displayedValue)
        else -> MoneyFormat.formatToman(displayedValue)
    }
    val suffix = if (includeCurrencyLabel && !includeWords) " " + MoneyFormat.currencyLabel() else ""

    Text(
        text = amountText + suffix,
        modifier = modifier,
        style = style,
        color = color
    )
}

/** Animates progress changes without changing the source value or its rounding. */
@Composable
fun AnimatedProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "finance-progress"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier,
        color = color
    )
}
