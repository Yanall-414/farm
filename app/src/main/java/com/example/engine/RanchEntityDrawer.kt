package com.example.engine

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.domain.AnimalSpecies
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.WildlifeKind
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import kotlin.math.abs
import kotlin.math.sin

internal object RanchEntityDrawer {

    fun renderShadows(
        snap: GameStateSnapshot,
        shadowDraw: (String, Float, Float, Float, Float, Float) -> Unit,
    ) {
        val zone = snap.activeZone
        for (node in snap.nodesForActiveZone()) {
            if (!node.isActive) continue
            val ny = HomesteadWorld.terrainHeightAt(node.x, node.z, zone)
            when (node.kind) {
                NodeKind.COOP_BUILDING -> shadowDraw("coop_building", node.x, ny, node.z, 1f, 0f)
                NodeKind.BARN_BUILDING -> shadowDraw("barn_building", node.x, ny, node.z, 1f, 0f)
                NodeKind.SILO_BUILDING -> shadowDraw("silo_building", node.x, ny, node.z, 1f, 0f)
                NodeKind.SCARECROW -> shadowDraw("scarecrow", node.x, ny, node.z, 1f, 0f)
                NodeKind.KEG, NodeKind.OIL_MAKER -> shadowDraw("machine_keg", node.x, ny, node.z, 1f, 0f)
                NodeKind.PRESERVES_JAR, NodeKind.RAIN_COLLECTOR -> shadowDraw("machine_jar", node.x, ny, node.z, 1f, 0f)
                NodeKind.CHEESE_PRESS, NodeKind.MAYO_MACHINE, NodeKind.LOOM, NodeKind.CHARCOAL_KILN -> shadowDraw("machine_press", node.x, ny, node.z, 1f, 0f)
                NodeKind.CRYSTALARIUM -> shadowDraw("machine_crystalarium", node.x, ny, node.z, 1f, 0f)
                else -> Unit
            }
        }
        if (zone == ZoneId.HOMESTEAD) {
            for (a in snap.animals) {
                val ay = HomesteadWorld.terrainHeightAt(a.x, a.z, zone)
                shadowDraw(meshForAnimal(a.species), a.x, ay, a.z, a.species.scale, a.yawDeg)
            }
        }
        if (zone == ZoneId.MISTY_WOODS || zone == ZoneId.NORTHERN_PEAKS) {
            for (w in snap.wildlife) {
                if (!w.isAlive) continue
                val wy = HomesteadWorld.terrainHeightAt(w.x, w.z, zone)
                shadowDraw(meshForWildlife(w.kind), w.x, wy, w.z, w.kind.scale, w.yawDeg)
            }
        }
    }

