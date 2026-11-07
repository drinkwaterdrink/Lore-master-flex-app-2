package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val DarkInstrumentM3Scheme = darkColorScheme(
    primary = DarkInstrumentPalette.accentCopper,
    onPrimary = DarkInstrumentPalette.inkPrimary,
    primaryContainer = DarkInstrumentPalette.accentCopperStrong,
    onPrimaryContainer = DarkInstrumentPalette.textPrimary,
    secondary = DarkInstrumentPalette.accentSage,
    onSecondary = DarkInstrumentPalette.inkPrimary,
    secondaryContainer = DarkInstrumentPalette.surface2,
    onSecondaryContainer = DarkInstrumentPalette.textPrimary,
    tertiary = DarkInstrumentPalette.accentBrass,
    onTertiary = DarkInstrumentPalette.inkPrimary,
    tertiaryContainer = DarkInstrumentPalette.surface3,
    onTertiaryContainer = DarkInstrumentPalette.accentBrass,
    background = DarkInstrumentPalette.bgCanvas,
    onBackground = DarkInstrumentPalette.textPrimary,
    surface = DarkInstrumentPalette.bgShell,
    onSurface = DarkInstrumentPalette.textPrimary,
    surfaceVariant = DarkInstrumentPalette.surface1,
    onSurfaceVariant = DarkInstrumentPalette.textSecondary,
    outline = DarkInstrumentPalette.borderStrong,
    outlineVariant = DarkInstrumentPalette.borderSubtle,
    error = DarkInstrumentPalette.semanticDanger,
    onError = DarkInstrumentPalette.textPrimary
)

private val LightInstrumentM3Scheme = lightColorScheme(
    primary = LightInstrumentPalette.accentCopper,
    onPrimary = LightInstrumentPalette.paperElevated,
    primaryContainer = LightInstrumentPalette.accentCopperStrong,
    onPrimaryContainer = LightInstrumentPalette.paperElevated,
    secondary = LightInstrumentPalette.accentSage,
    onSecondary = LightInstrumentPalette.paperElevated,
    secondaryContainer = LightInstrumentPalette.surface2,
    onSecondaryContainer = LightInstrumentPalette.textPrimary,
    tertiary = LightInstrumentPalette.accentBrass,
    onTertiary = LightInstrumentPalette.paperElevated,
    tertiaryContainer = LightInstrumentPalette.surface3,
    onTertiaryContainer = LightInstrumentPalette.accentBrass,
    background = LightInstrumentPalette.bgCanvas,
    onBackground = LightInstrumentPalette.textPrimary,
    surface = LightInstrumentPalette.bgShell,
    onSurface = LightInstrumentPalette.textPrimary,
    surfaceVariant = LightInstrumentPalette.surface1,
    onSurfaceVariant = LightInstrumentPalette.textSecondary,
    outline = LightInstrumentPalette.borderStrong,
    outlineVariant = LightInstrumentPalette.borderSubtle,
    error = LightInstrumentPalette.semanticDanger,
    onError = LightInstrumentPalette.paperElevated
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object LoreMasterThemeTokens {
    val colors: InstrumentColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalInstrumentColors.current
}

@Composable
fun LoreMasterTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val instrumentPalette = if (darkTheme) DarkInstrumentPalette else LightInstrumentPalette
    val colorScheme = if (darkTheme) DarkInstrumentM3Scheme else LightInstrumentM3Scheme

    CompositionLocalProvider(LocalInstrumentColors provides instrumentPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
