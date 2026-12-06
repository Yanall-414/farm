package com.example.ui.map

import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.NpcCatalog
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.LivestockManager
import com.example.simulation.ZoneWorldBuilder

enum class MapMarkerKind {
    BUILDING,
    SHOP,
    PORTAL,
    WATER_SPOT,
    RESOURCE,
    CAMPFIRE,
    ANIMAL,
    VILLAGER,
    MONSTER,
}

data class MapLandmark(
    val id: String,
    val title: String,
    val subtitle: String,
    val x: Float,
    val z: Float,
    val kind: MapMarkerKind,
    val targetZone: ZoneId? = null,
)

/**
 * Projects real world coordinates from HomesteadWorld, ZoneWorldBuilder, LivestockManager,
 * and live GameStateSnapshot entities into inspectable map markers.
 */
object MapLandmarkProvider {

    fun landmarksFor(zone: ZoneId, snapshot: GameStateSnapshot): List<MapLandmark> {
        val out = mutableListOf<MapLandmark>()
        when (zone) {
            ZoneId.HOMESTEAD -> {
                out += MapLandmark("lm_farmhouse", "Farmhouse", "Sleep, save progress & advance day", HomesteadWorld.FARMHOUSE_X, HomesteadWorld.FARMHOUSE_Z, MapMarkerKind.BUILDING)
                out += MapLandmark("lm_market", "Homestead Market Stall", "Buy starter tools, seeds & sell items (200G start)", HomesteadWorld.MARKET_X, HomesteadWorld.MARKET_Z, MapMarkerKind.SHOP)
                out += MapLandmark("lm_bin", "Shipping Bin", "Drop crops & goods for overnight payout", HomesteadWorld.SHIPPING_BIN_X, HomesteadWorld.SHIPPING_BIN_Z, MapMarkerKind.BUILDING)
                out += MapLandmark("lm_well", "Stone Well", "Refill Watering Can & Canteen", HomesteadWorld.WELL_X, HomesteadWorld.WELL_Z, MapMarkerKind.WATER_SPOT)
                out += MapLandmark("lm_mailbox", "Mailbox", "Receive villager letters & store perks", HomesteadWorld.MAILBOX_X, HomesteadWorld.MAILBOX_Z, MapMarkerKind.BUILDING)
                out += MapLandmark(
                    id = "lm_greenhouse",
                    title = "Greenhouse",
                    subtitle = if (snapshot.greenhouseRestored) "Restored • Frost-free year-round crops" else "Ruined • Restore at Maya's Carpentry or Town Bundle",
                    x = HomesteadWorld.GREENHOUSE_CENTER_X,
                    z = HomesteadWorld.GREENHOUSE_CENTER_Z,
                    kind = MapMarkerKind.BUILDING,
                )
                out += MapLandmark("lm_ranch_sign", "Ranch Management Sign", "Build Coop, Barn, Silo & buy livestock", LivestockManager.RANCH_SIGN_X, LivestockManager.RANCH_SIGN_Z, MapMarkerKind.SHOP)
                if (snapshot.coopTier > 0) {
                    out += MapLandmark("lm_coop", "Coop (Tier ${snapshot.coopTier})", "Chickens, Ducks & Rabbits", LivestockManager.COOP_X, LivestockManager.COOP_Z, MapMarkerKind.BUILDING)
                }
                if (snapshot.barnTier > 0) {
                    out += MapLandmark("lm_barn", "Barn (Tier ${snapshot.barnTier})", "Cows, Goats, Sheep & Pigs", LivestockManager.BARN_X, LivestockManager.BARN_Z, MapMarkerKind.BUILDING)
                }
                if (snapshot.siloBuilt) {
                    out += MapLandmark("lm_silo", "Hay Silo (${snapshot.siloHay}/${LivestockManager.MAX_SILO_HAY})", "Stores cut grass hay", LivestockManager.SILO_X, LivestockManager.SILO_Z, MapMarkerKind.BUILDING)
                }
                out += MapLandmark("lm_puddle", "Muddy Puddle", "Emergency water (causes sickness!)", HomesteadWorld.PUDDLE_X, HomesteadWorld.PUDDLE_Z, MapMarkerKind.WATER_SPOT)
            }
            ZoneId.WILLOW_TOWN -> {
                out += MapLandmark("lm_arthur", "Arthur's General Store", "Seeds, tools & pack upgrades (09:00–17:00, Closed Wed)", -13.0f, 11.0f, MapMarkerKind.SHOP)
                out += MapLandmark("lm_garrick", "Garrick's Smithy", "Tool upgrades, weapons, armor & geodes (09:00–16:00)", 12.0f, 10.5f, MapMarkerKind.SHOP)
                out += MapLandmark("lm_maya", "Maya's Carpentry", "House expansions & Greenhouse restoration (09:00–17:00)", -2.5f, 15.5f, MapMarkerKind.SHOP)
                out += MapLandmark("lm_lynda", "Lynda's Tailor", "Thermal coats, wool gloves & sun hats (09:00–17:00)", -19.0f, 2.0f, MapMarkerKind.SHOP)
                out += MapLandmark("lm_clinic", "Willow Clinic", "Medical treatment & lost-item recovery", -13.5f, -10.5f, MapMarkerKind.BUILDING)
                out += MapLandmark("lm_tavern", "Willow Tavern", "Social hub & evening villager gathering", 13.0f, -10.5f, MapMarkerKind.BUILDING)
                out += MapLandmark("lm_totem", "Festival Plaza", "Seasonal festivals (Egg Hunt, Luau, Fair, Winter Star)", ZoneWorldBuilder.TOWN_FESTIVAL_TOTEM_X, ZoneWorldBuilder.TOWN_FESTIVAL_TOTEM_Z, MapMarkerKind.BUILDING)
            }
            ZoneId.MISTY_WOODS -> {
                out += MapLandmark("lm_ruins", "Ancient Ruined Temple", "Historic stone sanctuary & rare forage herbs", 0f, 10.0f, MapMarkerKind.BUILDING)
            }
            ZoneId.NORTHERN_PEAKS -> {
                out += MapLandmark("lm_springs", "Thermal Hot Springs", "Restores +10 HP/s, +16 Stamina/s & +34°C warmth", ZoneWorldBuilder.HOT_SPRING_X, ZoneWorldBuilder.HOT_SPRING_Z, MapMarkerKind.WATER_SPOT)
                out += MapLandmark("lm_lake", "Alpine Mountain Lake", "Cold-water fishing spot", ZoneWorldBuilder.MOUNTAIN_LAKE_X, ZoneWorldBuilder.MOUNTAIN_LAKE_Z, MapMarkerKind.WATER_SPOT)
            }
            ZoneId.CAVERN -> Unit
        }

        val zoneNodes = when (zone) {
            ZoneId.HOMESTEAD -> snapshot.worldNodes.ifEmpty { HomesteadWorld.defaultWorldNodes() }
            ZoneId.CAVERN -> if (snapshot.activeZone == ZoneId.CAVERN) snapshot.cavernNodes else emptyList()
            else -> snapshot.explorationNodes[zone] ?: ZoneWorldBuilder.defaultExplorationNodes()[zone].orEmpty()
        }

        for (node in zoneNodes) {
            if (!node.isActive) continue
            when (node.kind) {
                NodeKind.PORTAL_GATE -> {
                    val dest = node.portalTarget.takeIf { it.isNotBlank() }?.let { runCatching { ZoneId.valueOf(it) }.getOrNull() }
                    val label = if (dest != null) "Gate -> ${dest.displayName}" else "Cavern Exit / Gate"
                    out += MapLandmark(node.id, label, "Walk through or tap Fast Travel", node.x, node.z, MapMarkerKind.PORTAL, targetZone = dest)
                }
                NodeKind.FISHING_SPOT -> out += MapLandmark(node.id, "Fishing Spot", "Cast a Bamboo/Fiberglass/Iridium Rod here", node.x, node.z, MapMarkerKind.WATER_SPOT)
                NodeKind.CAMPFIRE -> out += MapLandmark(node.id, "Campfire", "Warmth (+14°C) & cooking station", node.x, node.z, MapMarkerKind.CAMPFIRE)
                NodeKind.CAVE_LADDER -> out += MapLandmark(node.id, "Cavern Ladder", "Descend deeper or exit floor", node.x, node.z, MapMarkerKind.PORTAL)
                NodeKind.OAK_TREE, NodeKind.PINE_TREE, NodeKind.HARDWOOD_MAPLE ->
                    out += MapLandmark(node.id, node.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }, "Chop with Axe for timber & sap", node.x, node.z, MapMarkerKind.RESOURCE)
                NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE, NodeKind.CAVE_ROCK ->
                    out += MapLandmark(node.id, node.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }, "Mine with Pickaxe for stone & ore", node.x, node.z, MapMarkerKind.RESOURCE)
                NodeKind.WILD_BERRY_BUSH, NodeKind.WILD_FLOWER, NodeKind.MEDICINAL_HERB, NodeKind.EDIBLE_MUSHROOM ->
                    out += MapLandmark(node.id, node.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }, "Forageable natural plant", node.x, node.z, MapMarkerKind.RESOURCE)
                else -> Unit
            }
        }

        if (zone == snapshot.activeZone) {
            for (npcPose in snapshot.npcPoses) {
                val npc = NpcCatalog.byId[npcPose.npcId]
                out += MapLandmark(
                    id = "lm_npc_${npcPose.npcId}",
                    title = npc?.name ?: npcPose.npcId,
                    subtitle = "${npc?.role ?: "Villager"} • ${npcPose.activity}",
                    x = npcPose.x,
                    z = npcPose.z,
                    kind = MapMarkerKind.VILLAGER,
                )
            }
            if (zone == ZoneId.HOMESTEAD) {
                for (animal in snapshot.animals) {
                    out += MapLandmark(
                        id = "lm_animal_${animal.id}",
                        title = "${animal.name} (${animal.species.displayName})",
                        subtitle = if (animal.productReady) "Product ready!" else "${animal.hearts}♥",
                        x = animal.x,
                        z = animal.z,
                        kind = MapMarkerKind.ANIMAL,
                    )
                }
            }
            if (zone == ZoneId.CAVERN) {
                for (monster in snapshot.activeMonsters) {
                    if (!monster.isAlive) continue
                    out += MapLandmark(
                        id = "lm_mon_${monster.id}",
                        title = monster.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                        subtitle = "HP ${monster.hp}/${monster.maxHp}",
                        x = monster.x,
                        z = monster.z,
                        kind = MapMarkerKind.MONSTER,
                    )
                }
            }
        }
        return out
    }
}
