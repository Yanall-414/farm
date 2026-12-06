package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Ultra-clean dark twilight glassmorphism surface tokens
val GlassSurfaceDark = Color(0x940D131C)
val GlassSurfaceElevated = Color(0xB8141E2B)
val GlassSurfaceChip = Color(0x781A2636)
val GlassBorderSubtle = Color(0x38FFFFFF)
val GlassHighlightBorder = Color(0x6EFFFFFF)
val IconCrispWhite = Color(0xFFF6F9FC)
val TextSubtleLight = Color(0xFFD2DCE8)

val HpGradient = Brush.horizontalGradient(listOf(Color(0xFFE94B5A), Color(0xFFFF7D6B)))
val StaminaGradient = Brush.horizontalGradient(listOf(Color(0xFFE7A929), Color(0xFFFCE055)))
val HungerGradient = Brush.horizontalGradient(listOf(Color(0xFFE0752D), Color(0xFFF6A84C)))
val ThirstGradient = Brush.horizontalGradient(listOf(Color(0xFF199CE6), Color(0xFF5AE4FF)))

fun Modifier.glassPanel(
    shape: Shape = RoundedCornerShape(14.dp),
    elevated: Boolean = false,
    borderColor: Color = GlassBorderSubtle,
    borderWidth: Dp = 0.85.dp,
): Modifier = this
    .clip(shape)
    .background(if (elevated) GlassSurfaceElevated else GlassSurfaceDark)
    .border(borderWidth, borderColor, shape)

@Composable
fun GlassIconOrb(
    icon: ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 48.dp,
    iconSize: Dp = 21.dp,
    active: Boolean = false,
    accentColor: Color = CrystalCyan,
) {
    val bgColor = if (active) accentColor.copy(alpha = 0.28f) else GlassSurfaceDark
    val border = if (active) accentColor.copy(alpha = 0.88f) else GlassBorderSubtle
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(orbSize)
            .clip(CircleShape)
            .background(bgColor)
            .border(if (active) 1.3.dp else 0.9.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) accentColor else IconCrispWhite,
            modifier = Modifier.size(iconSize),
        )
    }
}
