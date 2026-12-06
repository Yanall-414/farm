package com.example.engine

/**
 * Distinct, sculpted organic procedural 3D meshes for individual livestock species.
 */
object SculptedEntityMeshes {

    fun buildCow(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 0.72f, 0f, 0.34f, 0.30f, 0.60f, 5, 9) // Barrel body
        acc.addEllipsoid(0f, 0.88f, 0.64f, 0.20f, 0.19f, 0.24f, 4, 8) // Head
        acc.addEllipsoid(0f, 0.80f, 0.86f, 0.16f, 0.10f, 0.10f, 4, 7) // Muzzle
        acc.addTaperedLimb(-0.14f, 1.00f, 0.62f, -0.28f, 1.12f, 0.66f, 0.04f, 0.015f, 6) // Horns
        acc.addTaperedLimb(0.14f, 1.00f, 0.62f, 0.28f, 1.12f, 0.66f, 0.04f, 0.015f, 6)
        acc.addEllipsoid(0f, 0.42f, -0.22f, 0.14f, 0.09f, 0.14f, 3, 6) // Udder
        for (lx in listOf(-0.20f, 0.20f)) {
            for (lz in listOf(0.40f, -0.40f)) {
                acc.addTaperedLimb(lx, 0.50f, lz, lx, 0.02f, lz, 0.065f, 0.052f, 6)
            }
        }
        return acc.build()
    }

    fun buildGoat(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 0.58f, 0f, 0.24f, 0.22f, 0.46f, 5, 8)
        acc.addEllipsoid(0f, 0.84f, 0.46f, 0.13f, 0.15f, 0.18f, 4, 7)
        acc.addTaperedLimb(0f, 0.72f, 0.56f, 0f, 0.56f, 0.60f, 0.04f, 0.012f, 5) // Chin beard
        acc.addTaperedLimb(-0.08f, 0.96f, 0.42f, -0.14f, 1.16f, 0.24f, 0.032f, 0.012f, 6) // Swept horns
        acc.addTaperedLimb(0.08f, 0.96f, 0.42f, 0.14f, 1.16f, 0.24f, 0.032f, 0.012f, 6)
        for (lx in listOf(-0.14f, 0.14f)) {
            for (lz in listOf(0.28f, -0.28f)) {
                acc.addTaperedLimb(lx, 0.42f, lz, lx, 0.02f, lz, 0.048f, 0.038f, 6)
            }
        }
        return acc.build()
    }

    fun buildSheep(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 0.56f, 0f, 0.36f, 0.30f, 0.48f, 5, 9) // Wool cloud
        acc.addEllipsoid(0f, 0.62f, 0.14f, 0.32f, 0.26f, 0.32f, 4, 8)
        acc.addEllipsoid(0f, 0.72f, 0.52f, 0.14f, 0.13f, 0.16f, 4, 7) // Head
        acc.addEllipsoid(-0.18f, 0.72f, 0.46f, 0.09f, 0.04f, 0.06f, 3, 6) // Ears
        acc.addEllipsoid(0.18f, 0.72f, 0.46f, 0.09f, 0.04f, 0.06f, 3, 6)
        for (lx in listOf(-0.18f, 0.18f)) {
            for (lz in listOf(0.26f, -0.26f)) {
                acc.addTaperedLimb(lx, 0.34f, lz, lx, 0.02f, lz, 0.052f, 0.042f, 6)
            }
        }
        return acc.build()
    }

    fun buildPig(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 0.48f, 0f, 0.30f, 0.25f, 0.48f, 5, 8)
        acc.addEllipsoid(0f, 0.54f, 0.48f, 0.19f, 0.17f, 0.17f, 4, 8)
        acc.addCylinderOrCone(0f, 0.46f, 0.66f, 0.10f, 0.10f, 0.10f, 8) // Snout
        acc.addBox(-0.15f, 0.72f, 0.46f, 0.09f, 0.10f, 0.07f)
        acc.addBox(0.15f, 0.72f, 0.46f, 0.09f, 0.10f, 0.07f)
        for (lx in listOf(-0.18f, 0.18f)) {
            for (lz in listOf(0.28f, -0.28f)) {
                acc.addTaperedLimb(lx, 0.30f, lz, lx, 0.02f, lz, 0.055f, 0.044f, 6)
            }
        }
        return acc.build()
    }

    fun buildChicken(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 0.33f, 0f, 0.20f, 0.18f, 0.25f, 4, 8)
        acc.addEllipsoid(0f, 0.54f, 0.18f, 0.11f, 0.11f, 0.11f, 4, 7)
        acc.addBox(0f, 0.68f, 0.18f, 0.05f, 0.09f, 0.12f) // Comb
        acc.addTaperedLimb(0f, 0.54f, 0.28f, 0f, 0.52f, 0.38f, 0.04f, 0.008f, 5) // Beak
        acc.addTaperedLimb(0f, 0.40f, -0.20f, 0f, 0.56f, -0.34f, 0.09f, 0.03f, 5) // Tail
        acc.addTaperedLimb(-0.09f, 0.18f, 0f, -0.09f, 0f, 0f, 0.03f, 0.024f, 5)
        acc.addTaperedLimb(0.09f, 0.18f, 0f, 0.09f, 0f, 0f, 0.03f, 0.024f, 5)
        return acc.build()
    }

    fun buildDuck(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addEllipsoid(0f, 0.30f, -0.03f, 0.19f, 0.16f, 0.29f, 4, 8)
        acc.addTaperedLimb(0f, 0.40f, 0.18f, 0f, 0.68f, 0.24f, 0.08f, 0.065f, 7) // Neck
        acc.addEllipsoid(0f, 0.72f, 0.26f, 0.10f, 0.10f, 0.11f, 4, 7)
        acc.addBox(0f, 0.69f, 0.40f, 0.12f, 0.04f, 0.16f) // Bill
        acc.addTaperedLimb(-0.09f, 0.16f, 0f, -0.09f, 0f, 0f, 0.03f, 0.024f, 5)
        acc.addTaperedLimb(0.09f, 0.16f, 0f, 0.09f, 0f, 0f, 0.03f, 0.024f, 5)
        return acc.build()
    }

    fun buildNpcVillagerBody(): MeshData = ToolAndCharacterMeshes.buildNpcVillagerBody()
    fun buildNpcVillagerHead(): MeshData = ToolAndCharacterMeshes.buildNpcVillagerHead()
}
