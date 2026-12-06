package com.example.simulation

import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry

/**
 * Pure state-transition helpers for Outpost/Smithy purchases, Quick Sell,
 * Backpack expansion, and Clinic Lost & Found recovery.
 */
class ShopCoordinator(
    private val inventoryManager: InventoryManager,
) {
    data class ShopResult(
        val snapshot: GameStateSnapshot,
        val ledgerType: String? = null,
        val ledgerDelta: Int = 0,
        val ledgerNote: String = "",
        val success: Boolean = true,
    )

    fun buyItem(snap: GameStateSnapshot, itemId: String, recalculate: (GameStateSnapshot) -> GameStateSnapshot): ShopResult? {
        val def = ItemDatabase.get(itemId) ?: return null
        if (snap.gold < def.basePrice) return null
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, itemId, 1)
        if (!added) {
            return ShopResult(
                snapshot = snap.copy(statusBanner = "Backpack full! Upgrade pack or clear a slot."),
                success = false,
            )
        }
        val next = recalculate(
            snap.copy(
                gold = snap.gold - def.basePrice,
                slots = nextSlots,
                statusBanner = "Bought ${def.name} (-${def.basePrice} G)",
            )
        )
        return ShopResult(next, "BUY", -def.basePrice, "Bought ${def.name}", true)
    }

    fun sellSlotItem(snap: GameStateSnapshot, slotIndex: Int, recalculate: (GameStateSnapshot) -> GameStateSnapshot): ShopResult? {
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return null
        if (def.basePrice <= 0 || def.category == ItemCategory.TOOL) return null
        val updatedSlots = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
        val earned = inventoryManager.sellPricePerUnit(slot, def)
        val next = recalculate(
            snap.copy(
                gold = snap.gold + earned,
                slots = updatedSlots,
                statusBanner = "Sold ${def.name} (+${earned} G)",
            )
        )
        return ShopResult(next, "SELL", earned, "Sold ${def.name}", true)
    }

    fun upgradeBackpack(snap: GameStateSnapshot, recalculate: (GameStateSnapshot) -> GameStateSnapshot): ShopResult? {
        val cost = inventoryManager.upgradeCostForNextTier(snap.backpackTier) ?: return null
        if (snap.gold < cost) return null
        val nextTier = snap.backpackTier + 1
        val nextSlots = inventoryManager.resizeSlots(snap.slots, inventoryManager.maxSlotsForTier(nextTier))
        val nextMaxWeight = inventoryManager.maxWeightForTier(nextTier)
        val next = recalculate(
            snap.copy(
                gold = snap.gold - cost,
                backpackTier = nextTier,
                slots = nextSlots,
                maxWeightKg = nextMaxWeight,
                statusBanner = "Upgraded Pack to ${nextSlots.size} slots / ${nextMaxWeight.toInt()} kg!",
            )
        )
        return ShopResult(next, "UPGRADE", -cost, "Backpack Tier $nextTier", true)
    }

    fun recoverLostItem(snap: GameStateSnapshot, entry: LostItemEntry, recalculate: (GameStateSnapshot) -> GameStateSnapshot): ShopResult? {
        if (snap.gold < entry.recoveryCostGold) return null
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, entry.itemId, entry.quantity)
        if (!added) return null
        val next = recalculate(
            snap.copy(
                gold = snap.gold - entry.recoveryCostGold,
                slots = nextSlots,
                lostAndFound = snap.lostAndFound - entry,
            )
        )
        return ShopResult(next, "RESCUE_FEE", -entry.recoveryCostGold, "Recovered ${entry.itemId}", true)
    }
}
