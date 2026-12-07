package com.example.murekkep.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    secondary = LightAccent,
    tertiary = LightAccent,
    primaryContainer = LightSecondarySurface,
    onPrimaryContainer = LightPrimaryText,
    secondaryContainer = LightAccent,
    onSecondaryContainer = Color.Black,
    tertiaryContainer = LightSecondarySurface,
    onTertiaryContainer = LightPrimaryText,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightSecondaryText,
    surfaceTint = LightAccent,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSecondarySurface,
    surfaceContainerHigh = LightSecondarySurface,
    surfaceContainerHighest = LightSecondarySurface,
    surfaceDim = LightBackground,
    surfaceBright = LightSurface,
    outline = LightSecondaryText,
    outlineVariant = LightBorder,
    error = LightError,
    errorContainer = LightSecondarySurface,
    onErrorContainer = LightPrimaryText,
    onPrimary = Color(0xFF111010),
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onError = Color(0xFF070707),
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    secondary = DarkAccent,
    tertiary = DarkAccent,
    primaryContainer = DarkSecondarySurface,
    onPrimaryContainer = DarkPrimaryText,
    secondaryContainer = DarkAccent,
    onSecondaryContainer = Color.Black,
    tertiaryContainer = DarkSecondarySurface,
    onTertiaryContainer = DarkPrimaryText,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSecondarySurface,
    onSurfaceVariant = DarkSecondaryText,
    surfaceTint = DarkAccent,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSecondarySurface,
    surfaceContainerHigh = DarkSecondarySurface,
    surfaceContainerHighest = DarkSecondarySurface,
    surfaceDim = DarkBackground,
    surfaceBright = DarkSurface,
    outline = DarkSecondaryText,
    outlineVariant = DarkBorder,
    error = DarkError,
    errorContainer = DarkSecondarySurface,
    onErrorContainer = DarkPrimaryText,
    onPrimary = DarkBackground,
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onError = DarkBackground,
)

private val ZenShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

internal val LocalMurekkepDarkTheme = staticCompositionLocalOf { false }

@Composable
fun MurekkepTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalMurekkepDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            shapes = ZenShapes,
            content = content
        )
    }
}
