package ir.hesabkhane.app.ui

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.WindowInsetsController
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object HesabKhaneThemeMode {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    fun normalize(value: String?): String = when (value?.lowercase()) {
        LIGHT -> LIGHT
        DARK -> DARK
        else -> SYSTEM
    }
}

object HesabKhaneSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
}

private val HesabKhaneLightColors = lightColorScheme(
    primary = Color(0xFF176B55),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EEE3),
    onPrimaryContainer = Color(0xFF103D30),
    secondary = Color(0xFF5262A8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E7FF),
    onSecondaryContainer = Color(0xFF202C68),
    tertiary = Color(0xFF94601C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8C7),
    onTertiaryContainer = Color(0xFF30200A),
    error = Color(0xFFB63F43),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD8),
    onErrorContainer = Color(0xFF410006),
    background = Color(0xFFF5F8F6),
    onBackground = Color(0xFF17241E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17241E),
    surfaceVariant = Color(0xFFE8EFEB),
    onSurfaceVariant = Color(0xFF53635B),
    outline = Color(0xFF84938B),
    outlineVariant = Color(0xFFC9D4CE),
    inverseSurface = Color(0xFF29362F),
    inverseOnSurface = Color(0xFFECF3EF),
    inversePrimary = Color(0xFF8DD4B2),
    surfaceTint = Color(0xFF176B55)
)

private val HesabKhaneDarkColors = darkColorScheme(
    primary = Color(0xFF8DD4B2),
    onPrimary = Color(0xFF073A2C),
    primaryContainer = Color(0xFF155440),
    onPrimaryContainer = Color(0xFFC7F5DC),
    secondary = Color(0xFFB7C0FF),
    onSecondary = Color(0xFF252F68),
    secondaryContainer = Color(0xFF39457F),
    onSecondaryContainer = Color(0xFFE1E5FF),
    tertiary = Color(0xFFF2BE79),
    onTertiary = Color(0xFF492B00),
    tertiaryContainer = Color(0xFF68420D),
    onTertiaryContainer = Color(0xFFFFDEA9),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101815),
    onBackground = Color(0xFFE6F0EA),
    surface = Color(0xFF17211D),
    onSurface = Color(0xFFE6F0EA),
    surfaceVariant = Color(0xFF28352F),
    onSurfaceVariant = Color(0xFFB5C4BB),
    outline = Color(0xFF81958A),
    outlineVariant = Color(0xFF3D4B43),
    inverseSurface = Color(0xFFE6F0EA),
    inverseOnSurface = Color(0xFF29362F),
    inversePrimary = Color(0xFF176B55),
    surfaceTint = Color(0xFF8DD4B2)
)

private val HesabKhaneTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 45.sp, lineHeight = 52.sp),
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 29.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 25.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp)
)

private val HesabKhaneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun HesabKhaneTheme(
    themeMode: String = HesabKhaneThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val normalizedMode = HesabKhaneThemeMode.normalize(themeMode)
    val darkTheme = when (normalizedMode) {
        HesabKhaneThemeMode.DARK -> true
        HesabKhaneThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    val colors = if (darkTheme) HesabKhaneDarkColors else HesabKhaneLightColors
    val context = LocalContext.current
    val activity = context as? Activity

    SideEffect {
        activity?.window?.let { window ->
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.surface.toArgb()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val appearance = if (darkTheme) 0 else
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                window.insetsController?.setSystemBarsAppearance(
                    appearance,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                )
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = if (darkTheme) 0 else
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = HesabKhaneTypography,
        shapes = HesabKhaneShapes,
        content = content
    )
}
