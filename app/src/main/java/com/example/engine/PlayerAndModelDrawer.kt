package com.example.engine

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.simulation.HomesteadWorld
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the multi-part articulated player (idle breathing, walk cycle, jump tuck/vertical Y,
 * horizontal sword slash vs overhead tool chop) and dynamic flickering campfire flame tongues.
 * Extracted from WorldSceneDrawer to keep each engine file cleanly under 500 lines.
 */
internal object PlayerAndModelDrawer {

    fun renderArticulatedPlayer(
        snap: GameStateSnapshot,
        playerY: Float,
        elapsedSec: Float,
        walkCyclePhase: Float,
        toolSwingTimer: Float,
        toolSwingIsSword: Boolean,
        toolSwingDuration: Float = 0.28f,
        meshes: MeshRegistry,
        textures: ProceduralTextures,
        modelM: FloatArray,
        uModel: Int,
        uBaseColor: Int,
        uMat: Int,
        uReceiveSnow: Int,
        uUseNormal: Int,
        uUseRoughness: Int,
    ) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[2])
        GLES30.glUniform1f(uReceiveSnow, 0f)
        GLES30.glUniform1f(uUseNormal, 0f)
        GLES30.glUniform1f(uUseRoughness, 0f)

        val breathOffset = if (!snap.isMoving && snap.isGrounded) sin(elapsedSec * 2.1f) * 0.015f else 0f
        val strideSwing = sin(walkCyclePhase) * (if (snap.isMoving && snap.isGrounded) 32f else 0f)
        val jumpTuckLeg = if (!snap.isGrounded) 26f else 0f
        val jumpLiftArm = if (!snap.isGrounded) -34f else 0f

        val safeDur = toolSwingDuration.coerceAtLeast(0.15f)
        val swingPhase = if (toolSwingTimer > 0f) sin((toolSwingTimer / safeDur) * Math.PI.toFloat()) else 0f
        val pitchSwing = if (toolSwingIsSword) -swingPhase * 52f else -swingPhase * 82f
        val yawSlash = if (toolSwingIsSword && toolSwingTimer > 0f) {
            val t = 1f - (toolSwingTimer / safeDur)
            -55f + t * 125f
        } else 0f
        val rollSlash = if (toolSwingIsSword && toolSwingTimer > 0f) 48f else 0f

        val armorTint = when {
            "coat_wool" in snap.ownedTailorGearIds -> Triple(0.62f, 0.26f, 0.34f)
            snap.armorTier == 1 -> Triple(0.55f, 0.36f, 0.22f)
            snap.armorTier == 2 -> Triple(0.68f, 0.74f, 0.80f)
            snap.armorTier == 3 -> Triple(0.86f, 0.92f, 0.98f)
            else -> Triple(0.30f, 0.58f, 0.38f)
        }

        fun drawPart(
            meshId: String,
            ox: Float, oy: Float, oz: Float,
            pitchDeg: Float, yawExtra: Float, rollDeg: Float,
            r: Float, g: Float, b: Float, metal: Float = 0f,
        ) {
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, snap.playerX, playerY + snap.playerVerticalY + breathOffset, snap.playerZ)
            Matrix.rotateM(modelM, 0, snap.playerYawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelM, 0, ox, oy, oz)
            if (yawExtra != 0f) Matrix.rotateM(modelM, 0, yawExtra, 0f, 1f, 0f)
            if (pitchDeg != 0f) Matrix.rotateM(modelM, 0, pitchDeg, 1f, 0f, 0f)
            if (rollDeg != 0f) Matrix.rotateM(modelM, 0, rollDeg, 0f, 0f, 1f)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, r, g, b, 1f)
            GLES30.glUniform4f(uMat, if (metal > 0f) 0.25f else 0.70f, metal, 0f, 0f)
            meshes.getOrBuild(meshId).draw()
        }

        drawPart("player_body", 0f, 0f, 0f, 0f, 0f, 0f, armorTint.first, armorTint.second, armorTint.third, metal = if (snap.armorTier >= 2) 0.7f else 0f)
        drawPart("player_leg", -0.11f, 0.74f, 0f, strideSwing + jumpTuckLeg, 0f, 0f, 0.28f, 0.24f, 0.20f)
        drawPart("player_leg", 0.11f, 0.74f, 0f, -strideSwing - jumpTuckLeg * 0.4f, 0f, 0f, 0.28f, 0.24f, 0.20f)
        drawPart("player_arm", -0.29f, 1.28f, 0f, -strideSwing * 0.7f + jumpLiftArm, 0f, 0f, 0.88f, 0.72f, 0.56f)
        drawPart("player_arm", 0.29f, 1.28f, 0f, strideSwing * 0.7f + pitchSwing + jumpLiftArm * 0.6f, yawSlash, rollSlash * 0.4f, 0.88f, 0.72f, 0.56f)

        val selDef = snap.selectedItemDef
        if (selDef?.toolType != null) {
            val heldMesh = when (selDef.toolType) {
                ToolType.HOE -> "tool_hoe"
                ToolType.WATERING_CAN -> "tool_can"
                ToolType.AXE -> "tool_axe"
                ToolType.PICKAXE -> "tool_pickaxe"
                ToolType.SCYTHE -> "tool_scythe"
                ToolType.WEAPON -> "weapon_sword"
                ToolType.BOW -> "weapon_bow"
                ToolType.FISHING_ROD -> "fishing_rod"
                ToolType.LANTERN -> "lantern"
                else -> "player_tool"
            }
            val tierColor = when (snap.toolTiers[selDef.toolType]) {
                ToolTier.COPPER -> Triple(0.86f, 0.50f, 0.28f)
                ToolTier.IRON -> Triple(0.76f, 0.80f, 0.85f)
                ToolTier.SILVER -> Triple(0.90f, 0.94f, 1.00f)
                ToolTier.GOLD -> Triple(1.00f, 0.82f, 0.26f)
                ToolTier.IRIDIUM -> Triple(0.72f, 0.42f, 0.96f)
                else -> {
                    val acc = selDef.accentHex
                    Triple(((acc shr 16) and 0xFF) / 255f, ((acc shr 8) and 0xFF) / 255f, (acc and 0xFF) / 255f)
                }
            }
            drawPart(
                heldMesh, 0.29f, 1.28f, 0f,
                strideSwing * 0.7f + pitchSwing + jumpLiftArm * 0.6f, yawSlash, rollSlash,
                tierColor.first, tierColor.second, tierColor.third,
                metal = if (selDef.toolType == ToolType.LANTERN) 0.4f else 0.88f,
            )
        }
    }

    fun renderCampfireFlames(
        snap: GameStateSnapshot,
        frustum: FrustumCuller,
        elapsedSec: Float,
        meshes: MeshRegistry,
        modelM: FloatArray,
        uModel: Int,
        uBaseColor: Int,
        uMat: Int,
        uReceiveSnow: Int,
        uUseNormal: Int,
        uUseRoughness: Int,
    ) {
        val zone = snap.activeZone
        val fires = snap.nodesForActiveZone().filter { it.isActive && it.kind == NodeKind.CAMPFIRE }
        if (fires.isEmpty()) return

        GLES30.glUniform1f(uReceiveSnow, 0f)
        GLES30.glUniform1f(uUseNormal, 0f)
        GLES30.glUniform1f(uUseRoughness, 0f)
        val flameMesh = meshes.getOrBuild("unit_cube")

        for (fire in fires) {
            val fy = HomesteadWorld.terrainHeightAt(fire.x, fire.z, zone)
            if (!frustum.isSphereVisible(fire.x, fy + 0.5f, fire.z, 1.8f)) continue
            for (i in 0 until 3) {
                val ph = elapsedSec * (6.5f + i * 2.1f) + fire.x + i * 1.9f
                val ox = cos(ph * 0.7f) * 0.08f
                val oz = sin(ph * 0.9f) * 0.08f
                val sy = 0.26f + abs(sin(ph)) * 0.24f
                val sxz = 0.12f - i * 0.02f
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, fire.x + ox, fy + 0.22f + sy * 0.45f, fire.z + oz)
                Matrix.rotateM(modelM, 0, elapsedSec * (45f + i * 25f), 0f, 1f, 0f)
                Matrix.scaleM(modelM, 0, sxz, sy, sxz)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, 1.0f, 0.48f + i * 0.18f, 0.10f + i * 0.08f, 1f)
                GLES30.glUniform4f(uMat, 0.3f, 0f, 2.1f + i * 0.45f, 0f)
                flameMesh.draw()
            }
        }
    }
}
