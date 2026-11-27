package com.comscad.portal.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Website palette (index.css / Tailwind classes)
val Blue = Color(0xFF59A5FB)
val Purple = Color(0xFF9D00FF)
val DarkBg = Color(0xFF0B0F19)
val Slate900 = Color(0xFF0F172A)
val Slate800 = Color(0xFF1E293B)
val Slate500 = Color(0xFF64748B)
val Emerald = Color(0xFF059669)
val Amber = Color(0xFFD97706)
val Rose = Color(0xFFE11D48)

val BrandGradient = Brush.horizontalGradient(listOf(Blue, Purple))

private val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    secondary = Purple,
    onSecondary = Color.White,
    tertiary = Emerald,
    background = Color.White,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Slate500,
    outline = Color(0xFFE2E8F0),
    error = Rose,
    primaryContainer = Color(0xFFE6F1FE),
    onPrimaryContainer = Slate900,
    secondaryContainer = Color(0xFFF3E5FF),
    onSecondaryContainer = Slate900
)

private val DarkColors = darkColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    secondary = Color(0xFFC06EFF),
    onSecondary = Color.White,
    tertiary = Color(0xFF34D399),
    background = DarkBg,
    onBackground = Color(0xFFF8FAFC),
    surface = Slate900,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Slate800,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    error = Color(0xFFFB7185),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color.White,
    secondaryContainer = Color(0xFF3B1260),
    onSecondaryContainer = Color.White
)

@Composable
fun PortalTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
