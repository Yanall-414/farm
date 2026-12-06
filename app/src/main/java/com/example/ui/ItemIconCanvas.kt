package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.ItemCategory
import com.example.domain.ItemDef

@Composable
fun ItemIconCanvas(
    def: ItemDef,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val accent = Color(def.accentHex)
        val darkEdge = Color(0xFF1E140B)
        val highlight = Color.White.copy(alpha = 0.42f)

        when {
            def.meshId == "tool_hoe" || def.meshId == "tool_axe" || def.meshId == "tool_pickaxe" || def.meshId == "tool_scythe" -> {
                // Wooden handle diagonal + metallic head
                drawLine(
                    color = Color(0xFF9C6B3F),
                    start = Offset(w * 0.20f, h * 0.84f),
                    end = Offset(w * 0.72f, h * 0.28f),
                    strokeWidth = w * 0.12f,
                    cap = StrokeCap.Round,
                )
                when (def.meshId) {
                    "tool_hoe" -> drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.48f, h * 0.16f),
                        size = Size(w * 0.36f, h * 0.16f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    "tool_axe" -> {
                        val blade = Path().apply {
                            moveTo(w * 0.56f, h * 0.20f)
                            lineTo(w * 0.86f, h * 0.15f)
                            lineTo(w * 0.84f, h * 0.46f)
                            lineTo(w * 0.58f, h * 0.38f)
                            close()
                        }
                        drawPath(blade, accent)
                    }
                    "tool_pickaxe" -> {
                        drawLine(accent, Offset(w * 0.36f, h * 0.20f), Offset(w * 0.86f, h * 0.42f), strokeWidth = w * 0.13f, cap = StrokeCap.Round)
                    }
                    else -> {
                        drawArc(
                            color = accent,
                            startAngle = -140f,
                            sweepAngle = 125f,
                            useCenter = false,
                            topLeft = Offset(w * 0.34f, h * 0.14f),
                            size = Size(w * 0.52f, h * 0.42f),
                            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round),
                        )
                    }
                }
            }

            def.meshId == "tool_can" || def.meshId == "canteen" || def.meshId == "flask" -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.24f, h * 0.30f),
                    size = Size(w * 0.52f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                )
                drawRoundRect(
                    color = Color(0xFFD8D0BE),
                    topLeft = Offset(w * 0.38f, h * 0.15f),
                    size = Size(w * 0.24f, h * 0.16f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawCircle(highlight, radius = w * 0.08f, center = Offset(w * 0.40f, h * 0.48f))
            }

            def.meshId == "sword" || def.meshId == "bow" -> {
                if (def.meshId == "bow") {
                    drawArc(
                        color = Color(0xFFB57C44),
                        startAngle = -65f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(w * 0.18f, h * 0.14f),
                        size = Size(w * 0.55f, h * 0.72f),
                        style = Stroke(width = w * 0.10f, cap = StrokeCap.Round),
                    )
                    drawLine(Color(0xFFEAE2CE), Offset(w * 0.36f, h * 0.16f), Offset(w * 0.36f, h * 0.84f), strokeWidth = 2f)
                } else {
                    drawLine(accent, Offset(w * 0.24f, h * 0.78f), Offset(w * 0.82f, h * 0.18f), strokeWidth = w * 0.14f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFD4A24E), Offset(w * 0.22f, h * 0.56f), Offset(w * 0.46f, h * 0.80f), strokeWidth = w * 0.10f, cap = StrokeCap.Round)
                }
            }

            def.category == ItemCategory.SEED || def.category == ItemCategory.FERTILIZER -> {
                drawRoundRect(
                    color = Color(0xFFCCB287),
                    topLeft = Offset(w * 0.20f, h * 0.22f),
                    size = Size(w * 0.60f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                )
                drawRoundRect(darkEdge, Offset(w * 0.20f, h * 0.22f), Size(w * 0.60f, h * 0.64f), CornerRadius(w * 0.16f, w * 0.16f), style = Stroke(2f))
                drawCircle(accent, radius = w * 0.18f, center = Offset(w * 0.50f, h * 0.56f))
            }

            def.category == ItemCategory.SAPLING -> {
                drawLine(Color(0xFF7B4F2B), Offset(w * 0.50f, h * 0.84f), Offset(w * 0.50f, h * 0.42f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                drawCircle(accent, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.34f))
                drawCircle(highlight, radius = w * 0.08f, center = Offset(w * 0.43f, h * 0.27f))
            }

            def.category == ItemCategory.FISH -> {
                drawOval(color = accent, topLeft = Offset(w * 0.16f, h * 0.30f), size = Size(w * 0.58f, h * 0.40f))
                val tail = Path().apply {
                    moveTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.90f, h * 0.28f)
                    lineTo(w * 0.90f, h * 0.72f)
                    close()
                }
                drawPath(tail, accent.copy(alpha = 0.85f))
                drawCircle(darkEdge, radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.46f))
            }

            def.category == ItemCategory.GEODE || def.meshId == "cave_crystal" -> {
                val poly = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.42f)
                    lineTo(w * 0.72f, h * 0.86f)
                    lineTo(w * 0.28f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.42f)
                    close()
                }
                drawPath(poly, accent)
                drawPath(poly, darkEdge, style = Stroke(2.2f))
                drawCircle(highlight, radius = w * 0.10f, center = Offset(w * 0.42f, h * 0.38f))
            }

            def.meshId == "chest" || def.category == ItemCategory.CAMPING -> {
                drawRoundRect(accent, Offset(w * 0.14f, h * 0.26f), Size(w * 0.72f, h * 0.56f), CornerRadius(6f, 6f))
                drawRoundRect(darkEdge, Offset(w * 0.14f, h * 0.26f), Size(w * 0.72f, h * 0.56f), CornerRadius(6f, 6f), style = Stroke(2f))
                drawRect(Color(0xFFE9AE38), Offset(w * 0.44f, h * 0.44f), Size(w * 0.12f, h * 0.16f))
            }

            def.category == ItemCategory.GEAR || def.category == ItemCategory.ARTIFACT -> {
                drawCircle(accent.copy(alpha = 0.24f), radius = w * 0.40f, center = center)
                drawRoundRect(accent, Offset(w * 0.24f, h * 0.22f), Size(w * 0.52f, h * 0.56f), CornerRadius(10f, 10f))
                drawCircle(highlight, radius = w * 0.11f, center = Offset(w * 0.42f, h * 0.38f))
            }

            else -> {
                // Produce, Meal, Ore, Resource, Animal Product
                drawCircle(accent, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.52f))
                drawCircle(darkEdge.copy(alpha = 0.55f), radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.52f), style = Stroke(2f))
                drawCircle(highlight, radius = w * 0.10f, center = Offset(w * 0.39f, h * 0.40f))
                if (def.category == ItemCategory.CROP || def.category == ItemCategory.FOOD) {
                    drawLine(Color(0xFF4CA854), Offset(w * 0.50f, h * 0.22f), Offset(w * 0.62f, h * 0.10f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                }
            }
        }
    }
}
