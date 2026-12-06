package com.example.simulation

import com.example.domain.CropQuality
import com.example.domain.InventorySlot
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.ItemDef
import com.example.domain.LostItemEntry
import kotlin.math.ceil

class InventoryManager {
    fun maxSlotsForTier(backpackTier: Int): Int = when (backpackTier.coerceIn(0, 2)) {
        0 -> 30
        1 -> 40
        else -> 50
    }

    fun maxWeightForTier(backpackTier: Int): Float = when (backpackTier.coerceIn(0, 2)) {
        0 -> 100f
        1 -> 150f
        else -> 250f
    }

    fun upgradeCostForNextTier(currentTier: Int): Int? = when (currentTier) {
        0 -> 2000
        1 -> 10000
        else -> null
    }

    fun totalWeightKg(slots: List<InventorySlot>): Float {
        var total = 0f
        for (slot in slots) {
            val id = slot.itemId ?: continue
            val def = ItemDatabase.get(id) ?: continue
            total += def.weightKg * slot.quantity.coerceAtLeast(1)
        }
        return (kotlin.math.round(total * 100f) / 100f)
    }

    fun sellPricePerUnit(slot: InventorySlot, def: ItemDef): Int {
        if (def.basePrice <= 0) return 0
        return if (def.category == ItemCategory.CROP || def.category == ItemCategory.FISH) {
            (def.basePrice * slot.quality.priceMultiplier).toInt().coerceAtLeast(1)
        } else def.basePrice
    }

    fun addItem(
        slots: List<InventorySlot>,
        itemId: String,
        qty: Int,
        quality: CropQuality = CropQuality.NORMAL,
    ): Pair<List<InventorySlot>, Boolean> {
        if (qty <= 0) return slots to true
        val def = ItemDatabase.get(itemId) ?: return slots to false
        val effectiveQuality = if (def.category == ItemCategory.CROP || def.category == ItemCategory.FISH) quality else CropQuality.NORMAL
        val mutable = slots.toMutableList()
        var remaining = qty

        for (i in mutable.indices) {
            val slot = mutable[i]
            if (slot.itemId == itemId && slot.quality == effectiveQuality && slot.quantity < def.stackMax) {
                val space = def.stackMax - slot.quantity
                val toAdd = minOf(remaining, space)
                mutable[i] = slot.copy(quantity = slot.quantity + toAdd)
                remaining -= toAdd
                if (remaining == 0) return mutable to true
            }
        }

        for (i in mutable.indices) {
            val slot = mutable[i]
            if (slot.itemId == null) {
                val toAdd = minOf(remaining, def.stackMax)
                mutable[i] = slot.copy(
                    itemId = itemId,
                    quantity = toAdd,
                    fillCharges = def.maxCharges,
                    maxCharges = def.maxCharges,
                    quality = effectiveQuality,
                )
                remaining -= toAdd
                if (remaining == 0) return mutable to true
            }
        }

        return mutable to (remaining == 0)
    }

    fun removeItem(slots: List<InventorySlot>, itemId: String, qty: Int): Pair<List<InventorySlot>, Boolean> {
        if (qty <= 0) return slots to true
        if (countItem(slots, itemId) < qty) return slots to false
        val mutable = slots.toMutableList()
        var remaining = qty

        if (itemId == ItemDatabase.ANY_FISH_INGREDIENT_KEY) {
            val fishIndices = mutable.indices.filter { idx ->
                val id = mutable[idx].itemId ?: return@filter false
                ItemDatabase.get(id)?.category == ItemCategory.FISH
            }.sortedBy { ItemDatabase.get(mutable[it].itemId ?: "")?.basePrice ?: 9999 }
            for (idx in fishIndices) {
                val slot = mutable[idx]
                val take = minOf(remaining, slot.quantity)
                val left = slot.quantity - take
                mutable[idx] = if (left <= 0) InventorySlot(slotIndex = slot.slotIndex) else slot.copy(quantity = left)
                remaining -= take
                if (remaining == 0) break
            }
            return mutable to true
        }

        for (i in mutable.indices) {
            val slot = mutable[i]
            if (slot.itemId == itemId) {
                val take = minOf(remaining, slot.quantity)
                val left = slot.quantity - take
                mutable[i] = if (left <= 0) InventorySlot(slotIndex = slot.slotIndex) else slot.copy(quantity = left)
                remaining -= take
                if (remaining == 0) break
            }
        }
        return mutable to true
    }

