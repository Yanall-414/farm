package com.example.simulation

import com.example.domain.FarmTileState
import com.example.domain.NodeKind
import com.example.domain.WorldNode
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1:1 Metric Homestead World (1.0 unit = 1.0 meter).
 * Human height = 1.75m, Farmhouse = 7.5x6.0x4.2m, Farm grid cell = 1.2x1.2m.
 */
object HomesteadWorld {
    const val CELL_SIZE_METERS = 1.2f
    const val GRID_MIN_X = -5
    const val GRID_MAX_X = 4
    const val GRID_MIN_Z = -2
    const val GRID_MAX_Z = 5

    // Key landmark coordinates (meters)
    const val FARMHOUSE_X = -9.5f
    const val FARMHOUSE_Z = -12.0f
    const val FARMHOUSE_W = 7.5f
    const val FARMHOUSE_D = 6.0f
    const val FARMHOUSE_DOOR_X = -9.5f
    const val FARMHOUSE_DOOR_Z = -8.4f

    const val SHIPPING_BIN_X = -4.2f
    const val SHIPPING_BIN_Z = -10.2f

    const val WELL_X = 4.5f
    const val WELL_Z = -9.5f

    const val MARKET_X = 11.5f
    const val MARKET_Z = -10.5f

    const val RIVER_CENTER_X = 18.5f
    const val RIVER_HALF_WIDTH = 2.6f

    const val PUDDLE_X = -15.0f
    const val PUDDLE_Z = 5.5f

    const val WORLD_HALF_EXTENT = 29.0f

    fun terrainHeightAt(x: Float, z: Float): Float {
        // Riverbank carving on the east side
        val distToRiver = kotlin.math.abs(x - RIVER_CENTER_X)
        if (distToRiver < RIVER_HALF_WIDTH + 1.8f) {
            val t = ((RIVER_HALF_WIDTH + 1.8f - distToRiver) / 2.2f).coerceIn(0f, 1f)
            return -2.0f * t
        }
        // Gentle perimeter valley hills beyond 20m
        val radial = sqrt(x * x + z * z)
        val valleyRise = ((radial - 20f).coerceAtLeast(0f) * 0.38f).coerceAtMost(6.0f)
        // Subtle natural meadow undulation outside the leveled farm grid
        val inFarmRect = x in -8f..7f && z in -5f..8f
        val meadowWave = if (inFarmRect) 0f else (sin(x * 0.17f) * cos(z * 0.19f) * 0.22f)
        return valleyRise + meadowWave
    }

    fun isFarmCellValid(gx: Int, gz: Int): Boolean =
        gx in GRID_MIN_X..GRID_MAX_X && gz in GRID_MIN_Z..GRID_MAX_Z

    fun worldToGrid(x: Float, z: Float): Pair<Int, Int> {
        val gx = floor(x / CELL_SIZE_METERS).toInt()
        val gz = floor(z / CELL_SIZE_METERS).toInt()
        return gx to gz
    }

    fun gridCenterWorld(gx: Int, gz: Int): Pair<Float, Float> =
        (gx + 0.5f) * CELL_SIZE_METERS to (gz + 0.5f) * CELL_SIZE_METERS

    fun defaultFarmTiles(): Map<String, FarmTileState> {
        val map = linkedMapOf<String, FarmTileState>()
        // Pre-till 4 neat starter plots so the farm looks inviting right at spawn
        for (gx in -1..0) {
            for (gz in 0..1) {
                val tile = FarmTileState(gx, gz, tilled = true, watered = false)
                map[tile.key] = tile
            }
        }
        return map
    }

