package com.example.simulation

import com.example.domain.CropCatalog
import com.example.domain.FarmTileState
import com.example.domain.FruitTreeState
import com.example.domain.NodeKind
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

object ZoneWorldBuilder {
    const val HOT_SPRING_X = -10.0f
    const val HOT_SPRING_Z = 6.0f
    const val HOT_SPRING_RADIUS = 4.6f

    const val MOUNTAIN_LAKE_X = 12.0f
    const val MOUNTAIN_LAKE_Z = 10.0f
    const val MOUNTAIN_LAKE_RADIUS = 5.0f

    const val GARRICK_ANVIL_X = 15.8f
    const val GARRICK_ANVIL_Z = 6.8f

    const val CAVERN_GATE_X = 8.0f
    const val CAVERN_GATE_Z = 16.0f

    const val ARTHUR_DOOR_X = -13.0f
    const val ARTHUR_DOOR_Z = 7.6f
    const val GARRICK_DOOR_X = 12.0f
    const val GARRICK_DOOR_Z = 7.1f
    const val CLARA_DOOR_X = -13.5f
    const val CLARA_DOOR_Z = -6.8f
    const val ROWAN_DOOR_X = 13.0f
    const val ROWAN_DOOR_Z = -6.8f
    const val MAYA_DOOR_X = -2.5f
    const val MAYA_DOOR_Z = 12.2f
    const val LYNDA_DOOR_X = -15.2f
    const val LYNDA_DOOR_Z = 2.0f
    const val TOWN_FESTIVAL_TOTEM_X = 0.0f
    const val TOWN_FESTIVAL_TOTEM_Z = 8.2f

    fun spawnPointFor(zone: ZoneId, fromZone: ZoneId? = null): Pair<Float, Float> = when (zone) {
        ZoneId.HOMESTEAD -> when (fromZone) {
            ZoneId.WILLOW_TOWN -> -22.5f to 0f
            ZoneId.MISTY_WOODS -> 0f to 22.0f
            else -> -4.0f to -6.0f
        }
        ZoneId.WILLOW_TOWN -> when (fromZone) {
            ZoneId.MISTY_WOODS -> 0f to 21.5f
            ZoneId.NORTHERN_PEAKS -> 21.5f to 0f
            else -> -21.0f to 0f
        }
        ZoneId.MISTY_WOODS -> when (fromZone) {
            ZoneId.WILLOW_TOWN -> -21.0f to 0f
            ZoneId.NORTHERN_PEAKS -> 0f to 21.5f
            else -> 0f to -21.5f
        }
        ZoneId.NORTHERN_PEAKS -> when (fromZone) {
            ZoneId.CAVERN -> 8.0f to 11.8f
            else -> 0f to -21.0f
        }
        ZoneId.CAVERN -> 0f to -11.0f
    }

    fun zoneHalfExtent(zone: ZoneId): Float = when (zone) {
        ZoneId.CAVERN -> 15.5f
        else -> 29.0f
    }

