package com.example.simulation

import com.example.domain.ContextualAction
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.MachineKind
import com.example.domain.NodeKind
import com.example.domain.NpcCatalog
import com.example.domain.Season
import com.example.domain.ToolType
import com.example.domain.ZoneId
import kotlin.math.abs

object ContextualActionResolver {

    private val machineNodeKinds = setOf(
        NodeKind.CHARCOAL_KILN, NodeKind.RAIN_COLLECTOR, NodeKind.KEG,
        NodeKind.PRESERVES_JAR, NodeKind.CHEESE_PRESS, NodeKind.MAYO_MACHINE,
        NodeKind.LOOM, NodeKind.OIL_MAKER, NodeKind.CRYSTALARIUM,
    )

    private val reclaimableNodeKinds = machineNodeKinds + setOf(
        NodeKind.CHEST, NodeKind.SPRINKLER_BASIC, NodeKind.SPRINKLER_QUALITY,
        NodeKind.SPRINKLER_IRIDIUM, NodeKind.SCARECROW, NodeKind.SNARE_TRAP,
        NodeKind.CAMPFIRE, NodeKind.TENT, NodeKind.LIGHTNING_ROD, NodeKind.FURNACE,
    )

    private val placeableTechIds = setOf(
        "chest", "sprinkler_basic", "sprinkler_quality", "sprinkler_iridium", "scarecrow",
        "snare_trap", "charcoal_kiln", "rain_collector", "keg", "preserves_jar",
        "cheese_press", "mayo_machine", "loom", "oil_maker", "crystalarium",
    )

    fun resolve(snap: GameStateSnapshot): ContextualAction {
        val base = resolvePrimary(snap)
        if (base.secondaryLabel != null) return base
        val nodes = snap.nodesForActiveZone()
        val reclaim = nodes.firstOrNull {
            it.isActive && it.kind in reclaimableNodeKinds &&
                HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 2.3f
        }
        return if (reclaim != null) {
            base.copy(secondaryLabel = "Pick Up", secondaryTargetKind = "PICK_UP_NODE", secondaryTargetId = reclaim.id)
        } else base
    }

