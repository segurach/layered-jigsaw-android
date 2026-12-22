package com.layeredjigsaw.app.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

private val PaperLightColorScheme = lightColorScheme(
    primary = InkSlate,
    onPrimary = PaperCream,
    primaryContainer = PaperParchment,
    onPrimaryContainer = InkCharcoal,
    secondary = AccentGold,
    onSecondary = InkCharcoal,
    secondaryContainer = AccentGoldSoft,
    onSecondaryContainer = InkCharcoal,
    tertiary = AccentSage,
    onTertiary = PaperCream,
    tertiaryContainer = AccentSageSoft,
    onTertiaryContainer = InkCharcoal,
    background = PaperCream,
    onBackground = InkCharcoal,
    surface = PaperCard,
    onSurface = InkCharcoal,
    surfaceVariant = PaperIvory,
    onSurfaceVariant = InkMuted,
    outline = PaperOutline,
    outlineVariant = PaperOutlineSubtle,
    error = AccentTerracotta,
    onError = PaperCream,
    errorContainer = AccentTerracottaSoft,
    onErrorContainer = InkCharcoal
)

private val NightDarkColorScheme = darkColorScheme(
    primary = AccentGoldBright,
    onPrimary = NightStudioBg,
    primaryContainer = NightStudioParchment,
    onPrimaryContainer = NightInkPrimary,
    secondary = AccentGoldBright,
    onSecondary = NightStudioBg,
    secondaryContainer = AccentGoldDarkContainer,
    onSecondaryContainer = NightInkPrimary,
    tertiary = AccentSageBright,
    onTertiary = NightStudioBg,
    tertiaryContainer = AccentSageDarkContainer,
    onTertiaryContainer = NightInkPrimary,
    background = NightStudioBg,
    onBackground = NightInkPrimary,
    surface = NightStudioCard,
    onSurface = NightInkPrimary,
    surfaceVariant = NightStudioSurface,
    onSurfaceVariant = NightInkMuted,
    outline = NightOutline,
    outlineVariant = NightOutlineSubtle,
    error = AccentTerracottaBright,
    onError = NightStudioBg,
    errorContainer = AccentTerracottaDarkContainer,
    onErrorContainer = NightInkPrimary
)

object LayeredJigsawTheme {
    val extendedColors: LayeredJigsawExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLayeredJigsawColors.current
}

@Composable
fun LayeredJigsawTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colorScheme = if (darkTheme) NightDarkColorScheme else PaperLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalLayeredJigsawColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LayeredJigsawTypography,
            shapes = LayeredJigsawShapes,
            content = content
        )
    }
}
