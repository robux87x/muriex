package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkStudioColorScheme = darkColorScheme(
    primary = CrispWhite,
    onPrimary = PureBlack,
    primaryContainer = PureBlack,
    onPrimaryContainer = CrispWhite,
    secondary = TextPrimary,
    onSecondary = PureBlack,
    secondaryContainer = StudioSurfaceHigh,
    onSecondaryContainer = TextPrimary,
    background = ObsidianBackground,
    onBackground = CrispWhite,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHigh,
    outline = StudioBorder,
    outlineVariant = TextTertiary,
    error = SoftCoralError,
    onError = OnErrorDark,
    errorContainer = SoftCoralContainer,
    onErrorContainer = SoftCoralError,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun NhacMp3Theme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkStudioColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