    private fun resolvePrimary(snap: GameStateSnapshot): ContextualAction {
        val def = snap.selectedItemDef
        val zone = snap.activeZone
        val nodes = snap.nodesForActiveZone()
        val dist = { x: Float, z: Float -> HomesteadWorld.distance(snap.playerX, snap.playerZ, x, z) }

        if (zone == ZoneId.WILLOW_TOWN) {
            val fest = snap.festivalState
            if (fest != null && fest.eggHuntRunning && !fest.completedToday) {
                fest.eggTargets.firstOrNull { !it.collected && dist(it.x, it.z) <= 2.2f }?.let { egg ->
                    return ContextualAction("Grab Egg", true, "COLLECT_EGG", egg.id)
                }
            }
        }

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
        nodes.firstOrNull { it.isActive && it.kind == NodeKind.GARRICK_ANVIL && dist(it.x, it.z) <= 2.8f }?.let {
            return ContextualAction("Garrick's Smithy", true, "OPEN_SMITHY")
        }
        nodes.firstOrNull { it.isActive && it.kind == NodeKind.FESTIVAL_TOTEM && dist(it.x, it.z) <= 2.6f }?.let {
            return ContextualAction("Town Festival", true, "OPEN_FESTIVAL")
        }

        if (zone == ZoneId.WILLOW_TOWN) {
            if (dist(ZoneWorldBuilder.ARTHUR_DOOR_X, ZoneWorldBuilder.ARTHUR_DOOR_Z) <= 2.4f) {
                return ContextualAction("Arthur's Store", true, "OPEN_MARKET")
            }
            if (dist(ZoneWorldBuilder.GARRICK_DOOR_X, ZoneWorldBuilder.GARRICK_DOOR_Z) <= 2.4f) {
                return ContextualAction("Garrick's Smithy", true, "OPEN_SMITHY")
            }
            if (dist(ZoneWorldBuilder.MAYA_DOOR_X, ZoneWorldBuilder.MAYA_DOOR_Z) <= 2.5f) {
                return ContextualAction("Maya's Carpentry", true, "OPEN_CARPENTRY")
            }
            if (dist(ZoneWorldBuilder.LYNDA_DOOR_X, ZoneWorldBuilder.LYNDA_DOOR_Z) <= 2.5f) {
                return ContextualAction("Lynda's Tailor", true, "OPEN_TAILOR")
            }
        }

        snap.npcPoses.firstOrNull { it.zone == zone && dist(it.x, it.z) <= 2.3f }?.let { pose ->
            val npc = NpcCatalog.byId[pose.npcId]
            val canGift = def != null && def.category !in setOf(ItemCategory.TOOL, ItemCategory.GEAR) &&
                (snap.npcSocials[pose.npcId]?.giftsThisWeek ?: 0) < 2 &&
                snap.npcSocials[pose.npcId]?.giftedToday != true
            return ContextualAction(
                label = "Talk ${npc?.name ?: "Villager"}",
                enabled = true,
                targetKind = "TALK_NPC",
                targetId = pose.npcId,
                secondaryLabel = if (canGift) "Gift" else null,
                secondaryTargetKind = if (canGift) "GIFT_NPC" else "",
                secondaryTargetId = if (canGift) pose.npcId else "",
            )
        }

        nodes.firstOrNull { it.isActive && it.kind == NodeKind.CHEST && dist(it.x, it.z) <= 2.3f }?.let { chest ->
            return ContextualAction("Open Chest", true, "OPEN_CHEST", chest.id)
        }
        nodes.firstOrNull { it.isActive && it.kind == NodeKind.TENT && dist(it.x, it.z) <= 2.4f }?.let {
            return ContextualAction("Sleep (Tent)", true, "SLEEP_TENT", it.id)
        }
        nodes.firstOrNull {
            it.isActive && it.kind in setOf(NodeKind.RANCH_SIGN, NodeKind.COOP_BUILDING, NodeKind.BARN_BUILDING, NodeKind.SILO_BUILDING) &&
                dist(it.x, it.z) <= if (it.kind == NodeKind.BARN_BUILDING) 4.8f else 3.4f
        }?.let { return ContextualAction("Ranch & Livestock", true, "OPEN_LIVESTOCK") }

        nodes.firstOrNull { it.isActive && it.kind == NodeKind.SNARE_TRAP && it.batteryReady && dist(it.x, it.z) <= 2.4f }?.let {
            return ContextualAction("Collect Snare", true, "COLLECT_SNARE", it.id)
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

        nodes.firstOrNull { it.isActive && it.kind in machineNodeKinds && dist(it.x, it.z) <= 2.4f }?.let { mNode ->
            val job = snap.machineJobs.firstOrNull { it.nodeId == mNode.id }
            val mk = MachineKind.fromNodeKind(mNode.kind)
            return if (job != null && job.isReady(snap.time.totalGameMinutes)) {
                ContextualAction("Collect ${mk?.displayName ?: "Output"}", true, "COLLECT_MACHINE", mNode.id)
            } else ContextualAction("Use ${mk?.displayName ?: "Machine"}", true, "OPEN_MACHINE", mNode.id)
        }

        if (zone == ZoneId.HOMESTEAD) {
            snap.animals.firstOrNull { dist(it.x, it.z) <= 2.2f }?.let { anim ->
                val lbl = if (anim.productReady) "Collect ${anim.species.displayName}" else "Pet ${anim.species.displayName}"
                return ContextualAction(lbl, true, "INTERACT_ANIMAL", anim.id)
            }
        }

        if (def?.toolType == ToolType.FISHING_ROD) {
            val riverFrozen = zone == ZoneId.HOMESTEAD && snap.time.season == Season.WINTER && !snap.riverIceBroken
            nodes.firstOrNull { it.kind == NodeKind.FISHING_SPOT && dist(it.x, it.z) <= 3.4f }?.let { spot ->
                val body = spot.portalTarget.ifBlank { "RIVER" }
                if (riverFrozen && body == "RIVER") {
                    return ContextualAction("Frozen (Break Ice)", false, "NONE")
                }
                return ContextualAction("Cast Fishing Rod", true, "START_FISHING", body)
            }
            if (zone == ZoneId.HOMESTEAD && abs(snap.playerX - HomesteadWorld.RIVER_CENTER_X) <= HomesteadWorld.RIVER_HALF_WIDTH + 2.4f) {
                return if (riverFrozen) ContextualAction("Frozen (Break Ice)", false, "NONE")
                else ContextualAction("Cast Fishing Rod", true, "START_FISHING", "RIVER")
            }
            if (zone == ZoneId.WILLOW_TOWN && snap.playerZ <= -16.0f) {
                return ContextualAction("Cast (Ocean)", true, "START_FISHING", "OCEAN_SHORE")
            }
            if (ZoneWorldBuilder.isNearMountainLake(zone, snap.playerX, snap.playerZ)) {
                return ContextualAction("Cast (Lake)", true, "START_FISHING", "MOUNTAIN_LAKE")
            }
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
                if (HomesteadWorld.isFarmCellValid(gx, gz, snap.greenhouseRestored)) return ContextualAction("Till Soil", true, "TILL_SOIL")
            }
            ToolType.WATERING_CAN -> if (zone == ZoneId.HOMESTEAD) {
                val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
                if (HomesteadWorld.isFarmCellValid(gx, gz, snap.greenhouseRestored) && snap.farmTiles["${gx}_$gz"]?.tilled == true) {
                    return ContextualAction("Water Tile", true, "WATER_SOIL")
                }
            }
            ToolType.SCYTHE -> if (zone == ZoneId.HOMESTEAD || zone == ZoneId.MISTY_WOODS) {
                return ContextualAction("Cut Pasture Hay", true, "CUT_GRASS_HAY")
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
        if (def?.id in setOf("acorn", "pinecone") && zone in setOf(ZoneId.HOMESTEAD, ZoneId.MISTY_WOODS)) {
            return ContextualAction("Plant Tree", true, "PLANT_WILDCARD_TREE")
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
            if (def?.category == ItemCategory.SAPLING && HomesteadWorld.isFarmCellValid(gx, gz, snap.greenhouseRestored)) {
                return ContextualAction("Plant Sapling", true, "PLANT_SAPLING")
            }
        }
        if (def?.id in placeableTechIds) return ContextualAction("Place ${def!!.name}", true, "PLACE_TECH")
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
        if (dist(HomesteadWorld.MAILBOX_X, HomesteadWorld.MAILBOX_Z) <= 2.2f) {
            val unread = snap.unreadMailCount
            return ContextualAction(if (unread > 0) "Mailbox ($unread)" else "Mailbox", true, "OPEN_MAILBOX")
        }
        if (dist(HomesteadWorld.FARMHOUSE_DOOR_X, HomesteadWorld.FARMHOUSE_DOOR_Z) <= 2.4f) {
            return ContextualAction("Sleep (Home)", true, "SLEEP_HOME")
        }
        if (!snap.greenhouseRestored && dist(HomesteadWorld.GREENHOUSE_CENTER_X, HomesteadWorld.GREENHOUSE_CENTER_Z) <= 3.6f) {
            return ContextualAction("Greenhouse Ruin", true, "INSPECT_GREENHOUSE")
        }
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
            def != null && def.basePrice > 0 && def.category !in setOf(ItemCategory.TOOL, ItemCategory.GEAR, ItemCategory.WEAPON, ItemCategory.ARTIFACT)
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
