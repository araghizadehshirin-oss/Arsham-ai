package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CosmicDarkColorScheme = darkColorScheme(
    primary = CosmicCyan,
    onPrimary = SpaceVoid,
    primaryContainer = ColorContainerCyan,
    onPrimaryContainer = CosmicCyan,
    secondary = NebulaViolet,
    onSecondary = SpaceVoid,
    secondaryContainer = ColorContainerViolet,
    onSecondaryContainer = StarWhite,
    tertiary = StarlightGold,
    onTertiary = SpaceVoid,
    background = SpaceVoid,
    onBackground = StarWhite,
    surface = SpaceDeep,
    onSurface = StarWhite,
    surfaceVariant = SpaceSurface,
    onSurfaceVariant = StarMist,
    outline = SpaceGlassBorder,
    outlineVariant = SpaceSurfaceElevated,
    error = CosmicError,
    onError = SpaceVoid
)

private val ColorContainerCyan get() = androidx.compose.ui.graphics.Color(0xFF0E2B3F)
private val ColorContainerViolet get() = androidx.compose.ui.graphics.Color(0xFF281A4B)

val CosmicShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ArshamAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = Typography,
        shapes = CosmicShapes,
        content = content
    )
}
