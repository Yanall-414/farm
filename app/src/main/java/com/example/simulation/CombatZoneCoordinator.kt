package com.example.simulation

import com.example.domain.ActiveSmelter
import com.example.domain.ExplorationCatalog
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ItemDatabase
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.ToolUpgradeJob
import com.example.domain.ZoneId

/**
 * Coordinates zone transitions, 60-floor cavern generation/elevator,
 * Garrick's Smithy 2-day upgrades (09:00-16:00), Furnace smelting, and real-time combat ticks.
 */
class CombatZoneCoordinator(
    private val inventoryManager: InventoryManager,
    private val cavernManager: CavernManager,
    private val fishingAndHuntManager: FishingAndHuntManager = FishingAndHuntManager(inventoryManager),
) {
    fun enterZone(snap: GameStateSnapshot, targetZone: ZoneId, floorOverride: Int = 1): GameStateSnapshot {
        if (targetZone == ZoneId.CAVERN) {
            val f = floorOverride.coerceIn(1, 60)
            val layout = cavernManager.generateFloor(f, snap.time.totalAbsoluteDay)
            val nextUnlocked = maxOf(snap.unlockedElevatorFloor, (f / 5) * 5)
            val (sx, sz) = ZoneWorldBuilder.spawnPointFor(ZoneId.CAVERN, snap.activeZone)
            return snap.copy(
                activeZone = ZoneId.CAVERN, cavernFloor = f, unlockedElevatorFloor = nextUnlocked,
                playerX = sx, playerZ = sz, cavernNodes = layout.nodes, activeMonsters = layout.monsters,
                activeArrows = emptyList(), lockOnTargetId = null, activeModal = HudModal.NONE,
                statusBanner = "Entered Cavern Floor $f",
            )
        }
        val (sx, sz) = ZoneWorldBuilder.spawnPointFor(targetZone, snap.activeZone)
        val ensuredNodes = if (targetZone == ZoneId.HOMESTEAD) snap.worldNodes
        else {
            val existing = snap.explorationNodes[targetZone] ?: ZoneWorldBuilder.defaultExplorationNodes()[targetZone].orEmpty()
            if (targetZone == ZoneId.WILLOW_TOWN && existing.none { it.kind == com.example.domain.NodeKind.FESTIVAL_TOTEM }) {
                existing + com.example.domain.WorldNode(
                    "town_festival_totem", com.example.domain.NodeKind.FESTIVAL_TOTEM,
                    ZoneWorldBuilder.TOWN_FESTIVAL_TOTEM_X, ZoneWorldBuilder.TOWN_FESTIVAL_TOTEM_Z, 999, 999,
                )
            } else existing
        }

        val updatedMap = if (targetZone == ZoneId.HOMESTEAD) snap.explorationNodes
        else snap.explorationNodes + (targetZone to ensuredNodes)

        val wildlife = fishingAndHuntManager.spawnWildlifeForZone(targetZone, snap.time.totalAbsoluteDay)
        return snap.copy(
            activeZone = targetZone, cavernFloor = 0, playerX = sx, playerZ = sz,
            explorationNodes = updatedMap, cavernNodes = emptyList(), activeMonsters = emptyList(),
            wildlife = wildlife, activeArrows = emptyList(), lockOnTargetId = null, activeModal = HudModal.NONE,
            statusBanner = "Arrived at ${targetZone.displayName}",
        )
    }

    fun startToolUpgrade(snap: GameStateSnapshot, tool: ToolType): Pair<GameStateSnapshot, Int>? {
        if (snap.activeZone == ZoneId.WILLOW_TOWN && !ShopCoordinator.isGarrickOpen(snap.time)) return null
        if (snap.pendingToolUpgrade != null) return null
        val curTier = snap.toolTiers[tool] ?: return null
        val nextTier = curTier.nextTier() ?: return null
        val costSpec = ExplorationCatalog.upgradeCosts[nextTier] ?: return null
        if (snap.gold < costSpec.goldCost) return null
        if (inventoryManager.countItem(snap.slots, costSpec.barItemId) < costSpec.barQty) return null

        val (afterBars, _) = inventoryManager.removeItem(snap.slots, costSpec.barItemId, costSpec.barQty)
        val job = ToolUpgradeJob(tool, nextTier, snap.time.totalAbsoluteDay + 2)
        val toolLabel = tool.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
        val nextSnap = snap.copy(
            gold = snap.gold - costSpec.goldCost,
            slots = afterBars,
            pendingToolUpgrade = job,
            statusBanner = "Garrick began forging ${nextTier.displayName} $toolLabel (Ready in 2 days!)",
        )
        return nextSnap to costSpec.goldCost
    }

    fun startSmelt(snap: GameStateSnapshot, recipeId: String): GameStateSnapshot? {
        val furnaceId = snap.activeSmelterNodeId ?: return null
        if (snap.activeSmelters.any { it.nodeId == furnaceId }) return null
        val recipe = ExplorationCatalog.smeltRecipes.firstOrNull { it.id == recipeId } ?: return null
        if (inventoryManager.countItem(snap.slots, recipe.oreItemId) < recipe.oreQty ||
            inventoryManager.countItem(snap.slots, "coal") < recipe.coalQty
        ) return null

        var slots = inventoryManager.removeItem(snap.slots, recipe.oreItemId, recipe.oreQty).first
        slots = inventoryManager.removeItem(slots, "coal", recipe.coalQty).first
        val smelter = ActiveSmelter(
            nodeId = furnaceId, recipeId = recipe.id, outputItemId = recipe.barItemId,
            startTotalGameMinutes = snap.time.totalGameMinutes, durationGameMinutes = recipe.durationGameHours * 60f,
        )
        val outName = ItemDatabase.get(recipe.barItemId)?.name ?: recipe.barItemId
        return snap.copy(
            slots = slots, activeSmelters = snap.activeSmelters + smelter,
            statusBanner = "Smelting $outName (${recipe.durationGameHours.toInt()}h)…",
        )
    }

    fun collectSmelter(snap: GameStateSnapshot, nodeId: String): Pair<GameStateSnapshot, String>? {
        val smelter = snap.activeSmelters.firstOrNull { it.nodeId == nodeId } ?: return null
        if (!smelter.isReady(snap.time.totalGameMinutes)) return null
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, smelter.outputItemId, 1)
        if (!added) return snap.copy(statusBanner = "Backpack full!") to ""
        val outName = ItemDatabase.get(smelter.outputItemId)?.name ?: smelter.outputItemId
        return snap.copy(
            slots = nextSlots, activeSmelters = snap.activeSmelters.filterNot { it.nodeId == nodeId },
            statusBanner = "Collected $outName!",
        ) to outName
    }

    fun tickCombat(snap: GameStateSnapshot, dtSec: Float): CavernManager.CombatTickResult {
        return when (snap.activeZone) {
            ZoneId.CAVERN -> cavernManager.tickCombatAndProjectiles(snap, dtSec)
            ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS -> {
                val hunt = fishingAndHuntManager.tickWildlifeAndArrows(snap, dtSec)
                CavernManager.CombatTickResult(
                    monsters = emptyList(), arrows = hunt.arrows, cavernNodes = snap.cavernNodes,
                    slots = hunt.slots, playerDamageTaken = hunt.playerDamageTaken,
                    popups = hunt.popups, hitCue = hunt.hitCue, wildlife = hunt.wildlife,
                )
            }
            else -> CavernManager.CombatTickResult(
                monsters = snap.activeMonsters, arrows = emptyList(), cavernNodes = snap.cavernNodes,
                slots = snap.slots, playerDamageTaken = 0f, popups = emptyList(), hitCue = null, wildlife = snap.wildlife,
            )
        }
    }

    fun toggleLockOn(snap: GameStateSnapshot): GameStateSnapshot = cavernManager.cycleLockOn(snap)

    data class UpgradeResolveResult(
        val toolTiers: Map<ToolType, ToolTier>,
        val pendingJob: ToolUpgradeJob?,
        val slots: List<com.example.domain.InventorySlot>,
        val note: String?,
    )

    fun resolvePendingToolUpgrade(snap: GameStateSnapshot, nextAbsDay: Int): UpgradeResolveResult {
        val job = snap.pendingToolUpgrade ?: return UpgradeResolveResult(snap.toolTiers, null, snap.slots, null)
        if (nextAbsDay < job.completeAbsDay) return UpgradeResolveResult(snap.toolTiers, job, snap.slots, null)
        val nextTiers = snap.toolTiers + (job.toolType to job.targetTier)
        val nextSlots = if (job.toolType == ToolType.WATERING_CAN) {
            val newCap = job.targetTier.waterCapacity
            snap.slots.map { s -> if (s.itemId == "watering_can_primitive") s.copy(maxCharges = newCap, fillCharges = newCap) else s }
        } else snap.slots
        val toolLabel = job.toolType.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
        return UpgradeResolveResult(nextTiers, null, nextSlots, "Smithy Ready: ${job.targetTier.displayName} $toolLabel!")
    }

    fun respawnExplorationNodes(
        map: Map<ZoneId, List<com.example.domain.WorldNode>>,
        day: Int,
    ): Map<ZoneId, List<com.example.domain.WorldNode>> =
        map.mapValues { (_, list) ->
            list.map { n -> if (!n.isActive && day >= n.respawnDay) n.copy(hp = n.maxHp) else n }
        }
}
