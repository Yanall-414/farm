package com.example.engine

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.domain.CavernBiome
import com.example.domain.ExplorationCatalog
import com.example.domain.GameStateSnapshot
import com.example.domain.MonsterKind
import com.example.domain.NodeKind
import com.example.domain.NpcCatalog
import com.example.domain.Season
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.ZoneWorldBuilder
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sin

internal object CavernAndEntityDrawer {

    private val crystalAnchors = listOf(
        -11.5f to -8.0f, 11.5f to -7.5f, -12.5f to 3.5f,
        12.0f to 4.0f, -8.5f to 11.5f, 9.5f to 11.0f,
    )

    fun renderZoneEnvironment(
        snap: GameStateSnapshot,
        frustum: FrustumCuller,
        elapsedSec: Float,
        drawMesh: (String, Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    ) {
        when (snap.activeZone) {
            ZoneId.WILLOW_TOWN -> {
                drawMesh("unit_quad", 3, 0.56f, 0.55f, 0.52f, 1f, 0.85f, 0f, 0f, 1f, 0f, 0.04f, 0f, 16.0f, 0f, 0.6f)
                val windowGlow = if (snap.time.daylightFactor() < 0.65f) 0.92f else 0.14f
                val buildings = listOf(
                    Triple("town_shop", -13.0f to 11.0f, Triple(0.28f, 0.64f, 0.42f)),    // Arthur's Store
                    Triple("town_shop", 12.0f to 10.5f, Triple(0.45f, 0.48f, 0.52f)),     // Garrick's Smithy
                    Triple("town_large", -13.5f to -10.5f, Triple(0.82f, 0.34f, 0.32f)), // Clinic
                    Triple("town_large", 13.0f to -10.5f, Triple(0.76f, 0.52f, 0.28f)),  // Tavern
                    Triple("carpentry_shop", -2.5f to 15.5f, Triple(0.72f, 0.48f, 0.26f)), // Maya's Carpentry
                    Triple("tailor_shop", -19.0f to 2.0f, Triple(0.78f, 0.38f, 0.62f)),  // Lynda's Tailor
                )
                for ((mesh, pos, col) in buildings) {
                    val (bx, bz) = pos
                    val by = HomesteadWorld.terrainHeightAt(bx, bz, ZoneId.WILLOW_TOWN)
                    if (frustum.isSphereVisible(bx, by + 2.2f, bz, 7.6f)) {
                        drawMesh(mesh, 2, col.first, col.second, col.third, 1f, 0.72f, 0.05f, 0.04f, 1f, bx, by, bz, 1f, 0f, 1f)
                        if (mesh == "town_shop" || mesh == "town_large") {
                            drawMesh("${mesh}_windows", 2, 1.0f, 0.84f, 0.46f, 1f, 0.25f, 0.05f, windowGlow, 0f, bx, by, bz, 1f, 0f, 0f)
                        }
                    }
                }
                val fest = snap.festivalState
                if (fest != null && !fest.completedToday) {
                    for (egg in fest.eggTargets) {
                        if (egg.collected) continue
                        val ey = HomesteadWorld.terrainHeightAt(egg.x, egg.z, ZoneId.WILLOW_TOWN) + 0.22f
                        drawMesh("forage_flower", 0, 1.0f, 0.84f, 0.28f, 1f, 0.3f, 0f, 0.7f + 0.2f * sin(elapsedSec * 5f), 0f, egg.x, ey, egg.z, 1.2f, elapsedSec * 45f, 0f)
                    }
                }
            }
            ZoneId.MISTY_WOODS -> {
                val ty = HomesteadWorld.terrainHeightAt(0f, 9.5f, ZoneId.MISTY_WOODS) + 0.06f
                if (frustum.isSphereVisible(0f, ty, 9.5f, 7.5f)) {
                    drawMesh("unit_quad", 3, 0.48f, 0.56f, 0.50f, 1f, 0.88f, 0f, 0.05f, 1f, 0f, ty, 9.5f, 7.5f, 0f, 0.4f)
                }
            }
            ZoneId.NORTHERN_PEAKS -> {
                val hx = ZoneWorldBuilder.HOT_SPRING_X; val hz = ZoneWorldBuilder.HOT_SPRING_Z
                val hy = HomesteadWorld.terrainHeightAt(hx, hz, ZoneId.NORTHERN_PEAKS) + 0.12f
                if (frustum.isSphereVisible(hx, hy, hz, ZoneWorldBuilder.HOT_SPRING_RADIUS + 1.5f)) {
                    drawMesh("unit_quad", 3, 0.54f, 0.56f, 0.60f, 1f, 0.65f, 0f, 0.05f, 1f, hx, hy, hz, 9.4f, 0f, 0f)
                }
            }
            ZoneId.CAVERN -> {
                val biome = CavernBiome.forFloor(snap.cavernFloor)
                drawMesh("cave_walls", 3, biome.floorR * 0.9f, biome.floorG * 0.9f, biome.floorB * 0.9f, 1f, 0.92f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f, 0f)
                val (cr, cg, cb) = when (biome) {
                    CavernBiome.COPPER_CLAY -> Triple(0.95f, 0.56f, 0.24f)
                    CavernBiome.IRON_ICE -> Triple(0.32f, 0.88f, 1.0f)
                    CavernBiome.SILVER_CRYSTAL -> Triple(0.75f, 0.46f, 1.0f)
                    CavernBiome.GOLD_LAVA -> Triple(1.0f, 0.38f, 0.18f)
                }
                for ((cx, cz) in crystalAnchors) {
                    if (frustum.isSphereVisible(cx, 0.8f, cz, 2.2f)) {
                        drawMesh("cave_crystal", 3, cr, cg, cb, 1f, 0.25f, 0.2f, 0.85f, 0f, cx, 0f, cz, 1.15f, cx * 12f, 0f)
                    }
                }
            }
            else -> Unit
        }
    }

    fun renderNpcShadows(
        snap: GameStateSnapshot,
        shadowDraw: (String, Float, Float, Float, Float, Float) -> Unit,
    ) {
        val zone = snap.activeZone
        for (pose in snap.npcPoses) {
            if (pose.zone != zone) continue
            val ny = HomesteadWorld.terrainHeightAt(pose.x, pose.z, zone)
            shadowDraw("npc_body", pose.x, ny, pose.z, 1f, pose.yawDeg)
        }
    }

    fun renderVillagers(
        snap: GameStateSnapshot,
        frustum: FrustumCuller,
        elapsedSec: Float,
        drawMesh: (String, Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    ) {
        val zone = snap.activeZone
        for (pose in snap.npcPoses) {
            if (pose.zone != zone) continue
            val ny = HomesteadWorld.terrainHeightAt(pose.x, pose.z, zone)
            if (!frustum.isSphereVisible(pose.x, ny + 1.0f, pose.z, 1.5f)) continue
            val npc = NpcCatalog.byId[pose.npcId] ?: continue
            val acc = npc.role.accentHex
            val r = ((acc shr 16) and 0xFF) / 255f
            val g = ((acc shr 8) and 0xFF) / 255f
            val b = (acc and 0xFF) / 255f
            val breathe = sin(elapsedSec * 2.2f + pose.x) * 0.015f
            drawMesh("npc_body", 2, r, g, b, 1f, 0.65f, 0f, 0.06f, 0f, pose.x, ny + breathe, pose.z, 1f, pose.yawDeg, 0f)
            drawMesh("npc_head", 2, 0.88f, 0.72f, 0.58f, 1f, 0.55f, 0f, 0.04f, 0f, pose.x, ny + breathe, pose.z, 1f, pose.yawDeg, 0f)
        }
    }

    fun renderZoneAndSharedNodes(
        snap: GameStateSnapshot,
        frustum: FrustumCuller,
        elapsedSec: Float,
        drawMesh: (String, Int, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    ) {
        for (node in snap.nodesForActiveZone()) {
            if (!node.isActive) continue
            val ny = HomesteadWorld.terrainHeightAt(node.x, node.z, snap.activeZone)
            val cullR = when (node.kind) {
                NodeKind.OAK_TREE, NodeKind.PINE_TREE, NodeKind.HARDWOOD_MAPLE -> 4.6f * node.scale
                NodeKind.PORTAL_GATE, NodeKind.RUIN_PILLAR -> 3.4f
                NodeKind.TENT -> 2.1f
                else -> 1.6f * node.scale
            }
            if (!frustum.isSphereVisible(node.x, ny + cullR * 0.45f, node.z, cullR)) continue

            when (node.kind) {
                NodeKind.OAK_TREE -> {
                    val col = if (snap.time.season == Season.AUTUMN) Triple(0.78f, 0.42f, 0.18f) else Triple(0.25f, 0.58f, 0.24f)
                    drawMesh("tree_trunk", 2, 0.45f, 0.30f, 0.18f, 1f, 0.88f, 0f, 0f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                    drawMesh("oak_canopy", 0, col.first, col.second, col.third, 1f, 0.78f, 0f, 0f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                }
                NodeKind.PINE_TREE -> {
                    drawMesh("tree_trunk", 2, 0.40f, 0.26f, 0.16f, 1f, 0.88f, 0f, 0f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                    drawMesh("pine_canopy", 0, 0.16f, 0.44f, 0.26f, 1f, 0.75f, 0f, 0f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                }
                NodeKind.HARDWOOD_MAPLE -> {
                    drawMesh("tree_trunk", 2, 0.38f, 0.22f, 0.14f, 1f, 0.88f, 0f, 0f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                    drawMesh("maple_canopy", 0, 0.78f, 0.26f, 0.18f, 1f, 0.75f, 0f, 0.04f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                }
                NodeKind.STONE_BOULDER -> drawMesh("boulder", 3, 0.58f, 0.60f, 0.62f, 1f, 0.80f, 0f, 0f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                NodeKind.COPPER_NODE -> drawMesh("boulder", 3, 0.78f, 0.48f, 0.28f, 1f, 0.30f, 0.85f, 0.18f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                NodeKind.CAVE_ROCK -> {
                    val (r, g, b, em) = oreTint(node.oreVariant)
                    drawMesh("boulder", 3, r, g, b, 1f, 0.38f, if (em > 0.1f) 0.75f else 0.15f, em, 1f, node.x, ny, node.z, node.scale, node.x * 19f, 0f)
                }
                NodeKind.CAVE_LADDER -> drawMesh("cave_ladder", 2, 0.82f, 0.60f, 0.34f, 1f, 0.55f, 0.1f, 0.45f, 1f, node.x, ny, node.z, 1f, 0f, 0f)
                NodeKind.WILD_BERRY_BUSH -> drawMesh("crop_mature", 0, 0.54f, 0.26f, 0.68f, 1f, 0.65f, 0f, 0f, 1f, node.x, ny, node.z, 1.45f, 0f, 1f)
                NodeKind.CAMPFIRE -> drawMesh("campfire", 3, 1.0f, 0.52f, 0.16f, 1f, 0.4f, 0f, 1.25f, 0f, node.x, ny, node.z, 1f, 0f, 0f)
                NodeKind.TENT -> drawMesh("tent", 2, 0.32f, 0.64f, 0.44f, 1f, 0.75f, 0f, 0f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.CHEST -> drawMesh("chest", 2, 0.78f, 0.52f, 0.26f, 1f, 0.55f, 0.15f, 0.06f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.FESTIVAL_TOTEM -> drawMesh("festival_totem", 2, 0.96f, 0.72f, 0.24f, 1f, 0.42f, 0.25f, 0.45f + 0.2f * sin(elapsedSec * 3.5f), 1f, node.x, ny, node.z, 1f, elapsedSec * 14f, 0f)
                NodeKind.LIGHTNING_ROD -> {
                    val col = if (node.batteryReady) Triple(0.26f, 0.90f, 1.0f) else Triple(0.68f, 0.74f, 0.80f)
                    drawMesh("lightning_rod", 3, col.first, col.second, col.third, 1f, 0.25f, 0.85f, if (node.batteryReady) 0.9f else 0f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                }
                NodeKind.FURNACE -> {
                    val job = snap.activeSmelters.firstOrNull { it.nodeId == node.id }
                    val ready = job != null && job.isReady(snap.time.totalGameMinutes)
                    val em = when {
                        ready -> 1.15f
                        job != null -> 0.65f + 0.2f * sin(elapsedSec * 7f)
                        else -> 0.08f
                    }
                    drawMesh("furnace", 3, 0.52f, 0.50f, 0.54f, 1f, 0.65f, 0.2f, em, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                }
                NodeKind.GARRICK_ANVIL -> {
                    drawMesh("garrick_anvil", 3, 0.38f, 0.40f, 0.44f, 1f, 0.35f, 0.85f, 0.12f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                    drawMesh("garrick_forge_coals", 3, 1.0f, 0.42f, 0.12f, 1f, 0.4f, 0f, 1.35f + 0.35f * sin(elapsedSec * 6f), 0f, node.x, ny, node.z, 1f, 0f, 0f)
                }
                NodeKind.RUIN_PILLAR -> drawMesh("ruin_pillar", 3, 0.62f, 0.68f, 0.64f, 1f, 0.82f, 0f, 0.05f, 1f, node.x, ny, node.z, node.scale, 0f, 1f)
                NodeKind.PORTAL_GATE -> {
                    val glow = 0.65f + 0.25f * sin(elapsedSec * 3.1f)
                    val (r, g, b) = when (node.portalTarget) {
                        "CAVERN" -> Triple(0.88f, 0.36f, 1.0f)
                        "NORTHERN_PEAKS" -> Triple(0.36f, 0.88f, 1.0f)
                        else -> Triple(0.45f, 0.92f, 0.58f)
                    }
                    drawMesh("portal_gate", 3, r, g, b, 1f, 0.42f, 0.35f, glow, 1f, node.x, ny, node.z, 1f, if (abs(node.x) > 18f) 90f else 0f, 0f)
                }
                NodeKind.WILD_FLOWER -> drawMesh("forage_flower", 0, 1.0f, 0.55f, 0.78f, 1f, 0.6f, 0f, 0.12f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.MEDICINAL_HERB -> drawMesh("forage_flower", 0, 0.32f, 0.92f, 0.56f, 1f, 0.6f, 0f, 0.14f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.EDIBLE_MUSHROOM -> drawMesh("forage_mushroom", 0, 0.92f, 0.68f, 0.32f, 1f, 0.65f, 0f, 0f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                NodeKind.TOXIC_MUSHROOM -> drawMesh("forage_mushroom", 0, 0.96f, 0.22f, 0.20f, 1f, 0.50f, 0f, 0.18f, 1f, node.x, ny, node.z, 1f, 0f, 1f)
                else -> Unit
            }

            if (node.hasTapper) {
                val ready = snap.time.totalAbsoluteDay >= node.tapperReadyAbsDay
                drawMesh("tapper", 2, 0.92f, 0.70f, 0.25f, 1f, 0.3f, 0.8f, if (ready) 0.9f else 0.1f, 0f, node.x, ny, node.z, node.scale, 0f, 0f)
            }
        }
    }

    fun renderCombatEntities(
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

        for (m in snap.activeMonsters) {
            if (!m.isAlive) continue
            val my = HomesteadWorld.terrainHeightAt(m.x, m.z, snap.activeZone)
            if (!frustum.isSphereVisible(m.x, my + 0.9f, m.z, 1.8f)) continue

            val arch = ExplorationCatalog.monsters[m.kind]
            val hex = arch?.colorHex ?: 0xFF5CE08E
            val scale = arch?.scale ?: 1f
            val hit = m.hitFlashSec > 0f
            val r = if (hit) 1.0f else ((hex shr 16) and 0xFF) / 255f
            val g = if (hit) 0.22f else ((hex shr 8) and 0xFF) / 255f
            val b = if (hit) 0.22f else (hex and 0xFF) / 255f

            val meshId = when (m.kind) {
                MonsterKind.GREEN_SLIME, MonsterKind.BLUE_SLIME, MonsterKind.GOLDEN_SLIME, MonsterKind.CAVE_BUG -> "monster_slime"
                MonsterKind.ICE_BAT, MonsterKind.FIRE_BAT -> "monster_bat"
                MonsterKind.STONE_GOLEM -> "monster_golem"
                MonsterKind.MINI_DRAGON -> "monster_dragon"
                else -> "monster_humanoid"
            }
            val bob = when (meshId) {
                "monster_bat", "monster_dragon" -> 0.28f + sin(elapsedSec * 7.5f + m.x) * 0.22f
                "monster_slime" -> abs(sin(elapsedSec * 4.5f + m.z)) * 0.25f
                else -> 0f
            }

            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, m.x, my + bob, m.z)
            Matrix.rotateM(modelM, 0, m.yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelM, 0, scale, scale, scale)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, r, g, b, 1f)
            GLES30.glUniform4f(uMat, 0.55f, 0.1f, if (hit) 0.95f else 0.15f, 0f)
            meshes.getOrBuild(meshId).draw()

            if (m.id == snap.lockOnTargetId) {
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, m.x, my + 0.04f, m.z)
                Matrix.rotateM(modelM, 0, elapsedSec * 90f, 0f, 1f, 0f)
                Matrix.scaleM(modelM, 0, scale * 1.1f, 1f, scale * 1.1f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
                GLES30.glUniform4f(uBaseColor, 1f, 0.35f, 0.25f, 1f)
                GLES30.glUniform4f(uMat, 0.3f, 0f, 1.1f, 0f)
                meshes.getOrBuild("lock_on_ring").draw()
            }
        }

        val cube = meshes.getOrBuild("unit_cube")
        for (arr in snap.activeArrows) {
            if (!frustum.isSphereVisible(arr.x, arr.y, arr.z, 1.0f)) continue
            val yaw = Math.toDegrees(atan2(arr.vx.toDouble(), arr.vz.toDouble())).toFloat()
            Matrix.setIdentityM(modelM, 0)
            Matrix.translateM(modelM, 0, arr.x, arr.y, arr.z)
            Matrix.rotateM(modelM, 0, yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelM, 0, 0.08f, 0.08f, 0.65f)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
            GLES30.glUniform4f(uBaseColor, 0.96f, 0.84f, 0.45f, 1f)
            GLES30.glUniform4f(uMat, 0.3f, 0.6f, 0.65f, 0f)
            cube.draw()
        }
    }

    private data class OreTint(val r: Float, val g: Float, val b: Float, val emissive: Float)

    private fun oreTint(ore: String): OreTint = when (ore) {
        "copper_ore" -> OreTint(0.84f, 0.48f, 0.26f, 0.25f)
        "coal" -> OreTint(0.22f, 0.24f, 0.26f, 0.05f)
        "iron_ore" -> OreTint(0.68f, 0.74f, 0.80f, 0.18f)
        "silver_ore" -> OreTint(0.88f, 0.94f, 1.0f, 0.32f)
        "gold_ore" -> OreTint(1.0f, 0.80f, 0.24f, 0.42f)
        "iridium_ore" -> OreTint(0.75f, 0.42f, 1.0f, 0.65f)
        "aquamarine" -> OreTint(0.30f, 0.88f, 0.96f, 0.55f)
        "amethyst" -> OreTint(0.76f, 0.46f, 0.98f, 0.55f)
        "topaz" -> OreTint(1.0f, 0.74f, 0.18f, 0.55f)
        "emerald" -> OreTint(0.32f, 0.92f, 0.56f, 0.60f)
        "ruby" -> OreTint(0.96f, 0.26f, 0.30f, 0.60f)
        "diamond" -> OreTint(0.86f, 0.98f, 1.0f, 0.75f)
        else -> OreTint(0.55f, 0.56f, 0.58f, 0f)
    }
}
