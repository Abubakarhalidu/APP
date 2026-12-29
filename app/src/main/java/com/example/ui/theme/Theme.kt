package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VoaDarkColorScheme = darkColorScheme(
    primary = ArewaGold,
    onPrimary = ObsidianBg,
    primaryContainer = WarmGoldDim,
    onPrimaryContainer = RadiantAmber,
    secondary = BroadcastEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldDim,
    onSecondaryContainer = EmeraldGlow,
    tertiary = OnAirCrimson,
    onTertiary = AlabasterInk,
    tertiaryContainer = CrimsonDim,
    onTertiaryContainer = OnAirCrimson,
    background = ObsidianBg,
    onBackground = AlabasterInk,
    surface = DeepStudio,
    onSurface = AlabasterInk,
    surfaceVariant = SlateCard,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = DeepStudio,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = SlateCard,
    surfaceContainerHighest = ElevatedSlate,
    outline = HairlineBorder,
    outlineVariant = SubtleBorder,
)

private val VoaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun VoiceOfArewaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VoaDarkColorScheme,
        typography = VoaTypography,
        shapes = VoaShapes,
        content = content,
    )
}
