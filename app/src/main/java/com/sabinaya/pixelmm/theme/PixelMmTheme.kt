package com.sabinaya.pixelmm.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

/** Semantic spacing tokens for PixelMM's settings surfaces. */
data class PixelSpacing(
    val xSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val screenHorizontal: Dp = 20.dp,
    val cardPadding: Dp = 18.dp,
    val rowVertical: Dp = 14.dp,
)

/** Corner and elevation tokens used by the acrylic surface components. */
data class PixelRadii(
    val small: Dp = 12.dp,
    val medium: Dp = 20.dp,
    val large: Dp = 28.dp,
)

data class PixelElevation(
    val card: Dp = 1.dp,
    val raised: Dp = 3.dp,
)

val LocalPixelSpacing = staticCompositionLocalOf { PixelSpacing() }
val LocalPixelRadii = staticCompositionLocalOf { PixelRadii() }
val LocalPixelElevation = staticCompositionLocalOf { PixelElevation() }

private val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val PixelTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium),
)

private val PixelLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF315FA8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FA),
    onPrimaryContainer = Color(0xFF17365F),
    secondary = Color(0xFF526379),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE4EF),
    onSecondaryContainer = Color(0xFF26384C),
    tertiary = Color(0xFF31685D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3EAE2),
    onTertiaryContainer = Color(0xFF173E36),
    background = Color(0xFFF4F7FA),
    onBackground = Color(0xFF17202B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17202B),
    surfaceVariant = Color(0xFFE3EAF2),
    onSurfaceVariant = Color(0xFF435468),
    outline = Color(0xFF68798E),
    outlineVariant = Color(0xFFC3CEDB),
    surfaceTint = Color(0xFF315FA8),
)

private val PixelDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF9DBEEA),
    onPrimary = Color(0xFF0D2E56),
    primaryContainer = Color(0xFF22476F),
    onPrimaryContainer = Color(0xFFDCEAFF),
    secondary = Color(0xFFB7C7DB),
    onSecondary = Color(0xFF24384D),
    secondaryContainer = Color(0xFF3A4D63),
    onSecondaryContainer = Color(0xFFD9E6F5),
    tertiary = Color(0xFF9FD5C5),
    onTertiary = Color(0xFF123A32),
    tertiaryContainer = Color(0xFF27594C),
    onTertiaryContainer = Color(0xFFCDEFE4),
    background = Color(0xFF10161E),
    onBackground = Color(0xFFE7EEF6),
    surface = Color(0xFF1A232F),
    onSurface = Color(0xFFE7EEF6),
    surfaceVariant = Color(0xFF2B394A),
    onSurfaceVariant = Color(0xFFB9C8DA),
    outline = Color(0xFF8DA2B8),
    outlineVariant = Color(0xFF42546A),
    surfaceTint = Color(0xFF9DBEEA),
)

/**
 * PixelMM Material 3 theme. Dynamic color is used on Android 12 and above
 * unless a caller supplies a scheme; PixelMM's own light/dark schemes remain
 * the fallbacks for older versions.
 */
@Composable
fun PixelMmTheme(
    mode: PixelThemeMode = PixelThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (mode) {
        PixelThemeMode.SYSTEM -> systemDark
        PixelThemeMode.LIGHT -> false
        PixelThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (useDark) PixelDarkColors else PixelLightColors
    }

    CompositionLocalProvider(
        LocalPixelSpacing provides PixelSpacing(),
        LocalPixelRadii provides PixelRadii(),
        LocalPixelElevation provides PixelElevation(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PixelTypography,
            shapes = PixelShapes,
            content = content,
        )
    }
}
