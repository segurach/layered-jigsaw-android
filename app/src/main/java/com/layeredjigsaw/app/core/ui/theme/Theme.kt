package com.layeredjigsaw.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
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

object LayeredJigsawTheme {
    val extendedColors: LayeredJigsawExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLayeredJigsawColors.current
}

@Composable
fun LayeredJigsawTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalLayeredJigsawColors provides LayeredJigsawExtendedColors()
    ) {
        MaterialTheme(
            colorScheme = PaperLightColorScheme,
            typography = LayeredJigsawTypography,
            shapes = LayeredJigsawShapes,
            content = content
        )
    }
}
