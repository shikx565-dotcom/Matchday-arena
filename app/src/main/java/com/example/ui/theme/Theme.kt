package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val ArenaColorScheme = darkColorScheme(
    primary = NeonBlue,
    onPrimary = OnNeonBlue,
    primaryContainer = NeonBlueContainer,
    onPrimaryContainer = NeonBlue,
    secondary = ChampGold,
    onSecondary = OnChampGold,
    secondaryContainer = ChampGoldContainer,
    onSecondaryContainer = ChampGold,
    tertiary = StatusConfirmed,
    onTertiary = OnNeonBlue,
    background = ArenaBackground,
    onBackground = TextPrimary,
    surface = ArenaSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArenaSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ArenaBorder,
    outlineVariant = ArenaBorderBright,
    error = StatusFull,
    onError = TextPrimary,
    errorContainer = StatusFullBg,
    onErrorContainer = StatusFull
)

val ArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MatchDayArenaTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = ArenaColorScheme,
            typography = ArenaTypography,
            shapes = ArenaShapes,
            content = content
        )
    }
}
