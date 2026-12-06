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
        pitchOffsetDeg = (pitchOffsetDeg + deltaPitchDeg).coerceIn(MIN_PITCH_OFFSET_DEG, MAX_PITCH_OFFSET_DEG)
        // Store flick velocity for smooth inertial glide on finger release (horizontal, vertical & diagonal)
        val targetYawVel = (deltaYawDeg * 24f).coerceIn(-340f, 340f)
        orbitVelDeg = orbitVelDeg * 0.45f + targetYawVel * 0.55f
        val targetPitchVel = (deltaPitchDeg * 20f).coerceIn(-240f, 240f)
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
        terrainHeightAt: ((Float, Float) -> Float)? = null,
    ) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        if (abs(orbitVelDeg) > 0.25f) {
            yawDeg = normalizeDegrees(yawDeg + orbitVelDeg * safeDt)
            orbitVelDeg *= exp(-safeDt * 8.5f)
        } else {
            orbitVelDeg = 0f
        }
        if (abs(pitchVelDeg) > 0.15f) {
            pitchOffsetDeg = (pitchOffsetDeg + pitchVelDeg * safeDt).coerceIn(MIN_PITCH_OFFSET_DEG, MAX_PITCH_OFFSET_DEG)
            pitchVelDeg *= exp(-safeDt * 8.5f)
        } else {
            pitchVelDeg = 0f
        }

        val targetBlend = 0f
        val alpha = 1f - exp(-safeDt * 11.5f)
        gridBlend += (targetBlend - gridBlend) * alpha

        smoothTargetX += (playerX - smoothTargetX) * alpha
        smoothTargetY += ((playerY + 1.10f) - smoothTargetY) * alpha
        smoothTargetZ += (playerZ - smoothTargetZ) * alpha

        val elevDeg = (BASE_ELEVATION_DEG + pitchOffsetDeg).coerceIn(-36f, 84f)
        val elevRad = Math.toRadians(elevDeg.toDouble()).toFloat()
        val orbitRadius = 6.1f * zoomFactor
        val dist = (orbitRadius * cos(elevRad)).coerceAtLeast(0.45f * zoomFactor)
        val height = orbitRadius * sin(elevRad)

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

        val rawCamX = smoothTargetX - sin(rad).toFloat() * dist + sx
        val rawCamZ = smoothTargetZ - cos(rad).toFloat() * dist
        val desiredCamY = smoothTargetY + height + sy
        val terrainFloor = terrainHeightAt?.invoke(rawCamX, rawCamZ) ?: (playerY - 0.1f)
        val minCamY = maxOf(playerY + 0.25f, terrainFloor + 0.35f)
        val finalCamY = maxOf(desiredCamY, minCamY)
        val lookUpLift = (minCamY - desiredCamY).coerceAtLeast(0f)

        camPos[0] = rawCamX
        camPos[1] = finalCamY
        camPos[2] = rawCamZ

        lookTarget[0] = smoothTargetX + sx * 0.4f
        lookTarget[1] = smoothTargetY + lookUpLift + sy * 0.4f
        lookTarget[2] = smoothTargetZ
    }

    private fun normalizeDegrees(deg: Float): Float {
        var d = deg % 360f
        if (d < 0f) d += 360f
        return d
    }

    companion object {
        const val BASE_ELEVATION_DEG = 26f
        const val MIN_PITCH_OFFSET_DEG = -62f
        const val MAX_PITCH_OFFSET_DEG = 58f
    }
}
