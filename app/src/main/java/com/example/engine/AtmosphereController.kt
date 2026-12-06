package com.example.engine

import com.example.domain.CavernBiome
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes seasonal sun direction, sky zenith/horizon, hemisphere bounce, fog, lightning flash,
 * and dynamic point light colors (Campfire + Oil Lantern).
 */
internal class AtmosphereController {
    val sunDir = FloatArray(3)
    val sunColor = FloatArray(3)
    val ambientColor = FloatArray(3)
    val skyZenith = FloatArray(3)
    val skyHorizon = FloatArray(3)
    val fogColor = FloatArray(3)
    val pLight0PosRad = FloatArray(4)
    val pLight0Col = FloatArray(3)
    val pLight1PosRad = FloatArray(4)
    val pLight1Col = FloatArray(3)

    var nightAmount = 0f
        private set
    var rainWetness = 0f
        private set
    var lightningFlash = 0f
        private set

    fun update(
        snap: GameStateSnapshot,
        curSettings: GameSettings,
        campfires: List<Triple<Float, Float, Float>>,
        playerY: Float,
        elapsedSec: Float,
    ) {
        val zone = snap.activeZone
        val dayFactor = snap.time.daylightFactor()
        nightAmount = (1f - (dayFactor - 0.08f) / 0.92f).coerceIn(0f, 1f)
        val m = snap.time.minuteOfDay % 1440f
        val sunArc = ((m - 360f) / 720f) * Math.PI.toFloat()
        val sx = cos(sunArc).coerceIn(-0.92f, 0.92f)
        val sy = sin(sunArc).coerceAtLeast(0.24f)
        val sz = 0.44f
        val len = sqrt(sx * sx + sy * sy + sz * sz)
        sunDir[0] = sx / len; sunDir[1] = sy / len; sunDir[2] = sz / len

        val isWetWeather = snap.time.weather == WeatherType.RAINY || snap.time.weather == WeatherType.THUNDERSTORM
        rainWetness = if (zone != ZoneId.CAVERN && curSettings.rainShaderEnabled && isWetWeather) {
            if (snap.time.weather == WeatherType.THUNDERSTORM) 1.0f else 0.78f
        } else 0f

        lightningFlash = if (zone != ZoneId.CAVERN && curSettings.rainShaderEnabled && snap.time.weather == WeatherType.THUNDERSTORM) {
            val cycle = (elapsedSec % 11.5f)
            if (cycle < 0.22f) sin((cycle / 0.22f) * Math.PI.toFloat()).pow(2f) * 1.15f else 0f
        } else 0f

        if (zone == ZoneId.CAVERN) {
            val biome = CavernBiome.forFloor(snap.cavernFloor)
            sunColor[0] = 0.16f; sunColor[1] = 0.16f; sunColor[2] = 0.22f
            ambientColor[0] = 0.14f + biome.fogR * 0.4f
            ambientColor[1] = 0.15f + biome.fogG * 0.4f
            ambientColor[2] = 0.20f + biome.fogB * 0.4f
            skyZenith[0] = biome.fogR; skyZenith[1] = biome.fogG; skyZenith[2] = biome.fogB
            skyHorizon[0] = biome.fogR; skyHorizon[1] = biome.fogG; skyHorizon[2] = biome.fogB
            fogColor[0] = biome.fogR; fogColor[1] = biome.fogG; fogColor[2] = biome.fogB
        } else {
            val weatherScale = when (snap.time.weather) {
                WeatherType.RAINY, WeatherType.SNOW -> 0.74f
                WeatherType.THUNDERSTORM, WeatherType.BLIZZARD -> 0.54f
                WeatherType.HEATWAVE -> 1.12f
                else -> 1.0f
            }
            val warmSunset = if (m in 1050f..1225f || m in 330f..450f) 1.0f else 0f
            val heatTint = if (snap.time.weather == WeatherType.HEATWAVE) 0.16f else 0f
            val winterCool = if (snap.snowCoverAmount > 0.2f || zone == ZoneId.NORTHERN_PEAKS) 0.14f else 0f

            sunColor[0] = (0.32f + 0.88f * dayFactor + warmSunset * 0.30f + heatTint - winterCool) * weatherScale
            sunColor[1] = (0.36f + 0.74f * dayFactor - warmSunset * 0.08f) * weatherScale
            sunColor[2] = (0.56f + 0.52f * dayFactor - warmSunset * 0.26f + winterCool * 1.4f) * weatherScale

            ambientColor[0] = (0.14f + 0.28f * dayFactor) * weatherScale
            ambientColor[1] = (0.17f + 0.31f * dayFactor) * weatherScale
            ambientColor[2] = (0.26f + 0.30f * dayFactor + winterCool) * weatherScale

            skyZenith[0] = (0.04f + 0.22f * dayFactor + warmSunset * 0.16f) * weatherScale
            skyZenith[1] = (0.07f + 0.46f * dayFactor - warmSunset * 0.05f) * weatherScale
            skyZenith[2] = (0.18f + 0.76f * dayFactor - warmSunset * 0.12f + winterCool) * weatherScale

            skyHorizon[0] = (0.08f + 0.52f * dayFactor + warmSunset * 0.36f + heatTint * 0.5f) * weatherScale
            skyHorizon[1] = (0.10f + 0.66f * dayFactor + warmSunset * 0.12f) * weatherScale
            skyHorizon[2] = (0.19f + 0.72f * dayFactor - warmSunset * 0.16f + winterCool) * weatherScale

            if (zone == ZoneId.MISTY_WOODS) {
                fogColor[0] = skyHorizon[0] * 0.70f + 0.08f
                fogColor[1] = skyHorizon[1] * 0.82f + 0.14f
                fogColor[2] = skyHorizon[2] * 0.80f + 0.12f
            } else {
                fogColor[0] = skyHorizon[0] * 0.94f
                fogColor[1] = skyHorizon[1] * 0.95f
                fogColor[2] = skyHorizon[2] * 0.98f
            }
        }

        val nearestFire = campfires.minByOrNull { snap.distanceTo(it.first, it.third) }
        val flicker = 1f + sin(elapsedSec * 14f) * 0.09f + cos(elapsedSec * 23f) * 0.05f
        if (nearestFire != null) {
            pLight0PosRad[0] = nearestFire.first
            pLight0PosRad[1] = nearestFire.second + 0.65f
            pLight0PosRad[2] = nearestFire.third
            pLight0PosRad[3] = 10.5f * flicker
            pLight0Col[0] = 2.4f * flicker; pLight0Col[1] = 1.25f * flicker; pLight0Col[2] = 0.45f
        } else {
            pLight0PosRad[3] = 0f
        }

        if (snap.isLanternLit || dayFactor < 0.45f || zone == ZoneId.CAVERN) {
            pLight1PosRad[0] = snap.playerX
            pLight1PosRad[1] = playerY + snap.playerVerticalY + 1.25f
            pLight1PosRad[2] = snap.playerZ
            pLight1PosRad[3] = when {
                snap.isLanternLit && zone == ZoneId.CAVERN -> 13.5f
                snap.isLanternLit -> 11.0f
                zone == ZoneId.CAVERN -> 6.5f
                else -> 5.0f
            }
            pLight1Col[0] = 1.8f; pLight1Col[1] = 1.25f; pLight1Col[2] = 0.55f
        } else {
            pLight1PosRad[3] = 0f
        }
    }
}
