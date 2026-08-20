package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GearDarkColorScheme = darkColorScheme(
    primary = GearPrimary,
    onPrimary = Color(0xFF041E28),
    primaryContainer = Color(0xFF0D3B4F),
    onPrimaryContainer = Color(0xFFCBEBFF),

    secondary = GearSecondary,
    onSecondary = Color(0xFF3E0013),
    secondaryContainer = Color(0xFF5C0020),
    onSecondaryContainer = Color(0xFFFFD9E2),

    tertiary = GearTertiary,
    onTertiary = Color(0xFF382900),
    tertiaryContainer = Color(0xFF543E00),
    onTertiaryContainer = Color(0xFFFFE08B),

    background = GearBackground,
    onBackground = GearTextPrimary,

    surface = GearSurface,
    onSurface = GearTextPrimary,
    surfaceVariant = GearSurfaceVariant,
    onSurfaceVariant = GearTextSecondary,

    outline = GearBorder,
    outlineVariant = Color(0xFF1E2838),

    error = Color(0xFFFF5370),
    onError = Color(0xFF37000B)
)

@Composable
fun GearTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GearDarkColorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    GearTheme(content = content)
}