    fun defaultWorldNodes(): List<WorldNode> = listOf(
        WorldNode("oak_1", NodeKind.OAK_TREE, -16.5f, -6.0f, 4, 4, 1.05f),
        WorldNode("oak_2", NodeKind.OAK_TREE, -19.0f, 2.0f, 4, 4, 0.92f),
        WorldNode("pine_1", NodeKind.PINE_TREE, -14.0f, 12.5f, 4, 4, 1.10f),
        WorldNode("pine_2", NodeKind.PINE_TREE, 9.5f, 13.0f, 4, 4, 0.98f),
        WorldNode("oak_3", NodeKind.OAK_TREE, 12.0f, 3.0f, 4, 4, 1.0f),
        WorldNode("pine_3", NodeKind.PINE_TREE, -3.5f, 15.0f, 4, 4, 1.15f),
        WorldNode("stone_1", NodeKind.STONE_BOULDER, 8.5f, -2.5f, 3, 3, 1.0f),
        WorldNode("stone_2", NodeKind.STONE_BOULDER, -11.5f, 9.0f, 3, 3, 0.9f),
        WorldNode("copper_1", NodeKind.COPPER_NODE, 11.8f, 9.2f, 4, 4, 1.0f),
        WorldNode("copper_2", NodeKind.COPPER_NODE, -17.5f, 14.0f, 4, 4, 1.0f),
        WorldNode("berry_1", NodeKind.WILD_BERRY_BUSH, -10.5f, 2.5f, 1, 1, 1.0f),
        WorldNode("berry_2", NodeKind.WILD_BERRY_BUSH, 8.8f, 5.8f, 1, 1, 1.0f),
        WorldNode("berry_3", NodeKind.WILD_BERRY_BUSH, 2.5f, 12.8f, 1, 1, 1.0f),
        WorldNode("campfire_home", NodeKind.CAMPFIRE, -2.5f, -5.8f, 999, 999, 1.0f),
    )

    fun resolveCollision(
        targetX: Float,
        targetZ: Float,
        nodes: List<WorldNode>,
        radius: Float = 0.38f,
    ): Pair<Float, Float> {
        var x = targetX.coerceIn(-WORLD_HALF_EXTENT, WORLD_HALF_EXTENT)
        var z = targetZ.coerceIn(-WORLD_HALF_EXTENT, WORLD_HALF_EXTENT)

        // Prevent walking into deep river water
        if (x > RIVER_CENTER_X - RIVER_HALF_WIDTH + 0.4f && x < RIVER_CENTER_X + RIVER_HALF_WIDTH) {
            x = RIVER_CENTER_X - RIVER_HALF_WIDTH + 0.4f
        }

        // Farmhouse AABB (7.5m x 6.0m centered at FARMHOUSE_X, FARMHOUSE_Z)
        val halfW = FARMHOUSE_W * 0.5f + radius
        val halfD = FARMHOUSE_D * 0.5f + radius
        if (x in (FARMHOUSE_X - halfW)..(FARMHOUSE_X + halfW) &&
            z in (FARMHOUSE_Z - halfD)..(FARMHOUSE_Z + halfD)
        ) {
            val dxLeft = kotlin.math.abs(x - (FARMHOUSE_X - halfW))
            val dxRight = kotlin.math.abs((FARMHOUSE_X + halfW) - x)
            val dzTop = kotlin.math.abs(z - (FARMHOUSE_Z - halfD))
            val dzBottom = kotlin.math.abs((FARMHOUSE_Z + halfD) - z)
            when (minOf(dxLeft, dxRight, dzTop, dzBottom)) {
                dxLeft -> x = FARMHOUSE_X - halfW
                dxRight -> x = FARMHOUSE_X + halfW
                dzTop -> z = FARMHOUSE_Z - halfD
                else -> z = FARMHOUSE_Z + halfD
            }
        }

        // Market Stall AABB (4.5m x 3.2m)
        if (x in (MARKET_X - 2.4f)..(MARKET_X + 2.4f) && z in (MARKET_Z - 1.9f)..(MARKET_Z + 1.9f)) {
            z = MARKET_Z + 1.9f
        }

        // Well cylinder (0.7m radius)
        pushOutCircle(x, z, WELL_X, WELL_Z, 0.72f + radius)?.let {
            x = it.first; z = it.second
        }

        // Active world resource nodes & tents
        for (node in nodes) {
            if (!node.isActive) continue
            val nodeR = when (node.kind) {
                NodeKind.OAK_TREE, NodeKind.PINE_TREE -> 0.48f
                NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE -> 0.62f
                NodeKind.TENT -> 1.10f
                NodeKind.CAMPFIRE -> 0.45f
                NodeKind.WILD_BERRY_BUSH -> 0.40f
            }
            pushOutCircle(x, z, node.x, node.z, nodeR + radius)?.let {
                x = it.first; z = it.second
            }
        }
        return x to z
    }

    private fun pushOutCircle(px: Float, pz: Float, cx: Float, cz: Float, minDist: Float): Pair<Float, Float>? {
        val dx = px - cx
        val dz = pz - cz
        val d2 = dx * dx + dz * dz
        if (d2 >= minDist * minDist || d2 < 1e-6f) return null
        val d = sqrt(d2)
        val scale = minDist / d
        return (cx + dx * scale) to (cz + dz * scale)
    }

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
