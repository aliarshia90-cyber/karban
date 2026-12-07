package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val KarbanLightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy950,
    secondary = Turquoise600,
    onSecondary = Color.White,
    secondaryContainer = Turquoise100,
    onSecondaryContainer = Turquoise700,
    tertiary = Navy700,
    onTertiary = Color.White,
    tertiaryContainer = Navy50,
    onTertiaryContainer = Navy900,
    background = Color(0xFFF4F7FB),
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    outline = Slate300,
    outlineVariant = Slate200,
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val KarbanDarkColorScheme = darkColorScheme(
    primary = Turquoise400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Navy100,
    secondary = Turquoise500,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Turquoise100,
    tertiary = Navy100,
    onTertiary = Navy950,
    background = Color(0xFF08121E),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0F1E30),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF172A42),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val KarbanShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KarbanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KarbanDarkColorScheme else KarbanLightColorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KarbanTypography,
            shapes = KarbanShapes,
            content = content
        )
    }
}
