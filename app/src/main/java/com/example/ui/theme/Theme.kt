package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GetCilpColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonPillBg,
    onPrimaryContainer = CrimsonRoseText,
    secondary = SurfaceControl,
    onSecondary = TextPrimary,
    secondaryContainer = CardTop,
    onSecondaryContainer = TextPrimary,
    tertiary = SavedEmerald,
    onTertiary = ObsidianDeep,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = CardTop,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = CardBottom,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = CardTop,
    surfaceContainerHighest = SurfaceControl,
    outline = OutlineHairline,
    outlineVariant = OutlineStrong,
    error = CrimsonCore,
    onError = TextPrimary,
    errorContainer = CrimsonSoftInfoBg,
    onErrorContainer = CrimsonSoftInfoText,
)

private val GetCilpShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(21.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun GetCilpTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GetCilpColorScheme,
        typography = AppTypography,
        shapes = GetCilpShapes,
        content = content,
    )
}
