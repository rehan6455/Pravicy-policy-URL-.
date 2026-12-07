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
    primary = SaffronBright,
    onPrimary = Color(0xFF2B0F00),
    primaryContainer = Color(0xFF5A2500),
    onPrimaryContainer = Color(0xFFFFDCC4),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = TempleGoldBright,
    onTertiary = Color(0xFF291800),
    background = NightIndigoBg,
    onBackground = NightTextPrimary,
    surface = NightCardSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightCardVariant,
    onSurfaceVariant = NightTextMuted,
    outline = NightOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = Color.White,
    primaryContainer = SaffronLightContainer,
    onPrimaryContainer = SaffronOnContainer,
    secondary = PeacockEmerald,
    onSecondary = Color.White,
    secondaryContainer = PeacockEmeraldLight,
    onSecondaryContainer = PeacockEmeraldDark,
    tertiary = TempleGold,
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = InkCharcoal,
    surface = SandstoneSurface,
    onSurface = InkCharcoal,
    surfaceVariant = SandstoneVariant,
    onSurfaceVariant = MutedSlate,
    outline = WarmOutline,
    error = AdvanceCrimson,
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FitnessAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
