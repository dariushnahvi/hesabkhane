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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import ir.hesabkhane.app.data.MoneyFormat
import java.math.BigDecimal
import java.math.RoundingMode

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
    val progress = remember { Animatable(0f) }
    var startAmount by remember { mutableStateOf(0L) }
    var targetAmount by remember { mutableStateOf(value) }

    LaunchedEffect(value) {
        val currentlyDisplayed = interpolateLong(startAmount, targetAmount, progress.value)
        startAmount = currentlyDisplayed
        targetAmount = value
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = durationMillis,
                easing = FastOutSlowInEasing
            )
        )
    }

    val displayedValue = interpolateLong(startAmount, targetAmount, progress.value)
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

/** Interpolates in decimal arithmetic so even large Long balances end exactly at their source value. */
private fun interpolateLong(start: Long, end: Long, fraction: Float): Long {
    if (fraction <= 0f) return start
    if (fraction >= 1f) return end
    val startValue = BigDecimal.valueOf(start)
    val difference = BigDecimal.valueOf(end).subtract(startValue)
    return startValue
        .add(difference.multiply(BigDecimal.valueOf(fraction.toDouble())))
        .setScale(0, RoundingMode.HALF_UP)
        .longValueExact()
}

/** Animates progress changes without changing the source value or its rounding. */
@Composable
fun AnimatedProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val safeProgress = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val animatedProgress by animateFloatAsState(
        targetValue = safeProgress,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "finance-progress"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier,
        color = color
    )
}
