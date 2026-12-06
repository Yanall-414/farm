package com.example.engine

import com.example.domain.WeatherType
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var size: Float,
    var r: Float,
    var g: Float,
    var b: Float,
    var life: Float,
    var maxLife: Float,
    var gravity: Float = 9.8f,
    var floorY: Float = 0.02f,
)

class ParticleSystem {
    val particles = ArrayList<Particle3D>(256)
    private var emberTimer = 0f
    private var weatherTimer = 0f

    fun emitBurst(
        x: Float, y: Float, z: Float,
        r: Float, g: Float, b: Float,
        count: Int = 14,
        speed: Float = 3.2f,
    ) {
        repeat(count) {
            if (particles.size > 260) particles.removeAt(0)
            val ang = Random.nextFloat() * Math.PI.toFloat() * 2f
            val spd = speed * (0.4f + Random.nextFloat() * 0.8f)
            particles += Particle3D(
                x = x, y = y, z = z,
                vx = cos(ang) * spd,
                vy = 1.8f + Random.nextFloat() * 2.8f,
                vz = sin(ang) * spd,
                size = 0.07f + Random.nextFloat() * 0.08f,
                r = r, g = g, b = b,
                life = 0.45f + Random.nextFloat() * 0.35f,
                maxLife = 0.75f,
                floorY = (y - 0.5f).coerceAtLeast(0.02f),
            )
        }
    }

    fun update(
        dt: Float,
        campfirePositions: List<Triple<Float, Float, Float>>,
        particleScale: Float,
        weather: WeatherType = WeatherType.SUNNY,
        playerX: Float = 0f,
        playerY: Float = 0f,
        playerZ: Float = 0f,
        isCavern: Boolean = false,
    ) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            p.vy -= p.gravity * dt
            p.x += p.vx * dt
            p.y = (p.y + p.vy * dt).coerceAtLeast(p.floorY)
            p.z += p.vz * dt
        }

        emberTimer += dt
        if (emberTimer >= (0.14f / particleScale.coerceAtLeast(0.5f))) {
            emberTimer = 0f
            for ((cx, cy, cz) in campfirePositions) {
                if (particles.size > 260) break
                particles += Particle3D(
                    x = cx + (Random.nextFloat() - 0.5f) * 0.3f,
                    y = cy + 0.38f,
                    z = cz + (Random.nextFloat() - 0.5f) * 0.3f,
                    vx = (Random.nextFloat() - 0.5f) * 0.35f,
                    vy = 1.1f + Random.nextFloat() * 0.9f,
                    vz = (Random.nextFloat() - 0.5f) * 0.35f,
                    size = 0.055f,
                    r = 1.0f, g = 0.55f, b = 0.15f,
                    life = 0.85f,
                    maxLife = 0.85f,
                    gravity = -0.35f,
                    floorY = cy,
                )
            }
        }

        if (!isCavern) {
            emitWeatherParticles(dt, weather, playerX, playerY, playerZ, particleScale)
        }
    }

    private fun emitWeatherParticles(
        dt: Float,
        weather: WeatherType,
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        particleScale: Float,
    ) {
        weatherTimer += dt
        val interval = when (weather) {
            WeatherType.THUNDERSTORM, WeatherType.BLIZZARD -> 0.045f
            WeatherType.RAINY, WeatherType.SNOW -> 0.08f
            else -> return
        } / particleScale.coerceAtLeast(0.5f)
        if (weatherTimer < interval) return
        weatherTimer = 0f

        val count = when (weather) {
            WeatherType.THUNDERSTORM, WeatherType.BLIZZARD -> 5
            else -> 2
        }
        repeat(count) {
            if (particles.size > 260) particles.removeAt(0)
            val rx = playerX + (Random.nextFloat() - 0.5f) * 26f
            val rz = playerZ + (Random.nextFloat() - 0.5f) * 26f
            val isSnow = weather == WeatherType.SNOW || weather == WeatherType.BLIZZARD
            particles += if (isSnow) {
                Particle3D(
                    x = rx, y = playerY + 10.5f, z = rz,
                    vx = if (weather == WeatherType.BLIZZARD) -3.4f else -0.6f,
                    vy = if (weather == WeatherType.BLIZZARD) -3.8f else -2.1f,
                    vz = (Random.nextFloat() - 0.5f) * 1.2f,
                    size = 0.09f + Random.nextFloat() * 0.05f,
                    r = 0.94f, g = 0.97f, b = 1.0f,
                    life = 2.6f, maxLife = 2.6f, gravity = 0f, floorY = playerY,
                )
            } else {
                Particle3D(
                    x = rx, y = playerY + 11.0f, z = rz,
                    vx = if (weather == WeatherType.THUNDERSTORM) -1.4f else -0.4f,
                    vy = -13.5f,
                    vz = 0f,
                    size = 0.045f,
                    r = 0.55f, g = 0.78f, b = 0.98f,
                    life = 0.85f, maxLife = 0.85f, gravity = 0f, floorY = playerY,
                )
            }
        }
    }
}
