package com.example.engine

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
)

class ParticleSystem {
    val particles = ArrayList<Particle3D>(128)
    private var emberTimer = 0f

    fun emitBurst(
        x: Float, y: Float, z: Float,
        r: Float, g: Float, b: Float,
        count: Int = 14,
        speed: Float = 3.2f,
    ) {
        repeat(count) {
            if (particles.size > 220) particles.removeAt(0)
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
            )
        }
    }

    fun update(dt: Float, campfirePositions: List<Pair<Float, Float>>, particleScale: Float) {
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
            p.y = (p.y + p.vy * dt).coerceAtLeast(0.02f)
            p.z += p.vz * dt
        }

        emberTimer += dt
        if (emberTimer >= (0.14f / particleScale.coerceAtLeast(0.5f))) {
            emberTimer = 0f
            for ((cx, cz) in campfirePositions) {
                if (particles.size > 220) break
                particles += Particle3D(
                    x = cx + (Random.nextFloat() - 0.5f) * 0.3f,
                    y = 0.38f,
                    z = cz + (Random.nextFloat() - 0.5f) * 0.3f,
                    vx = (Random.nextFloat() - 0.5f) * 0.35f,
                    vy = 1.1f + Random.nextFloat() * 0.9f,
                    vz = (Random.nextFloat() - 0.5f) * 0.35f,
                    size = 0.055f,
                    r = 1.0f, g = 0.55f, b = 0.15f,
                    life = 0.85f,
                    maxLife = 0.85f,
                    gravity = -0.35f,
                )
            }
        }
    }
}
