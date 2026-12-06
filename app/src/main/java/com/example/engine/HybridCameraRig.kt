package com.example.engine

import com.example.domain.CameraMode
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class HybridCameraRig {
    var yawDeg: Float = 25f
        private set
    var zoomFactor: Float = 1.0f
        private set

    private var gridBlend = 0f
    private var smoothTargetX = -4f
    private var smoothTargetY = 1.1f
    private var smoothTargetZ = -6f
    private var shakeAmplitude = 0f

    val camPos = FloatArray(3)
    val lookTarget = FloatArray(3)

    fun orbitBy(deltaYawDeg: Float) {
        yawDeg = (yawDeg + deltaYawDeg) % 360f
    }

    fun adjustZoom(delta: Float) {
        zoomFactor = (zoomFactor + delta).coerceIn(0.68f, 1.55f)
    }

    fun triggerMicroShake(intensity: Float = 0.14f) {
        shakeAmplitude = maxOf(shakeAmplitude, intensity)
    }

    fun update(
        dt: Float,
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        mode: CameraMode,
        elapsedTimeSec: Float,
    ) {
        val targetBlend = if (mode == CameraMode.GRID_MODE) 1f else 0f
        // ~300ms spring-like exponential smoothing independent of FPS
        val alpha = 1f - exp(-dt * 11.5f)
        gridBlend += (targetBlend - gridBlend) * alpha

        smoothTargetX += (playerX - smoothTargetX) * alpha
        smoothTargetY += ((playerY + 1.10f) - smoothTargetY) * alpha
        smoothTargetZ += (playerZ - smoothTargetZ) * alpha

        // Interpolate distance & pitch between 360° Orbit and Isometric-Angled Grid Mode
        val orbitDist = 5.4f * zoomFactor
        val orbitHeight = 2.8f * zoomFactor
        val gridDist = 6.2f * zoomFactor
        val gridHeight = 6.4f * zoomFactor

        val dist = orbitDist + (gridDist - orbitDist) * gridBlend
        val height = orbitHeight + (gridHeight - orbitHeight) * gridBlend

        val rad = Math.toRadians(yawDeg.toDouble())
        var sx = 0f; var sy = 0f
        if (shakeAmplitude > 0.002f) {
            sx = sin(elapsedTimeSec * 58f) * shakeAmplitude
            sy = cos(elapsedTimeSec * 49f) * shakeAmplitude * 0.7f
            shakeAmplitude *= exp(-dt * 14f)
        } else {
            shakeAmplitude = 0f
        }

        camPos[0] = smoothTargetX - sin(rad).toFloat() * dist + sx
        camPos[1] = smoothTargetY + height + sy
        camPos[2] = smoothTargetZ - cos(rad).toFloat() * dist

        lookTarget[0] = smoothTargetX + sx * 0.4f
        lookTarget[1] = smoothTargetY - gridBlend * 0.55f + sy * 0.4f
        lookTarget[2] = smoothTargetZ
    }
}
