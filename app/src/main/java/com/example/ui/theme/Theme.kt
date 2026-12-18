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

private val LightColors = lightColorScheme(
    primary = NavyDeep,
    onPrimary = SnowWhite,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = EmergencyRed,
    onSecondary = SnowWhite,
    secondaryContainer = EmergencyRedContainer,
    onSecondaryContainer = OnEmergencyRedContainer,
    tertiary = NavySecondary,
    onTertiary = SnowWhite,
    background = CoolMist,
    onBackground = TextPrimary,
    surface = SnowWhite,
    onSurface = TextPrimary,
    surfaceVariant = NavyContainer,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder,
    error = EmergencyRed,
    onError = SnowWhite,
    errorContainer = EmergencyRedContainer,
    onErrorContainer = OnEmergencyRedContainer
)

private val DarkColors = darkColorScheme(
    primary = DarkNavyAccent,
    onPrimary = NavyDeep,
    primaryContainer = NavySecondary,
    onPrimaryContainer = SnowWhite,
    secondary = DarkRedAccent,
    onSecondary = Color(0xFF3E0005),
    secondaryContainer = Color(0xFF6B1014),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFFB4C9E8),
    onTertiary = NavyDeep,
    background = DarkBackground,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = DarkBorder,
    error = DarkRedAccent,
    onError = Color(0xFF3E0005),
    errorContainer = Color(0xFF6B1014),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun PanchbibiSosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
