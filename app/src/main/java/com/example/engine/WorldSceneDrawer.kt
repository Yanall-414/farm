package com.example.engine

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.WeatherType
import com.example.simulation.HomesteadWorld
import kotlin.math.sin

internal class WorldSceneDrawer(
    private val shaders: ShaderPipeline,
    private val textures: ProceduralTextures,
    private val meshes: MeshRegistry,
) {
    private val lightProjM = FloatArray(16)
    private val lightViewM = FloatArray(16)
    private val lightMvpM = FloatArray(16)
    private val modelM = FloatArray(16)

    fun renderShadowPass(
        snap: GameStateSnapshot,
        sunDir: FloatArray,
        elapsedSec: Float,
    ) {
        val sz = shaders.shadowSize
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shaders.shadowFbo)
        GLES30.glViewport(0, 0, sz, sz)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glCullFace(GLES30.GL_FRONT)

        Matrix.orthoM(lightProjM, 0, -26f, 26f, -26f, 26f, 1f, 80f)
        val cx = snap.playerX.coerceIn(-12f, 12f)
        val cz = snap.playerZ.coerceIn(-12f, 12f)
        Matrix.setLookAtM(
            lightViewM, 0,
            cx + sunDir[0] * 32f, sunDir[1] * 32f, cz + sunDir[2] * 32f,
            cx, 0f, cz,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(lightMvpM, 0, lightProjM, 0, lightViewM, 0)

        shaders.shadowProgram.use()
        val uLightMvp = shaders.shadowProgram.loc("uLightMvp")
        val uModel = shaders.shadowProgram.loc("uModel")
        GLES30.glUniformMatrix4fv(uLightMvp, 1, false, lightMvpM, 0)
        GLES30.glUniform1f(shaders.shadowProgram.loc("uWindTime"), elapsedSec)
        val windAmp = if (snap.time.weather == WeatherType.WINDY) 0.14f else 0.055f
        GLES30.glUniform1f(shaders.shadowProgram.loc("uWindStrength"), windAmp)

        fun shadowDraw(meshId: String, x: Float, y: Float, z: Float, scale: Float = 1f, yaw: Float = 0f) {
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, x, y, z)
            if (yaw != 0f) Matrix.rotateM(modelM, 0, yaw, 0f, 1f, 0f)
            if (scale != 1f) Matrix.scaleM(modelM, 0, scale, scale, scale)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            meshes.getOrBuild(meshId).draw()
        }

        shadowDraw("farmhouse_body", HomesteadWorld.FARMHOUSE_X, 0f, HomesteadWorld.FARMHOUSE_Z)
        shadowDraw("farmhouse_roof", HomesteadWorld.FARMHOUSE_X, 0f, HomesteadWorld.FARMHOUSE_Z)
        shadowDraw("well", HomesteadWorld.WELL_X, 0f, HomesteadWorld.WELL_Z)
        shadowDraw("shipping_bin", HomesteadWorld.SHIPPING_BIN_X, 0f, HomesteadWorld.SHIPPING_BIN_Z)
        shadowDraw("market_stall", HomesteadWorld.MARKET_X, 0f, HomesteadWorld.MARKET_Z)

        for (node in snap.worldNodes) {
            if (!node.isActive) continue
            val ny = HomesteadWorld.terrainHeightAt(node.x, node.z)
            when (node.kind) {
                NodeKind.OAK_TREE -> {
                    shadowDraw("tree_trunk", node.x, ny, node.z, node.scale)
                    shadowDraw("oak_canopy", node.x, ny, node.z, node.scale)
                }
                NodeKind.PINE_TREE -> {
                    shadowDraw("tree_trunk", node.x, ny, node.z, node.scale)
                    shadowDraw("pine_canopy", node.x, ny, node.z, node.scale)
                }
                NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE -> shadowDraw("boulder", node.x, ny, node.z, node.scale)
                NodeKind.TENT -> shadowDraw("tent", node.x, ny, node.z, 1f)
                else -> {}
            }
        }
        val py = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ)
        shadowDraw("player_body", snap.playerX, py, snap.playerZ, 1f, snap.playerYawDeg)

        GLES30.glCullFace(GLES30.GL_BACK)
    }

    fun renderWorldPass(
        snap: GameStateSnapshot,
        playerY: Float,
        viewProjM: FloatArray,
        camPos: FloatArray,
        sunDir: FloatArray,
        sunColor: FloatArray,
        ambientColor: FloatArray,
        fogColor: FloatArray,
        pLight0PosRad: FloatArray,
        pLight0Col: FloatArray,
        pLight1PosRad: FloatArray,
        pLight1Col: FloatArray,
        elapsedSec: Float,
        walkCyclePhase: Float,
        toolSwingTimer: Float,
    ) {
        val p = shaders.worldProgram
        p.use()

        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjM, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightMvp"), 1, false, lightMvpM, 0)
        GLES30.glUniform1f(p.loc("uWindTime"), elapsedSec)
        GLES30.glUniform1f(p.loc("uWindStrength"), if (snap.time.weather == WeatherType.WINDY) 0.14f else 0.055f)
        GLES30.glUniform2f(p.loc("uShadowTexelSize"), 1f / shaders.shadowSize, 1f / shaders.shadowSize)
        GLES30.glUniform3fv(p.loc("uCameraPos"), 1, camPos, 0)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(p.loc("uAmbientColor"), 1, ambientColor, 0)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, fogColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), if (snap.time.weather == WeatherType.RAINY) 0.017f else 0.010f)

        GLES30.glUniform4fv(p.loc("uPointLight0PosRad"), 1, pLight0PosRad, 0)
        GLES30.glUniform3fv(p.loc("uPointLight0Color"), 1, pLight0Col, 0)
        GLES30.glUniform4fv(p.loc("uPointLight1PosRad"), 1, pLight1PosRad, 0)
        GLES30.glUniform3fv(p.loc("uPointLight1Color"), 1, pLight1Col, 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.shadowDepthTex)
        GLES30.glUniform1i(p.loc("uShadowMap"), 1)
        GLES30.glUniform1i(p.loc("uAlbedoTex"), 0)

        val uModel = p.loc("uModel")
        val uBaseColor = p.loc("uBaseColor")
        val uMat = p.loc("uMaterialParams")

        fun drawMesh(
            meshId: String, texIdx: Int,
            r: Float, g: Float, b: Float, a: Float = 1f,
            rough: Float = 0.78f, metal: Float = 0.0f, emissive: Float = 0.0f, useTex: Float = 1f,
            x: Float = 0f, y: Float = 0f, z: Float = 0f, scale: Float = 1f, yaw: Float = 0f,
        ) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[texIdx])
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, x, y, z)
            if (yaw != 0f) Matrix.rotateM(modelM, 0, yaw, 0f, 1f, 0f)
            if (scale != 1f) Matrix.scaleM(modelM, 0, scale, scale, scale)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, r, g, b, a)
            GLES30.glUniform4f(uMat, rough, metal, emissive, useTex)
            meshes.getOrBuild(meshId).draw()
        }

        drawMesh("terrain_homestead", 0, 0.35f, 0.62f, 0.30f, rough = 0.90f)
        drawMesh("farmhouse_body", 2, 0.76f, 0.54f, 0.36f, rough = 0.75f, x = HomesteadWorld.FARMHOUSE_X, z = HomesteadWorld.FARMHOUSE_Z)
        drawMesh("farmhouse_roof", 2, 0.58f, 0.24f, 0.18f, rough = 0.70f, x = HomesteadWorld.FARMHOUSE_X, z = HomesteadWorld.FARMHOUSE_Z)
        drawMesh(
            "farmhouse_trim", 2, 0.96f, 0.80f, 0.44f, rough = 0.35f,
            emissive = if (snap.time.daylightFactor() < 0.6f) 0.85f else 0.12f,
            useTex = 0f, x = HomesteadWorld.FARMHOUSE_X, z = HomesteadWorld.FARMHOUSE_Z,
        )
        drawMesh("well", 3, 0.62f, 0.64f, 0.66f, rough = 0.75f, x = HomesteadWorld.WELL_X, z = HomesteadWorld.WELL_Z)
        drawMesh("shipping_bin", 2, 0.65f, 0.42f, 0.22f, rough = 0.65f, x = HomesteadWorld.SHIPPING_BIN_X, z = HomesteadWorld.SHIPPING_BIN_Z)
        drawMesh("market_stall", 2, 0.86f, 0.68f, 0.42f, rough = 0.70f, x = HomesteadWorld.MARKET_X, z = HomesteadWorld.MARKET_Z)

        for (tile in snap.farmTiles.values) {
            if (!tile.tilled) continue
            val (wx, wz) = HomesteadWorld.gridCenterWorld(tile.gx, tile.gz)
            val wy = HomesteadWorld.terrainHeightAt(wx, wz)
            if (tile.watered) {
                drawMesh("farm_tile", 1, 0.32f, 0.20f, 0.12f, rough = 0.22f, x = wx, y = wy, z = wz)
            } else {
                drawMesh("farm_tile", 1, 0.56f, 0.38f, 0.24f, rough = 0.88f, x = wx, y = wy, z = wz)
            }
            if (tile.seedId != null) {
                val stageMesh = when {
                    tile.readyToHarvest -> "crop_mature"
                    tile.growthProgress >= 0.4f -> "crop_mid"
                    else -> "crop_sprout"
                }
                val cr = if (tile.readyToHarvest) 0.92f else 0.35f
                val cg = if (tile.readyToHarvest) 0.42f else 0.82f
                val cb = if (tile.readyToHarvest) 0.34f else 0.34f
                drawMesh(stageMesh, 0, cr, cg, cb, rough = 0.60f, emissive = if (tile.readyToHarvest) 0.18f else 0f, x = wx, y = wy + 0.04f, z = wz)
            }
        }

        for (node in snap.worldNodes) {
            if (!node.isActive) continue
            val ny = HomesteadWorld.terrainHeightAt(node.x, node.z)
            when (node.kind) {
                NodeKind.OAK_TREE -> {
                    drawMesh("tree_trunk", 2, 0.45f, 0.30f, 0.18f, rough = 0.88f, x = node.x, y = ny, z = node.z, scale = node.scale)
                    drawMesh("oak_canopy", 0, 0.25f, 0.58f, 0.24f, rough = 0.78f, x = node.x, y = ny, z = node.z, scale = node.scale)
                }
                NodeKind.PINE_TREE -> {
                    drawMesh("tree_trunk", 2, 0.40f, 0.26f, 0.16f, rough = 0.88f, x = node.x, y = ny, z = node.z, scale = node.scale)
                    drawMesh("pine_canopy", 0, 0.16f, 0.44f, 0.26f, rough = 0.75f, x = node.x, y = ny, z = node.z, scale = node.scale)
                }
                NodeKind.STONE_BOULDER -> drawMesh("boulder", 3, 0.58f, 0.60f, 0.62f, rough = 0.80f, x = node.x, y = ny, z = node.z, scale = node.scale)
                NodeKind.COPPER_NODE -> drawMesh("boulder", 3, 0.78f, 0.48f, 0.28f, rough = 0.30f, metal = 0.85f, emissive = 0.18f, x = node.x, y = ny, z = node.z, scale = node.scale)
                NodeKind.WILD_BERRY_BUSH -> drawMesh("crop_mature", 0, 0.54f, 0.26f, 0.68f, rough = 0.65f, x = node.x, y = ny, z = node.z, scale = 1.45f)
                NodeKind.CAMPFIRE -> drawMesh("campfire", 3, 1.0f, 0.52f, 0.16f, rough = 0.4f, emissive = 1.25f, useTex = 0f, x = node.x, y = ny, z = node.z)
                NodeKind.TENT -> drawMesh("tent", 2, 0.32f, 0.64f, 0.44f, rough = 0.75f, x = node.x, y = ny, z = node.z)
            }
        }

        renderArticulatedPlayer(snap, playerY, walkCyclePhase, toolSwingTimer, uModel, uBaseColor, uMat)
    }

    private fun renderArticulatedPlayer(
        snap: GameStateSnapshot,
        playerY: Float,
        walkCyclePhase: Float,
        toolSwingTimer: Float,
        uModel: Int, uBaseColor: Int, uMat: Int,
    ) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[2])

        val strideSwing = sin(walkCyclePhase) * (if (snap.isMoving) 32f else 0f)
        val swingArc = if (toolSwingTimer > 0f) -sin((toolSwingTimer / 0.28f) * Math.PI.toFloat()) * 78f else 0f

        fun drawPlayerPart(meshId: String, ox: Float, oy: Float, oz: Float, pitchDeg: Float, r: Float, g: Float, b: Float, metal: Float = 0f) {
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, snap.playerX, playerY, snap.playerZ)
            Matrix.rotateM(modelM, 0, snap.playerYawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelM, 0, ox, oy, oz)
            if (pitchDeg != 0f) Matrix.rotateM(modelM, 0, pitchDeg, 1f, 0f, 0f)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, r, g, b, 1f)
            GLES30.glUniform4f(uMat, if (metal > 0f) 0.25f else 0.70f, metal, 0f, 0f)
            meshes.getOrBuild(meshId).draw()
        }

        drawPlayerPart("player_body", 0f, 0f, 0f, 0f, 0.30f, 0.58f, 0.38f)
        drawPlayerPart("player_leg", -0.11f, 0.74f, 0f, strideSwing, 0.28f, 0.24f, 0.20f)
        drawPlayerPart("player_leg", 0.11f, 0.74f, 0f, -strideSwing, 0.28f, 0.24f, 0.20f)
        drawPlayerPart("player_arm", -0.29f, 1.28f, 0f, -strideSwing * 0.7f, 0.88f, 0.72f, 0.56f)
        drawPlayerPart("player_arm", 0.29f, 1.28f, 0f, strideSwing * 0.7f + swingArc, 0.88f, 0.72f, 0.56f)
        if (snap.selectedItemDef?.toolType != null) {
            drawPlayerPart("player_tool", 0.29f, 1.28f, 0f, strideSwing * 0.7f + swingArc, 0.78f, 0.80f, 0.84f, metal = 0.85f)
        }
    }

    fun renderWaterPass(
        snap: GameStateSnapshot,
        viewProjM: FloatArray,
        camPos: FloatArray,
        sunDir: FloatArray,
        sunColor: FloatArray,
        skyColor: FloatArray,
        fogColor: FloatArray,
        elapsedSec: Float,
    ) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        val p = shaders.waterProgram
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjM, 0)
        Matrix.setIdentityM(modelM, 0)
        GLES30.glUniformMatrix4fv(p.loc("uModel"), 1, false, modelM, 0)
        GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
        GLES30.glUniform3fv(p.loc("uCameraPos"), 1, camPos, 0)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(p.loc("uSkyColor"), 1, skyColor, 0)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, fogColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), if (snap.time.weather == WeatherType.RAINY) 0.017f else 0.010f)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[4])
        GLES30.glUniform1i(p.loc("uFoamTex"), 0)
        meshes.getOrBuild("water_river").draw()

        Matrix.setIdentityM(modelM, 0)
        Matrix.translateM(
            modelM, 0, HomesteadWorld.PUDDLE_X,
            HomesteadWorld.terrainHeightAt(HomesteadWorld.PUDDLE_X, HomesteadWorld.PUDDLE_Z) + 0.03f,
            HomesteadWorld.PUDDLE_Z,
        )
        Matrix.scaleM(modelM, 0, 2.4f, 1f, 2.0f)
        GLES30.glUniformMatrix4fv(p.loc("uModel"), 1, false, modelM, 0)
        meshes.getOrBuild("unit_quad").draw()
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    fun renderGridHighlights(snap: GameStateSnapshot) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        val p = shaders.worldProgram
        p.use()
        val uModel = p.loc("uModel")
        val uBaseColor = p.loc("uBaseColor")
        val uMat = p.loc("uMaterialParams")

        val (tgx, tgz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        for (dz in -2..2) {
            for (dx in -2..2) {
                val gx = tgx + dx
                val gz = tgz + dz
                val (wx, wz) = HomesteadWorld.gridCenterWorld(gx, gz)
                val wy = HomesteadWorld.terrainHeightAt(wx, wz) + 0.09f
                val tile = snap.farmTiles["${gx}_$gz"]
                val isValid = HomesteadWorld.isFarmCellValid(gx, gz)
                val isTarget = dx == 0 && dz == 0
                val alpha = if (isTarget) 0.62f else 0.24f

                val (r, g, b) = when {
                    !isValid -> Triple(0.94f, 0.32f, 0.30f)
                    tile?.watered == true -> Triple(0.26f, 0.84f, 0.96f)
                    else -> Triple(0.36f, 0.88f, 0.56f)
                }
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, wx, wy, wz)
                Matrix.scaleM(modelM, 0, 1.08f, 1f, 1.08f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, r, g, b, alpha)
                GLES30.glUniform4f(uMat, 0.9f, 0f, if (isTarget) 0.7f else 0.25f, 0f)
                meshes.getOrBuild("unit_quad").draw()
            }
        }
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    fun renderParticlesPass(particles: ParticleSystem) {
        if (particles.particles.isEmpty()) return
        val p = shaders.worldProgram
        p.use()
        val uModel = p.loc("uModel")
        val uBaseColor = p.loc("uBaseColor")
        val uMat = p.loc("uMaterialParams")
        val cube = meshes.getOrBuild("unit_cube")
        for (pt in particles.particles) {
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, pt.x, pt.y, pt.z)
            Matrix.scaleM(modelM, 0, pt.size, pt.size, pt.size)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, pt.r, pt.g, pt.b, 1f)
            GLES30.glUniform4f(uMat, 0.5f, 0f, 0.65f, 0f)
            cube.draw()
        }
    }
}
