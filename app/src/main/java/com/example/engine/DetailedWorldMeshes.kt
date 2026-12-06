package com.example.engine

import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail procedural 3D meshes for organic branching trees and detailed Willow Town / Homestead shops.
 */
object DetailedWorldMeshes {

    // --- Realistic Organic Trees ---

    fun buildOrganicTreeTrunk(height: Float = 3.5f): MeshData {
        val acc = MeshGeometryAccumulator()
        // Buttress root flares gripping the soil
        for (i in 0 until 5) {
            val a = (i * Math.PI * 2.0 / 5.0).toFloat() + 0.25f
            val rx = cos(a) * 0.68f
            val rz = sin(a) * 0.68f
            acc.addTaperedLimb(rx, -0.04f, rz, cos(a) * 0.22f, 0.55f, sin(a) * 0.22f, 0.16f, 0.22f, 6)
        }
        // Slightly curved organic trunk
        acc.addTaperedLimb(0f, 0f, 0f, 0.08f, height * 0.48f, -0.04f, 0.36f, 0.27f, 8, 0f, 0.04f)
        acc.addTaperedLimb(0.08f, height * 0.45f, -0.04f, -0.04f, height * 0.92f, 0.05f, 0.27f, 0.17f, 8, 0.04f, 0.14f)

        // 4 primary upper boughs reaching outward into the foliage crown
        val boughs = listOf(
            floatArrayOf(0.06f, height * 0.68f, 0.0f, 1.15f, height + 0.55f, 0.72f),
            floatArrayOf(0.04f, height * 0.72f, 0.0f, -1.10f, height + 0.48f, 0.65f),
            floatArrayOf(-0.02f, height * 0.76f, 0.02f, 0.75f, height + 0.72f, -1.05f),
            floatArrayOf(-0.02f, height * 0.74f, 0.02f, -0.82f, height + 0.62f, -0.92f),
        )
        for (b in boughs) {
            acc.addTaperedLimb(b[0], b[1], b[2], b[3], b[4], b[5], 0.14f, 0.06f, 6, 0.10f, 0.24f)
        }
        return acc.build()
    }

