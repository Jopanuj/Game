package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val KeralaDarkColorScheme = darkColorScheme(
    primary = PalmEmerald,
    onPrimary = ForestDeep,
    primaryContainer = PalmEmeraldDark,
    onPrimaryContainer = IvoryText,
    secondary = AutoMarigold,
    onSecondary = ForestDeep,
    secondaryContainer = AutoMarigoldContainer,
    onSecondaryContainer = KasavuGold,
    tertiary = MistTeal,
    onTertiary = ForestDeep,
    background = ForestDeep,
    onBackground = IvoryText,
    surface = ForestSurface,
    onSurface = IvoryText,
    surfaceVariant = ForestSurfaceElevated,
    onSurfaceVariant = MutedSageText,
    surfaceContainerHigh = ForestSurfaceBright,
    outline = ForestOutline,
    error = KsrtcCrimson,
    onError = IvoryText,
    errorContainer = KsrtcCrimsonDeep,
    onErrorContainer = IvoryText
)

@Composable
fun KeralaDriveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KeralaDarkColorScheme,
        typography = Typography,
        content = content
    )
}