    fun terrainHeightAt(zone: ZoneId, x: Float, z: Float): Float = when (zone) {
        ZoneId.HOMESTEAD -> {
            val distToRiver = abs(x - HomesteadWorld.RIVER_CENTER_X)
            if (distToRiver < HomesteadWorld.RIVER_HALF_WIDTH + 1.8f) {
                val t = ((HomesteadWorld.RIVER_HALF_WIDTH + 1.8f - distToRiver) / 2.2f).coerceIn(0f, 1f)
                -2.0f * t
            } else {
                val radial = sqrt(x * x + z * z)
                val valleyRise = ((radial - 20f).coerceAtLeast(0f) * 0.38f).coerceAtMost(6.0f)
                val inFarmRect = (x in -8f..7f && z in -5f..8f) || (x in -14f..-6.5f && z in 1.5f..8f)
                val meadowWave = if (inFarmRect) 0f else (sin(x * 0.17f) * cos(z * 0.19f) * 0.22f)
                valleyRise + meadowWave
            }
        }
        ZoneId.WILLOW_TOWN -> {
            val radial = sqrt(x * x + z * z)
            ((radial - 22f).coerceAtLeast(0f) * 0.45f).coerceAtMost(4.5f)
        }
        ZoneId.MISTY_WOODS -> {
            val base = sin(x * 0.14f) * cos(z * 0.12f) * 1.15f + sin((x + z) * 0.08f) * 0.85f
            val templeFlat = exp(-((x * x + (z - 8f) * (z - 8f)) / 42f))
            base * (1f - templeFlat * 0.85f)
        }
        ZoneId.NORTHERN_PEAKS -> {
            val northClimb = ((z + 25f) / 50f).coerceIn(0f, 1f) * 14.0f
            val ridgeWave = (abs(sin(x * 0.15f)) * cos(z * 0.11f)).coerceAtLeast(0f) * 4.5f
            val edgeWall = ((sqrt(x * x + z * z) - 20f).coerceAtLeast(0f) * 0.9f).coerceAtMost(9.5f)
            val dxHs = x - HOT_SPRING_X; val dzHs = z - HOT_SPRING_Z
            val poolCarve = -1.6f * exp(-(dxHs * dxHs + dzHs * dzHs) / 14f)
            val dxLk = x - MOUNTAIN_LAKE_X; val dzLk = z - MOUNTAIN_LAKE_Z
            val lakeCarve = -1.7f * exp(-(dxLk * dxLk + dzLk * dzLk) / 18f)
            10.5f + northClimb + ridgeWave + edgeWall + poolCarve + lakeCarve
        }
        ZoneId.CAVERN -> 0f
    }

    fun isInHotSprings(zone: ZoneId, x: Float, z: Float): Boolean {
        if (zone != ZoneId.NORTHERN_PEAKS) return false
        val dx = x - HOT_SPRING_X; val dz = z - HOT_SPRING_Z
        return dx * dx + dz * dz <= HOT_SPRING_RADIUS * HOT_SPRING_RADIUS
    }

    fun isNearMountainLake(zone: ZoneId, x: Float, z: Float): Boolean {
        if (zone != ZoneId.NORTHERN_PEAKS) return false
        val dx = x - MOUNTAIN_LAKE_X; val dz = z - MOUNTAIN_LAKE_Z
        return dx * dx + dz * dz <= (MOUNTAIN_LAKE_RADIUS + 2.5f) * (MOUNTAIN_LAKE_RADIUS + 2.5f)
    }