    fun buildOrganicOakCanopy(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 4.15f, 0f, 1.95f, 1.35f, 1.85f, 5, 9, 0.35f, 0.75f)
        acc.addEllipsoid(1.20f, 3.85f, 0.75f, 1.35f, 1.05f, 1.30f, 5, 8, 0.40f, 0.85f)
        acc.addEllipsoid(-1.18f, 3.92f, 0.68f, 1.32f, 1.02f, 1.25f, 5, 8, 0.40f, 0.85f)
        acc.addEllipsoid(0.75f, 4.10f, -1.12f, 1.38f, 1.08f, 1.28f, 5, 8, 0.45f, 0.90f)
        acc.addEllipsoid(-0.85f, 4.02f, -0.98f, 1.30f, 1.04f, 1.26f, 5, 8, 0.45f, 0.90f)
        acc.addEllipsoid(0.15f, 5.25f, 0.12f, 1.45f, 1.05f, 1.40f, 5, 8, 0.70f, 1.0f)
        return acc.build()
    }

    fun buildOrganicPineCanopy(): MeshData {
        val acc = MeshGeometryAccumulator()
        // 5 overlapping irregular conifer bough tiers + spire peak
        val tiers = listOf(
            Triple(2.15f, 2.25f, 1.45f),
            Triple(3.25f, 1.92f, 1.35f),
            Triple(4.30f, 1.56f, 1.25f),
            Triple(5.30f, 1.18f, 1.15f),
            Triple(6.18f, 0.78f, 1.05f),
        )
        tiers.forEachIndexed { idx, (baseY, rad, h) ->
            val windB = 0.18f + idx * 0.14f
            val windT = (windB + 0.22f).coerceAtMost(1.0f)
            acc.addCylinderOrCone(0f, baseY, 0f, rad, rad * 0.22f, h, 9, windB, windT)
            for (k in 0 until 4) {
                val a = (k * Math.PI * 0.5 + idx * 0.55).toFloat()
                acc.addEllipsoid(
                    cos(a) * rad * 0.56f, baseY + h * 0.22f, sin(a) * rad * 0.56f,
                    rad * 0.42f, h * 0.30f, rad * 0.42f,
                    4, 6, windB, windT,
                )
            }
        }
        acc.addCylinderOrCone(0f, 6.95f, 0f, 0.48f, 0.03f, 0.95f, 7, 0.85f, 1.0f)
        return acc.build()
    }

    fun buildOrganicMapleCanopy(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 4.45f, 0f, 2.25f, 1.42f, 2.15f, 5, 9, 0.32f, 0.72f)
        for (i in 0 until 5) {
            val a = (i * Math.PI * 2.0 / 5.0).toFloat()
            acc.addEllipsoid(
                cos(a) * 1.42f, 4.05f + (i % 2) * 0.35f, sin(a) * 1.38f,
                1.48f, 1.05f, 1.42f,
                5, 8, 0.45f, 0.88f,
            )
        }
        acc.addEllipsoid(-0.2f, 5.55f, 0.1f, 1.55f, 1.02f, 1.52f, 5, 8, 0.72f, 1.0f)
        return acc.build()
    }

    fun buildFruitTreeSapling(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addTaperedLimb(0f, 0f, 0f, 0.03f, 0.95f, -0.02f, 0.11f, 0.06f, 7)
        acc.addTaperedLimb(0.02f, 0.62f, 0f, 0.28f, 1.05f, 0.14f, 0.05f, 0.025f, 5)
        acc.addEllipsoid(0f, 1.15f, 0f, 0.46f, 0.36f, 0.44f, 4, 7, 0.25f, 0.65f)
        acc.addEllipsoid(0.24f, 1.05f, 0.14f, 0.30f, 0.25f, 0.28f, 4, 6, 0.30f, 0.70f)
        return acc.build()
    }

    fun buildFruitTreeMature(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Flared trunk + branching limbs + lush 5-lobe orchard crown
        for (i in 0 until 4) {
            val a = (i * Math.PI * 0.5 + 0.4).toFloat()
            acc.addTaperedLimb(cos(a) * 0.45f, 0f, sin(a) * 0.45f, cos(a) * 0.14f, 0.42f, sin(a) * 0.14f, 0.11f, 0.16f, 5)
        }
        acc.addTaperedLimb(0f, 0f, 0f, 0.04f, 2.25f, 0f, 0.28f, 0.18f, 8)
        acc.addEllipsoid(0f, 2.95f, 0f, 1.52f, 1.02f, 1.48f, 5, 8, 0.25f, 0.65f)
        acc.addEllipsoid(0.92f, 2.75f, 0.55f, 0.98f, 0.78f, 0.95f, 4, 7, 0.35f, 0.75f)
        acc.addEllipsoid(-0.92f, 2.82f, 0.48f, 0.96f, 0.76f, 0.94f, 4, 7, 0.35f, 0.75f)
        acc.addEllipsoid(0.35f, 2.80f, -0.95f, 1.02f, 0.80f, 0.96f, 4, 7, 0.35f, 0.75f)
        acc.addEllipsoid(0f, 3.85f, 0f, 1.08f, 0.75f, 1.05f, 4, 7, 0.50f, 0.85f)
        return acc.build()
    }

    // --- Detailed Shops & Storefronts ---

    fun buildTownShopDetailed(w: Float = 9.0f, d: Float = 6.0f, h: Float = 4.6f): MeshData {
        val acc = MeshGeometryAccumulator()
        // Stone foundation + timber framed walls
        acc.addBox(0f, 0.26f, 0f, w, 0.52f, d)
        acc.addBox(0f, h * 0.5f + 0.20f, 0f, w - 0.25f, h - 0.85f, d - 0.25f)
        // Corner structural timber posts
        for (sx in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                acc.addBox(sx * (w * 0.5f - 0.18f), h * 0.5f + 0.2f, sz * (d * 0.5f - 0.18f), 0.28f, h - 0.6f, 0.28f)
            }
        }
        // Pitched gable roof slabs + ridge beam
        val hw = w * 0.54f; val hd = d * 0.56f; val eave = h - 0.15f; val peak = h + 1.45f
        acc.addQuad(-hw, eave, hd, hw, eave, hd, hw, peak, 0f, -hw, peak, 0f, 0f, 0.72f, 0.69f)
        acc.addQuad(hw, eave, -hd, -hw, eave, -hd, -hw, peak, 0f, hw, peak, 0f, 0f, 0.72f, -0.69f)
        acc.addBox(0f, peak + 0.06f, 0f, w + 0.6f, 0.22f, 0.28f)
        // Storefront front awning & support posts (-Z facing town square and +Z dual-view)
        acc.addBox(0f, 2.55f, -d * 0.5f - 0.62f, w * 0.78f, 0.16f, 1.35f)
        acc.addBox(-w * 0.34f, 1.32f, -d * 0.5f - 1.15f, 0.16f, 2.45f, 0.16f)
        acc.addBox(w * 0.34f, 1.32f, -d * 0.5f - 1.15f, 0.16f, 2.45f, 0.16f)
        // Hanging storefront sign + display crates & barrel outside
        acc.addBox(0f, 3.08f, -d * 0.5f - 0.75f, 2.2f, 0.55f, 0.12f)
        acc.addBox(-w * 0.28f, 0.42f, -d * 0.5f - 0.55f, 0.85f, 0.78f, 0.72f)
        acc.addCylinderOrCone(w * 0.26f, 0.05f, -d * 0.5f - 0.55f, 0.36f, 0.34f, 0.86f, 8)
        // Stone chimney
        acc.addBox(w * 0.32f, h + 0.9f, d * 0.22f, 0.78f, 2.1f, 0.78f)
        return acc.build()
    }

    fun buildTownShopWindows(w: Float = 9.0f, d: Float = 6.0f): MeshData {
        val acc = MeshGeometryAccumulator()
        // Front (-Z) and back (+Z) glowing warm storefront windows + doorway glass
        for (side in listOf(-1f, 1f)) {
            val zPos = side * (d * 0.5f - 0.08f)
            acc.addBox(0f, 1.35f, zPos, 1.25f, 2.15f, 0.12f)
            acc.addBox(-w * 0.26f, 1.65f, zPos, 1.35f, 1.05f, 0.12f)
            acc.addBox(w * 0.26f, 1.65f, zPos, 1.35f, 1.05f, 0.12f)
        }
        return acc.build()
    }

    fun buildCarpentryShopDetailed(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.26f, 0f, 8.2f, 0.52f, 5.5f)
        acc.addBox(0f, 2.1f, 0f, 7.9f, 3.2f, 5.2f)
        acc.addBox(0f, 4.05f, 0f, 8.6f, 0.72f, 5.8f)
        acc.addBox(0f, 4.70f, 0f, 5.8f, 0.58f, 5.4f)
        // Front porch canopy + stacked lumber rack + sawhorse workbench
        acc.addBox(0f, 2.55f, -3.15f, 5.8f, 0.18f, 1.35f)
        acc.addBox(-2.6f, 1.32f, -3.65f, 0.16f, 2.45f, 0.16f)
        acc.addBox(2.6f, 1.32f, -3.65f, 0.16f, 2.45f, 0.16f)
        // Stacked cut timber logs outside workshop
        for (i in 0 until 3) {
            acc.addTaperedLimb(-3.2f, 0.35f + i * 0.22f, -3.2f, -1.6f, 0.35f + i * 0.22f, -3.2f, 0.13f, 0.13f, 7)
        }
        acc.addBox(2.3f, 0.78f, -3.1f, 1.55f, 0.16f, 0.75f) // Workbench top
        acc.addBox(0f, 3.08f, -3.2f, 2.3f, 0.52f, 0.12f) // Carpentry Sign
        return acc.build()
    }

    fun buildTailorShopDetailed(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.26f, 0f, 6.8f, 0.52f, 5.2f)
        acc.addBox(0f, 2.0f, 0f, 6.5f, 3.0f, 4.9f)
        acc.addBox(0f, 3.85f, 0f, 7.2f, 0.68f, 5.5f)
        acc.addBox(0f, 4.45f, 0f, 4.8f, 0.52f, 5.1f)
        // East-facing striped boutique awning & fabric spool display
        acc.addBox(3.75f, 2.45f, 0f, 1.45f, 0.18f, 3.8f)
        acc.addBox(4.32f, 1.25f, -1.6f, 0.14f, 2.35f, 0.14f)
        acc.addBox(4.32f, 1.25f, 1.6f, 0.14f, 2.35f, 0.14f)
        acc.addCylinderOrCone(3.7f, 0.05f, -1.0f, 0.26f, 0.26f, 1.05f, 8) // Fabric bolt
        acc.addCylinderOrCone(3.7f, 0.05f, 1.0f, 0.24f, 0.24f, 0.92f, 8)
        acc.addBox(3.85f, 2.95f, 0f, 0.12f, 0.50f, 2.0f) // Boutique sign
        return acc.build()
    }

    fun buildMarketStallDetailed(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Counter + front display shelf
        acc.addBox(0f, 0.52f, 0f, 4.4f, 1.04f, 2.4f)
        acc.addBox(0f, 0.38f, 1.48f, 3.8f, 0.72f, 0.65f)
        // Timber frame posts
        for (px in listOf(-2.0f, 2.0f)) {
            for (pz in listOf(-1.05f, 1.05f)) {
                acc.addBox(px, 1.68f, pz, 0.18f, 2.55f, 0.18f)
            }
        }
        // Sloped canopy roof + hanging sign + stacked produce crates
        acc.addBox(0f, 3.05f, 0.15f, 4.9f, 0.22f, 3.4f)
        acc.addBox(0f, 2.68f, 1.65f, 2.2f, 0.45f, 0.12f)
        acc.addBox(-1.2f, 1.22f, 0.35f, 0.78f, 0.42f, 0.68f)
        acc.addCylinderOrCone(1.35f, 0.05f, 1.55f, 0.34f, 0.32f, 0.76f, 8)
        return acc.build()
    }

    fun buildAnvilForgeDetailed(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Stone hearth + chimney hood + oak anvil stump + horned anvil
        acc.addBox(0f, 0.60f, -0.75f, 2.1f, 1.20f, 1.45f)
        acc.addBox(0f, 1.85f, -0.85f, 0.85f, 1.65f, 0.85f)
        acc.addCylinderOrCone(0.20f, 0f, 0.65f, 0.34f, 0.32f, 0.44f, 8) // Anvil oak block
        acc.addBox(0.20f, 0.62f, 0.65f, 0.82f, 0.34f, 0.38f) // Anvil body
        acc.addTaperedLimb(-0.22f, 0.68f, 0.65f, -0.58f, 0.70f, 0.65f, 0.14f, 0.03f, 6) // Anvil horn
        return acc.build()
    }

    fun buildForgeCoalsMesh(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.92f, -0.25f, 1.05f, 0.26f, 0.58f)
        return acc.build()
    }
}
