package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = GoldSoft,
    onPrimaryContainer = DeepEspresso,
    secondary = GoldAccent,
    onSecondary = DeepEspresso,
    secondaryContainer = WarmSurfaceAlt,
    onSecondaryContainer = DeepEspresso,
    tertiary = GoldDark,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = DeepEspresso,
    surface = WarmSurface,
    onSurface = DeepEspresso,
    surfaceVariant = WarmSurfaceAlt,
    onSurfaceVariant = MutedBrown,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = DiscountRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = DarkSurfaceAlt,
    onPrimaryContainer = GoldAccent,
    secondary = GoldAccent,
    onSecondary = DeepEspresso,
    secondaryContainer = DarkSurfaceAlt,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = GoldAccent,
    onTertiary = DeepEspresso,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DiscountRed,
    onError = Color.White
)

val AminShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AminAlDabaiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AminTypography,
        shapes = AminShapes,
        content = content
    )
}
