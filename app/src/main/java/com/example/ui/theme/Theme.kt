package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class CosmicVisualConfig(
    val accentColor: Color = ElectricBlue,
    val luminousColor: Color = LuminousBlue,
    val starIntensity: Float = 1.0f,
    val reduceAnimations: Boolean = false
)

val LocalCosmicConfig = staticCompositionLocalOf { CosmicVisualConfig() }

val IvannaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun IvannaWorldTheme(
    accentColor: Color = ElectricBlue,
    luminousColor: Color = LuminousBlue,
    starIntensity: Float = 1.0f,
    reduceAnimations: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = ColdWhite,
        primaryContainer = DeepSapphire,
        onPrimaryContainer = ColdWhite,
        secondary = luminousColor,
        onSecondary = CosmicVoid,
        secondaryContainer = TranslucentBlue,
        onSecondaryContainer = ColdWhite,
        tertiary = VioletStardust,
        onTertiary = ColdWhite,
        background = CosmicVoid,
        onBackground = ColdWhite,
        surface = NocturnalBlue,
        onSurface = ColdWhite,
        surfaceVariant = DeepSapphire,
        onSurfaceVariant = SoftIceMuted,
        outline = GlassBorderBright,
        outlineVariant = GlassBorderDim,
        error = CrimsonNebula,
        onError = CosmicVoid
    )

    val cosmicConfig = CosmicVisualConfig(
        accentColor = accentColor,
        luminousColor = luminousColor,
        starIntensity = starIntensity,
        reduceAnimations = reduceAnimations
    )

    CompositionLocalProvider(LocalCosmicConfig provides cosmicConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IvannaTypography,
            shapes = IvannaShapes,
            content = content
        )
    }
}