    fun defaultExplorationNodes(): Map<ZoneId, List<WorldNode>> = mapOf(
        ZoneId.WILLOW_TOWN to listOf(
            WorldNode("town_gate_home", NodeKind.PORTAL_GATE, -25.0f, 0f, 999, 999, portalTarget = "HOMESTEAD"),
            WorldNode("town_gate_woods", NodeKind.PORTAL_GATE, 0f, 25.0f, 999, 999, portalTarget = "MISTY_WOODS"),
            WorldNode("town_gate_peaks", NodeKind.PORTAL_GATE, 25.0f, 0f, 999, 999, portalTarget = "NORTHERN_PEAKS"),
            WorldNode("town_garrick", NodeKind.GARRICK_ANVIL, GARRICK_ANVIL_X, GARRICK_ANVIL_Z, 999, 999),
            WorldNode("town_festival_totem", NodeKind.FESTIVAL_TOTEM, TOWN_FESTIVAL_TOTEM_X, TOWN_FESTIVAL_TOTEM_Z, 999, 999),
            WorldNode("town_oak_1", NodeKind.OAK_TREE, -20.5f, 14.0f, 4, 4, 1.0f),
            WorldNode("town_flower_1", NodeKind.WILD_FLOWER, -5.0f, 6.0f, 1, 1),
            WorldNode("town_fishing_ocean", NodeKind.FISHING_SPOT, 0f, -19.5f, 999, 999, 1.0f, portalTarget = "OCEAN_SHORE"),
        ),
        ZoneId.MISTY_WOODS to listOf(
            WorldNode("woods_gate_home", NodeKind.PORTAL_GATE, 0f, -25.0f, 999, 999, portalTarget = "HOMESTEAD"),
            WorldNode("woods_gate_town", NodeKind.PORTAL_GATE, -25.0f, 0f, 999, 999, portalTarget = "WILLOW_TOWN"),
            WorldNode("woods_gate_peaks", NodeKind.PORTAL_GATE, 0f, 25.5f, 999, 999, portalTarget = "NORTHERN_PEAKS"),
            WorldNode("woods_oak_1", NodeKind.OAK_TREE, -11f, -8f, 4, 4, 1.15f),
            WorldNode("woods_oak_2", NodeKind.OAK_TREE, 12f, -6f, 4, 4, 1.05f),
            WorldNode("woods_oak_3", NodeKind.OAK_TREE, -14f, 6f, 4, 4, 1.2f),
            WorldNode("woods_oak_4", NodeKind.OAK_TREE, 13f, 11f, 4, 4, 1.1f),
            WorldNode("woods_pine_1", NodeKind.PINE_TREE, -7f, -15f, 4, 4, 1.1f),
            WorldNode("woods_pine_2", NodeKind.PINE_TREE, 9f, -14f, 4, 4, 1.2f),
            WorldNode("woods_pine_3", NodeKind.PINE_TREE, -16f, 16f, 4, 4, 1.15f),
            WorldNode("woods_pine_4", NodeKind.PINE_TREE, 16.5f, -2f, 4, 4, 1.05f),
            WorldNode("woods_ruin_1", NodeKind.RUIN_PILLAR, -3.5f, 8.0f, 999, 999, 1.1f),
            WorldNode("woods_ruin_2", NodeKind.RUIN_PILLAR, 3.5f, 8.0f, 999, 999, 1.1f),
            WorldNode("woods_ruin_3", NodeKind.RUIN_PILLAR, 0f, 12.5f, 999, 999, 1.25f),
            WorldNode("woods_herb_1", NodeKind.MEDICINAL_HERB, -2.5f, 4.5f, 1, 1),
            WorldNode("woods_herb_2", NodeKind.MEDICINAL_HERB, 5.5f, 6.2f, 1, 1),
            WorldNode("woods_mush_1", NodeKind.EDIBLE_MUSHROOM, -8.5f, 12f, 1, 1),
            WorldNode("woods_berry_1", NodeKind.WILD_BERRY_BUSH, 6.5f, -3.5f, 1, 1),
            WorldNode("woods_fishing_river", NodeKind.FISHING_SPOT, 14.5f, 8.5f, 999, 999, 1.0f, portalTarget = "RIVER"),
        ),
        ZoneId.NORTHERN_PEAKS to listOf(
            WorldNode("peaks_gate_woods", NodeKind.PORTAL_GATE, 0f, -25.0f, 999, 999, portalTarget = "MISTY_WOODS"),
            WorldNode("peaks_gate_cavern", NodeKind.PORTAL_GATE, CAVERN_GATE_X, CAVERN_GATE_Z, 999, 999, portalTarget = "CAVERN"),
            WorldNode("peaks_maple_1", NodeKind.HARDWOOD_MAPLE, -16f, -9f, 5, 5, 1.22f),
            WorldNode("peaks_maple_2", NodeKind.HARDWOOD_MAPLE, 15f, -7f, 5, 5, 1.18f),
            WorldNode("peaks_maple_3", NodeKind.HARDWOOD_MAPLE, -18f, 14f, 5, 5, 1.25f),
            WorldNode("peaks_maple_4", NodeKind.HARDWOOD_MAPLE, 18.5f, 4f, 5, 5, 1.15f),
            WorldNode("peaks_pine_1", NodeKind.PINE_TREE, 11f, -15f, 4, 4, 1.1f),
            WorldNode("peaks_stone_1", NodeKind.STONE_BOULDER, -5f, -11f, 3, 3, 1.1f),
            WorldNode("peaks_copper_1", NodeKind.COPPER_NODE, 12f, 2f, 4, 4, 1.05f),
            WorldNode("peaks_campfire_1", NodeKind.CAMPFIRE, -4.5f, 3.0f, 999, 999, 1.0f),
            WorldNode("peaks_fishing_lake", NodeKind.FISHING_SPOT, 7.4f, 8.6f, 999, 999, 1.0f, portalTarget = "MOUNTAIN_LAKE"),
        ),
    )

