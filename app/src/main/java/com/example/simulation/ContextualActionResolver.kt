package com.example.simulation

import com.example.domain.ContextualAction
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.ToolType
import com.example.domain.ZoneId
import kotlin.math.abs

object ContextualActionResolver {

    fun resolve(snap: GameStateSnapshot): ContextualAction {
        val def = snap.selectedItemDef
        val zone = snap.activeZone
        val nodes = snap.nodesForActiveZone()
        val dist = { x: Float, z: Float -> HomesteadWorld.distance(snap.playerX, snap.playerZ, x, z) }

        nodes.firstOrNull { it.isActive && it.kind == NodeKind.CAVE_LADDER && dist(it.x, it.z) <= 2.3f }?.let {
            return ContextualAction("Descend (F-${snap.cavernFloor + 1})", true, "DESCEND_LADDER", it.id)
        }
        nodes.firstOrNull { it.isActive && it.kind == NodeKind.PORTAL_GATE && dist(it.x, it.z) <= 2.7f }?.let { gate ->
            val label = when (gate.portalTarget) {
                "CAVERN" -> "Cavern Elevator"
                "WILLOW_TOWN" -> "To Willow Town"
                "MISTY_WOODS" -> "To Misty Woods"
                "NORTHERN_PEAKS" -> if (zone == ZoneId.CAVERN) "Exit Cavern" else "To Northern Peaks"
                else -> "To Homestead"
            }
            return ContextualAction(label, true, "USE_PORTAL", gate.portalTarget)
        }
        nodes.firstOrNull { it.isActive && it.kind == NodeKind.GARRICK_ANVIL && dist(it.x, it.z) <= 3.0f }?.let {
            return ContextualAction("Garrick's Smithy", true, "OPEN_SMITHY")
        }
        nodes.firstOrNull { it.isActive && it.kind == NodeKind.TENT && dist(it.x, it.z) <= 2.4f }?.let {
            return ContextualAction("Sleep (Tent)", true, "SLEEP_TENT", it.id)
        }
        nodes.firstOrNull {
            it.isActive && it.hasTapper && snap.time.totalAbsoluteDay >= it.tapperReadyAbsDay && dist(it.x, it.z) <= 2.7f
        }?.let { return ContextualAction("Collect Tap", true, "COLLECT_TAP", it.id) }

        nodes.firstOrNull { it.isActive && it.kind == NodeKind.FURNACE && dist(it.x, it.z) <= 2.4f }?.let { furn ->
            val job = snap.activeSmelters.firstOrNull { s -> s.nodeId == furn.id }
            return if (job != null && job.isReady(snap.time.totalGameMinutes)) {
                ContextualAction("Collect Bar", true, "COLLECT_SMELT", furn.id)
            } else ContextualAction("Use Furnace", true, "OPEN_SMELTER", furn.id)
        }

        if (def?.toolType == ToolType.WEAPON || def?.toolType == ToolType.BOW) {
            return ContextualAction(if (def.toolType == ToolType.BOW) "Shoot Bow" else "Attack", true, "WEAPON_ATTACK")
        }

        if (zone == ZoneId.HOMESTEAD) {
            resolveHomesteadPrompt(snap, dist)?.let { return it }
        }

        val toolLocked = def?.toolType != null && snap.pendingToolUpgrade?.toolType == def.toolType
        if (toolLocked) return ContextualAction("At Smithy (2d)", false, "NONE")

        when (def?.toolType) {
            ToolType.HOE -> if (zone == ZoneId.HOMESTEAD) {
                val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
                if (HomesteadWorld.isFarmCellValid(gx, gz)) return ContextualAction("Till Soil", true, "TILL_SOIL")
            }
            ToolType.WATERING_CAN -> if (zone == ZoneId.HOMESTEAD) {
                val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
                if (HomesteadWorld.isFarmCellValid(gx, gz) && snap.farmTiles["${gx}_$gz"]?.tilled == true) {
                    return ContextualAction("Water Tile", true, "WATER_SOIL")
                }
            }
            ToolType.AXE -> nodes.firstOrNull {
                it.isActive && it.kind in setOf(NodeKind.OAK_TREE, NodeKind.PINE_TREE, NodeKind.HARDWOOD_MAPLE) && dist(it.x, it.z) <= 2.7f
            }?.let { return ContextualAction("Chop Tree", true, "HIT_NODE", it.id) }
            ToolType.PICKAXE -> nodes.firstOrNull {
                it.isActive && it.kind in setOf(NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE, NodeKind.CAVE_ROCK) && dist(it.x, it.z) <= 2.6f
            }?.let { return ContextualAction("Mine Rock", true, "HIT_NODE", it.id) }
            ToolType.CANTEEN -> return ContextualAction("Drink", true, "CONSUME_ITEM")
            ToolType.LANTERN -> return ContextualAction(if (snap.isLanternLit) "Lantern Off" else "Lantern On", true, "TOGGLE_LANTERN")
            else -> {}
        }

        if (def?.id == "tapper") {
            nodes.firstOrNull {
                it.isActive && !it.hasTapper && it.kind in setOf(NodeKind.OAK_TREE, NodeKind.PINE_TREE, NodeKind.HARDWOOD_MAPLE) && dist(it.x, it.z) <= 2.7f
            }?.let { return ContextualAction("Attach Tapper", true, "ATTACH_TAPPER", it.id) }
        }
        if (zone == ZoneId.HOMESTEAD) {
            val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
            val tile = snap.farmTiles["${gx}_$gz"]
            if (def?.category == ItemCategory.FERTILIZER && tile?.tilled == true && tile.fertilizer.name == "NONE") {
                return ContextualAction("Fertilize", true, "FERTILIZE_TILE")
            }
            if (def?.category == ItemCategory.SEED && tile?.tilled == true && tile.seedId == null) {
                return ContextualAction("Plant Seed", true, "PLANT_SEED")
            }
            if (def?.category == ItemCategory.SAPLING && HomesteadWorld.isFarmCellValid(gx, gz)) {
                return ContextualAction("Plant Sapling", true, "PLANT_SAPLING")
            }
        }
        if (def?.id == "camping_tent" && zone != ZoneId.CAVERN && zone != ZoneId.WILLOW_TOWN) return ContextualAction("Pitch Tent", true, "PITCH_TENT")
        if (def?.id == "campfire_kit") return ContextualAction("Light Campfire", true, "PLACE_CAMPFIRE")
        if (def?.id == "lightning_rod" && zone == ZoneId.HOMESTEAD) return ContextualAction("Place Rod", true, "PLACE_LIGHTNING_ROD")
        if (def?.id == "furnace" && zone == ZoneId.HOMESTEAD) return ContextualAction("Place Furnace", true, "PLACE_FURNACE")
        if (def?.vitalEffects != null || (def?.armorTierGranted ?: 0) > 0) return ContextualAction("Use ${def?.name}", true, "CONSUME_ITEM")

        nodes.firstOrNull {
            it.isActive && it.kind in setOf(NodeKind.WILD_BERRY_BUSH, NodeKind.WILD_FLOWER, NodeKind.MEDICINAL_HERB, NodeKind.EDIBLE_MUSHROOM, NodeKind.TOXIC_MUSHROOM) &&
                dist(it.x, it.z) <= 2.3f
        }?.let { return ContextualAction("Forage", true, "HIT_NODE", it.id) }

        return ContextualAction("Interact", false, "NONE")
    }

