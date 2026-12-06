package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

@Composable
fun DualZoneTouchOverlay(
    cameraSensitivity: Float,
    onJoystickChange: (Float, Float) -> Unit,
    onCameraOrbit: (deltaYawDeg: Float, deltaPitchDeg: Float) -> Unit,
    onPinchZoom: (scaleFactor: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentSensitivity by rememberUpdatedState(cameraSensitivity.coerceIn(0.4f, 2.4f))
    var touchOrigin by remember { mutableStateOf<Offset?>(null) }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var activeDeflection by remember { mutableStateOf(0f) }

    val joystickAlpha by animateFloatAsState(
        targetValue = if (touchOrigin != null) 1f else 0f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.85f),
        label = "floating_joystick_alpha",
    )

    val density = LocalDensity.current
    val maxRadiusPx = with(density) { 54.dp.toPx() }
    val ringRadiusPx = with(density) { 58.dp.toPx() }
    val knobRadiusPx = with(density) { 21.dp.toPx() }

    Row(modifier = modifier.fillMaxSize()) {
        // Left Zone (48% width): Dynamic Floating Joystick — invisible at rest, spawns at touch-down
        Box(
            modifier = Modifier
                .weight(0.48f)
                .fillMaxHeight()
                .testTag("movement_joystick")
                .pointerInput(maxRadiusPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val origin = down.position
                        touchOrigin = origin
                        knobOffset = Offset.Zero
                        activeDeflection = 0f

                        fun updateFromPointer(pos: Offset) {
                            val delta = pos - origin
                            val dist = sqrt(delta.x * delta.x + delta.y * delta.y)
                            val clamped = if (dist > maxRadiusPx && dist > 0.001f) {
                                Offset(delta.x * maxRadiusPx / dist, delta.y * maxRadiusPx / dist)
                            } else {
                                delta
                            }
                            knobOffset = clamped
                            val normLen = (dist / maxRadiusPx).coerceIn(0f, 1f)
                            activeDeflection = normLen
                            onJoystickChange(
                                (clamped.x / maxRadiusPx).coerceIn(-1f, 1f),
                                (clamped.y / maxRadiusPx).coerceIn(-1f, 1f),
                            )
                        }

                        updateFromPointer(down.position)
                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!pointer.pressed) {
                                pointer.consume()
                                break
                            }
                            pointer.consume()
                            updateFromPointer(pointer.position)
                        }
                        touchOrigin = null
                        knobOffset = Offset.Zero
                        activeDeflection = 0f
                        onJoystickChange(0f, 0f)
                    }
                },
        ) {
            val origin = touchOrigin
            if (origin != null && joystickAlpha > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val isSprintZone = activeDeflection > 0.85f
                    val baseFill = Color(0xFF0E141D).copy(alpha = 0.42f * joystickAlpha)
                    val rimColor = if (isSprintZone) {
                        Color(0xFF5CE08E).copy(alpha = 0.85f * joystickAlpha)
                    } else {
                        Color(0xFFFFFFFF).copy(alpha = 0.34f * joystickAlpha)
                    }
                    // Frosted translucent base circle
                    drawCircle(
                        color = baseFill,
                        radius = ringRadiusPx,
                        center = origin,
                    )
                    drawCircle(
                        color = rimColor,
                        radius = ringRadiusPx,
                        center = origin,
                        style = Stroke(width = if (isSprintZone) 3.2f else 2.2f),
                    )
                    // Subtle sprint inner threshold ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f * joystickAlpha),
                        radius = ringRadiusPx * 0.55f,
                        center = origin,
                        style = Stroke(width = 1.2f),
                    )
                    val knobCenter = origin + knobOffset
                    // Soft radial halo behind thumb knob
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (isSprintZone) Color(0xFF5CE08E) else Color(0xFF42D7F5)).copy(alpha = 0.38f * joystickAlpha),
                                Color.Transparent,
                            ),
                            center = knobCenter,
                            radius = knobRadiusPx * 1.65f,
                        ),
                        radius = knobRadiusPx * 1.65f,
                        center = knobCenter,
                    )
                    // Glowing white glassmorphic thumb knob
                    drawCircle(
                        color = Color(0xFFF6F9FC).copy(alpha = 0.90f * joystickAlpha),
                        radius = knobRadiusPx,
                        center = knobCenter,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.95f * joystickAlpha),
                        radius = knobRadiusPx,
                        center = knobCenter,
                        style = Stroke(width = 2.0f),
                    )
                }
            }
        }

        // Right Zone (52% width): Smooth 360° inertial orbit drag + two-finger pinch zoom
        Box(
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight()
                .testTag("camera_orbit_zone")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isEmpty()) break

                            if (activeChanges.size >= 2) {
                                val zoom = event.calculateZoom()
                                if (zoom != 1f) {
                                    onPinchZoom(zoom)
                                }
                            } else {
                                val delta = activeChanges[0].positionChange()
                                if (delta != Offset.Zero) {
                                    onCameraOrbit(
                                        -delta.x * 0.34f * currentSensitivity,
                                        delta.y * 0.30f * currentSensitivity,
                                    )
                                }
                            }
                            event.changes.forEach { it.consume() }
                        }
                    }
                },
        )
    }
}
