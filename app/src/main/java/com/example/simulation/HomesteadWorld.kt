package com.example.simulation

import com.example.domain.FarmTileState
import com.example.domain.FruitTreeState
import com.example.domain.NodeKind
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * 1:1 Metric World helpers (1.0 unit = 1.0 meter).
 */
object HomesteadWorld {
    const val CELL_SIZE_METERS = 1.2f
    const val GRID_MIN_X = -5
    const val GRID_MAX_X = 4
    const val GRID_MIN_Z = -2
    const val GRID_MAX_Z = 5

    const val FARMHOUSE_X = -9.5f
    const val FARMHOUSE_Z = -12.0f
    const val FARMHOUSE_W = 7.5f
    const val FARMHOUSE_D = 6.0f
    const val FARMHOUSE_DOOR_X = -9.5f
    const val FARMHOUSE_DOOR_Z = -8.4f

    const val MAILBOX_X = -5.4f
    const val MAILBOX_Z = -8.6f

    const val GREENHOUSE_CENTER_X = -10.2f
    const val GREENHOUSE_CENTER_Z = 4.8f

    const val SHIPPING_BIN_X = -4.2f
    const val SHIPPING_BIN_Z = -10.2f

    const val WELL_X = 4.5f
    const val WELL_Z = -9.5f

    const val MARKET_X = 11.5f
    const val MARKET_Z = -10.5f

    const val RIVER_CENTER_X = 18.5f
    const val RIVER_HALF_WIDTH = 2.6f

    const val PUDDLE_X = -17.5f
    const val PUDDLE_Z = 7.0f

    const val WORLD_HALF_EXTENT = 29.0f

    fun terrainHeightAt(x: Float, z: Float, zone: ZoneId = ZoneId.HOMESTEAD): Float =
        ZoneWorldBuilder.terrainHeightAt(zone, x, z)

    fun isGreenhouseCell(gx: Int, gz: Int): Boolean =
        gx in -11..-7 && gz in 2..5

    fun isFarmCellValid(gx: Int, gz: Int, greenhouseRestored: Boolean = false): Boolean =
        (gx in GRID_MIN_X..GRID_MAX_X && gz in GRID_MIN_Z..GRID_MAX_Z) ||
            (greenhouseRestored && isGreenhouseCell(gx, gz))

    fun worldToGrid(x: Float, z: Float): Pair<Int, Int> =
        floor(x / CELL_SIZE_METERS).toInt() to floor(z / CELL_SIZE_METERS).toInt()

    fun gridCenterWorld(gx: Int, gz: Int): Pair<Float, Float> =
        (gx + 0.5f) * CELL_SIZE_METERS to (gz + 0.5f) * CELL_SIZE_METERS

    fun defaultFarmTiles(): Map<String, FarmTileState> {
        val map = linkedMapOf<String, FarmTileState>()
        for (gx in -1..0) {
            for (gz in 0..1) {
                val tile = FarmTileState(gx, gz, tilled = true, watered = false)
                map[tile.key] = tile
            }
        }
        return map
    }

    fun defaultWorldNodes(): List<WorldNode> = listOf(
        WorldNode("home_gate_town", NodeKind.PORTAL_GATE, -26.0f, 0f, 999, 999, portalTarget = "WILLOW_TOWN"),
        WorldNode("home_gate_woods", NodeKind.PORTAL_GATE, 0f, 25.5f, 999, 999, portalTarget = "MISTY_WOODS"),
        WorldNode("oak_1", NodeKind.OAK_TREE, -16.5f, -6.0f, 4, 4, 1.05f),
        WorldNode("oak_2", NodeKind.OAK_TREE, -19.5f, 2.0f, 4, 4, 0.92f),
        WorldNode("pine_1", NodeKind.PINE_TREE, -14.0f, 12.5f, 4, 4, 1.10f),
        WorldNode("pine_2", NodeKind.PINE_TREE, 9.5f, 13.0f, 4, 4, 0.98f),
        WorldNode("oak_3", NodeKind.OAK_TREE, 12.0f, 3.0f, 4, 4, 1.0f),
        WorldNode("pine_3", NodeKind.PINE_TREE, -3.5f, 15.0f, 4, 4, 1.15f),
        WorldNode("stone_1", NodeKind.STONE_BOULDER, 8.5f, -2.5f, 3, 3, 1.0f),
        WorldNode("stone_2", NodeKind.STONE_BOULDER, -15.5f, 9.8f, 3, 3, 0.9f),
        WorldNode("copper_1", NodeKind.COPPER_NODE, 11.8f, 9.2f, 4, 4, 1.0f),
        WorldNode("copper_2", NodeKind.COPPER_NODE, -17.5f, 14.0f, 4, 4, 1.0f),
        WorldNode("berry_1", NodeKind.WILD_BERRY_BUSH, -16.2f, 2.2f, 1, 1, 1.0f),
        WorldNode("berry_2", NodeKind.WILD_BERRY_BUSH, 8.8f, 5.8f, 1, 1, 1.0f),
        WorldNode("berry_3", NodeKind.WILD_BERRY_BUSH, 2.5f, 12.8f, 1, 1, 1.0f),
        WorldNode("campfire_home", NodeKind.CAMPFIRE, -2.5f, -5.8f, 999, 999, 1.0f),
        WorldNode("flower_1", NodeKind.WILD_FLOWER, -13.0f, -2.0f, 1, 1, 1.0f),
        WorldNode("herb_1", NodeKind.MEDICINAL_HERB, -8.5f, 11.0f, 1, 1, 1.0f),
        WorldNode("home_ranch_sign", NodeKind.RANCH_SIGN, LivestockManager.RANCH_SIGN_X, LivestockManager.RANCH_SIGN_Z, 999, 999, 1.0f),
        WorldNode("home_fishing_river", NodeKind.FISHING_SPOT, 15.0f, 2.5f, 999, 999, 1.0f, portalTarget = "RIVER"),
    )

    fun resolveCollision(
        targetX: Float,
        targetZ: Float,
        nodes: List<WorldNode>,
        farmTiles: Map<String, FarmTileState> = emptyMap(),
        fruitTrees: List<FruitTreeState> = emptyList(),
        zone: ZoneId = ZoneId.HOMESTEAD,
        radius: Float = 0.38f,
        greenhouseRestored: Boolean = false,
    ): Pair<Float, Float> =
        ZoneWorldBuilder.resolveCollision(zone, targetX, targetZ, nodes, farmTiles, fruitTrees, radius, greenhouseRestored)

    fun targetCellInFront(px: Float, pz: Float, yawDeg: Float): Pair<Int, Int> {
        val rad = Math.toRadians(yawDeg.toDouble())
        val lookX = px + sin(rad).toFloat() * 1.15f
        val lookZ = pz + cos(rad).toFloat() * 1.15f
        return worldToGrid(lookX, lookZ)
    }

    fun distance(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2
        val dz = z1 - z2
        return sqrt(dx * dx + dz * dz)
    }
}
