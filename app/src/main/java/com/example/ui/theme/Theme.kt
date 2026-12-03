package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.VaultThemeMode

private val FrostGlassScheme = lightColorScheme(
    primary = CyberSkyBlue,
    onPrimary = Color.White,
    primaryContainer = CyberSkyContainer,
    onPrimaryContainer = Color(0xFF004A99),
    secondary = CyberSkyBlueSoft,
    onSecondary = Color.White,
    secondaryContainer = SecurityInfoContainer,
    onSecondaryContainer = Color(0xFF035388),
    tertiary = SecuritySafe,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDF7EC),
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
    onErrorContainer = Color(0xFF9F1239)
)

private val ArcticIceScheme = FrostGlassScheme.copy(
    primary = ArcticCyan,
    primaryContainer = ArcticCyanContainer,
    onPrimaryContainer = Color(0xFF075985),
    background = Color(0xFFF5FAFD),
    surfaceVariant = Color(0xFFE8F6FC)
)

private val PearlMistScheme = FrostGlassScheme.copy(
    primary = PearlBlue,
    primaryContainer = PearlBlueContainer,
    onPrimaryContainer = Color(0xFF1E40AF),
    background = Color(0xFFF6F8FE),
    surfaceVariant = Color(0xFFECF1FD)
)

val CyberVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CyberVaultTheme(
    themeMode: VaultThemeMode = VaultThemeMode.FROST_GLASS,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        VaultThemeMode.FROST_GLASS -> FrostGlassScheme
        VaultThemeMode.ICE_CYAN -> ArcticIceScheme
        VaultThemeMode.PEARL_INDIGO -> PearlMistScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CyberVaultTypography,
        shapes = CyberVaultShapes,
        content = content
    )
}
