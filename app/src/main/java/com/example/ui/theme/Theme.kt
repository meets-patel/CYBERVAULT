package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.VaultThemeMode

private val ElectricBlueLightScheme = lightColorScheme(
    primary = CyberSkyBlue,
    onPrimary = Color.White,
    primaryContainer = CyberSkyContainer,
    onPrimaryContainer = CyberDeepBlue,
    secondary = CyberSkyBlueSoft,
    onSecondary = Color.White,
    secondaryContainer = SecurityInfoContainer,
    onSecondaryContainer = CyberDeepBlue,
    tertiary = SecuritySafe,
    onTertiary = Color.White,
    tertiaryContainer = SecuritySafeContainer,
    onTertiaryContainer = Color(0xFF065F46),
    background = GlacierWhite,
    onBackground = InkPrimary,
    surface = PureGlassWhite,
    onSurface = InkPrimary,
    surfaceVariant = IceMistSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureGlassWhite,
    surfaceContainerLow = FrostedTint,
    surfaceContainer = IceMistSurface,
    surfaceContainerHigh = SoftSkyWash,
    surfaceContainerHighest = Color(0xFFD2E5FB),
    outline = GlassStrokeLight,
    outlineVariant = Color(0xFFE4EFFB),
    error = SecurityCritical,
    onError = Color.White,
    errorContainer = SecurityCriticalContainer,
    onErrorContainer = Color(0xFF991B1B)
)

private val SkyIceScheme = ElectricBlueLightScheme.copy(
    primary = ArcticCyan,
    primaryContainer = ArcticCyanContainer,
    onPrimaryContainer = Color(0xFF075985),
    background = Color(0xFFF6FBFF),
    surfaceVariant = Color(0xFFE5F4FD)
)

private val DeepAzureScheme = ElectricBlueLightScheme.copy(
    primary = PearlBlue,
    primaryContainer = PearlBlueContainer,
    onPrimaryContainer = Color(0xFF1E3A8A),
    background = Color(0xFFF7F9FF),
    surfaceVariant = Color(0xFFEAF0FE)
)

val CyberVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CyberVaultTheme(
    themeMode: VaultThemeMode = VaultThemeMode.FROST_GLASS,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        VaultThemeMode.FROST_GLASS -> ElectricBlueLightScheme
        VaultThemeMode.ICE_CYAN -> SkyIceScheme
        VaultThemeMode.PEARL_INDIGO -> DeepAzureScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CyberVaultTypography,
        shapes = CyberVaultShapes,
        content = content
    )
}
