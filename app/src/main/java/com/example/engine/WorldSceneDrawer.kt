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
import com.example.domain.ToolType
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.ZoneWorldBuilder
import kotlin.math.floor
import kotlin.math.sin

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
        // Texel-snapped follow-player shadow frustum for rock-steady shadows everywhere on any map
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
        rainWetness: Float,
        lightningFlash: Float,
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

        val fogDens = computeFogDensity(snap)
        val snowBlend = computeSnowBlend(snap)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDens)
        GLES30.glUniform1f(p.loc("uSnowAmount"), snowBlend)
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

        val uModel = p.loc("uModel")
        val uBaseColor = p.loc("uBaseColor")
        val uMat = p.loc("uMaterialParams")
        val uReceiveSnow = p.loc("uReceiveSnow")
        val uUseNormal = p.loc("uUseNormal")

        val drawMesh: (String, Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit =
            { meshId, texIdx, r, g, b, a, rough, metal, emissive, useTex, x, y, z, scale, yaw, receiveSnow ->
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[texIdx])
                if (texIdx in 0..3 && useTex > 0.5f) {
                    GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.normalTextureIds[texIdx])
                    GLES30.glUniform1f(uUseNormal, 1f)
                } else {
                    GLES30.glUniform1f(uUseNormal, 0f)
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

        if (zone == ZoneId.HOMESTEAD) {
            renderHomesteadDetails(snap, drawMesh)
        } else {
            CavernAndEntityDrawer.renderZoneEnvironment(snap, frustum, elapsedSec, drawMesh)
        }

        CavernAndEntityDrawer.renderZoneAndSharedNodes(snap, frustum, elapsedSec, drawMesh)
        CavernAndEntityDrawer.renderVillagers(snap, frustum, elapsedSec, drawMesh)
        RanchEntityDrawer.renderRanchNodes(snap, frustum, elapsedSec, drawMesh)
        RanchEntityDrawer.renderAnimalsAndWildlife(snap, frustum, meshes, textures, elapsedSec, uModel, uBaseColor, uMat, uReceiveSnow, uUseNormal, modelM)
        if (zone == ZoneId.CAVERN || snap.activeArrows.isNotEmpty()) {
            CavernAndEntityDrawer.renderCombatEntities(snap, frustum, meshes, textures, elapsedSec, uModel, uBaseColor, uMat, uReceiveSnow, uUseNormal, modelM)
        }
        renderArticulatedPlayer(snap, playerY, walkCyclePhase, toolSwingTimer, uModel, uBaseColor, uMat, uReceiveSnow, uUseNormal)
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
            val gx = HomesteadWorld.GREENHOUSE_CENTER_X
            val gz = HomesteadWorld.GREENHOUSE_CENTER_Z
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

    private fun renderArticulatedPlayer(
        snap: GameStateSnapshot,
        playerY: Float,
        walkCyclePhase: Float,
        toolSwingTimer: Float,
        uModel: Int, uBaseColor: Int, uMat: Int, uReceiveSnow: Int, uUseNormal: Int,
    ) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.textureIds[2])
        GLES30.glUniform1f(uReceiveSnow, 0f)
        GLES30.glUniform1f(uUseNormal, 0f)

        val strideSwing = sin(walkCyclePhase) * (if (snap.isMoving) 32f else 0f)
        val swingArc = if (toolSwingTimer > 0f) -sin((toolSwingTimer / 0.28f) * Math.PI.toFloat()) * 78f else 0f
        val armorTint = when {
            "coat_wool" in snap.ownedTailorGearIds -> Triple(0.62f, 0.26f, 0.34f)
            snap.armorTier == 1 -> Triple(0.55f, 0.36f, 0.22f)
            snap.armorTier == 2 -> Triple(0.68f, 0.74f, 0.80f)
            snap.armorTier == 3 -> Triple(0.86f, 0.92f, 0.98f)
            else -> Triple(0.30f, 0.58f, 0.38f)
        }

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

        drawPlayerPart("player_body", 0f, 0f, 0f, 0f, armorTint.first, armorTint.second, armorTint.third, metal = if (snap.armorTier >= 2) 0.7f else 0f)
        drawPlayerPart("player_leg", -0.11f, 0.74f, 0f, strideSwing, 0.28f, 0.24f, 0.20f)
        drawPlayerPart("player_leg", 0.11f, 0.74f, 0f, -strideSwing, 0.28f, 0.24f, 0.20f)
        drawPlayerPart("player_arm", -0.29f, 1.28f, 0f, -strideSwing * 0.7f, 0.88f, 0.72f, 0.56f)
        drawPlayerPart("player_arm", 0.29f, 1.28f, 0f, strideSwing * 0.7f + swingArc, 0.88f, 0.72f, 0.56f)
        val selDef = snap.selectedItemDef
        if (selDef?.toolType != null) {
            val heldMesh = when (selDef.toolType) {
                com.example.domain.ToolType.HOE -> "tool_hoe"
                com.example.domain.ToolType.WATERING_CAN -> "tool_can"
                com.example.domain.ToolType.AXE -> "tool_axe"
                com.example.domain.ToolType.PICKAXE -> "tool_pickaxe"
                com.example.domain.ToolType.SCYTHE -> "tool_scythe"
                com.example.domain.ToolType.WEAPON -> "weapon_sword"
                com.example.domain.ToolType.BOW -> "weapon_bow"
                com.example.domain.ToolType.FISHING_ROD -> "fishing_rod"
                com.example.domain.ToolType.LANTERN -> "lantern"
                else -> "player_tool"
            }
            val tierColor = when (snap.toolTiers[selDef.toolType]) {
                com.example.domain.ToolTier.COPPER -> Triple(0.86f, 0.50f, 0.28f)
                com.example.domain.ToolTier.IRON -> Triple(0.76f, 0.80f, 0.85f)
                com.example.domain.ToolTier.SILVER -> Triple(0.90f, 0.94f, 1.00f)
                com.example.domain.ToolTier.GOLD -> Triple(1.00f, 0.82f, 0.26f)
                com.example.domain.ToolTier.IRIDIUM -> Triple(0.72f, 0.42f, 0.96f)
                else -> {
                    val acc = selDef.accentHex
                    Triple(((acc shr 16) and 0xFF) / 255f, ((acc shr 8) and 0xFF) / 255f, (acc and 0xFF) / 255f)
                }
            }
            drawPlayerPart(
                heldMesh, 0.29f, 1.28f, 0f, strideSwing * 0.7f + swingArc,
                tierColor.first, tierColor.second, tierColor.third,
                metal = if (selDef.toolType == com.example.domain.ToolType.LANTERN) 0.4f else 0.88f,
            )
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
        GLES30.glUniform1f(p.loc("uFogDensity"), computeFogDensity(snap))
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
                    Matrix.translateM(modelM, 0, HomesteadWorld.PUDDLE_X, HomesteadWorld.terrainHeightAt(HomesteadWorld.PUDDLE_X, HomesteadWorld.PUDDLE_Z) + 0.03f, HomesteadWorld.PUDDLE_Z)
                    Matrix.scaleM(modelM, 0, 2.4f, 1f, 2.0f)
                    GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                    meshes.getOrBuild("unit_quad").draw()
                }
            }
            ZoneId.WILLOW_TOWN -> {
                GLES30.glUniform3f(uTint, 0.12f, 0.62f, 0.78f)
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, 0f, -0.35f, -24.5f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_ocean").draw()
            }
            ZoneId.MISTY_WOODS -> {
                GLES30.glUniform3f(uTint, 0.16f, 0.54f, 0.60f)
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, 19.5f, -0.25f, 0f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_stream").draw()
            }
            ZoneId.NORTHERN_PEAKS -> {
                // Steaming Hot Springs (never freezes!)
                GLES30.glUniform1f(p.loc("uFrozen"), 0f)
                GLES30.glUniform3f(uTint, 0.24f, 0.88f, 0.90f)
                val hx = ZoneWorldBuilder.HOT_SPRING_X; val hz = ZoneWorldBuilder.HOT_SPRING_Z
                val hy = HomesteadWorld.terrainHeightAt(hx, hz, ZoneId.NORTHERN_PEAKS) + 0.18f
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, hx, hy, hz)
                Matrix.scaleM(modelM, 0, 0.85f, 1f, 0.85f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_lake").draw()

                // Separate Alpine Mountain Lake
                GLES30.glUniform1f(p.loc("uFrozen"), if (snap.time.season == Season.WINTER && !snap.riverIceBroken) 0.85f else 0.10f)
                GLES30.glUniform3f(uTint, 0.14f, 0.48f, 0.76f)
                val lx = ZoneWorldBuilder.MOUNTAIN_LAKE_X; val lz = ZoneWorldBuilder.MOUNTAIN_LAKE_Z
                val ly = HomesteadWorld.terrainHeightAt(lx, lz, ZoneId.NORTHERN_PEAKS) + 0.22f
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, lx, ly, lz)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_lake").draw()
            }
            ZoneId.CAVERN -> {
                GLES30.glUniform3f(uTint, 0.22f, 0.42f, 0.78f)
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, 8.5f, 0.03f, -7.5f)
                Matrix.scaleM(modelM, 0, 0.55f, 1f, 0.55f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                meshes.getOrBuild("water_lake").draw()
            }
        }
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    fun renderGridHighlights(snap: GameStateSnapshot) {
        if (snap.activeZone != ZoneId.HOMESTEAD) return
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        val p = shaders.worldProgram
        p.use()
        val uModel = p.loc("uModel")
        val uBaseColor = p.loc("uBaseColor")
        val uMat = p.loc("uMaterialParams")
        GLES30.glUniform1f(p.loc("uReceiveSnow"), 0f)
        GLES30.glUniform1f(p.loc("uUseNormal"), 0f)

        val (tgx, tgz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        val selDef = snap.selectedItemDef
        val tier = selDef?.toolType?.let { snap.toolTiers[it] } ?: com.example.domain.ToolTier.PRIMITIVE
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
                val gx = tgx + dx
                val gz = tgz + dz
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
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, wx, wy, wz)
                Matrix.scaleM(modelM, 0, 1.08f, 1f, 1.08f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, r, g, b, if (inAoe) 0.68f else 0.16f)
                GLES30.glUniform4f(uMat, 0.9f, 0f, if (inAoe) 0.78f else 0.2f, 0f)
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
        GLES30.glUniform1f(p.loc("uReceiveSnow"), 0f)
        GLES30.glUniform1f(p.loc("uUseNormal"), 0f)
        val cube = meshes.getOrBuild("unit_cube")
        for (pt in particles.particles) {
            if (!frustum.isSphereVisible(pt.x, pt.y, pt.z, pt.size * 2.0f)) continue
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, pt.x, pt.y, pt.z)
            Matrix.scaleM(modelM, 0, pt.size, pt.size, pt.size)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, pt.r, pt.g, pt.b, 1f)
            GLES30.glUniform4f(uMat, 0.5f, 0f, 0.65f, 0f)
            cube.draw()
        }
    }

    private fun seasonalGrassTint(season: Season): Triple<Float, Float, Float> = when (season) {
        Season.SPRING -> Triple(0.35f, 0.62f, 0.30f)
        Season.SUMMER -> Triple(0.40f, 0.64f, 0.25f)
        Season.AUTUMN -> Triple(0.62f, 0.45f, 0.24f)
        Season.WINTER -> Triple(0.45f, 0.49f, 0.46f)
    }
}
