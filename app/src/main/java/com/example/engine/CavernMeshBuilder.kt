package com.example.engine

import com.example.domain.ZoneId
import com.example.simulation.ZoneWorldBuilder
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object CavernMeshBuilder {

    fun buildZoneTerrain(zone: ZoneId): MeshData {
        val acc = MeshGeometryAccumulator()
        val cells = 56
        val halfSpan = if (zone == ZoneId.CAVERN) 16.5f else 33.5f
        val step = (halfSpan * 2f) / cells
        val stride = cells + 1

        for (iz in 0..cells) {
            val z = -halfSpan + iz * step
            for (ix in 0..cells) {
                val x = -halfSpan + ix * step
                val y = ZoneWorldBuilder.terrainHeightAt(zone, x, z)
                val hx = ZoneWorldBuilder.terrainHeightAt(zone, x + 0.35f, z) - ZoneWorldBuilder.terrainHeightAt(zone, x - 0.35f, z)
                val hz = ZoneWorldBuilder.terrainHeightAt(zone, x, z + 0.35f) - ZoneWorldBuilder.terrainHeightAt(zone, x, z - 0.35f)
                val nx = -hx; val ny = 0.7f; val nz = -hz
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                acc.pushVertex(x, y, z, nx / len, ny / len, nz / len, x * 0.25f, z * 0.25f, 0f)
            }
        }
        for (iz in 0 until cells) {
            for (ix in 0 until cells) {
                val a = (iz * stride + ix).toShort()
                val b = (iz * stride + ix + 1).toShort()
                val c = ((iz + 1) * stride + ix).toShort()
                val d = ((iz + 1) * stride + ix + 1).toShort()
                acc.pushTriangle(a, c, b)
                acc.pushTriangle(b, c, d)
            }
        }
        return acc.build()
    }

    fun buildTownHallBuilding(w: Float = 9.5f, d: Float = 6.2f, h: Float = 4.6f): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.25f, 0f, w, 0.5f, d)
        acc.addBox(0f, h * 0.5f + 0.2f, 0f, w - 0.2f, h - 0.9f, d - 0.2f)
        // Gable roof cap
        acc.addBox(0f, h + 0.1f, 0f, w + 0.5f, 0.7f, d + 0.5f)
        acc.addBox(0f, 1.3f, d * 0.5f + 0.04f, 1.3f, 2.2f, 0.08f)
        return acc.build()
    }

    fun buildMapleCanopy(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 3.0f, 0f, 2.65f, 1.85f, 2.4f, 10, 0.3f, 0.8f)
        acc.addCylinderOrCone(0.4f, 5.1f, 0.2f, 2.05f, 0.55f, 2.2f, 9, 0.65f, 1.0f)
        return acc.build()
    }

    fun buildTapper(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0.32f, 1.15f, 0f, 0.28f, 0.10f, 0.10f)
        acc.addCylinderOrCone(0.45f, 0.78f, 0f, 0.15f, 0.18f, 0.34f, 8)
        return acc.build()
    }

    fun buildFurnace(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.65f, 0.45f, 1.35f, 8)
        acc.addCylinderOrCone(0f, 1.35f, 0f, 0.28f, 0.20f, 0.45f, 8)
        acc.addBox(0f, 0.42f, 0.48f, 0.44f, 0.48f, 0.16f)
        return acc.build()
    }

    fun buildPortalGate(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(-1.25f, 1.55f, 0f, 0.42f, 3.1f, 0.42f)
        acc.addBox(1.25f, 1.55f, 0f, 0.42f, 3.1f, 0.42f)
        acc.addBox(0f, 3.20f, 0f, 3.1f, 0.45f, 0.55f)
        acc.addBox(0f, 1.75f, 0f, 0.45f, 0.45f, 0.16f)
        return acc.build()
    }

    fun buildRuinPillar(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.25f, 0f, 1.25f, 0.50f, 1.25f)
        acc.addCylinderOrCone(0f, 0.50f, 0f, 0.42f, 0.38f, 3.2f, 8)
        acc.addBox(0f, 3.75f, 0f, 1.10f, 0.32f, 1.10f)
        return acc.build()
    }

    fun buildAnvilForge(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.6f, -0.7f, 1.9f, 1.2f, 1.4f)
        acc.addBox(0f, 1.85f, -0.8f, 0.7f, 1.6f, 0.7f)
        acc.addBox(0.15f, 0.52f, 0.65f, 0.85f, 0.48f, 0.42f)
        return acc.build()
    }

    fun buildCaveWalls(): MeshData {
        val acc = MeshGeometryAccumulator()
        val segments = 16
        val r = 16.2f
        for (i in 0 until segments) {
            val a = (i.toFloat() / segments) * Math.PI.toFloat() * 2f
            val px = cos(a) * r
            val pz = sin(a) * r
            acc.addCylinderOrCone(px, 0f, pz, 2.8f, 2.2f, 6.2f, 6)
        }
        return acc.build()
    }

    fun buildCaveCrystal(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.32f, 0.04f, 1.55f, 5)
        acc.addCylinderOrCone(0.28f, 0f, 0.18f, 0.22f, 0.03f, 1.05f, 5)
        acc.addCylinderOrCone(-0.26f, 0f, -0.15f, 0.20f, 0.03f, 0.90f, 5)
        return acc.build()
    }

    fun buildCaveLadder(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.04f, 0f, 1.35f, 0.08f, 1.35f)
        acc.addBox(-0.42f, 0.65f, 0f, 0.10f, 1.3f, 0.10f)
        acc.addBox(0.42f, 0.65f, 0f, 0.10f, 1.3f, 0.10f)
        for (ry in listOf(0.32f, 0.64f, 0.96f)) {
            acc.addBox(0f, ry, 0f, 0.84f, 0.07f, 0.07f)
        }
        return acc.build()
    }

    fun buildWeaponSword(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, -0.22f, 0.32f, 0.06f, 0.06f, 0.42f)
        acc.addBox(0f, -0.22f, 0.54f, 0.34f, 0.07f, 0.07f)
        acc.addBox(0f, -0.22f, 1.05f, 0.08f, 0.03f, 0.96f)
        return acc.build()
    }

    fun buildWeaponBow(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.0f, 0.38f, 0.06f, 0.85f, 0.08f)
        acc.addBox(0f, 0.45f, 0.24f, 0.05f, 0.18f, 0.24f)
        acc.addBox(0f, -0.45f, 0.24f, 0.05f, 0.18f, 0.24f)
        return acc.build()
    }

    fun buildMonsterSlime(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.55f, 0.35f, 0.68f, 10)
        acc.addCylinderOrCone(0f, 0.55f, 0f, 0.34f, 0.10f, 0.22f, 8)
        return acc.build()
    }

    fun buildMonsterBat(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0.85f, 0f, 0.22f, 0.16f, 0.44f, 7)
        acc.addBox(-0.60f, 1.05f, 0f, 0.92f, 0.06f, 0.42f, 0.35f)
        acc.addBox(0.60f, 1.05f, 0f, 0.92f, 0.06f, 0.42f, 0.35f)
        return acc.build()
    }

    fun buildMonsterHumanoid(isHeavy: Boolean): MeshData {
        val acc = MeshGeometryAccumulator()
        val s = if (isHeavy) 1.35f else 1.0f
        acc.addBox(-0.16f * s, 0.38f * s, 0f, 0.18f * s, 0.76f * s, 0.18f * s)
        acc.addBox(0.16f * s, 0.38f * s, 0f, 0.18f * s, 0.76f * s, 0.18f * s)
        acc.addBox(0f, 1.05f * s, 0f, 0.52f * s, 0.62f * s, 0.30f * s)
        acc.addCylinderOrCone(0f, 1.40f * s, 0f, 0.20f * s, 0.18f * s, 0.32f * s, 8)
        return acc.build()
    }

    fun buildMonsterDragon(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.95f, 0f, 0.62f, 0.55f, 1.05f)
        acc.addBox(0f, 1.30f, 0.68f, 0.34f, 0.28f, 0.44f)
        acc.addBox(-0.78f, 1.18f, -0.05f, 0.95f, 0.08f, 0.58f, 0.45f)
        acc.addBox(0.78f, 1.18f, -0.05f, 0.95f, 0.08f, 0.58f, 0.45f)
        acc.addBox(0f, 0.75f, -0.82f, 0.18f, 0.18f, 0.72f)
        return acc.build()
    }

    fun buildLockOnRing(): MeshData {
        val acc = MeshGeometryAccumulator()
        val segs = 12
        for (i in 0 until segs) {
            val a = (i.toFloat() / segs) * Math.PI.toFloat() * 2f
            acc.addBox(cos(a) * 0.88f, 0.08f, sin(a) * 0.88f, 0.18f, 0.08f, 0.18f)
        }
        return acc.build()
    }
}