    private fun resolveHomesteadPrompt(snap: GameStateSnapshot, dist: (Float, Float) -> Float): ContextualAction? {
        val def = snap.selectedItemDef
        if (dist(HomesteadWorld.FARMHOUSE_DOOR_X, HomesteadWorld.FARMHOUSE_DOOR_Z) <= 2.4f) return ContextualAction("Sleep (Home)", true, "SLEEP_HOME")
        if (dist(HomesteadWorld.MARKET_X, HomesteadWorld.MARKET_Z) <= 3.3f) return ContextualAction("Outpost Shop", true, "OPEN_MARKET")
        if (dist(HomesteadWorld.WELL_X, HomesteadWorld.WELL_Z) <= 2.4f) return ContextualAction("Drink & Refill", true, "REFILL_WELL")
        if (abs(snap.playerX - HomesteadWorld.RIVER_CENTER_X) <= HomesteadWorld.RIVER_HALF_WIDTH + 1.8f) {
            return if (snap.time.season == Season.WINTER && !snap.riverIceBroken) {
                if (def?.toolType == ToolType.PICKAXE) ContextualAction("Break Ice", true, "BREAK_RIVER_ICE")
                else ContextualAction("Frozen (Pick)", false, "NONE")
            } else ContextualAction("River Water", true, "REFILL_RIVER")
        }
        if (dist(HomesteadWorld.PUDDLE_X, HomesteadWorld.PUDDLE_Z) <= 2.0f) {
            return if (snap.time.season == Season.WINTER) ContextualAction("Puddle Frozen", false, "NONE")
            else ContextualAction("Drink Puddle?", true, "DRINK_PUDDLE")
        }
        if (dist(HomesteadWorld.SHIPPING_BIN_X, HomesteadWorld.SHIPPING_BIN_Z) <= 2.2f &&
            def != null && def.basePrice > 0 && def.category !in setOf(ItemCategory.TOOL, ItemCategory.GEAR, ItemCategory.WEAPON)
        ) return ContextualAction("Ship ${def.name}", true, "SHIP_BIN")

        snap.worldNodes.firstOrNull { it.isActive && it.kind == NodeKind.LIGHTNING_ROD && it.batteryReady && dist(it.x, it.z) <= 2.4f }?.let {
            return ContextualAction("Collect Battery", true, "COLLECT_BATTERY", it.id)
        }
        snap.fruitTrees.firstOrNull { tree ->
            tree.fruitReady && HomesteadWorld.gridCenterWorld(tree.gx, tree.gz).let { (tx, tz) -> dist(tx, tz) <= 2.3f }
        }?.let { return ContextualAction("Pick Fruit", true, "HARVEST_TREE", it.id) }

        val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        if (snap.farmTiles["${gx}_$gz"]?.readyToHarvest == true) return ContextualAction("Harvest Crop", true, "HARVEST_CROP")
        return null
    }
}
