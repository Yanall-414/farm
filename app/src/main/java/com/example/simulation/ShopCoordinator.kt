package com.example.simulation

import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.TimeState
import com.example.domain.ZoneId
import kotlin.math.roundToInt

/**
 * Coordinates Arthur's General Store (09:00-17:00, Closed Wednesdays + 10% friendship discount),
 * Quick Sell, Backpack expansion, Clinic Lost & Found recovery, and Village Shop Hours.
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

    companion object {
        fun hour24(time: TimeState): Int = ((time.minuteOfDay.toInt() % 1440) / 60).coerceIn(0, 23)
        fun isWednesday(time: TimeState): Boolean = time.day % 7 == 3
        fun isArthurOpen(time: TimeState): Boolean = !isWednesday(time) && hour24(time) in 9..16
        fun isGarrickOpen(time: TimeState): Boolean = hour24(time) in 9..15
        fun isMayaOrLyndaOpen(time: TimeState): Boolean = hour24(time) in 9..16

        fun effectiveBuyPrice(basePrice: Int, hasDiscount: Boolean): Int =
            if (hasDiscount) (basePrice * 0.90f).roundToInt().coerceAtLeast(1) else basePrice
    }

    fun buyItem(
        snap: GameStateSnapshot,
        itemId: String,
        qty: Int = 1,
        recalculate: (GameStateSnapshot) -> GameStateSnapshot,
    ): ShopResult? {
        val count = qty.coerceIn(1, 5)
        if (snap.activeZone == ZoneId.WILLOW_TOWN && !isArthurOpen(snap.time)) {
            val reason = if (isWednesday(snap.time)) "Arthur's General Store is closed Wednesdays!"
            else "Arthur's General Store Hours: 09:00 AM – 05:00 PM"
            return ShopResult(snap.copy(statusBanner = reason), success = false)
        }
        val def = ItemDatabase.get(itemId) ?: return null
        val unitPrice = effectiveBuyPrice(def.basePrice, snap.hasGeneralShopDiscount)
        val totalCost = unitPrice * count
        if (snap.gold < totalCost) {
            return ShopResult(snap.copy(statusBanner = "Need $totalCost G for ${def.name} x$count!"), success = false)
        }
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, itemId, count)
        if (!added) {
            return ShopResult(
                snapshot = snap.copy(statusBanner = "Backpack full! Upgrade pack or store items in a Chest."),
                success = false,
            )
        }
        val discountTag = if (snap.hasGeneralShopDiscount) " (10% Off!)" else ""
        val next = recalculate(
            snap.copy(
                gold = snap.gold - totalCost,
                slots = nextSlots,
                statusBanner = "Bought ${def.name} x$count (-$totalCost G)$discountTag",
            )
        )
        return ShopResult(next, "BUY", -totalCost, "Bought ${def.name} x$count", true)
    }

    fun sellSlotItem(
        snap: GameStateSnapshot,
        slotIndex: Int,
        qty: Int = 1,
        recalculate: (GameStateSnapshot) -> GameStateSnapshot,
    ): ShopResult? {
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return null
        if (def.basePrice <= 0 || def.category == ItemCategory.TOOL) return null
        val sellQty = qty.coerceIn(1, slot.quantity)
        val updatedSlots = inventoryManager.removeAtSlot(snap.slots, slotIndex, sellQty)
        val earned = inventoryManager.sellPricePerUnit(slot, def) * sellQty
        val next = recalculate(
            snap.copy(
                gold = snap.gold + earned,
                slots = updatedSlots,
                statusBanner = "Sold ${def.name} x$sellQty (+$earned G)",
            )
        )
        return ShopResult(next, "SELL", earned, "Sold ${def.name} x$sellQty", true)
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
