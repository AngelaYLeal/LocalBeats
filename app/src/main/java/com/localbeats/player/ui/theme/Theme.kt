package com.localbeats.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val Green = Color(0xFF1DB954)
    val Background = Color(0xFF121212)
    val Surface = Color(0xFF181818)
    val Elevated = Color(0xFF282828)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB3B3B3)
}

private val Scheme = darkColorScheme(
    primary = AppColors.Green,
    onPrimary = Color.Black,
    secondary = AppColors.Green,
    onSecondary = Color.Black,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.Elevated,
    onSurfaceVariant = AppColors.TextSecondary,
    surfaceTint = Color.Transparent,
    surfaceContainer = AppColors.Elevated,
    surfaceContainerHigh = AppColors.Elevated,
    surfaceContainerHighest = AppColors.Elevated,
    outline = Color(0xFF535353)
)

@Composable
fun LocalBeatsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