    fun renderRanchNodes(
        snap: GameStateSnapshot,
        frustum: FrustumCuller,
        elapsedSec: Float,
        drawMesh: (String, Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    ) {
        val zone = snap.activeZone
        for (node in snap.nodesForActiveZone()) {
            if (!node.isActive) continue
            val ny = HomesteadWorld.terrainHeightAt(node.x, node.z, zone)
            val cullR = when (node.kind) {
                NodeKind.BARN_BUILDING -> 6.8f
                NodeKind.COOP_BUILDING, NodeKind.SILO_BUILDING -> 4.4f
                else -> 1.8f
            }
            if (!frustum.isSphereVisible(node.x, ny + cullR * 0.4f, node.z, cullR)) continue

            val mJob = snap.machineJobs.firstOrNull { it.nodeId == node.id }
            val mReady = mJob?.isReady(snap.time.totalGameMinutes) == true
            val readyGlow = if (mReady) 0.72f + 0.25f * sin(elapsedSec * 5f) else if (mJob != null) 0.25f else 0f

            when (node.kind) {
                NodeKind.COOP_BUILDING -> drawMesh("coop_building", 2, 0.88f, 0.68f, 0.42f, 1f, 0.72f, 0f, 0.04f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.BARN_BUILDING -> drawMesh("barn_building", 2, 0.78f, 0.22f, 0.20f, 1f, 0.70f, 0f, 0.04f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.SILO_BUILDING -> drawMesh("silo_building", 3, 0.46f, 0.50f, 0.56f, 1f, 0.45f, 0.55f, 0f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.RANCH_SIGN -> drawMesh("ranch_sign", 2, 0.76f, 0.54f, 0.30f, 1f, 0.68f, 0f, 0.14f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.FISHING_SPOT -> drawMesh("fishing_spot", 2, 0.52f, 0.78f, 0.92f, 1f, 0.55f, 0.1f, 0.22f + 0.12f * sin(elapsedSec * 2.8f), 1f, node.x, ny, node.z, 1f, 0f, 0f)
                NodeKind.SPRINKLER_BASIC -> drawMesh("sprinkler", 3, 0.64f, 0.72f, 0.78f, 1f, 0.28f, 0.85f, 0f, 1f, node.x, ny, node.z, 1f, elapsedSec * 15f, 0f)
                NodeKind.SPRINKLER_QUALITY -> drawMesh("sprinkler", 3, 0.95f, 0.78f, 0.28f, 1f, 0.24f, 0.90f, 0.12f, 1f, node.x, ny, node.z, 1.1f, elapsedSec * 25f, 0f)
                NodeKind.SPRINKLER_IRIDIUM -> drawMesh("sprinkler", 3, 0.76f, 0.44f, 0.98f, 1f, 0.20f, 0.92f, 0.30f, 1f, node.x, ny, node.z, 1.2f, elapsedSec * 36f, 0f)
                NodeKind.SCARECROW -> drawMesh("scarecrow", 2, 0.88f, 0.56f, 0.24f, 1f, 0.75f, 0f, 0.05f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.SNARE_TRAP -> {
                    val col = if (node.batteryReady) Triple(0.95f, 0.74f, 0.25f) else Triple(0.56f, 0.46f, 0.34f)
                    drawMesh("snare_trap", 2, col.first, col.second, col.third, 1f, 0.65f, 0.15f, if (node.batteryReady) 0.55f else 0f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                }
                NodeKind.CHARCOAL_KILN -> drawMesh("machine_press", 3, 0.42f, 0.44f, 0.48f, 1f, 0.65f, 0.2f, readyGlow + 0.15f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.RAIN_COLLECTOR -> drawMesh("machine_jar", 2, 0.36f, 0.72f, 0.88f, 1f, 0.35f, 0.15f, readyGlow, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.KEG -> drawMesh("machine_keg", 2, 0.72f, 0.46f, 0.22f, 1f, 0.60f, 0.10f, readyGlow, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.PRESERVES_JAR -> drawMesh("machine_jar", 2, 0.84f, 0.52f, 0.26f, 1f, 0.58f, 0.05f, readyGlow, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.CHEESE_PRESS -> drawMesh("machine_press", 2, 0.94f, 0.82f, 0.34f, 1f, 0.48f, 0.2f, readyGlow, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.MAYO_MACHINE -> drawMesh("machine_press", 3, 0.92f, 0.90f, 0.82f, 1f, 0.35f, 0.45f, readyGlow, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.LOOM -> drawMesh("machine_press", 2, 0.78f, 0.62f, 0.86f, 1f, 0.62f, 0.1f, readyGlow, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.OIL_MAKER -> drawMesh("machine_keg", 3, 0.60f, 0.78f, 0.36f, 1f, 0.30f, 0.6f, readyGlow, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.CRYSTALARIUM -> drawMesh("machine_crystalarium", 3, 0.52f, 0.86f, 0.98f, 1f, 0.22f, 0.75f, 0.45f + 0.35f * sin(elapsedSec * 4f), 1f, node.x, ny, node.z, 1f, 0f, 0f)
                else -> Unit
            }
        }
    }

    fun renderAnimalsAndWildlife(
        snap: GameStateSnapshot,
        frustum: FrustumCuller,
        meshes: MeshRegistry,
        textures: ProceduralTextures,
        elapsedSec: Float,
        uModel: Int, uBaseColor: Int, uMat: Int, uReceiveSnow: Int, uUseNormal: Int,
        modelM: FloatArray,
    ) {
        GLES30.glUniform1f(uReceiveSnow, 0f)
        GLES30.glUniform1f(uUseNormal, 0f)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[2])

        if (snap.activeZone == ZoneId.HOMESTEAD) {
            for (a in snap.animals) {
                val ay = HomesteadWorld.terrainHeightAt(a.x, a.z, ZoneId.HOMESTEAD)
                if (!frustum.isSphereVisible(a.x, ay + 0.7f, a.z, 1.8f)) continue
                val hex = a.species.accentHex
                val r = ((hex shr 16) and 0xFF) / 255f
                val g = ((hex shr 8) and 0xFF) / 255f
                val b = (hex and 0xFF) / 255f
                val hop = abs(sin(elapsedSec * 3.2f + a.x)) * 0.08f
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, a.x, ay + hop, a.z)
                Matrix.rotateM(modelM, 0, a.yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelM, 0, a.species.scale, a.species.scale, a.species.scale)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, r, g, b, 1f)
                GLES30.glUniform4f(uMat, 0.65f, 0f, if (a.productReady) 0.42f else 0.05f, 0f)
                meshes.getOrBuild(meshForAnimal(a.species)).draw()
            }
        }

        if (snap.activeZone == ZoneId.MISTY_WOODS || snap.activeZone == ZoneId.NORTHERN_PEAKS) {
            for (w in snap.wildlife) {
                if (!w.isAlive) continue
                val wy = HomesteadWorld.terrainHeightAt(w.x, w.z, snap.activeZone)
                if (!frustum.isSphereVisible(w.x, wy + 0.8f, w.z, 2.1f)) continue
                val hit = w.hitFlashSec > 0f
                val hex = w.kind.accentHex
                val r = if (hit) 1f else ((hex shr 16) and 0xFF) / 255f
                val g = if (hit) 0.24f else ((hex shr 8) and 0xFF) / 255f
                val b = if (hit) 0.24f else (hex and 0xFF) / 255f
                val stride = abs(sin(elapsedSec * 4.5f + w.z)) * 0.06f
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, w.x, wy + stride, w.z)
                Matrix.rotateM(modelM, 0, w.yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelM, 0, w.kind.scale, w.kind.scale, w.kind.scale)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, r, g, b, 1f)
                GLES30.glUniform4f(uMat, 0.65f, 0.05f, if (hit) 0.9f else 0.06f, 0f)
                meshes.getOrBuild(meshForWildlife(w.kind)).draw()
            }
        }
    }

    private fun meshForAnimal(s: AnimalSpecies): String = when (s) {
        AnimalSpecies.COW -> "animal_cow"
        AnimalSpecies.GOAT -> "animal_goat"
        AnimalSpecies.SHEEP -> "animal_sheep"
        AnimalSpecies.PIG -> "animal_pig"
        AnimalSpecies.CHICKEN -> "animal_chicken"
        AnimalSpecies.DUCK -> "animal_duck"
        AnimalSpecies.RABBIT -> "animal_rabbit"
    }

    private fun meshForWildlife(k: WildlifeKind): String = when (k) {
        WildlifeKind.DEER -> "wild_deer"
        WildlifeKind.WILD_RABBIT -> "animal_rabbit"
        WildlifeKind.WOLF -> "wild_wolf"
    }
}
