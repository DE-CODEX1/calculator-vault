package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CalcVaultColorScheme = darkColorScheme(
    primary = VaultCyan,
    onPrimary = ObsidianBackground,
    primaryContainer = VaultCyanContainer,
    onPrimaryContainer = VaultCyanOnContainer,
    secondary = MetallicSilver,
    onSecondary = ObsidianBackground,
    secondaryContainer = SlateKeySurface,
    onSecondaryContainer = VaultTextPrimary,
    tertiary = VaultCyanBright,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = VaultTextPrimary,
    surface = CharcoalSurface,
    onSurface = VaultTextPrimary,
    surfaceVariant = GraphiteSurfaceVariant,
    onSurfaceVariant = VaultTextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = GraphiteSurfaceVariant,
    surfaceContainerHigh = SlateKeySurface,
    surfaceContainerHighest = SlateKeyPressed,
    outline = SubtleBorder,
    outlineVariant = HairlineOutline,
    error = VaultError,
    onError = ObsidianBackground,
    errorContainer = VaultErrorContainer,
    onErrorContainer = VaultError
)

private val CalcVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CalcVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CalcVaultColorScheme,
        typography = CalcVaultTypography,
        shapes = CalcVaultShapes,
        content = content
    )
}
