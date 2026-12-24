package dev.prasad.ctdou.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CosmicDarkColorScheme = darkColorScheme(
    primary = NebulaCyan,
    onPrimary = ObsidianBg,
    primaryContainer = SpaceSurfaceElevated,
    onPrimaryContainer = NebulaCyan,
    secondary = CosmicIndigo,
    onSecondary = StarWhite,
    secondaryContainer = SpaceSurfaceElevated,
    onSecondaryContainer = StarWhite,
    tertiary = StarAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = SpaceSurfaceElevated,
    onTertiaryContainer = StarAmber,
    background = ObsidianBg,
    onBackground = StarWhite,
    surface = SpaceSurface,
    onSurface = StarWhite,
    surfaceVariant = SpaceSurfaceElevated,
    onSurfaceVariant = SlateText,
    outline = MutedText,
    outlineVariant = SpaceHairline,
    error = SupernovaRose,
    onError = ObsidianBg,
    errorContainer = SpaceSurfaceElevated,
    onErrorContainer = SupernovaRose
)

@Composable
fun ConnectingTheDotsOfUniverseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = Typography,
        content = content
    )
}
