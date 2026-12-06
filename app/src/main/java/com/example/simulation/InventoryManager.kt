package com.example.simulation

import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import kotlin.math.ceil

class InventoryManager {
    fun maxSlotsForTier(backpackTier: Int): Int = when (backpackTier.coerceIn(0, 2)) {
        0 -> 30 // 10 hotbar + 20 bag
        1 -> 40 // 10 hotbar + 30 bag
        else -> 50 // 10 hotbar + 40 bag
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

    fun addItem(slots: List<InventorySlot>, itemId: String, qty: Int): Pair<List<InventorySlot>, Boolean> {
        if (qty <= 0) return slots to true
        val def = ItemDatabase.get(itemId) ?: return slots to false
        val mutable = slots.toMutableList()
        var remaining = qty

        // Stack onto existing matching slots first
        for (i in mutable.indices) {
            val slot = mutable[i]
            if (slot.itemId == itemId && slot.quantity < def.stackMax) {
                val space = def.stackMax - slot.quantity
                val toAdd = minOf(remaining, space)
                mutable[i] = slot.copy(quantity = slot.quantity + toAdd)
                remaining -= toAdd
                if (remaining == 0) return mutable to true
            }
        }

        // Fill empty slots
        for (i in mutable.indices) {
            val slot = mutable[i]
            if (slot.itemId == null) {
                val toAdd = minOf(remaining, def.stackMax)
                mutable[i] = slot.copy(
                    itemId = itemId,
                    quantity = toAdd,
                    fillCharges = def.maxCharges,
                    maxCharges = def.maxCharges,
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

    fun countItem(slots: List<InventorySlot>, itemId: String): Int =
        slots.filter { it.itemId == itemId }.sumOf { it.quantity }

    fun resizeSlots(slots: List<InventorySlot>, targetSize: Int): List<InventorySlot> {
        val current = slots.take(targetSize).toMutableList()
        while (current.size < targetSize) {
            current += InventorySlot(slotIndex = current.size)
        }
        return current
    }

    fun dropItemsForClinicPenalty(slots: List<InventorySlot>, maxDropSlots: Int = 3): Pair<List<InventorySlot>, List<LostItemEntry>> {
        val protectedIds = setOf("hoe_primitive", "watering_can_primitive", "axe_primitive", "pickaxe_primitive", "water_canteen")
        val candidates = slots.filter { it.itemId != null && it.itemId !in protectedIds && it.quantity > 0 }.shuffled()
        val mutable = slots.toMutableList()
        val lost = mutableListOf<LostItemEntry>()
        for (slot in candidates.take(maxDropSlots)) {
            val def = ItemDatabase.get(slot.itemId!!) ?: continue
            val dropQty = maxOf(1, ceil(slot.quantity * 0.5).toInt())
            val recoveryCost = maxOf(25, (def.basePrice * dropQty * 0.6f).toInt())
            lost += LostItemEntry(slot.itemId, dropQty, recoveryCost)
            val left = slot.quantity - dropQty
            mutable[slot.slotIndex] = if (left <= 0) InventorySlot(slot.slotIndex) else slot.copy(quantity = left)
        }
        return mutable to lost
    }
}
