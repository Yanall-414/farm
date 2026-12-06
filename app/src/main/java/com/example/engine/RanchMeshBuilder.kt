package com.example.engine

/**
 * Procedural 3D meshes for Step 4 buildings (Coop 4.5x4.0x2.8m, Barn 8.5x6.5x5.2m, Silo),
 * Ranch Sign, Fishing Pier Spot, 7 Livestock/Wildlife silhouettes, Sprinklers, Scarecrow,
 * Snare Trap, 9 Artisan Machines, and Fishing Rod.
 */
object RanchMeshBuilder {

    fun buildCoopBuilding(): MeshData {
        val acc = MeshGeometryAccumulator()
        // 4.5m x 4.0m footprint, 2.8m height with peaked timber roof & raised coop run
        acc.addBox(0f, 1.05f, 0f, 4.5f, 1.9f, 4.0f)
        acc.addBox(0f, 2.22f, 0f, 4.8f, 0.45f, 4.3f)
        acc.addBox(0f, 2.60f, 0f, 3.2f, 0.36f, 4.2f)
        acc.addBox(0f, 0.55f, 2.25f, 1.4f, 0.95f, 0.5f)
        return acc.build()
    }

    fun buildBarnBuilding(): MeshData {
        val acc = MeshGeometryAccumulator()
        // 8.5m x 6.5m footprint, 5.2m height gambrel red barn
        acc.addBox(0f, 1.75f, 0f, 8.5f, 3.5f, 6.5f)
        acc.addBox(0f, 3.85f, 0f, 8.8f, 0.95f, 6.8f)
        acc.addBox(0f, 4.68f, 0f, 5.6f, 0.92f, 6.6f)
        acc.addBox(0f, 1.25f, 3.32f, 2.5f, 2.4f, 0.18f)
        return acc.build()
    }

