package com.example.engine

import com.example.domain.CameraMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class HybridCameraRig {
    var yawDeg: Float = 25f
        private set
    var pitchOffsetDeg: Float = 0f
        private set
    var zoomFactor: Float = 1.0f
        private set

    private var orbitVelDeg = 0f
    private var pitchVelDeg = 0f
    private var gridBlend = 0f
    private var smoothTargetX = -4f
    private var smoothTargetY = 1.1f
    private var smoothTargetZ = -6f
    private var shakeAmplitude = 0f

    val camPos = FloatArray(3)
    val lookTarget = FloatArray(3)

    fun orbitBy(deltaYawDeg: Float) {
        addOrbitDrag(deltaYawDeg, 0f)
    }

    fun addOrbitDrag(deltaYawDeg: Float, deltaPitchDeg: Float = 0f) {
        yawDeg = normalizeDegrees(yawDeg + deltaYawDeg)
        pitchOffsetDeg = (pitchOffsetDeg + deltaPitchDeg).coerceIn(-12f, 18f)
        // Store flick velocity for smooth inertial glide on finger release
        val targetYawVel = (deltaYawDeg * 24f).coerceIn(-340f, 340f)
        orbitVelDeg = orbitVelDeg * 0.45f + targetYawVel * 0.55f
        val targetPitchVel = (deltaPitchDeg * 16f).coerceIn(-120f, 120f)
        pitchVelDeg = pitchVelDeg * 0.45f + targetPitchVel * 0.55f
    }

    fun adjustZoom(delta: Float) {
        zoomFactor = (zoomFactor + delta).coerceIn(0.68f, 1.55f)
    }

    fun adjustZoomMultiplier(scaleFactor: Float) {
        if (scaleFactor <= 0.01f) return
        zoomFactor = (zoomFactor / scaleFactor).coerceIn(0.68f, 1.55f)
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
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        if (abs(orbitVelDeg) > 0.25f) {
            yawDeg = normalizeDegrees(yawDeg + orbitVelDeg * safeDt)
            orbitVelDeg *= exp(-safeDt * 8.5f)
        } else {
            orbitVelDeg = 0f
        }
        if (abs(pitchVelDeg) > 0.15f) {
            pitchOffsetDeg = (pitchOffsetDeg + pitchVelDeg * safeDt).coerceIn(-12f, 18f)
            pitchVelDeg *= exp(-safeDt * 9.5f)
        } else {
            pitchVelDeg = 0f
        }

        val targetBlend = if (mode == CameraMode.GRID_MODE) 1f else 0f
        val alpha = 1f - exp(-safeDt * 11.5f)
        gridBlend += (targetBlend - gridBlend) * alpha

        smoothTargetX += (playerX - smoothTargetX) * alpha
        smoothTargetY += ((playerY + 1.10f) - smoothTargetY) * alpha
        smoothTargetZ += (playerZ - smoothTargetZ) * alpha

        val pitchRad = Math.toRadians(pitchOffsetDeg.toDouble()).toFloat()
        val orbitDist = (5.4f * cos(pitchRad * 0.65f)).coerceIn(3.8f, 6.2f) * zoomFactor
        val orbitHeight = (2.8f + sin(pitchRad) * 2.1f).coerceIn(1.3f, 5.2f) * zoomFactor
        val gridDist = 6.2f * zoomFactor
        val gridHeight = 6.4f * zoomFactor

        val dist = orbitDist + (gridDist - orbitDist) * gridBlend
        val height = orbitHeight + (gridHeight - orbitHeight) * gridBlend

        val rad = Math.toRadians(yawDeg.toDouble())
        var sx = 0f
        var sy = 0f
        if (shakeAmplitude > 0.002f) {
            sx = sin(elapsedTimeSec * 58f) * shakeAmplitude
            sy = cos(elapsedTimeSec * 49f) * shakeAmplitude * 0.7f
            shakeAmplitude *= exp(-safeDt * 14f)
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

    private fun normalizeDegrees(deg: Float): Float {
        var d = deg % 360f
        if (d < 0f) d += 360f
        return d
    }
}
