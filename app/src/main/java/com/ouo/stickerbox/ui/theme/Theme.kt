package com.ouo.stickerbox.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AppColorScheme = lightColorScheme(
    primary = Coral,
    onPrimary = White,
    primaryContainer = CoralSoft,
    onPrimaryContainer = CoralDeep,
    secondary = Mint,
    onSecondary = White,
    secondaryContainer = MintSoft,
    onSecondaryContainer = Color(0xFF24695C),
    tertiary = Lemon,
    onTertiary = Ink,
    background = Cream,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Sand,
    onSurfaceVariant = InkSoft,
    outline = Line,
    outlineVariant = Color(0xFFF4EAE3),
    error = Danger,
    onError = White,
    errorContainer = DangerSoft,
    onErrorContainer = Color(0xFF8A2525),
    scrim = Color(0xFF1E1815),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun StickerBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
