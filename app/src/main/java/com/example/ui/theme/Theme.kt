package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VoiceBossColorScheme = darkColorScheme(
    primary = BossEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = BossEmeraldContainer,
    onPrimaryContainer = BossEmerald,
    secondary = BossSky,
    onSecondary = ObsidianBg,
    secondaryContainer = BossSkyContainer,
    onSecondaryContainer = BossSky,
    tertiary = BossAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = BossAmberContainer,
    onTertiaryContainer = BossAmber,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = SlateSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    outline = SlateOutline,
    error = BossCoral,
    onError = ObsidianBg,
    errorContainer = BossCoralContainer,
    onErrorContainer = BossCoral
)

private val VoiceBossShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VoiceBossTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoiceBossColorScheme,
        typography = VoiceBossTypography,
        shapes = VoiceBossShapes,
        content = content
    )
}
