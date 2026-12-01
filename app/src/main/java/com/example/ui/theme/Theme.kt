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

private val DarkColorScheme = darkColorScheme(
    primary = DarkBambooGreen,
    onPrimary = Color(0xFF0B251A),
    primaryContainer = Color(0xFF1F4D39),
    onPrimaryContainer = BambooMintTint,
    secondary = DarkChaiAmber,
    onSecondary = Color(0xFF331800),
    secondaryContainer = Color(0xFF54300A),
    onSecondaryContainer = MalaiCreamGold,
    tertiary = MalaiCreamGold,
    onTertiary = Color(0xFF2D1B00),
    background = DarkBambooBg,
    onBackground = DarkCreamInk,
    surface = DarkBambooSurface,
    onSurface = DarkCreamInk,
    surfaceVariant = DarkBambooCard,
    onSurfaceVariant = DarkMutedInk,
    outline = Color(0xFF3D493F),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = BambooDeepGreen,
    onPrimary = Color.White,
    primaryContainer = BambooMintTint,
    onPrimaryContainer = BambooDeepGreen,
    secondary = ChaiTerracotta,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = ChaiCaramel,
    onTertiary = Color.White,
    background = BambooCreamBackground,
    onBackground = EspressoInk,
    surface = BambooWarmSurface,
    onSurface = EspressoInk,
    surfaceVariant = BambooCardSurface,
    onSurfaceVariant = BarkMutedInk,
    outline = BambooOutline,
    error = StatusDanger,
    onError = Color.White
)

private val BasherBariShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun BasherBariTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BasherBariShapes,
        content = content
    )
}
