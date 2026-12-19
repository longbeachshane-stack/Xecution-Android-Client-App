package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AccentTheme

private fun buildColorScheme(accent: AccentTheme) = darkColorScheme(
    primary = Color(accent.hex),
    onPrimary = if (accent == AccentTheme.AMBER) ObsidianVoid else PureWhite,
    primaryContainer = Color(accent.hex).copy(alpha = 0.18f),
    onPrimaryContainer = Color(accent.hex),
    secondary = ExecutionBlueLight,
    onSecondary = PureWhite,
    secondaryContainer = ExecutionBlue.copy(alpha = 0.16f),
    onSecondaryContainer = ExecutionBlueLight,
    tertiary = NeonEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = NeonEmerald.copy(alpha = 0.16f),
    onTertiaryContainer = NeonEmerald,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceLayer1,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceLayer2,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBg,
    surfaceContainer = SurfaceLayer1,
    surfaceContainerHigh = SurfaceLayer2,
    surfaceContainerHighest = SurfaceLayer3,
    outline = SurfaceBorder,
    outlineVariant = SurfaceBorderBright,
    error = NeonCrimson,
    onError = TextPrimary,
    errorContainer = NeonCrimson.copy(alpha = 0.18f),
    onErrorContainer = NeonCrimson
)

val XecutionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun XecutionTheme(
    accentTheme: AccentTheme = AccentTheme.CYAN,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = buildColorScheme(accentTheme),
        typography = XecutionTypography,
        shapes = XecutionShapes,
        content = content
    )
}
