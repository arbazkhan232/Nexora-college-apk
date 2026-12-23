package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = StitchPrimary,
    onPrimary = StitchOnPrimary,
    primaryContainer = StitchPrimaryContainer,
    onPrimaryContainer = StitchOnPrimaryContainer,
    secondary = StitchSecondary,
    onSecondary = StitchOnSecondary,
    secondaryContainer = StitchSecondaryContainer,
    onSecondaryContainer = StitchOnSecondaryContainer,
    tertiary = StitchWarning,
    onTertiary = StitchOnWarning,
    tertiaryContainer = StitchWarningContainer,
    onTertiaryContainer = StitchOnWarningContainer,
    background = StitchBackground,
    onBackground = StitchOnBackground,
    surface = StitchSurface,
    onSurface = StitchOnSurface,
    surfaceVariant = StitchSurfaceContainerLow,
    onSurfaceVariant = StitchOnSurfaceVariant,
    outline = StitchOutline,
    outlineVariant = StitchOutlineVariant,
    error = StitchError,
    onError = StitchOnError,
    errorContainer = StitchErrorContainer,
    onErrorContainer = StitchOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9AC0F5),
    onPrimary = Color(0xFF0A2444),
    primaryContainer = StitchPrimary30,
    onPrimaryContainer = StitchPrimaryContainer,
    secondary = StitchSecondary,
    onSecondary = StitchOnSecondary,
    secondaryContainer = StitchSecondary30,
    onSecondaryContainer = StitchSecondaryContainer,
    tertiary = StitchWarning,
    onTertiary = StitchOnWarning,
    tertiaryContainer = Color(0xFF5A3D00),
    onTertiaryContainer = StitchWarningContainer,
    background = StitchDarkBackground,
    onBackground = StitchDarkOnSurface,
    surface = StitchDarkSurface,
    onSurface = StitchDarkOnSurface,
    surfaceVariant = StitchDarkSurfaceVariant,
    onSurfaceVariant = StitchDarkOnSurfaceVariant,
    outline = StitchOutline,
    outlineVariant = StitchDarkOutlineVariant,
    error = StitchError,
    onError = StitchOnError,
    errorContainer = Color(0xFF691818),
    onErrorContainer = StitchErrorContainer
)

// Exact Stitch border-radius scale: sm=4, DEFAULT=10, md=12, lg=16, xl=24
val NexoraShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NexoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexoraTypography,
        shapes = NexoraShapes,
        content = content
    )
}
