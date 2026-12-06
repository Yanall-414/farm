package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.ChestContainer
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ItemDatabase
import com.example.domain.Step5Catalog
import com.example.domain.ZoneId
import com.example.simulation.progression.TownBundleEvaluator
import kotlin.random.Random

class ChestAndHouseManager(
    private val inventoryManager: InventoryManager,
) {
    fun openChest(snap: GameStateSnapshot, nodeId: String): ActionOutcome {
        val chest = snap.chests[nodeId] ?: ChestContainer(nodeId = nodeId)
        val nextChests = snap.chests + (nodeId to chest)
        return ActionOutcome(
            snapshot = snap.copy(chests = nextChests, activeChestNodeId = nodeId, activeModal = HudModal.CHEST),
            cues = listOf(AudioCue.CHEST_OPEN to false),
            openModal = HudModal.CHEST,
        )
    }

    fun transferBagToChest(snap: GameStateSnapshot, bagIndex: Int, qty: Int = -1): GameStateSnapshot? {
        val cid = snap.activeChestNodeId ?: return null
        val chest = snap.chests[cid] ?: return null
        val (nextBag, nextChestSlots, ok) = inventoryManager.transferSlot(snap.slots, chest.slots, bagIndex, qty)
        if (!ok) return snap.copy(statusBanner = "Chest is full!")
        return snap.copy(
            slots = nextBag,
            chests = snap.chests + (cid to chest.copy(slots = nextChestSlots)),
        )
    }

    fun transferChestToBag(snap: GameStateSnapshot, chestIndex: Int, qty: Int = -1): GameStateSnapshot? {
        val cid = snap.activeChestNodeId ?: return null
        val chest = snap.chests[cid] ?: return null
        val (nextChestSlots, nextBag, ok) = inventoryManager.transferSlot(chest.slots, snap.slots, chestIndex, qty)
        if (!ok) return snap.copy(statusBanner = "Backpack is full!")
        return snap.copy(
            slots = nextBag,
            chests = snap.chests + (cid to chest.copy(slots = nextChestSlots)),
        )
    }

    fun renameChest(snap: GameStateSnapshot, label: String): GameStateSnapshot {
        val cid = snap.activeChestNodeId ?: return snap
        val chest = snap.chests[cid] ?: return snap
        val clean = label.trim().take(24).ifEmpty { "Wooden Chest" }
        return snap.copy(chests = snap.chests + (cid to chest.copy(label = clean)))
    }

    fun upgradeHouseTier(snap: GameStateSnapshot, nextTier: Int): Pair<GameStateSnapshot, Int>? {
        if (snap.activeZone == ZoneId.WILLOW_TOWN && !ShopCoordinator.isMayaOrLyndaOpen(snap.time)) return null
        if (nextTier != snap.houseTier + 1) return null
        val spec = Step5Catalog.houseUpgrades.firstOrNull { it.tier == nextTier } ?: return null
        if (snap.gold < spec.goldCost) return null
        if (inventoryManager.countItem(snap.slots, "wood") < spec.woodQty) return null
        if (inventoryManager.countItem(snap.slots, "hardwood") < spec.hardwoodQty) return null
        if (inventoryManager.countItem(snap.slots, "stone_brick") < spec.stoneBrickQty) return null

        var slots = inventoryManager.removeItem(snap.slots, "wood", spec.woodQty).first
        if (spec.hardwoodQty > 0) slots = inventoryManager.removeItem(slots, "hardwood", spec.hardwoodQty).first
        slots = inventoryManager.removeItem(slots, "stone_brick", spec.stoneBrickQty).first
        val nextSnap = snap.copy(
            gold = snap.gold - spec.goldCost,
            slots = slots,
            houseTier = nextTier,
            statusBanner = "Maya built ${spec.name}!",
        )
        return nextSnap to spec.goldCost
    }

    fun restoreGreenhouse(snap: GameStateSnapshot): Pair<GameStateSnapshot, Int>? {
        if (snap.activeZone == ZoneId.WILLOW_TOWN && !ShopCoordinator.isMayaOrLyndaOpen(snap.time)) return null
        if (snap.greenhouseRestored) return null
        val bundleComplete = TownBundleEvaluator.evaluate(snap).isComplete
        if (bundleComplete) {
            val next = snap.copy(
                greenhouseRestored = true,
                statusBanner = "Greenhouse Restored via Town Bundle! Year-round frost-free crops unlocked!",
            )
            return next to 0
        }
        if (snap.time.year < 2) return null
        val cost = Step5Catalog.GREENHOUSE_RESTORE_GOLD
        if (snap.gold < cost) return null
        val next = snap.copy(
            gold = snap.gold - cost,
            greenhouseRestored = true,
            statusBanner = "Greenhouse Restored! Year-round frost-free crops unlocked on Homestead!",
        )
        return next to cost
    }

    fun ageItemInCellar(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? {
        if (!snap.houseCellarUnlocked) {
            return ActionOutcome(snap.copy(statusBanner = "Build Maya's Tier 3 Cellar first!"), bannerDurationSec = 2.4f)
        }
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val agedId = when (slot.itemId) {
            "cheese", "gold_cheese" -> "iridium_cheese"
            "artisan_wine", "melon_wine", "starfruit_wine" -> "iridium_wine"
            else -> return null
        }
        val removed = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
        val (nextSlots, added) = inventoryManager.addItem(removed, agedId, 1)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
        val name = ItemDatabase.get(agedId)?.name ?: agedId
        return ActionOutcome(
            snapshot = snap.copy(slots = nextSlots, statusBanner = "Cellar Cask aged $name!"),
            cues = listOf(AudioCue.COIN_TRADE to true),
            bannerDurationSec = 2.6f,
            triggerCloudSync = true,
        )
    }

    fun acquireTailorGarment(snap: GameStateSnapshot, itemId: String, useCraftMaterials: Boolean): Pair<GameStateSnapshot, Int>? {
        if (snap.activeZone == ZoneId.WILLOW_TOWN && !ShopCoordinator.isMayaOrLyndaOpen(snap.time)) return null
        if (itemId in snap.ownedTailorGearIds) return null
        val spec = Step5Catalog.tailorSpecs.firstOrNull { it.itemId == itemId } ?: return null
        var nextSlots = snap.slots
        var goldSpent = 0
        if (useCraftMaterials) {
            for ((ing, qty) in spec.ingredients) {
                if (inventoryManager.countItem(nextSlots, ing) < qty) return null
            }
            for ((ing, qty) in spec.ingredients) {
                nextSlots = inventoryManager.removeItem(nextSlots, ing, qty).first
            }
        } else {
            if (snap.gold < spec.goldPrice) return null
            goldSpent = spec.goldPrice
        }
        val addRes = inventoryManager.addItem(nextSlots, itemId, 1)
        if (!addRes.second) return null
        val name = ItemDatabase.get(itemId)?.name ?: itemId
        val next = snap.copy(
            gold = snap.gold - goldSpent,
            slots = addRes.first,
            ownedTailorGearIds = snap.ownedTailorGearIds + itemId,
            statusBanner = "Tailored $name (${spec.tempSummary})!",
        )
        return next to goldSpent
    }

    fun crackGeode(snap: GameStateSnapshot, slotIndex: Int): Pair<ActionOutcome, Int>? {
        if (snap.activeZone == ZoneId.WILLOW_TOWN && !ShopCoordinator.isGarrickOpen(snap.time)) {
            return ActionOutcome(snap.copy(statusBanner = "Garrick's Smithy Hours: 09:00 AM – 04:00 PM"), bannerDurationSec = 2.5f) to 0
        }
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val geodeId = slot.itemId?.takeIf { it in Step5Catalog.geodeIds } ?: return null
        val fee = Step5Catalog.GEODE_CRACK_FEE
        if (snap.gold < fee) {
            return ActionOutcome(snap.copy(statusBanner = "Need $fee G to crack a Geode!"), bannerDurationSec = 2.2f) to 0
        }
        val (lootId, qty) = Step5Catalog.crackGeode(geodeId, Random.nextFloat())
        val afterTake = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
        val (afterAdd, added) = inventoryManager.addItem(afterTake, lootId, qty)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f) to 0

        val nextMuseum = if (lootId in Step5Catalog.artifactIds) snap.museumArtifacts + lootId else snap.museumArtifacts
        val newDiscovery = lootId in Step5Catalog.artifactIds && lootId !in snap.museumArtifacts
        val museumJustCompleted = newDiscovery && nextMuseum.size == Step5Catalog.artifactIds.size
        var finalSlots = afterAdd
        if (museumJustCompleted) {
            finalSlots = inventoryManager.addItem(finalSlots, "fruit_of_life", 1).let { if (it.second) it.first else finalSlots }
        }
        val lootName = ItemDatabase.get(lootId)?.name ?: lootId
        val banner = when {
            museumJustCompleted -> "Museum Complete (4/4)! Bonus Reward: Fruit of Life!"
            newDiscovery -> "Artifact Logged (${nextMuseum.size}/${Step5Catalog.artifactIds.size}): $lootName!"
            else -> "Cracked Geode -> $lootName x$qty"
        }

        return ActionOutcome(
            snapshot = snap.copy(
                gold = snap.gold - fee,
                slots = finalSlots,
                museumArtifacts = nextMuseum,
                statusBanner = banner,
            ),
            cues = listOf(AudioCue.GEODE_CRACK to true),
            bannerDurationSec = 2.8f,
            triggerCloudSync = newDiscovery,
        ) to fee
    }
}
