package com.example.engine

object CropMeshBuilder {

    fun buildTrellisCrop(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Twin wooden trellis posts + 2 crossbars
        acc.addBox(-0.42f, 0.72f, 0f, 0.09f, 1.45f, 0.09f)
        acc.addBox(0.42f, 0.72f, 0f, 0.09f, 1.45f, 0.09f)
        acc.addBox(0f, 0.55f, 0f, 0.96f, 0.07f, 0.07f)
        acc.addBox(0f, 1.18f, 0f, 0.96f, 0.07f, 0.07f)
        // Lush climbing vine clusters
        acc.addBox(0f, 0.85f, 0f, 0.78f, 0.92f, 0.28f, windTop = 0.25f)
        return acc.build()
    }

    fun buildTallCrop(): MeshData {
        val acc = MeshGeometryAccumulator()
        for (ox in listOf(-0.22f, 0f, 0.22f)) {
            acc.addCylinderOrCone(ox, 0.05f, ox * 0.4f, 0.08f, 0.04f, 1.25f, 6, 0.05f, 0.85f)
        }
        acc.addBox(0f, 0.95f, 0f, 0.36f, 0.26f, 0.28f, windTop = 0.65f)
        return acc.build()
    }

    fun buildGiantCrop(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Base foliage skirt + 2.2m centerpiece giant crop
        acc.addCylinderOrCone(0f, 0.05f, 0f, 1.35f, 0.95f, 0.35f, 10, 0f, 0.2f)
        acc.addCylinderOrCone(0f, 0.25f, 0f, 1.05f, 0.85f, 1.45f, 12, 0f, 0.05f)
        acc.addCylinderOrCone(0f, 1.65f, 0f, 0.85f, 0.25f, 0.50f, 12)
        acc.addBox(0f, 2.20f, 0f, 0.18f, 0.25f, 0.18f)
        return acc.build()
    }

    fun buildFruitTreeSapling(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.12f, 0.07f, 0.95f, 7)
        acc.addCylinderOrCone(0f, 0.75f, 0f, 0.48f, 0.15f, 0.65f, 8, 0.2f, 0.6f)
        return acc.build()
    }

    fun buildFruitTreeMature(): MeshData {
        val acc = MeshGeometryAccumulator()
        // 4.0m orchard tree (trunk 0..2.2m, broad dome 2.0..4.1m)
        acc.addCylinderOrCone(0f, 0f, 0f, 0.30f, 0.20f, 2.2f, 8)
        acc.addCylinderOrCone(0f, 1.9f, 0f, 1.75f, 1.25f, 1.35f, 10, 0.2f, 0.55f)
        acc.addCylinderOrCone(0f, 3.1f, 0f, 1.25f, 0.35f, 1.05f, 10, 0.4f, 0.75f)
        return acc.build()
    }

    fun buildLightningRod(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.18f, 0f, 0.56f, 0.36f, 0.56f)
        acc.addCylinderOrCone(0f, 0.36f, 0f, 0.12f, 0.04f, 1.65f, 8)
        acc.addBox(0f, 1.98f, 0f, 0.24f, 0.24f, 0.24f)
        return acc.build()
    }

    fun buildForageFlower(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.08f, 0.04f, 0.32f, 6, 0f, 0.6f)
        acc.addCylinderOrCone(0f, 0.30f, 0f, 0.24f, 0.28f, 0.12f, 8, 0.4f, 0.8f)
        return acc.build()
    }

    fun buildForageMushroom(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 0f, 0f, 0.10f, 0.08f, 0.22f, 7)
        acc.addCylinderOrCone(0f, 0.20f, 0f, 0.28f, 0.06f, 0.18f, 8)
        return acc.build()
    }
}
