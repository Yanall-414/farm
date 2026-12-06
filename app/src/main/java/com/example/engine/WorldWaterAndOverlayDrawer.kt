package com.example.engine

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.Season
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.ZoneWorldBuilder

internal class WorldWaterAndOverlayDrawer(
    private val shaders: ShaderPipeline,
    private val textures: ProceduralTextures,
    private val meshes: MeshRegistry,
) {
    private val modelM = FloatArray(16)

    fun renderWaterPass(
        snap: GameStateSnapshot,
        frustum: FrustumCuller,
        fogDensity: Float,
        viewProjM: FloatArray,
        camPos: FloatArray,
        sunDir: FloatArray,
        sunColor: FloatArray,
        skyColor: FloatArray,
        fogColor: FloatArray,
        elapsedSec: Float,
        reflectionsEnabled: Boolean,
        rainWetness: Float,
    ) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        val p = shaders.waterProgram
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjM, 0)
        GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
        val frozenFactor = when {
            snap.activeZone == ZoneId.CAVERN -> 0f
            snap.time.season != Season.WINTER -> 0f
            snap.riverIceBroken -> 0.35f
            else -> 1.0f
        }
        GLES30.glUniform1f(p.loc("uFrozen"), frozenFactor)
        GLES30.glUniform3fv(p.loc("uCameraPos"), 1, camPos, 0)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(p.loc("uSkyColor"), 1, skyColor, 0)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, fogColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform1f(p.loc("uReflectionsEnabled"), if (reflectionsEnabled) 1f else 0f)
        GLES30.glUniform1f(p.loc("uRainWetness"), rainWetness)
        GLES30.glUniform1f(p.loc("uNearPlane"), 0.15f)
        GLES30.glUniform1f(p.loc("uFarPlane"), 280f)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[4])
        GLES30.glUniform1i(p.loc("uFoamTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.depthCopyTex)
        GLES30.glUniform1i(p.loc("uSceneDepthTex"), 1)

        val uModel = p.loc("uModel")
        val uTint = p.loc("uWaterTint")

        when (snap.activeZone) {
            ZoneId.HOMESTEAD -> {
                GLES30.glUniform3f(uTint, 0.16f, 0.56f, 0.72f)
                Matrix.setIdentityM(modelM, 0)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_river").draw()

                if (frustum.isSphereVisible(HomesteadWorld.PUDDLE_X, 0f, HomesteadWorld.PUDDLE_Z, 2.5f)) {
                    Matrix.setIdentityM(modelM, 0)
                    Matrix.translateM(
                        modelM, 0,
                        HomesteadWorld.PUDDLE_X,
                        HomesteadWorld.terrainHeightAt(HomesteadWorld.PUDDLE_X, HomesteadWorld.PUDDLE_Z) + 0.03f,
                        HomesteadWorld.PUDDLE_Z,
                    )
                    Matrix.scaleM(modelM, 0, 2.4f, 1f, 2.0f)
                    GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                    meshes.getOrBuild("unit_quad").draw()
                }
            }
            ZoneId.WILLOW_TOWN -> {
                GLES30.glUniform3f(uTint, 0.12f, 0.62f, 0.78f)
                Matrix.setIdentityM(modelM, 0); Matrix.translateM(modelM, 0, 0f, -0.35f, -24.5f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_ocean").draw()
            }
            ZoneId.MISTY_WOODS -> {
                GLES30.glUniform3f(uTint, 0.16f, 0.54f, 0.60f)
                Matrix.setIdentityM(modelM, 0); Matrix.translateM(modelM, 0, 19.5f, -0.25f, 0f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_stream").draw()
            }
            ZoneId.NORTHERN_PEAKS -> {
                GLES30.glUniform1f(p.loc("uFrozen"), 0f)
                GLES30.glUniform3f(uTint, 0.24f, 0.88f, 0.90f)
                val hx = ZoneWorldBuilder.HOT_SPRING_X; val hz = ZoneWorldBuilder.HOT_SPRING_Z
                val hy = HomesteadWorld.terrainHeightAt(hx, hz, ZoneId.NORTHERN_PEAKS) + 0.18f
                Matrix.setIdentityM(modelM, 0); Matrix.translateM(modelM, 0, hx, hy, hz); Matrix.scaleM(modelM, 0, 0.85f, 1f, 0.85f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_lake").draw()

                GLES30.glUniform1f(p.loc("uFrozen"), if (snap.time.season == Season.WINTER && !snap.riverIceBroken) 0.85f else 0.10f)
                GLES30.glUniform3f(uTint, 0.14f, 0.48f, 0.76f)
                val lx = ZoneWorldBuilder.MOUNTAIN_LAKE_X; val lz = ZoneWorldBuilder.MOUNTAIN_LAKE_Z
                val ly = HomesteadWorld.terrainHeightAt(lx, lz, ZoneId.NORTHERN_PEAKS) + 0.22f
                Matrix.setIdentityM(modelM, 0); Matrix.translateM(modelM, 0, lx, ly, lz)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_lake").draw()
            }
            ZoneId.CAVERN -> {
                GLES30.glUniform3f(uTint, 0.22f, 0.42f, 0.78f)
                Matrix.setIdentityM(modelM, 0); Matrix.translateM(modelM, 0, 8.5f, 0.03f, -7.5f); Matrix.scaleM(modelM, 0, 0.55f, 1f, 0.55f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_lake").draw()
            }
        }
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    fun renderGridHighlights(snap: GameStateSnapshot, frustum: FrustumCuller) {
        if (snap.activeZone != ZoneId.HOMESTEAD) return
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        val p = shaders.worldProgram
        p.use()
        val uModel = p.loc("uModel"); val uBaseColor = p.loc("uBaseColor"); val uMat = p.loc("uMaterialParams")
        GLES30.glUniform1f(p.loc("uReceiveSnow"), 0f)
        GLES30.glUniform1f(p.loc("uUseNormal"), 0f)
        GLES30.glUniform1f(p.loc("uUseRoughness"), 0f)

        val (tgx, tgz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        val selDef = snap.selectedItemDef
        val tier = selDef?.toolType?.let { snap.toolTiers[it] } ?: ToolTier.PRIMITIVE
        val aoeCells: Set<Pair<Int, Int>> = when (selDef?.toolType) {
            ToolType.HOE, ToolType.WATERING_CAN, ToolType.SCYTHE ->
                tier.aoeOffsets(selDef.toolType, snap.playerYawDeg).map { (ox, oz) -> (tgx + ox) to (tgz + oz) }.toSet()
            else -> setOf(tgx to tgz)
        }

        val showWidePreview = selDef?.category in setOf(ItemCategory.TOOL, ItemCategory.SEED, ItemCategory.FERTILIZER)
        val minD = if (showWidePreview) -3 else -1
        val maxD = if (showWidePreview) 3 else 1
        for (dz in minD..maxD) {
            for (dx in minD..maxD) {
                val gx = tgx + dx; val gz = tgz + dz
                val inAoe = (gx to gz) in aoeCells
                if (!showWidePreview && !inAoe) continue
                val (wx, wz) = HomesteadWorld.gridCenterWorld(gx, gz)
                val wy = HomesteadWorld.terrainHeightAt(wx, wz) + 0.09f
                if (!frustum.isSphereVisible(wx, wy, wz, 0.9f)) continue
                val tile = snap.farmTiles["${gx}_$gz"]
                val isValid = HomesteadWorld.isFarmCellValid(gx, gz, snap.greenhouseRestored)
                val (r, g, b) = when {
                    !isValid -> Triple(0.94f, 0.30f, 0.28f)
                    tile?.frozen == true && !HomesteadWorld.isGreenhouseCell(gx, gz) -> Triple(0.55f, 0.85f, 0.98f)
                    tile?.watered == true -> Triple(0.26f, 0.84f, 0.96f)
                    else -> Triple(0.36f, 0.88f, 0.56f)
                }
                Matrix.setIdentityM(modelM, 0); Matrix.translateM(modelM, 0, wx, wy, wz); Matrix.scaleM(modelM, 0, 1.08f, 1f, 1.08f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, r, g, b, if (inAoe) 0.68f else 0.16f)
                GLES30.glUniform4f(uMat, 0.9f, 0f, if (inAoe) 0.78f else 0.2f, 0f)
                meshes.getOrBuild("unit_quad").draw()
            }
        }
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    fun renderParticlesPass(particles: ParticleSystem, frustum: FrustumCuller) {
        if (particles.particles.isEmpty()) return
        val p = shaders.worldProgram
        p.use()
        val uModel = p.loc("uModel"); val uBaseColor = p.loc("uBaseColor"); val uMat = p.loc("uMaterialParams")
        GLES30.glUniform1f(p.loc("uReceiveSnow"), 0f)
        GLES30.glUniform1f(p.loc("uUseNormal"), 0f)
        GLES30.glUniform1f(p.loc("uUseRoughness"), 0f)
        val cube = meshes.getOrBuild("unit_cube")
        for (pt in particles.particles) {
            if (!frustum.isSphereVisible(pt.x, pt.y, pt.z, pt.size * 2.0f)) continue
            Matrix.setIdentityM(modelM, 0); Matrix.translateM(modelM, 0, pt.x, pt.y, pt.z); Matrix.scaleM(modelM, 0, pt.size, pt.size, pt.size)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, pt.r, pt.g, pt.b, 1f)
            GLES30.glUniform4f(uMat, 0.5f, 0f, 0.65f, 0f)
            cube.draw()
        }
    }
}