    fun removeAtSlot(slots: List<InventorySlot>, slotIndex: Int, qty: Int = 1): List<InventorySlot> {
        if (slotIndex !in slots.indices) return slots
        val mutable = slots.toMutableList()
        val slot = mutable[slotIndex]
        if (slot.itemId == null) return slots
        val left = slot.quantity - qty
        mutable[slotIndex] = if (left <= 0) InventorySlot(slotIndex = slotIndex) else slot.copy(quantity = left)
        return mutable
    }

    fun swapSlots(slots: List<InventorySlot>, fromIdx: Int, toIdx: Int): List<InventorySlot> {
        if (fromIdx !in slots.indices || toIdx !in slots.indices || fromIdx == toIdx) return slots
        val mutable = slots.toMutableList()
        val a = mutable[fromIdx]
        val b = mutable[toIdx]
        mutable[fromIdx] = b.copy(slotIndex = fromIdx)
        mutable[toIdx] = a.copy(slotIndex = toIdx)
        return mutable
    }

    fun splitSlot(slots: List<InventorySlot>, slotIndex: Int): Pair<List<InventorySlot>, Boolean> {
        val slot = slots.getOrNull(slotIndex) ?: return slots to false
        if (slot.itemId == null || slot.quantity < 2) return slots to false
        val emptyIdx = slots.indexOfFirst { it.itemId == null }
        if (emptyIdx < 0) return slots to false
        val moveQty = slot.quantity / 2
        val stayQty = slot.quantity - moveQty
        val mutable = slots.toMutableList()
        mutable[slotIndex] = slot.copy(quantity = stayQty)
        mutable[emptyIdx] = slot.copy(slotIndex = emptyIdx, quantity = moveQty)
        return mutable to true
    }

    fun transferSlot(
        source: List<InventorySlot>,
        dest: List<InventorySlot>,
        sourceIndex: Int,
        qty: Int = -1,
    ): Triple<List<InventorySlot>, List<InventorySlot>, Boolean> {
        val slot = source.getOrNull(sourceIndex) ?: return Triple(source, dest, false)
        val itemId = slot.itemId ?: return Triple(source, dest, false)
        val moveQty = if (qty <= 0) slot.quantity else minOf(qty, slot.quantity)
        val (nextDest, added) = addItem(dest, itemId, moveQty, slot.quality)
        if (!added) return Triple(source, dest, false)
        val nextSource = removeAtSlot(source, sourceIndex, moveQty)
        return Triple(nextSource, nextDest, true)
    }

    fun countItem(slots: List<InventorySlot>, itemId: String): Int {
        if (itemId == ItemDatabase.ANY_FISH_INGREDIENT_KEY) {
            return slots.sumOf { slot ->
                val id = slot.itemId ?: return@sumOf 0
                if (ItemDatabase.get(id)?.category == ItemCategory.FISH) slot.quantity else 0
            }
        }
        return slots.filter { it.itemId == itemId }.sumOf { it.quantity }
    }

    fun resizeSlots(slots: List<InventorySlot>, targetSize: Int): List<InventorySlot> {
        val current = slots.take(targetSize).toMutableList()
        while (current.size < targetSize) {
            current += InventorySlot(slotIndex = current.size)
        }
        return current
    }

    fun dropItemsForClinicPenalty(slots: List<InventorySlot>, maxDropSlots: Int = 3): Pair<List<InventorySlot>, List<LostItemEntry>> {
        val protectedIds = setOf("water_canteen", "insulated_flask", "oil_lantern", "coat_wool", "gloves_wool", "hat_sun")
        val candidates = slots.filter { slot ->
            val id = slot.itemId ?: return@filter false
            val def = ItemDatabase.get(id) ?: return@filter false
            id !in protectedIds && def.category !in setOf(ItemCategory.TOOL, ItemCategory.WEAPON, ItemCategory.ARTIFACT) && def.armorTierGranted == 0 && slot.quantity > 0
        }.shuffled()
        val mutable = slots.toMutableList()
        val lost = mutableListOf<LostItemEntry>()
        for (slot in candidates.take(maxDropSlots)) {
            val def = ItemDatabase.get(slot.itemId!!) ?: continue
            val dropQty = maxOf(1, ceil(slot.quantity * 0.5).toInt())
            val recoveryCost = maxOf(25, (sellPricePerUnit(slot, def) * dropQty * 0.6f).toInt())
            lost += LostItemEntry(slot.itemId, dropQty, recoveryCost)
            val left = slot.quantity - dropQty
            mutable[slot.slotIndex] = if (left <= 0) InventorySlot(slot.slotIndex) else slot.copy(quantity = left)
        }
        return mutable to lost
    }
}
