package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TerraValeColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = ForestDeep,
    primaryContainer = ForestContainer,
    onPrimaryContainer = ParchmentLight,
    secondary = HarvestGold,
    onSecondary = WarmWood,
    secondaryContainer = HarvestGoldDark,
    onSecondaryContainer = ParchmentLight,
    tertiary = CrystalCyan,
    onTertiary = ForestDeep,
    background = ForestDeep,
    onBackground = ParchmentLight,
    surface = WarmWood,
    onSurface = ParchmentLight,
    surfaceVariant = WarmWoodSurface,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerHigh = WarmWoodCard,
    outline = OutlineEarth,
    error = CoralCrimson,
    onError = ParchmentLight,
)

private val TerraValeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
)

@Composable
fun TerraValeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TerraValeColorScheme,
        typography = TerraValeTypography,
        shapes = TerraValeShapes,
        content = content,
    )
}
