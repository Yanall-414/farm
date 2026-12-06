package com.example.engine

/**
 * Procedural 3D meshes for Chests, Mailbox, Restored Glass Greenhouse,
 * Maya's Carpentry, Lynda's Tailor Shop, Festival Totem, Grass Tufts, and Zone Water Planes.
 */
object EnvironmentDetailMeshes {

    fun buildWoodenChest(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.32f, 0f, 0.92f, 0.64f, 0.66f) // Chest box
        acc.addBox(0f, 0.70f, 0f, 0.98f, 0.16f, 0.72f) // Rounded lid cap
        acc.addBox(0f, 0.62f, 0.35f, 0.16f, 0.18f, 0.06f) // Brass latch
        return acc.build()
    }

    fun buildMailbox(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.58f, 0f, 0.14f, 1.16f, 0.14f)
        acc.addBox(0f, 1.22f, 0f, 0.42f, 0.36f, 0.58f)
        acc.addBox(0.24f, 1.34f, 0.10f, 0.05f, 0.24f, 0.08f) // Red mail flag
        return acc.build()
    }

    fun buildGreenhouseFrame(): MeshData {
        // 6.6m W x 5.4m D glasshouse around Homestead greenhouse plots (open doorway +Z)
        val acc = MeshGeometryAccumulator()
        val hw = 3.3f; val hd = 2.7f; val wallH = 2.75f
        // Stone dwarf base perimeter (with front doorway gap x in -1.1..1.1)
        acc.addBox(-hw, 0.35f, 0f, 0.28f, 0.70f, hd * 2f) // West
        acc.addBox(hw, 0.35f, 0f, 0.28f, 0.70f, hd * 2f)  // East
        acc.addBox(0f, 0.35f, -hd, hw * 2f, 0.70f, 0.28f) // North
        acc.addBox(-2.25f, 0.35f, hd, 2.2f, 0.70f, 0.28f) // Front-W
        acc.addBox(2.25f, 0.35f, hd, 2.2f, 0.70f, 0.28f)  // Front-E
        // Corner pillars
        for (px in listOf(-hw, hw)) {
            for (pz in listOf(-hd, hd)) {
                acc.addBox(px, wallH * 0.5f, pz, 0.26f, wallH, 0.26f)
            }
        }
        // Doorframe posts & top beam
        acc.addBox(-1.12f, wallH * 0.5f, hd, 0.20f, wallH, 0.22f)
        acc.addBox(1.12f, wallH * 0.5f, hd, 0.20f, wallH, 0.22f)
        acc.addBox(0f, wallH, hd, hw * 2f + 0.3f, 0.22f, 0.30f)
        acc.addBox(0f, wallH, -hd, hw * 2f + 0.3f, 0.22f, 0.30f)
        // Gable roof rafters
        acc.addBox(-1.7f, 3.35f, 0f, 3.6f, 0.14f, hd * 2.08f)
        acc.addBox(1.7f, 3.35f, 0f, 3.6f, 0.14f, hd * 2.08f)
        acc.addBox(0f, 3.65f, 0f, 0.28f, 0.24f, hd * 2.15f)
        return acc.build()
    }

    fun buildGreenhouseGlass(): MeshData {
        val acc = MeshGeometryAccumulator()
        val hw = 3.26f; val hd = 2.66f
        acc.addQuad(-hw, 0.7f, hd, -hw, 2.68f, hd, -hw, 2.68f, -hd, -hw, 0.7f, -hd, -1f, 0f, 0f)
        acc.addQuad(hw, 0.7f, -hd, hw, 2.68f, -hd, hw, 2.68f, hd, hw, 0.7f, hd, 1f, 0f, 0f)
        acc.addQuad(-hw, 0.7f, -hd, -hw, 2.68f, -hd, hw, 2.68f, -hd, hw, 0.7f, -hd, 0f, 0f, -1f)
        return acc.build()
    }

    fun buildCarpentryShop(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.25f, 0f, 8.2f, 0.5f, 5.5f)
        acc.addBox(0f, 2.1f, 0f, 7.9f, 3.2f, 5.2f)
        acc.addBox(0f, 4.1f, 0f, 8.6f, 0.75f, 5.8f)
        // Stacked timber porch overhang
        acc.addBox(-2.8f, 0.7f, 3.0f, 1.6f, 0.6f, 0.9f)
        acc.addBox(0f, 1.3f, 2.64f, 1.3f, 2.2f, 0.10f)
        return acc.build()
    }

    fun buildTailorShop(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.25f, 0f, 6.8f, 0.5f, 5.2f)
        acc.addBox(0f, 2.0f, 0f, 6.5f, 3.0f, 4.9f)
        acc.addBox(0f, 3.85f, 0f, 7.2f, 0.7f, 5.5f)
        // East-facing striped awning & display window
        acc.addBox(3.55f, 2.35f, 0f, 1.1f, 0.22f, 3.2f)
        acc.addBox(3.28f, 1.3f, 0f, 0.10f, 2.2f, 1.3f)
        return acc.build()
    }

    fun buildFestivalTotem(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addBox(0f, 0.2f, 0f, 1.1f, 0.4f, 1.1f)
        acc.addCylinderOrCone(0f, 0.4f, 0f, 0.22f, 0.18f, 2.8f, 8)
        acc.addBox(0f, 2.5f, 0f, 1.6f, 0.65f, 0.14f)
        acc.addCylinderOrCone(0f, 3.2f, 0f, 0.35f, 0.04f, 0.65f, 6)
        return acc.build()
    }

    fun buildSubdividedWaterPlane(width: Float, depth: Float, cols: Int = 14, rows: Int = 14): MeshData {
        val acc = MeshGeometryAccumulator()
        val hw = width * 0.5f
        val hd = depth * 0.5f
        val dx = width / cols
        val dz = depth / rows
        val stride = cols + 1
        for (iz in 0..rows) {
            val z = -hd + iz * dz
            for (ix in 0..cols) {
                val x = -hw + ix * dx
                acc.pushVertex(x, 0f, z, 0f, 1f, 0f, ix.toFloat() / cols, iz.toFloat() / rows, 1f)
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
}
