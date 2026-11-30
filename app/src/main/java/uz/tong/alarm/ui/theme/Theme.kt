package uz.tong.alarm.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.tong.alarm.data.Prefs

// Curated palette: near-black AMOLED backgrounds with soft periwinkle accent.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF7C9BFF),
    onPrimary = Color(0xFF0B1030),
    primaryContainer = Color(0xFF2B3A7A),
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = Color(0xFFB8C4FF),
    onSecondary = Color(0xFF13183A),
    secondaryContainer = Color(0xFF26304F),
    onSecondaryContainer = Color(0xFFDDE3FF),
    tertiary = Color(0xFFFFB86B),
    onTertiary = Color(0xFF2C1A00),
    tertiaryContainer = Color(0xFF4A3010),
    onTertiaryContainer = Color(0xFFFFDDB8),
    background = Color(0xFF0A0B10),
    onBackground = Color(0xFFF2F3F8),
    surface = Color(0xFF0A0B10),
    onSurface = Color(0xFFF2F3F8),
    surfaceVariant = Color(0xFF1E2130),
    onSurfaceVariant = Color(0xFF9DA3B8),
    surfaceContainerLowest = Color(0xFF07080C),
    surfaceContainerLow = Color(0xFF10121A),
    surfaceContainer = Color(0xFF15171F),
    surfaceContainerHigh = Color(0xFF1E2130),
    surfaceContainerHighest = Color(0xFF282C3C),
    outline = Color(0xFF3A3F55),
    outlineVariant = Color(0xFF242838),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF3A0008),
    errorContainer = Color(0xFF4A1B22),
    onErrorContainer = Color(0xFFFFDADC),
    inverseSurface = Color(0xFFF2F3F8),
    inverseOnSurface = Color(0xFF15171F),
    inversePrimary = Color(0xFF3B5BDB),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF3B5BDB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE4FF),
    onPrimaryContainer = Color(0xFF0E1E5C),
    secondary = Color(0xFF5566A8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E6FF),
    onSecondaryContainer = Color(0xFF131C45),
    tertiary = Color(0xFFD97A1A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB8),
    onTertiaryContainer = Color(0xFF2C1A00),
    background = Color(0xFFF2F3F8),
    onBackground = Color(0xFF0E1020),
    surface = Color(0xFFF2F3F8),
    onSurface = Color(0xFF0E1020),
    surfaceVariant = Color(0xFFE6E8F2),
    onSurfaceVariant = Color(0xFF666C85),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEEF0F7),
    surfaceContainerHighest = Color(0xFFE3E6F0),
    outline = Color(0xFFC3C7D6),
    outlineVariant = Color(0xFFE0E3EE),
    error = Color(0xFFE0394C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDADC),
    onErrorContainer = Color(0xFF410008),
    inverseSurface = Color(0xFF1C1E2A),
    inverseOnSurface = Color(0xFFF2F3F8),
    inversePrimary = Color(0xFF9DB3FF),
)

val TongTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Light, fontSize = 88.sp, lineHeight = 96.sp, letterSpacing = (-3).sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Light, fontSize = 56.sp, lineHeight = 64.sp, letterSpacing = (-2).sp),
    displaySmall = TextStyle(fontWeight = FontWeight.Light, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-1.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

val TongShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/** Monospace-like digits for timers and stopwatch so the text does not jitter. */
const val TABULAR_DIGITS = "tnum"

/** Warm "sunrise" gradient used by the ring screen and accents. */
val Sunrise = listOf(Color(0xFF5B6CFF), Color(0xFFB06CFF), Color(0xFFFF7B8E), Color(0xFFFFB36B))

@Composable
fun isDarkTheme(forceDark: Boolean = false): Boolean {
    val pref by Prefs.theme.collectAsState()
    return forceDark || when (pref) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
}

@Composable
fun TongTheme(forceDark: Boolean = false, content: @Composable () -> Unit) {
    val dark = isDarkTheme(forceDark)
    val dynamic by Prefs.dynamicColor.collectAsState()
    val ctx = LocalContext.current
    val colors = when {
        dynamic && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, typography = TongTypography, shapes = TongShapes) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
    }
}
