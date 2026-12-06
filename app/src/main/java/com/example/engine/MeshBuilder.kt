package com.example.engine

import com.example.simulation.HomesteadWorld
import kotlin.math.sqrt

/**
 * Builds 1:1 Metric (1.0 unit = 1.0 meter) indexed 3D meshes.
 */
object MeshBuilder {

    fun buildHomesteadTerrain(): MeshData {
        val acc = MeshGeometryAccumulator()
        val cells = 64
        val halfSpan = 34f
        val step = (halfSpan * 2f) / cells
        val stride = cells + 1

        for (iz in 0..cells) {
            val z = -halfSpan + iz * step
            for (ix in 0..cells) {
                val x = -halfSpan + ix * step
                val y = HomesteadWorld.terrainHeightAt(x, z)
                val hx = (HomesteadWorld.terrainHeightAt(x + 0.3f, z) - HomesteadWorld.terrainHeightAt(x - 0.3f, z))
                val hz = (HomesteadWorld.terrainHeightAt(x, z + 0.3f) - HomesteadWorld.terrainHeightAt(x, z - 0.3f))
                val nx = -hx
                val ny = 0.6f
                val nz = -hz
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

    fun buildRiverWater(): MeshData {
        val acc = MeshGeometryAccumulator()
        val cols = 8
        val rows = 40
        val minX = HomesteadWorld.RIVER_CENTER_X - HomesteadWorld.RIVER_HALF_WIDTH - 0.8f
        val maxX = HomesteadWorld.RIVER_CENTER_X + HomesteadWorld.RIVER_HALF_WIDTH + 0.8f
        val stepX = (maxX - minX) / cols
        val stepZ = 64f / rows
        val stride = cols + 1
        for (iz in 0..rows) {
            val z = -32f + iz * stepZ
            for (ix in 0..cols) {
                val x = minX + ix * stepX
                acc.pushVertex(x, -0.45f, z, 0f, 1f, 0f, ix.toFloat() / cols, z * 0.12f, 1f)
            }
        }
        for (iz in 0 until rows) {
            for (ix in 0 until cols) {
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

    fun buildFarmhouseBody(): MeshData {
        // 7.5m W x 6.0m D x 2.7m walls + porch deck
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.20f, 0f, 7.5f, 0.40f, 6.0f) // Stone foundation
        acc.addBox(0f, 1.55f, 0f, 7.3f, 2.30f, 5.8f) // Timber walls
        acc.addBox(0f, 0.18f, 3.45f, 3.2f, 0.24f, 1.3f) // Front porch deck
        acc.addBox(0f, 0.08f, 4.25f, 1.8f, 0.14f, 0.45f) // Porch step
        acc.addBox(2.2f, 2.9f, -1.6f, 0.9f, 3.0f, 0.9f) // Chimney stack
        return acc.build()
    }

    fun buildFarmhouseRoof(): MeshData {
        // Gable roof rising from 2.7m to 4.2m total height
        val acc = MeshGeometryAccumulator()
        val hw = 4.05f; val hd = 3.25f; val eaveY = 2.68f; val peakY = 4.25f
        // Left & right roof slopes
        acc.addQuad(-hw, eaveY, hd, 0f, peakY, hd, 0f, peakY, -hd, -hw, eaveY, -hd, -0.55f, 0.83f, 0f)
        acc.addQuad(0f, peakY, hd, hw, eaveY, hd, hw, eaveY, -hd, 0f, peakY, -hd, 0.55f, 0.83f, 0f)
        // Porch awning
        acc.addBox(0f, 2.55f, 3.45f, 3.4f, 0.18f, 1.4f)
        return acc.build()
    }

    fun buildDoorAndWindows(): MeshData {
        // 2.1m x 1.1m front door + glowing warm windows
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 1.35f, 2.93f, 1.10f, 2.10f, 0.08f)
        acc.addBox(-2.1f, 1.65f, 2.93f, 1.15f, 0.95f, 0.08f)
        acc.addBox(2.1f, 1.65f, 2.93f, 1.15f, 0.95f, 0.08f)
        return acc.build()
    }

    fun buildWell(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.72f, 0.70f, 0.90f, 12)
        acc.addBox(-0.60f, 1.45f, 0f, 0.14f, 1.4f, 0.14f)
        acc.addBox(0.60f, 1.45f, 0f, 0.14f, 1.4f, 0.14f)
        acc.addCylinderOrCone(0f, 2.05f, 0f, 0.95f, 0.08f, 0.65f, 8)
        return acc.build()
    }

    fun buildShippingBin(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.50f, 0f, 1.50f, 0.92f, 1.00f)
        acc.addBox(0f, 0.98f, 0f, 1.56f, 0.10f, 1.06f)
        return acc.build()
    }

    fun buildMarketStall(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.52f, 0f, 4.4f, 1.04f, 2.6f)
        acc.addBox(-2.0f, 1.65f, -1.1f, 0.2f, 2.5f, 0.2f)
        acc.addBox(2.0f, 1.65f, -1.1f, 0.2f, 2.5f, 0.2f)
        acc.addBox(-2.0f, 1.65f, 1.1f, 0.2f, 2.5f, 0.2f)
        acc.addBox(2.0f, 1.65f, 1.1f, 0.2f, 2.5f, 0.2f)
        acc.addBox(0f, 3.05f, 0f, 4.8f, 0.24f, 3.2f)
        return acc.build()
    }

    fun buildTreeTrunk(height: Float = 3.2f): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.36f, 0.22f, height, 8, 0f, 0.15f)
        return acc.build()
    }

    fun buildOakCanopy(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 2.7f, 0f, 2.15f, 1.45f, 2.1f, 10, 0.35f, 0.85f)
        acc.addCylinderOrCone(0.4f, 4.4f, -0.3f, 1.65f, 0.45f, 1.9f, 9, 0.70f, 1.0f)
        return acc.build()
    }

    fun buildPineCanopy(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 2.2f, 0f, 2.0f, 0.35f, 2.6f, 9, 0.25f, 0.65f)
        acc.addCylinderOrCone(0f, 4.0f, 0f, 1.6f, 0.25f, 2.5f, 9, 0.50f, 0.90f)
        acc.addCylinderOrCone(0f, 5.7f, 0f, 1.05f, 0.04f, 2.2f, 9, 0.75f, 1.0f)
        return acc.build()
    }

    fun buildBoulder(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.68f, 0.42f, 0.78f, 7)
        acc.addBox(0.22f, 0.32f, -0.15f, 0.62f, 0.52f, 0.58f)
        return acc.build()
    }

    fun buildCampingTent(): MeshData {
        // 2.4m D x 2.0m W x 1.5m H A-Frame Shelter
        val acc = MeshGeometryAccumulator()
        val hw = 1.00f; val hd = 1.20f; val peak = 1.50f
        acc.addQuad(-hw, 0f, hd, 0f, peak, hd, 0f, peak, -hd, -hw, 0f, -hd, -0.78f, 0.62f, 0f)
        acc.addQuad(0f, peak, hd, hw, 0f, hd, hw, 0f, -hd, 0f, peak, -hd, 0.78f, 0.62f, 0f)
        acc.addQuad(-hw, 0f, -hd, hw, 0f, -hd, 0f, peak, -hd, 0f, peak, -hd, 0f, 0f, -1f)
        acc.addBox(0f, 0.04f, 0f, 1.95f, 0.08f, 2.35f)
        return acc.build()
    }

    fun buildCampfire(): MeshData {
        val acc = MeshGeometryAccumulator()
        for (i in 0 until 8) {
            val a = (i * Math.PI * 2.0 / 8.0).toFloat()
            acc.addBox(kotlin.math.cos(a) * 0.42f, 0.12f, kotlin.math.sin(a) * 0.42f, 0.22f, 0.18f, 0.22f)
        }
        acc.addCylinderOrCone(0f, 0.05f, 0f, 0.28f, 0.05f, 0.48f, 6, 0.1f, 0.9f)
        return acc.build()
    }

    fun buildFarmTile(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.04f, 0f, 1.12f, 0.08f, 1.12f)
        return acc.build()
    }

    fun buildCropStage(height: Float): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0.06f, 0f, 0.14f, 0.06f, height, 6, 0f, 1.0f)
        acc.addBox(0.14f, height * 0.65f, 0f, 0.24f, 0.06f, 0.12f, 0.85f)
        acc.addBox(-0.14f, height * 0.72f, 0f, 0.24f, 0.06f, 0.12f, 0.85f)
        return acc.build()
    }

    // Articulated 1.75m Humanoid Rig Parts
    fun buildPlayerTorsoHead(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Torso (0.72m .. 1.32m)
        acc.addBox(0f, 1.02f, 0f, 0.46f, 0.56f, 0.26f)
        // Backpack (on back -Z)
        acc.addBox(0f, 1.04f, -0.20f, 0.36f, 0.42f, 0.16f)
        // Neck + Head (1.36m .. 1.62m)
        acc.addCylinderOrCone(0f, 1.36f, 0f, 0.13f, 0.13f, 0.24f, 10)
        // Sun/Farmer Hat Brim + Crown (1.58m .. 1.75m)
        acc.addCylinderOrCone(0f, 1.56f, 0f, 0.28f, 0.26f, 0.04f, 12)
        acc.addCylinderOrCone(0f, 1.60f, 0f, 0.15f, 0.12f, 0.15f, 10)
        return acc.build()
    }

    fun buildPlayerLimb(width: Float, length: Float): MeshData {
        val acc = MeshGeometryAccumulator()
        // Origin at top joint (shoulder/hip), hanging down -Y
        acc.addBox(0f, -length * 0.5f, 0f, width, length, width)
        return acc.build()
    }

    fun buildToolInHand(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, -0.25f, 0.35f, 0.06f, 0.06f, 0.85f) // Handle
        acc.addBox(0f, -0.25f, 0.76f, 0.30f, 0.12f, 0.10f) // Head
        return acc.build()
    }

    fun buildUnitQuad(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addQuad(-0.5f, 0f, 0.5f, 0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, -0.5f, 0f, -0.5f, 0f, 1f, 0f)
        return acc.build()
    }

    fun buildUnitCube(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0f, 0f, 1f, 1f, 1f)
        return acc.build()
    }
}
