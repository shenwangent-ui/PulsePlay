package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PulseDarkColorScheme = darkColorScheme(
    primary = ElectricMint,
    onPrimary = OnElectricMint,
    primaryContainer = ElectricMintContainer,
    onPrimaryContainer = OnElectricMintContainer,
    secondary = WarmCoral,
    onSecondary = OnWarmCoral,
    secondaryContainer = WarmCoralContainer,
    onSecondaryContainer = OnWarmCoralContainer,
    tertiary = NeonCyan,
    onTertiary = OnNeonCyan,
    tertiaryContainer = NeonCyanContainer,
    onTertiaryContainer = OnNeonCyanContainer,
    background = ObsidianBg,
    onBackground = StudioWhite,
    surface = ObsidianSurface,
    onSurface = StudioWhite,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = StudioSlate,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceBright,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline.copy(alpha = 0.55f),
    error = StudioError,
    onError = StudioWhite
)

private val PulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulsePlayTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PulseDarkColorScheme,
        typography = PulseTypography,
        shapes = PulseShapes,
        content = content
    )
}
