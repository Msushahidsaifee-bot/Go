package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class WebforgeExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val codeSurface: Color,
    val glassBorder: Color,
    val diffAddedBg: Color,
    val diffAddedText: Color,
    val diffRemovedBg: Color,
    val diffRemovedText: Color
)

val LocalWebforgeColors = staticCompositionLocalOf {
    WebforgeExtendedColors(
        success = EmeraldSuccess,
        onSuccess = Color.Black,
        successContainer = EmeraldSuccessContainer,
        warning = AmberWarning,
        onWarning = Color.Black,
        warningContainer = AmberWarningContainer,
        codeSurface = MidnightSecondary,
        glassBorder = MidnightOutline,
        diffAddedBg = Color(0xFF102A20),
        diffAddedText = Color(0xFF4ADE80),
        diffRemovedBg = Color(0xFF2D151B),
        diffRemovedText = Color(0xFFF87171)
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = ElectricVioletContainer,
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = NeonCyan,
    onSecondary = Color(0xFF042029),
    secondaryContainer = NeonCyanContainer,
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = EmeraldSuccess,
    onTertiary = Color(0xFF032312),
    tertiaryContainer = EmeraldSuccessContainer,
    onTertiaryContainer = Color(0xFFBBF7D0),
    background = MidnightBg,
    onBackground = SlateTextPrimary,
    surface = MidnightSecondary,
    onSurface = SlateTextPrimary,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSecondary,
    surfaceContainer = MidnightElevated,
    surfaceContainerHigh = MidnightHighest,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralErrorContainer,
    onErrorContainer = Color(0xFFFECACA)
)

private val LightColorScheme = lightColorScheme(
    primary = LightViolet,
    onPrimary = Color.White,
    primaryContainer = LightVioletContainer,
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = LightCyan,
    onSecondary = Color.White,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = Color(0xFF083344),
    tertiary = LightSuccess,
    onTertiary = Color.White,
    tertiaryContainer = LightSuccessContainer,
    onTertiaryContainer = Color(0xFF14532D),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val WebforgeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

enum class ThemeMode {
    SYSTEM, DARK, LIGHT
}

@Composable
fun WebforgeTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) {
        WebforgeExtendedColors(
            success = EmeraldSuccess,
            onSuccess = Color(0xFF042211),
            successContainer = EmeraldSuccessContainer,
            warning = AmberWarning,
            onWarning = Color(0xFF261902),
            warningContainer = AmberWarningContainer,
            codeSurface = Color(0xFF090E1C),
            glassBorder = Color(0xFF2B3D5B),
            diffAddedBg = Color(0xFF102A20),
            diffAddedText = Color(0xFF4ADE80),
            diffRemovedBg = Color(0xFF2D151B),
            diffRemovedText = Color(0xFFF87171)
        )
    } else {
        WebforgeExtendedColors(
            success = LightSuccess,
            onSuccess = Color.White,
            successContainer = LightSuccessContainer,
            warning = LightWarning,
            onWarning = Color.White,
            warningContainer = LightWarningContainer,
            codeSurface = Color(0xFFF1F5F9),
            glassBorder = Color(0xFFD8E1EE),
            diffAddedBg = Color(0xFFDCFCE7),
            diffAddedText = Color(0xFF166534),
            diffRemovedBg = Color(0xFFFEE2E2),
            diffRemovedText = Color(0xFF991B1B)
        )
    }

    CompositionLocalProvider(LocalWebforgeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WebforgeTypography,
            shapes = WebforgeShapes,
            content = content
        )
    }
}

object WebforgeThemeExtras {
    val colors: WebforgeExtendedColors
        @Composable
        get() = LocalWebforgeColors.current
}