    fun buildSiloBuilding(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 1.45f, 1.42f, 4.8f, 12)
        acc.addCylinderOrCone(0f, 4.8f, 0f, 1.56f, 0.25f, 1.25f, 12)
        return acc.build()
    }

    fun buildRanchSign(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(-0.42f, 0.72f, 0f, 0.14f, 1.44f, 0.14f)
        acc.addBox(0.42f, 0.72f, 0f, 0.14f, 1.44f, 0.14f)
        acc.addBox(0f, 1.18f, 0f, 1.35f, 0.62f, 0.12f)
        return acc.build()
    }

    fun buildFishingSpot(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Wooden dock planks + lantern post + bobber buoy
        acc.addBox(0f, 0.12f, 0f, 1.65f, 0.18f, 2.1f)
        acc.addBox(-0.62f, 0.68f, -0.68f, 0.14f, 1.2f, 0.14f)
        acc.addBox(0.62f, 0.68f, -0.68f, 0.14f, 1.2f, 0.14f)
        acc.addCylinderOrCone(0f, 0.18f, 0.55f, 0.26f, 0.16f, 0.28f, 8)
        return acc.build()
    }

    fun buildAnimalQuadruped(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.58f, 0f, 0.52f, 0.46f, 0.92f)
        acc.addBox(0f, 0.80f, 0.56f, 0.34f, 0.32f, 0.36f)
        acc.addBox(-0.18f, 0.20f, 0.32f, 0.11f, 0.40f, 0.11f)
        acc.addBox(0.18f, 0.20f, 0.32f, 0.11f, 0.40f, 0.11f)
        acc.addBox(-0.18f, 0.20f, -0.32f, 0.11f, 0.40f, 0.11f)
        acc.addBox(0.18f, 0.20f, -0.32f, 0.11f, 0.40f, 0.11f)
        return acc.build()
    }

    fun buildAnimalBird(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.34f, 0f, 0.40f, 0.36f, 0.48f)
        acc.addBox(0f, 0.60f, 0.22f, 0.22f, 0.22f, 0.22f)
        acc.addBox(0f, 0.58f, 0.38f, 0.09f, 0.07f, 0.14f)
        acc.addBox(-0.11f, 0.10f, 0f, 0.07f, 0.20f, 0.07f)
        acc.addBox(0.11f, 0.10f, 0f, 0.07f, 0.20f, 0.07f)
        return acc.build()
    }

    fun buildAnimalRabbit(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.28f, 0f, 0.34f, 0.30f, 0.46f)
        acc.addBox(0f, 0.46f, 0.24f, 0.22f, 0.22f, 0.22f)
        acc.addBox(-0.07f, 0.72f, 0.22f, 0.06f, 0.30f, 0.07f)
        acc.addBox(0.07f, 0.72f, 0.22f, 0.06f, 0.30f, 0.07f)
        return acc.build()
    }

    fun buildWildDeer(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.78f, 0f, 0.46f, 0.46f, 1.05f)
        acc.addBox(0f, 1.18f, 0.44f, 0.22f, 0.55f, 0.24f)
        acc.addBox(0f, 1.46f, 0.58f, 0.24f, 0.22f, 0.34f)
        // Antlers
        acc.addBox(-0.14f, 1.72f, 0.52f, 0.05f, 0.36f, 0.18f)
        acc.addBox(0.14f, 1.72f, 0.52f, 0.05f, 0.36f, 0.18f)
        acc.addBox(-0.16f, 0.28f, 0.36f, 0.10f, 0.56f, 0.10f)
        acc.addBox(0.16f, 0.28f, 0.36f, 0.10f, 0.56f, 0.10f)
        acc.addBox(-0.16f, 0.28f, -0.36f, 0.10f, 0.56f, 0.10f)
        acc.addBox(0.16f, 0.28f, -0.36f, 0.10f, 0.56f, 0.10f)
        return acc.build()
    }

    fun buildWildWolf(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.52f, 0f, 0.42f, 0.38f, 0.96f)
        acc.addBox(0f, 0.72f, 0.54f, 0.28f, 0.26f, 0.36f)
        acc.addBox(-0.10f, 0.90f, 0.46f, 0.07f, 0.14f, 0.07f)
        acc.addBox(0.10f, 0.90f, 0.46f, 0.07f, 0.14f, 0.07f)
        acc.addBox(0f, 0.58f, -0.58f, 0.12f, 0.12f, 0.34f)
        acc.addBox(-0.15f, 0.18f, 0.34f, 0.10f, 0.36f, 0.10f)
        acc.addBox(0.15f, 0.18f, 0.34f, 0.10f, 0.36f, 0.10f)
        acc.addBox(-0.15f, 0.18f, -0.34f, 0.10f, 0.36f, 0.10f)
        acc.addBox(0.15f, 0.18f, -0.34f, 0.10f, 0.36f, 0.10f)
        return acc.build()
    }

    fun buildSprinkler(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.24f, 0.18f, 0.24f, 8)
        acc.addCylinderOrCone(0f, 0.24f, 0f, 0.08f, 0.06f, 0.34f, 8)
        acc.addBox(0f, 0.56f, 0f, 0.48f, 0.08f, 0.08f)
        acc.addBox(0f, 0.56f, 0f, 0.08f, 0.08f, 0.48f)
        return acc.build()
    }

    fun buildScarecrow(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.72f, 0f, 0.12f, 1.44f, 0.12f)
        acc.addBox(0f, 1.10f, 0f, 1.10f, 0.11f, 0.11f)
        acc.addBox(0f, 0.96f, 0f, 0.42f, 0.56f, 0.26f)
        acc.addCylinderOrCone(0f, 1.32f, 0f, 0.24f, 0.24f, 0.30f, 8)
        acc.addCylinderOrCone(0f, 1.62f, 0f, 0.48f, 0.08f, 0.32f, 8)
        return acc.build()
    }

    fun buildSnareTrap(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.08f, 0f, 0.78f, 0.10f, 0.78f)
        acc.addCylinderOrCone(0f, 0.12f, 0f, 0.34f, 0.26f, 0.34f, 8)
        return acc.build()
    }

    fun buildMachineBarrel(tall: Boolean = false): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.12f, 0f, 0.74f, 0.24f, 0.74f)
        acc.addCylinderOrCone(0f, 0.24f, 0f, 0.36f, if (tall) 0.28f else 0.38f, if (tall) 1.05f else 0.78f, 10)
        acc.addCylinderOrCone(0f, if (tall) 1.29f else 1.02f, 0f, 0.26f, 0.26f, 0.14f, 10)
        return acc.build()
    }

    fun buildMachineBox(isCrystalarium: Boolean = false): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.46f, 0f, 0.78f, 0.92f, 0.72f)
        if (isCrystalarium) {
            acc.addCylinderOrCone(0f, 0.92f, 0f, 0.22f, 0.02f, 0.52f, 6)
        } else {
            acc.addBox(0f, 1.04f, 0f, 0.46f, 0.24f, 0.46f)
        }
        return acc.build()
    }

    fun buildFishingRod(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.28f, 0.18f, 0.07f, 0.07f, 0.92f)
        acc.addBox(0f, 0.26f, 0.68f, 0.04f, 0.04f, 0.72f)
        return acc.build()
    }
}
