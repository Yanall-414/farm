package com.example.engine

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.domain.CavernBiome
import com.example.domain.CropCatalog
import com.example.domain.FertilizerType
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.ZoneWorldBuilder
import kotlin.math.floor

internal class WorldSceneDrawer(
    private val shaders: ShaderPipeline,
    private val textures: ProceduralTextures,
    private val meshes: MeshRegistry,
) {
    private val frustum = FrustumCuller()
    private val lightProjM = FloatArray(16)
    private val lightViewM = FloatArray(16)
    val lightMvpM = FloatArray(16)
    private val modelM = FloatArray(16)
    private val overlayDrawer = WorldWaterAndOverlayDrawer(shaders, textures, meshes)

    fun computeFogDensity(snap: GameStateSnapshot): Float = when {
        snap.activeZone == ZoneId.CAVERN -> 0.030f
        snap.activeZone == ZoneId.MISTY_WOODS -> 0.020f
        snap.time.weather == WeatherType.BLIZZARD -> 0.022f
        snap.time.weather in setOf(WeatherType.RAINY, WeatherType.THUNDERSTORM, WeatherType.SNOW) -> 0.015f
        else -> 0.009f
    }

    fun computeSnowBlend(snap: GameStateSnapshot): Float = when (snap.activeZone) {
        ZoneId.CAVERN -> 0f
        ZoneId.NORTHERN_PEAKS -> maxOf(snap.snowCoverAmount, 0.58f)
        else -> snap.snowCoverAmount
    }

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

        val zone = snap.activeZone
        val py = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ, zone)
        val span = 26f
        val texelWorld = (span * 2f) / sz.toFloat()
        val cx = floor(snap.playerX / texelWorld) * texelWorld
        val cz = floor(snap.playerZ / texelWorld) * texelWorld
        Matrix.orthoM(lightProjM, 0, -span, span, -span, span, 1f, 90f)
        Matrix.setLookAtM(
            lightViewM, 0,
            cx + sunDir[0] * 34f, py + sunDir[1] * 34f, cz + sunDir[2] * 34f,
            cx, py, cz,
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(lightMvpM, 0, lightProjM, 0, lightViewM, 0)

        shaders.shadowProgram.use()
        val uLightMvp = shaders.shadowProgram.loc("uLightMvp")
        val uModel = shaders.shadowProgram.loc("uModel")
        GLES30.glUniformMatrix4fv(uLightMvp, 1, false, lightMvpM, 0)
        GLES30.glUniform1f(shaders.shadowProgram.loc("uWindTime"), elapsedSec)
        val windAmp = if (snap.time.weather == WeatherType.WINDY || snap.time.weather == WeatherType.BLIZZARD) 0.14f else 0.055f
        GLES30.glUniform1f(shaders.shadowProgram.loc("uWindStrength"), windAmp)

        fun shadowDraw(meshId: String, x: Float, y: Float, z: Float, scale: Float = 1f, yaw: Float = 0f) {
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, x, y, z)
            if (yaw != 0f) Matrix.rotateM(modelM, 0, yaw, 0f, 1f, 0f)
            if (scale != 1f) Matrix.scaleM(modelM, 0, scale, scale, scale)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            meshes.getOrBuild(meshId).draw()
        }

        if (zone == ZoneId.HOMESTEAD) {
            shadowDraw("farmhouse_body", HomesteadWorld.FARMHOUSE_X, 0f, HomesteadWorld.FARMHOUSE_Z)
            shadowDraw("farmhouse_roof", HomesteadWorld.FARMHOUSE_X, 0f, HomesteadWorld.FARMHOUSE_Z)
            shadowDraw("well", HomesteadWorld.WELL_X, 0f, HomesteadWorld.WELL_Z)
            shadowDraw("shipping_bin", HomesteadWorld.SHIPPING_BIN_X, 0f, HomesteadWorld.SHIPPING_BIN_Z)
            shadowDraw("market_stall", HomesteadWorld.MARKET_X, 0f, HomesteadWorld.MARKET_Z)
            shadowDraw("mailbox", HomesteadWorld.MAILBOX_X, HomesteadWorld.terrainHeightAt(HomesteadWorld.MAILBOX_X, HomesteadWorld.MAILBOX_Z), HomesteadWorld.MAILBOX_Z)
            if (snap.greenhouseRestored) {
                shadowDraw("greenhouse_frame", HomesteadWorld.GREENHOUSE_CENTER_X, HomesteadWorld.terrainHeightAt(HomesteadWorld.GREENHOUSE_CENTER_X, HomesteadWorld.GREENHOUSE_CENTER_Z), HomesteadWorld.GREENHOUSE_CENTER_Z)
            }
            for (tile in snap.farmTiles.values) {
                if (tile.isGiant) {
                    val (wx, wz) = HomesteadWorld.gridCenterWorld(tile.gx, tile.gz)
                    shadowDraw("crop_giant", wx, HomesteadWorld.terrainHeightAt(wx, wz, zone), wz)
                } else if (tile.seedId != null && tile.growthProgress >= 0.45f) {
                    val (wx, wz) = HomesteadWorld.gridCenterWorld(tile.gx, tile.gz)
                    val species = CropCatalog.cropBySeed(tile.seedId)
                    val mesh = when {
                        species?.isTrellis == true -> "crop_trellis"
                        species != null && species.matureHeightM >= 1.0f -> "crop_tall"
                        else -> "crop_mature"
                    }
                    shadowDraw(mesh, wx, HomesteadWorld.terrainHeightAt(wx, wz, zone), wz)
                }
            }
            for (tree in snap.fruitTrees) {
                val (tx, tz) = HomesteadWorld.gridCenterWorld(tree.gx, tree.gz)
                shadowDraw(if (tree.isMature) "fruit_tree_mature" else "fruit_tree_sapling", tx, HomesteadWorld.terrainHeightAt(tx, tz, zone), tz)
            }
        } else if (zone == ZoneId.WILLOW_TOWN) {
            shadowDraw("town_shop", -13.0f, HomesteadWorld.terrainHeightAt(-13.0f, 11.0f, zone), 11.0f)
            shadowDraw("town_shop", 12.0f, HomesteadWorld.terrainHeightAt(12.0f, 10.5f, zone), 10.5f)
            shadowDraw("town_large", -13.5f, HomesteadWorld.terrainHeightAt(-13.5f, -10.5f, zone), -10.5f)
            shadowDraw("town_large", 13.0f, HomesteadWorld.terrainHeightAt(13.0f, -10.5f, zone), -10.5f)
            shadowDraw("carpentry_shop", -2.5f, HomesteadWorld.terrainHeightAt(-2.5f, 15.5f, zone), 15.5f)
            shadowDraw("tailor_shop", -19.0f, HomesteadWorld.terrainHeightAt(-19.0f, 2.0f, zone), 2.0f)
        }

        for (node in snap.nodesForActiveZone()) {
            if (!node.isActive) continue
            val ny = HomesteadWorld.terrainHeightAt(node.x, node.z, zone)
            when (node.kind) {
                NodeKind.OAK_TREE -> { shadowDraw("tree_trunk", node.x, ny, node.z, node.scale); shadowDraw("oak_canopy", node.x, ny, node.z, node.scale) }
                NodeKind.PINE_TREE -> { shadowDraw("tree_trunk", node.x, ny, node.z, node.scale); shadowDraw("pine_canopy", node.x, ny, node.z, node.scale) }
                NodeKind.HARDWOOD_MAPLE -> { shadowDraw("tree_trunk", node.x, ny, node.z, node.scale); shadowDraw("maple_canopy", node.x, ny, node.z, node.scale) }
                NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE, NodeKind.CAVE_ROCK -> shadowDraw("boulder", node.x, ny, node.z, node.scale)
                NodeKind.TENT -> shadowDraw("tent", node.x, ny, node.z, 1f)
                NodeKind.FURNACE -> shadowDraw("furnace", node.x, ny, node.z, 1f)
                NodeKind.RUIN_PILLAR -> shadowDraw("ruin_pillar", node.x, ny, node.z, node.scale)
                NodeKind.LIGHTNING_ROD -> shadowDraw("lightning_rod", node.x, ny, node.z, 1f)
                NodeKind.CHEST -> shadowDraw("chest", node.x, ny, node.z, 1f)
                NodeKind.FESTIVAL_TOTEM -> shadowDraw("festival_totem", node.x, ny, node.z, 1f)
                else -> {}
            }
        }
        RanchEntityDrawer.renderShadows(snap, ::shadowDraw)
        CavernAndEntityDrawer.renderNpcShadows(snap, ::shadowDraw)
        shadowDraw("player_body", snap.playerX, py + snap.playerVerticalY, snap.playerZ, 1f, snap.playerYawDeg)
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
        toolSwingIsSword: Boolean,
        rainWetness: Float,
        lightningFlash: Float,
        toolSwingDuration: Float = 0.28f,
    ) {
        frustum.extractFromViewProj(viewProjM)
        val zone = snap.activeZone
        val p = shaders.worldProgram
        p.use()

        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjM, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightMvp"), 1, false, lightMvpM, 0)
        GLES30.glUniform1f(p.loc("uWindTime"), elapsedSec)
        val windAmp = if (zone == ZoneId.CAVERN) 0f else if (snap.time.weather == WeatherType.WINDY || snap.time.weather == WeatherType.BLIZZARD) 0.14f else 0.055f
        GLES30.glUniform1f(p.loc("uWindStrength"), windAmp)
        GLES30.glUniform2f(p.loc("uShadowTexelSize"), 1f / shaders.shadowSize, 1f / shaders.shadowSize)
        GLES30.glUniform3fv(p.loc("uCameraPos"), 1, camPos, 0)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(p.loc("uAmbientColor"), 1, ambientColor, 0)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, fogColor, 0)

        GLES30.glUniform1f(p.loc("uFogDensity"), computeFogDensity(snap))
        GLES30.glUniform1f(p.loc("uSnowAmount"), computeSnowBlend(snap))
        GLES30.glUniform1f(p.loc("uRainWetness"), rainWetness)
        GLES30.glUniform1f(p.loc("uLightningFlash"), lightningFlash)

        GLES30.glUniform4fv(p.loc("uPointLight0PosRad"), 1, pLight0PosRad, 0)
        GLES30.glUniform3fv(p.loc("uPointLight0Color"), 1, pLight0Col, 0)
        GLES30.glUniform4fv(p.loc("uPointLight1PosRad"), 1, pLight1PosRad, 0)
        GLES30.glUniform3fv(p.loc("uPointLight1Color"), 1, pLight1Col, 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.shadowDepthTex)
        GLES30.glUniform1i(p.loc("uShadowMap"), 1)
        GLES30.glUniform1i(p.loc("uAlbedoTex"), 0)
        GLES30.glUniform1i(p.loc("uNormalTex"), 2)
        GLES30.glUniform1i(p.loc("uRoughnessTex"), 3)

        val uModel = p.loc("uModel")
        val uBaseColor = p.loc("uBaseColor")
        val uMat = p.loc("uMaterialParams")
        val uReceiveSnow = p.loc("uReceiveSnow")
        val uUseNormal = p.loc("uUseNormal")
        val uUseRoughness = p.loc("uUseRoughness")

        val drawMesh: (String, Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit =
            { meshId, texIdx, r, g, b, a, rough, metal, emissive, useTex, x, y, z, scale, yaw, receiveSnow ->
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[texIdx])
                if (texIdx in 0..3 && useTex > 0.5f) {
                    GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.normalTextureIds[texIdx])
                    GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.roughnessTextureIds[texIdx])
                    GLES30.glUniform1f(uUseNormal, 1f)
                    GLES30.glUniform1f(uUseRoughness, 1f)
                } else {
                    GLES30.glUniform1f(uUseNormal, 0f)
                    GLES30.glUniform1f(uUseRoughness, 0f)
                }
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, x, y, z)
                if (yaw != 0f) Matrix.rotateM(modelM, 0, yaw, 0f, 1f, 0f)
                if (scale != 1f) Matrix.scaleM(modelM, 0, scale, scale, scale)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, r, g, b, a)
                GLES30.glUniform4f(uMat, rough, metal, emissive, useTex)
                GLES30.glUniform1f(uReceiveSnow, receiveSnow)
                meshes.getOrBuild(meshId).draw()
            }

        val (terrainMesh, groundTint) = when (zone) {
            ZoneId.HOMESTEAD -> "terrain_homestead" to seasonalGrassTint(snap.time.season)
            ZoneId.WILLOW_TOWN -> "terrain_town" to Triple(0.46f, 0.56f, 0.38f)
            ZoneId.MISTY_WOODS -> "terrain_woods" to Triple(0.24f, 0.48f, 0.30f)
            ZoneId.NORTHERN_PEAKS -> "terrain_peaks" to Triple(0.54f, 0.60f, 0.65f)
            ZoneId.CAVERN -> {
                val cb = CavernBiome.forFloor(snap.cavernFloor)
                "terrain_cavern" to Triple(cb.floorR, cb.floorG, cb.floorB)
            }
        }
        drawMesh(terrainMesh, if (zone == ZoneId.CAVERN) 3 else 0, groundTint.first, groundTint.second, groundTint.third, 1f, 0.90f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f, if (zone == ZoneId.CAVERN) 0f else 1f)

        if (zone == ZoneId.HOMESTEAD) renderHomesteadDetails(snap, drawMesh)
        else CavernAndEntityDrawer.renderZoneEnvironment(snap, frustum, elapsedSec, drawMesh)

        CavernAndEntityDrawer.renderZoneAndSharedNodes(snap, frustum, elapsedSec, drawMesh)
        CavernAndEntityDrawer.renderVillagers(snap, frustum, elapsedSec, drawMesh)
        RanchEntityDrawer.renderRanchNodes(snap, frustum, elapsedSec, drawMesh)

        GLES30.glUniform1f(uUseRoughness, 0f)
        RanchEntityDrawer.renderAnimalsAndWildlife(snap, frustum, meshes, textures, elapsedSec, uModel, uBaseColor, uMat, uReceiveSnow, uUseNormal, modelM)
        if (zone == ZoneId.CAVERN || snap.activeArrows.isNotEmpty()) {
            CavernAndEntityDrawer.renderCombatEntities(snap, frustum, meshes, textures, elapsedSec, uModel, uBaseColor, uMat, uReceiveSnow, uUseNormal, modelM)
        }
        PlayerAndModelDrawer.renderCampfireFlames(snap, frustum, elapsedSec, meshes, modelM, uModel, uBaseColor, uMat, uReceiveSnow, uUseNormal, uUseRoughness)
        PlayerAndModelDrawer.renderArticulatedPlayer(
            snap, playerY, elapsedSec, walkCyclePhase, toolSwingTimer, toolSwingIsSword, toolSwingDuration,
            meshes, textures, modelM, uModel, uBaseColor, uMat, uReceiveSnow, uUseNormal, uUseRoughness,
        )
    }

    private fun renderHomesteadDetails(
        snap: GameStateSnapshot,
        drawMesh: (String, Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    ) {
        if (frustum.isSphereVisible(HomesteadWorld.FARMHOUSE_X, 2.0f, HomesteadWorld.FARMHOUSE_Z, 6.5f)) {
            drawMesh("farmhouse_body", 2, 0.76f, 0.54f, 0.36f, 1f, 0.75f, 0f, 0f, 1f, HomesteadWorld.FARMHOUSE_X, 0f, HomesteadWorld.FARMHOUSE_Z, 1f, 0f, 1f)
            val roofScale = if (snap.houseTier >= 2) 1.06f else 1f
            drawMesh("farmhouse_roof", 2, 0.58f, 0.24f, 0.18f, 1f, 0.70f, 0f, 0f, 1f, HomesteadWorld.FARMHOUSE_X, 0f, HomesteadWorld.FARMHOUSE_Z, roofScale, 0f, 1f)
            drawMesh("farmhouse_trim", 2, 0.96f, 0.80f, 0.44f, 1f, 0.35f, 0f, if (snap.time.daylightFactor() < 0.6f) 0.85f else 0.12f, 0f, HomesteadWorld.FARMHOUSE_X, 0f, HomesteadWorld.FARMHOUSE_Z, 1f, 0f, 0f)
        }
        if (frustum.isSphereVisible(HomesteadWorld.MAILBOX_X, 0.9f, HomesteadWorld.MAILBOX_Z, 1.4f)) {
            val my = HomesteadWorld.terrainHeightAt(HomesteadWorld.MAILBOX_X, HomesteadWorld.MAILBOX_Z)
            val unreadGlow = if (snap.unreadMailCount > 0) 0.45f else 0f
            drawMesh("mailbox", 2, 0.78f, 0.38f, 0.32f, 1f, 0.55f, 0.15f, unreadGlow, 1f, HomesteadWorld.MAILBOX_X, my, HomesteadWorld.MAILBOX_Z, 1f, 0f, 1f)
        }
        if (frustum.isSphereVisible(HomesteadWorld.WELL_X, 1.2f, HomesteadWorld.WELL_Z, 1.8f)) {
            drawMesh("well", 3, 0.62f, 0.64f, 0.66f, 1f, 0.75f, 0f, 0f, 1f, HomesteadWorld.WELL_X, 0f, HomesteadWorld.WELL_Z, 1f, 0f, 1f)
        }
        if (frustum.isSphereVisible(HomesteadWorld.SHIPPING_BIN_X, 0.7f, HomesteadWorld.SHIPPING_BIN_Z, 1.5f)) {
            drawMesh("shipping_bin", 2, 0.65f, 0.42f, 0.22f, 1f, 0.65f, 0f, 0f, 1f, HomesteadWorld.SHIPPING_BIN_X, 0f, HomesteadWorld.SHIPPING_BIN_Z, 1f, 0f, 1f)
        }
        if (frustum.isSphereVisible(HomesteadWorld.MARKET_X, 1.6f, HomesteadWorld.MARKET_Z, 3.8f)) {
            drawMesh("market_stall", 2, 0.86f, 0.68f, 0.42f, 1f, 0.70f, 0f, 0f, 1f, HomesteadWorld.MARKET_X, 0f, HomesteadWorld.MARKET_Z, 1f, 0f, 1f)
        }
        if (snap.greenhouseRestored) {
            val gx = HomesteadWorld.GREENHOUSE_CENTER_X; val gz = HomesteadWorld.GREENHOUSE_CENTER_Z
            val gy = HomesteadWorld.terrainHeightAt(gx, gz)
            if (frustum.isSphereVisible(gx, gy + 1.8f, gz, 5.2f)) {
                drawMesh("greenhouse_frame", 2, 0.82f, 0.86f, 0.88f, 1f, 0.48f, 0.25f, 0.05f, 1f, gx, gy, gz, 1f, 0f, 0f)
                GLES30.glEnable(GLES30.GL_BLEND)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
                drawMesh("greenhouse_glass", 4, 0.62f, 0.90f, 0.96f, 0.34f, 0.12f, 0.2f, 0.14f, 0f, gx, gy, gz, 1f, 0f, 0f)
                GLES30.glDisable(GLES30.GL_BLEND)
            }
        }
        for (tile in snap.farmTiles.values) {
            if (!tile.tilled) continue
            val (wx, wz) = HomesteadWorld.gridCenterWorld(tile.gx, tile.gz)
            val wy = HomesteadWorld.terrainHeightAt(wx, wz)
            if (!frustum.isSphereVisible(wx, wy + 0.6f, wz, if (tile.isGiant) 2.5f else 1.25f)) continue
            val inGh = HomesteadWorld.isGreenhouseCell(tile.gx, tile.gz)
            when {
                tile.frozen && !inGh -> drawMesh("farm_tile", 1, 0.66f, 0.78f, 0.86f, 1f, 0.28f, 0f, 0f, 1f, wx, wy, wz, 1f, 0f, 1f)
                tile.watered -> drawMesh("farm_tile", 1, 0.30f, 0.19f, 0.12f, 1f, 0.22f, 0f, 0f, 1f, wx, wy, wz, 1f, 0f, 0f)
                else -> {
                    val fertTint = if (tile.fertilizer != FertilizerType.NONE) 1.08f else 1f
                    drawMesh("farm_tile", 1, 0.54f * fertTint, 0.38f, 0.24f, 1f, 0.88f, 0f, 0f, 1f, wx, wy, wz, 1f, 0f, if (inGh) 0f else 1f)
                }
            }
            if (tile.seedId != null) {
                val species = CropCatalog.cropBySeed(tile.seedId)
                val stageMesh = when {
                    tile.isGiant -> "crop_giant"
                    species?.isTrellis == true -> "crop_trellis"
                    species != null && species.matureHeightM >= 1.0f && tile.growthProgress >= 0.45f -> "crop_tall"
                    tile.readyToHarvest -> "crop_mature"
                    tile.growthProgress >= 0.4f -> "crop_mid"
                    else -> "crop_sprout"
                }
                val acc = species?.accentHex ?: 0xFF5CE08EL
                val cr = if (tile.readyToHarvest) ((acc shr 16) and 0xFF) / 255f else 0.35f
                val cg = if (tile.readyToHarvest) ((acc shr 8) and 0xFF) / 255f else 0.80f
                val cb = if (tile.readyToHarvest) (acc and 0xFF) / 255f else 0.34f
                drawMesh(stageMesh, 0, cr, cg, cb, 1f, 0.60f, 0f, if (tile.readyToHarvest) 0.16f else 0f, 1f, wx, wy + 0.04f, wz, 1f, 0f, if (inGh) 0f else 1f)
            }
        }
        for (tree in snap.fruitTrees) {
            val (tx, tz) = HomesteadWorld.gridCenterWorld(tree.gx, tree.gz)
            val ty = HomesteadWorld.terrainHeightAt(tx, tz)
            if (!frustum.isSphereVisible(tx, ty + 2.0f, tz, 3.2f)) continue
            val acc = CropCatalog.treeBySapling(tree.saplingId)?.accentHex ?: 0xFFFF8C2BL
            if (tree.isMature) {
                val r = if (tree.fruitReady) ((acc shr 16) and 0xFF) / 255f else 0.26f
                val g = if (tree.fruitReady) ((acc shr 8) and 0xFF) / 255f else 0.58f
                val b = if (tree.fruitReady) (acc and 0xFF) / 255f else 0.24f
                drawMesh("fruit_tree_mature", 0, r * 0.65f + 0.12f, g * 0.65f + 0.22f, b * 0.65f + 0.10f, 1f, 0.72f, 0f, 0f, 1f, tx, ty, tz, 1f, 0f, 1f)
            } else {
                drawMesh("fruit_tree_sapling", 0, 0.32f, 0.65f, 0.28f, 1f, 0.75f, 0f, 0f, 1f, tx, ty, tz, 1f, 0f, 1f)
            }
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
        reflectionsEnabled: Boolean,
        rainWetness: Float,
    ) = overlayDrawer.renderWaterPass(
        snap = snap,
        frustum = frustum,
        fogDensity = computeFogDensity(snap),
        viewProjM = viewProjM,
        camPos = camPos,
        sunDir = sunDir,
        sunColor = sunColor,
        skyColor = skyColor,
        fogColor = fogColor,
        elapsedSec = elapsedSec,
        reflectionsEnabled = reflectionsEnabled,
        rainWetness = rainWetness,
    )

    fun renderGridHighlights(snap: GameStateSnapshot) = overlayDrawer.renderGridHighlights(snap, frustum)

    fun renderParticlesPass(particles: ParticleSystem) = overlayDrawer.renderParticlesPass(particles, frustum)

    private fun seasonalGrassTint(season: Season): Triple<Float, Float, Float> = when (season) {
        Season.SPRING -> Triple(0.35f, 0.62f, 0.30f)
        Season.SUMMER -> Triple(0.40f, 0.64f, 0.25f)
        Season.AUTUMN -> Triple(0.62f, 0.45f, 0.24f)
        Season.WINTER -> Triple(0.45f, 0.49f, 0.46f)
    }
}
