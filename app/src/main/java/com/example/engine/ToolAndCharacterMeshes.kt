package com.example.engine

import kotlin.math.cos
import kotlin.math.sin

/**
 * Distinct sculpted 3D held tools & weapons, plus articulated player & NPC villager character silhouettes.
 */
object ToolAndCharacterMeshes {

    // --- Distinct Held 3D Tools & Weapons (origin at right-hand grip) ---

    fun buildToolHoe(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addTaperedLimb(0f, -0.22f, -0.05f, 0f, -0.22f, 0.88f, 0.032f, 0.028f, 7) // Long handle
        acc.addBox(0f, -0.24f, 0.86f, 0.24f, 0.04f, 0.14f) // Forged tilling blade
        acc.addBox(0f, -0.32f, 0.90f, 0.22f, 0.14f, 0.04f) // Angled hoe edge
        return acc.build()
    }

    fun buildToolWateringCan(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, -0.40f, 0.32f, 0.17f, 0.15f, 0.30f, 10) // Reservoir body
        acc.addBox(0f, -0.24f, 0.12f, 0.04f, 0.22f, 0.14f) // Rear loop handle
        acc.addTaperedLimb(0f, -0.34f, 0.44f, 0f, -0.14f, 0.68f, 0.04f, 0.03f, 6) // Spout
        acc.addCylinderOrCone(0f, -0.14f, 0.70f, 0.04f, 0.08f, 0.06f, 8) // Sprinkler rose
        return acc.build()
    }

    fun buildToolAxe(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addTaperedLimb(0f, -0.22f, -0.04f, 0f, -0.22f, 0.82f, 0.034f, 0.030f, 7) // Hickory handle
        acc.addBox(0f, -0.22f, 0.75f, 0.08f, 0.12f, 0.16f) // Eye collar
        acc.addBox(0.11f, -0.22f, 0.76f, 0.18f, 0.04f, 0.24f) // Flared bit blade
        return acc.build()
    }

    fun buildToolPickaxe(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addTaperedLimb(0f, -0.22f, -0.04f, 0f, -0.22f, 0.84f, 0.034f, 0.030f, 7)
        acc.addBox(0f, -0.22f, 0.78f, 0.12f, 0.10f, 0.12f) // Socket
        acc.addTaperedLimb(0.04f, -0.22f, 0.78f, 0.34f, -0.22f, 0.68f, 0.045f, 0.012f, 6) // Right pick point
        acc.addTaperedLimb(-0.04f, -0.22f, 0.78f, -0.34f, -0.22f, 0.68f, 0.045f, 0.012f, 6) // Left chisel point
        return acc.build()
    }

    fun buildToolScythe(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addTaperedLimb(0f, -0.22f, -0.08f, 0.05f, -0.22f, 0.96f, 0.032f, 0.028f, 7)
        acc.addTaperedLimb(0.04f, -0.22f, 0.92f, -0.22f, -0.22f, 0.96f, 0.045f, 0.030f, 6)
        acc.addTaperedLimb(-0.22f, -0.22f, 0.96f, -0.44f, -0.22f, 0.74f, 0.032f, 0.008f, 5) // Crescent blade
        return acc.build()
    }

    fun buildWeaponSword(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, -0.22f, 0.08f, 0.045f, 0.035f, 0.06f, 8) // Pommel
        acc.addTaperedLimb(0f, -0.22f, 0.12f, 0f, -0.22f, 0.44f, 0.032f, 0.032f, 7) // Grip
        acc.addBox(0f, -0.22f, 0.46f, 0.34f, 0.06f, 0.07f) // Crossguard
        acc.addTaperedLimb(0f, -0.22f, 0.49f, 0f, -0.22f, 1.38f, 0.052f, 0.012f, 4) // Tapered diamond blade
        return acc.build()
    }

    fun buildWeaponBow(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addTaperedLimb(0f, -0.05f, 0.36f, 0f, 0.05f, 0.36f, 0.035f, 0.035f, 7) // Grip
        acc.addTaperedLimb(0f, 0.05f, 0.36f, 0f, 0.42f, 0.28f, 0.030f, 0.022f, 6) // Upper limb
        acc.addTaperedLimb(0f, 0.42f, 0.28f, 0f, 0.62f, 0.12f, 0.022f, 0.014f, 5) // Upper recurve tip
        acc.addTaperedLimb(0f, -0.05f, 0.36f, 0f, -0.42f, 0.28f, 0.030f, 0.022f, 6) // Lower limb
        acc.addTaperedLimb(0f, -0.42f, 0.28f, 0f, -0.62f, 0.12f, 0.022f, 0.014f, 5) // Lower recurve tip
        acc.addTaperedLimb(0f, -0.60f, 0.12f, 0f, 0.60f, 0.12f, 0.007f, 0.007f, 4) // Bowstring
        return acc.build()
    }

    fun buildFishingRod(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addTaperedLimb(0f, -0.22f, 0.06f, 0f, -0.22f, 0.38f, 0.034f, 0.030f, 7) // Cork handle
        acc.addCylinderOrCone(0.05f, -0.24f, 0.34f, 0.055f, 0.055f, 0.06f, 8) // Brass reel
        acc.addTaperedLimb(0f, -0.22f, 0.38f, 0f, -0.08f, 1.48f, 0.024f, 0.008f, 6) // Tapered rod
        return acc.build()
    }

    fun buildToolLantern(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, -0.46f, 0.26f, 0.11f, 0.12f, 0.06f, 8) // Brass base
        acc.addCylinderOrCone(0f, -0.40f, 0.26f, 0.09f, 0.09f, 0.18f, 8) // Glass globe
        acc.addCylinderOrCone(0f, -0.22f, 0.26f, 0.13f, 0.05f, 0.08f, 8) // Cap
        return acc.build()
    }

    // --- Richer Player & Villager Silhouettes ---

    fun buildPlayerTorsoHead(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Sculpted jacket/tunic + waist belt + collar
        acc.addEllipsoid(0f, 1.04f, 0f, 0.25f, 0.31f, 0.16f, 5, 9)
        acc.addCylinderOrCone(0f, 0.79f, 0f, 0.22f, 0.23f, 0.08f, 10) // Belt
        // Sculpted field backpack with bedroll on back (-Z)
        acc.addBox(0f, 1.05f, -0.20f, 0.34f, 0.40f, 0.16f)
        acc.addTaperedLimb(-0.16f, 1.28f, -0.21f, 0.16f, 1.28f, -0.21f, 0.065f, 0.065f, 7)
        // Neck + smooth oval head
        acc.addCylinderOrCone(0f, 1.32f, 0f, 0.075f, 0.070f, 0.10f, 8)
        acc.addEllipsoid(0f, 1.50f, 0f, 0.145f, 0.155f, 0.145f, 5, 10)
        // Wide-brimmed traveler hat
        acc.addCylinderOrCone(0f, 1.59f, 0f, 0.29f, 0.27f, 0.035f, 12)
        acc.addCylinderOrCone(0f, 1.62f, 0f, 0.155f, 0.125f, 0.14f, 10)
        return acc.build()
    }

    fun buildPlayerLimb(width: Float, length: Float): MeshData {
        val acc = MeshGeometryAccumulator()
        val rTop = width * 0.54f
        val rBot = width * 0.44f
        acc.addTaperedLimb(0f, 0f, 0f, 0f, -length, 0f, rTop, rBot, 8)
        acc.addEllipsoid(0f, -length + rBot * 0.6f, width * 0.08f, rBot * 1.15f, rBot * 0.9f, rBot * 1.35f, 4, 7)
        return acc.build()
    }

    fun buildNpcVillagerBody(): MeshData {
        val acc = MeshGeometryAccumulator()
        // Rounded legs + boots
        acc.addTaperedLimb(-0.11f, 0.74f, 0f, -0.11f, 0.02f, 0f, 0.085f, 0.075f, 7)
        acc.addTaperedLimb(0.11f, 0.74f, 0f, 0.11f, 0.02f, 0f, 0.085f, 0.075f, 7)
        // Sculpted tunic/coat + waist sash + articulated shoulders & arms
        acc.addEllipsoid(0f, 1.03f, 0f, 0.24f, 0.30f, 0.16f, 5, 9)
        acc.addCylinderOrCone(0f, 0.80f, 0f, 0.21f, 0.22f, 0.07f, 9)
        acc.addTaperedLimb(-0.27f, 1.24f, 0f, -0.30f, 0.74f, 0.04f, 0.07f, 0.055f, 7)
        acc.addTaperedLimb(0.27f, 1.24f, 0f, 0.30f, 0.74f, 0.04f, 0.07f, 0.055f, 7)
        return acc.build()
    }

    fun buildNpcVillagerHead(): MeshData {
        val acc = MeshGeometryAccumulator()
        acc.addCylinderOrCone(0f, 1.32f, 0f, 0.07f, 0.065f, 0.09f, 7)
        acc.addEllipsoid(0f, 1.49f, 0f, 0.142f, 0.152f, 0.142f, 5, 9)
        acc.addEllipsoid(0f, 1.56f, -0.02f, 0.152f, 0.105f, 0.152f, 4, 9) // Sculpted hair cap
        return acc.build()
    }
}
