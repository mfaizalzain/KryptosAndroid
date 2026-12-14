package com.kryptos.vault.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class KryptosExtendedColors(
    val warning: Color,
    val warningContainer: Color,
    val success: Color,
    val successContainer: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = KryptosExtendedColors(
    warning = StatusWarningLight,
    warningContainer = StatusWarningContainerLight,
    success = StatusSuccessLight,
    successContainer = StatusSuccessContainerLight,
    cardSurface = Color(0xFFFFFFFF),
    cardBorder = Slate200,
    isDark = false,
)

private val DarkExtendedColors = KryptosExtendedColors(
    warning = StatusWarningDark,
    warningContainer = StatusWarningContainerDark,
    success = StatusSuccessDark,
    successContainer = StatusSuccessContainerDark,
    cardSurface = Obsidian850,
    cardBorder = Color.White.copy(alpha = 0.08f),
    isDark = true,
)

val LocalKryptosColors = staticCompositionLocalOf { LightExtendedColors }

object KryptosThemeTokens {
    val colors: KryptosExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKryptosColors.current
}

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    surfaceTint = PrimaryLight,
    inverseSurface = Obsidian850,
    inverseOnSurface = Color(0xFFF2F4F8),
    inversePrimary = InversePrimaryLight,
    scrim = ScrimBlack,
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE8E6DF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Slate100,
    surfaceContainerHigh = Color(0xFFE7E4DC),
    surfaceContainerHighest = Color(0xFFDEDAD0),
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceTint = PrimaryDark,
    inverseSurface = Color(0xFFEBE8E0),
    inverseOnSurface = Slate900,
    inversePrimary = InversePrimaryDark,
    scrim = ScrimBlack,
    surfaceBright = Obsidian700,
    surfaceDim = Obsidian950,
    surfaceContainerLowest = Obsidian950,
    surfaceContainerLow = Obsidian850,
    surfaceContainer = Obsidian800,
    surfaceContainerHigh = Obsidian750,
    surfaceContainerHighest = Obsidian700,
)

@Composable
fun KryptosTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        dark -> DarkColorScheme
        else -> LightColorScheme
    }
    val extendedColors = if (dark) DarkExtendedColors else LightExtendedColors
    val selectionColors = remember(colorScheme.primary) {
        TextSelectionColors(
            handleColor = colorScheme.primary,
            backgroundColor = colorScheme.primary.copy(alpha = 0.35f),
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
    ) {
        CompositionLocalProvider(
            LocalTextSelectionColors provides selectionColors,
            LocalKryptosColors provides extendedColors,
        ) {
            content()
        }
    }
}
