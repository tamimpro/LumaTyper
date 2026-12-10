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

private val LumaDarkColorScheme = darkColorScheme(
    primary = MidnightGold,
    onPrimary = Color(0xFF1F1707),
    primaryContainer = MidnightGoldContainer,
    onPrimaryContainer = Color(0xFFF8DFA0),
    secondary = MidnightSlateAccent,
    onSecondary = Color(0xFF0E1F31),
    secondaryContainer = Color(0xFF1F3047),
    onSecondaryContainer = Color(0xFFD6E6F7),
    tertiary = Color(0xFFE09F8E),
    onTertiary = Color(0xFF3E1810),
    background = MidnightCanvas,
    onBackground = MidnightText,
    surface = MidnightSurface,
    onSurface = MidnightText,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = MidnightTextMuted,
    outline = MidnightOutline,
    outlineVariant = Color(0xFF232F42),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val LumaLightColorScheme = lightColorScheme(
    primary = AtelierPrussian,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = AtelierPrussianLight,
    onPrimaryContainer = Color(0xFF102235),
    secondary = AtelierGold,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = AtelierGoldSoft,
    onSecondaryContainer = Color(0xFF3C2A05),
    tertiary = AtelierTerracotta,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5DDD8),
    onTertiaryContainer = Color(0xFF421912),
    background = AtelierIvory,
    onBackground = AtelierInk,
    surface = AtelierSurfaceLow,
    onSurface = AtelierInk,
    surfaceVariant = AtelierParchment,
    onSurfaceVariant = AtelierInkMuted,
    outline = AtelierOutline,
    outlineVariant = Color(0xFFE5DEC9),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF)
)

val LumaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LumaTyperTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LumaDarkColorScheme else LumaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LumaTypography,
        shapes = LumaShapes,
        content = content
    )
}