    fun resolveCollision(
        zone: ZoneId,
        targetX: Float,
        targetZ: Float,
        nodes: List<WorldNode>,
        farmTiles: Map<String, FarmTileState> = emptyMap(),
        fruitTrees: List<FruitTreeState> = emptyList(),
        radius: Float = 0.38f,
        greenhouseRestored: Boolean = false,
    ): Pair<Float, Float> {
        val ext = zoneHalfExtent(zone)
        var x = targetX.coerceIn(-ext, ext)
        var z = targetZ.coerceIn(-ext, ext)

        when (zone) {
            ZoneId.HOMESTEAD -> {
                val riverEdge = HomesteadWorld.RIVER_CENTER_X - HomesteadWorld.RIVER_HALF_WIDTH - radius
                if (x > riverEdge) x = riverEdge
                resolveBox(x, z, HomesteadWorld.FARMHOUSE_X, HomesteadWorld.FARMHOUSE_Z, HomesteadWorld.FARMHOUSE_W, HomesteadWorld.FARMHOUSE_D, radius)
                    ?.let { x = it.first; z = it.second }
                resolveBox(x, z, HomesteadWorld.MARKET_X, HomesteadWorld.MARKET_Z, 4.4f, 2.6f, radius)
                    ?.let { x = it.first; z = it.second }
                pushOutCircle(x, z, HomesteadWorld.WELL_X, HomesteadWorld.WELL_Z, 0.72f + radius)?.let { x = it.first; z = it.second }
                pushOutCircle(x, z, HomesteadWorld.MAILBOX_X, HomesteadWorld.MAILBOX_Z, 0.35f + radius)?.let { x = it.first; z = it.second }
                pushOutCircle(x, z, HomesteadWorld.SHIPPING_BIN_X, HomesteadWorld.SHIPPING_BIN_Z, 0.65f + radius)?.let { x = it.first; z = it.second }
                if (greenhouseRestored) {
                    val cx = HomesteadWorld.GREENHOUSE_CENTER_X; val cz = HomesteadWorld.GREENHOUSE_CENTER_Z
                    listOf(
                        floatArrayOf(cx - 3.3f, cz, 0.36f, 5.4f),
                        floatArrayOf(cx + 3.3f, cz, 0.36f, 5.4f),
                        floatArrayOf(cx, cz - 2.7f, 6.8f, 0.36f),
                        floatArrayOf(cx - 2.25f, cz + 2.7f, 2.2f, 0.36f),
                        floatArrayOf(cx + 2.25f, cz + 2.7f, 2.2f, 0.36f),
                    ).forEach { w -> resolveBox(x, z, w[0], w[1], w[2], w[3], radius)?.let { x = it.first; z = it.second } }
                }
                for (tile in farmTiles.values) {
                    val species = CropCatalog.cropBySeed(tile.seedId) ?: continue
                    if (!species.isTrellis) continue
                    val (tx, tz) = HomesteadWorld.gridCenterWorld(tile.gx, tile.gz)
                    pushOutCircle(x, z, tx, tz, 0.45f + radius)?.let { x = it.first; z = it.second }
                }
                for (tree in fruitTrees) {
                    val (tx, tz) = HomesteadWorld.gridCenterWorld(tree.gx, tree.gz)
                    pushOutCircle(x, z, tx, tz, 0.34f + radius)?.let { x = it.first; z = it.second }
                }
            }
            ZoneId.WILLOW_TOWN -> {
                if (z < -18.5f) z = -18.5f
                val buildings = listOf(
                    floatArrayOf(-13.0f, 11.0f, 9.0f, 6.0f),   // Arthur Store
                    floatArrayOf(12.0f, 10.5f, 9.5f, 6.0f),    // Garrick Smithy
                    floatArrayOf(-13.5f, -10.5f, 10.0f, 6.5f), // Clinic
                    floatArrayOf(13.0f, -10.5f, 11.0f, 6.5f),  // Tavern
                    floatArrayOf(-2.5f, 15.5f, 8.2f, 5.5f),    // Maya Carpentry
                    floatArrayOf(-19.0f, 2.0f, 6.8f, 5.2f),    // Lynda Tailor
                )
                for (b in buildings) {
                    resolveBox(x, z, b[0], b[1], b[2], b[3], radius)?.let { x = it.first; z = it.second }
                }
            }
            ZoneId.MISTY_WOODS -> {
                if (x > 16.5f) x = 16.5f
            }
            ZoneId.NORTHERN_PEAKS -> {
                pushOutCircle(x, z, MOUNTAIN_LAKE_X, MOUNTAIN_LAKE_Z, MOUNTAIN_LAKE_RADIUS - 0.8f + radius)?.let { x = it.first; z = it.second }
            }
            ZoneId.CAVERN -> Unit
        }

        for (node in nodes) {
            if (!node.isActive) continue
            if (node.kind == NodeKind.COOP_BUILDING) {
                resolveBox(x, z, node.x, node.z, 4.5f, 4.0f, radius)?.let { x = it.first; z = it.second }
                continue
            }
            if (node.kind == NodeKind.BARN_BUILDING) {
                resolveBox(x, z, node.x, node.z, 8.5f, 6.5f, radius)?.let { x = it.first; z = it.second }
                continue
            }
            val nodeR = when (node.kind) {
                NodeKind.OAK_TREE, NodeKind.PINE_TREE, NodeKind.HARDWOOD_MAPLE -> 0.52f
                NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE, NodeKind.CAVE_ROCK, NodeKind.RUIN_PILLAR -> 0.65f
                NodeKind.TENT -> 1.10f
                NodeKind.SILO_BUILDING -> 1.35f
                NodeKind.CAMPFIRE, NodeKind.FURNACE, NodeKind.GARRICK_ANVIL, NodeKind.CHEST,
                NodeKind.CHARCOAL_KILN, NodeKind.RAIN_COLLECTOR, NodeKind.KEG,
                NodeKind.PRESERVES_JAR, NodeKind.CHEESE_PRESS, NodeKind.MAYO_MACHINE,
                NodeKind.LOOM, NodeKind.OIL_MAKER, NodeKind.CRYSTALARIUM -> 0.52f
                NodeKind.WILD_BERRY_BUSH, NodeKind.SCARECROW, NodeKind.FESTIVAL_TOTEM -> 0.42f
                NodeKind.LIGHTNING_ROD, NodeKind.RANCH_SIGN -> 0.35f
                else -> 0f
            }
            if (nodeR > 0f) {
                pushOutCircle(x, z, node.x, node.z, nodeR + radius)?.let { x = it.first; z = it.second }
            }
        }
        return x to z
    }

    private fun resolveBox(px: Float, pz: Float, bx: Float, bz: Float, w: Float, d: Float, r: Float): Pair<Float, Float>? {
        val hw = w * 0.5f + r; val hd = d * 0.5f + r
        if (px !in (bx - hw)..(bx + hw) || pz !in (bz - hd)..(bz + hd)) return null
        val dl = abs(px - (bx - hw)); val dr = abs((bx + hw) - px)
        val dt = abs(pz - (bz - hd)); val db = abs((bz + hd) - pz)
        return when (minOf(dl, dr, dt, db)) {
            dl -> (bx - hw) to pz
            dr -> (bx + hw) to pz
            dt -> px to (bz - hd)
            else -> px to (bz + hd)
        }
    }

    private fun pushOutCircle(px: Float, pz: Float, cx: Float, cz: Float, minDist: Float): Pair<Float, Float>? {
        val dx = px - cx; val dz = pz - cz
        val d2 = dx * dx + dz * dz
        if (d2 >= minDist * minDist || d2 < 1e-6f) return null
        val s = minDist / sqrt(d2)
        return (cx + dx * s) to (cz + dz * s)
    }
}
