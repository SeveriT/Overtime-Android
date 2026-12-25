package dev.anilbeesetti.nextplayer.core.ui.theme

import androidx.compose.ui.graphics.Color
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.anilbeesetti.nextplayer.core.model.ColorTheme

private val darkScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
    primaryFixed = Color(0xFF9CF1EE),
    primaryFixedDim = Color(0xFF80D5D2),
    onPrimaryFixed = Color(0xFF00201F),
    onPrimaryFixedVariant = Color(0xFF00504E),
    secondaryFixed = Color(0xFFCCE8E6),
    secondaryFixedDim = Color(0xFFB0CCCA),
    onSecondaryFixed = Color(0xFF041F1F),
    onSecondaryFixedVariant = Color(0xFF324B4A),
    tertiaryFixed = Color(0xFFD2E4FF),
    tertiaryFixedDim = Color(0xFFB1C8E8),
    onTertiaryFixed = Color(0xFF021D35),
    onTertiaryFixedVariant = Color(0xFF324863),
)

private val mediumContrastDarkColorScheme = darkColorScheme(
    primary = primaryDarkMediumContrast,
    onPrimary = onPrimaryDarkMediumContrast,
    primaryContainer = primaryContainerDarkMediumContrast,
    onPrimaryContainer = onPrimaryContainerDarkMediumContrast,
    secondary = secondaryDarkMediumContrast,
    onSecondary = onSecondaryDarkMediumContrast,
    secondaryContainer = secondaryContainerDarkMediumContrast,
    onSecondaryContainer = onSecondaryContainerDarkMediumContrast,
    tertiary = tertiaryDarkMediumContrast,
    onTertiary = onTertiaryDarkMediumContrast,
    tertiaryContainer = tertiaryContainerDarkMediumContrast,
    onTertiaryContainer = onTertiaryContainerDarkMediumContrast,
    error = errorDarkMediumContrast,
    onError = onErrorDarkMediumContrast,
    errorContainer = errorContainerDarkMediumContrast,
    onErrorContainer = onErrorContainerDarkMediumContrast,
    background = backgroundDarkMediumContrast,
    onBackground = onBackgroundDarkMediumContrast,
    surface = surfaceDarkMediumContrast,
    onSurface = onSurfaceDarkMediumContrast,
    surfaceVariant = surfaceVariantDarkMediumContrast,
    onSurfaceVariant = onSurfaceVariantDarkMediumContrast,
    outline = outlineDarkMediumContrast,
    outlineVariant = outlineVariantDarkMediumContrast,
    scrim = scrimDarkMediumContrast,
    inverseSurface = inverseSurfaceDarkMediumContrast,
    inverseOnSurface = inverseOnSurfaceDarkMediumContrast,
    inversePrimary = inversePrimaryDarkMediumContrast,
    surfaceDim = surfaceDimDarkMediumContrast,
    surfaceBright = surfaceBrightDarkMediumContrast,
    surfaceContainerLowest = surfaceContainerLowestDarkMediumContrast,
    surfaceContainerLow = surfaceContainerLowDarkMediumContrast,
    surfaceContainer = surfaceContainerDarkMediumContrast,
    surfaceContainerHigh = surfaceContainerHighDarkMediumContrast,
    surfaceContainerHighest = surfaceContainerHighestDarkMediumContrast,
    primaryFixed = Color(0xFF9CF1EE),
    primaryFixedDim = Color(0xFF80D5D2),
    onPrimaryFixed = Color(0xFF00201F),
    onPrimaryFixedVariant = Color(0xFF00504E),
    secondaryFixed = Color(0xFFCCE8E6),
    secondaryFixedDim = Color(0xFFB0CCCA),
    onSecondaryFixed = Color(0xFF041F1F),
    onSecondaryFixedVariant = Color(0xFF324B4A),
    tertiaryFixed = Color(0xFFD2E4FF),
    tertiaryFixedDim = Color(0xFFB1C8E9),
    onTertiaryFixed = Color(0xFF021D35),
    onTertiaryFixedVariant = Color(0xFF324863),
)

private val highContrastDarkColorScheme = darkColorScheme(
    primary = primaryDarkHighContrast,
    onPrimary = onPrimaryDarkHighContrast,
    primaryContainer = primaryContainerDarkHighContrast,
    onPrimaryContainer = onPrimaryContainerDarkHighContrast,
    secondary = secondaryDarkHighContrast,
    onSecondary = onSecondaryDarkHighContrast,
    secondaryContainer = secondaryContainerDarkHighContrast,
    onSecondaryContainer = onSecondaryContainerDarkHighContrast,
    tertiary = tertiaryDarkHighContrast,
    onTertiary = onTertiaryDarkHighContrast,
    tertiaryContainer = tertiaryContainerDarkHighContrast,
    onTertiaryContainer = onTertiaryContainerDarkHighContrast,
    error = errorDarkHighContrast,
    onError = onErrorDarkHighContrast,
    errorContainer = errorContainerDarkHighContrast,
    onErrorContainer = onErrorContainerDarkHighContrast,
    background = backgroundDarkHighContrast,
    onBackground = onBackgroundDarkHighContrast,
    surface = surfaceDarkHighContrast,
    onSurface = onSurfaceDarkHighContrast,
    surfaceVariant = surfaceVariantDarkHighContrast,
    onSurfaceVariant = onSurfaceVariantDarkHighContrast,
    outline = outlineDarkHighContrast,
    outlineVariant = outlineVariantDarkHighContrast,
    scrim = scrimDarkHighContrast,
    inverseSurface = inverseSurfaceDarkHighContrast,
    inverseOnSurface = inverseOnSurfaceDarkHighContrast,
    inversePrimary = inversePrimaryDarkHighContrast,
    surfaceDim = surfaceDimDarkHighContrast,
    surfaceBright = surfaceBrightDarkHighContrast,
    surfaceContainerLowest = surfaceContainerLowestDarkHighContrast,
    surfaceContainerLow = surfaceContainerLowDarkHighContrast,
    surfaceContainer = surfaceContainerDarkHighContrast,
    surfaceContainerHigh = surfaceContainerHighDarkHighContrast,
    surfaceContainerHighest = surfaceContainerHighestDarkHighContrast,
    primaryFixed = Color(0xFF9DF1ED),
    primaryFixedDim = Color(0xFF80D5D1),
    onPrimaryFixed = Color(0xFF00201F),
    onPrimaryFixedVariant = Color(0xFF00504E),
    secondaryFixed = Color(0xFFCBE8E6),
    secondaryFixedDim = Color(0xFFB0CCCA),
    onSecondaryFixed = Color(0xFF041F1F),
    onSecondaryFixedVariant = Color(0xFF314B4A),
    tertiaryFixed = Color(0xFFDBE3F2),
    tertiaryFixedDim = Color(0xFFBFC7D5),
    onTertiaryFixed = Color(0xFF141C27),
    onTertiaryFixedVariant = Color(0xFF3F4753),
)

/**
 * Overtime is dark only: there is no light theme. [highContrastDarkTheme] makes the surfaces pure
 * black; [dynamicColor] (Android 12+) takes the wallpaper's colours instead of [colorTheme].
 */
@Composable
fun NextPlayerTheme(
    highContrastDarkTheme: Boolean = false,
    dynamicColor: Boolean = true,
    colorTheme: ColorTheme = ColorTheme.TEAL,
    content: @Composable () -> Unit,
) {
    val baseScheme = if (dynamicColor && supportsDynamicTheming()) {
        dynamicDarkColorScheme(context = LocalContext.current)
    } else {
        colorSchemeFor(colorTheme)
    }
    val colorScheme = if (highContrastDarkTheme) {
        baseScheme.copy(
            background = backgroundPureBlack,
            surface = surfacePureBlack,
            surfaceDim = surfaceDimPureBlack,
            surfaceBright = surfaceBrightPureBlack,
            surfaceContainerLowest = surfaceContainerLowestPureBlack,
            surfaceContainerLow = surfaceContainerLowPureBlack,
            surfaceContainer = surfaceContainerPureBlack,
            surfaceContainerHigh = surfaceContainerHighPureBlack,
            surfaceContainerHighest = surfaceContainerHighestPureBlack,
        )
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}

/** The (dark) scheme of [theme]: Next Player's teal, or one of Overtime's own palettes. */
fun colorSchemeFor(theme: ColorTheme): ColorScheme = when (theme) {
    ColorTheme.TEAL -> darkScheme
    ColorTheme.SKY -> skyDark
    ColorTheme.VIOLET -> violetDark
    ColorTheme.ROSE -> roseDark
    ColorTheme.AMBER -> amberDark
    ColorTheme.FOREST -> forestDark
}

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun supportsDynamicTheming() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
