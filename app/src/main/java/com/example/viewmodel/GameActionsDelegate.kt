package com.example.viewmodel

import com.example.audio.AdaptiveAudioEngine
import com.example.domain.AnimalSpecies
import com.example.domain.AudioCue
import com.example.domain.BuildingKind
import com.example.domain.CraftingRecipe
import com.example.domain.GameStateSnapshot
import com.example.domain.LostItemEntry
import com.example.domain.ToolType
import com.example.simulation.ActionOutcome
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.InventoryManager
import com.example.simulation.ShopCoordinator

/**
 * Coordinates modal/menu domain mutations (Crafting, Shop, Ranch buildings/machines, Social, Festivals)
 * on behalf of GameViewModel to keep GameViewModel compact and under 500 lines.
 */
internal class GameActionsDelegate(
    private val inventoryManager: InventoryManager,
    private val coordinator: CombatZoneCoordinator,
    private val shopCoordinator: ShopCoordinator,
    private val processor: HomesteadActionProcessor,
    private val ranchDelegate: RanchViewModelDelegate,
    private val socialDelegate: SocialViewModelDelegate,
    private val audioEngine: AdaptiveAudioEngine,
) {
    data class ViewActionResult(
        val snapshot: GameStateSnapshot,
        val bannerSec: Float = 0f,
        val syncCloud: Boolean = false,
        val ledgerType: String? = null,
        val ledgerDelta: Int = 0,
        val ledgerNote: String = "",
    )

    fun startToolUpgrade(snap: GameStateSnapshot, tool: ToolType): ViewActionResult? {
        val (next, cost) = coordinator.startToolUpgrade(snap, tool) ?: return null
        audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
        return ViewActionResult(
            snapshot = processor.recalculateDerived(next),
            bannerSec = 3.2f,
            syncCloud = true,
            ledgerType = "UPGRADE",
            ledgerDelta = -cost,
            ledgerNote = "Upgrade ${tool.name}",
        )
    }

    fun startSmelt(snap: GameStateSnapshot, recipeId: String): ViewActionResult? {
        val next = coordinator.startSmelt(snap, recipeId) ?: return null
        audioEngine.playCue(AudioCue.CAMPFIRE_LIGHT, withHaptic = true)
        return ViewActionResult(processor.recalculateDerived(next), bannerSec = 2.6f)
    }

    fun collectSmelt(snap: GameStateSnapshot, nodeId: String): ViewActionResult? {
        val (next, itemName) = coordinator.collectSmelter(snap, nodeId) ?: return null
        if (itemName.isNotEmpty()) audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
        return ViewActionResult(processor.recalculateDerived(next), bannerSec = 2.4f)
    }

    fun craftRecipe(snap: GameStateSnapshot, recipe: CraftingRecipe): ActionOutcome? =
        processor.applyCraft(snap, recipe)

    fun buyMarketItem(snap: GameStateSnapshot, itemId: String, qty: Int): ShopCoordinator.ShopResult? =
        shopCoordinator.buyItem(snap, itemId, qty, processor::recalculateDerived)

    fun sellSlotItem(snap: GameStateSnapshot, slotIndex: Int, qty: Int): ShopCoordinator.ShopResult? =
        shopCoordinator.sellSlotItem(snap, slotIndex, qty, processor::recalculateDerived)

    fun upgradeBackpack(snap: GameStateSnapshot): ShopCoordinator.ShopResult? =
        shopCoordinator.upgradeBackpack(snap, processor::recalculateDerived)

    fun recoverLostItem(snap: GameStateSnapshot, entry: LostItemEntry): ShopCoordinator.ShopResult? =
        shopCoordinator.recoverLostItem(snap, entry, processor::recalculateDerived)

    fun swapSlots(snap: GameStateSnapshot, fromIdx: Int, toIdx: Int): GameStateSnapshot {
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(snap.copy(slots = inventoryManager.swapSlots(snap.slots, fromIdx, toIdx)))
    }

    fun splitSlot(snap: GameStateSnapshot, slotIndex: Int): GameStateSnapshot {
        val (nextSlots, ok) = inventoryManager.splitSlot(snap.slots, slotIndex)
        if (!ok) return snap.copy(statusBanner = "Need stack >= 2 and an empty bag slot to split!")
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(snap.copy(slots = nextSlots))
    }

    fun dropSlot(snap: GameStateSnapshot, slotIndex: Int): GameStateSnapshot {
        val updated = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(snap.copy(slots = updated))
    }

    fun buildOrUpgradeRanch(snap: GameStateSnapshot, kind: BuildingKind): ViewActionResult? {
        val (next, cost, cue) = ranchDelegate.buildOrUpgrade(snap, kind) ?: return null
        audioEngine.playCue(cue, withHaptic = true)
        return ViewActionResult(next, bannerSec = 3.0f, syncCloud = true, ledgerType = "UPGRADE", ledgerDelta = -cost, ledgerNote = "Build ${kind.displayName}")
    }

    fun buyAnimal(snap: GameStateSnapshot, species: AnimalSpecies): ViewActionResult? {
        val (next, cost) = ranchDelegate.buyAnimal(snap, species) ?: return null
        audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
        return ViewActionResult(next, bannerSec = 3.0f, syncCloud = true, ledgerType = "BUY", ledgerDelta = -cost, ledgerNote = "Buy ${species.displayName}")
    }

    fun depositHayToSilo(snap: GameStateSnapshot): ViewActionResult? {
        val res = ranchDelegate.livestockManager.depositHayToSilo(snap) ?: return null
        audioEngine.playCue(AudioCue.UI_TAP)
        return ViewActionResult(processor.recalculateDerived(res), bannerSec = 2.5f)
    }

    fun feedAllAnimals(snap: GameStateSnapshot): ViewActionResult {
        audioEngine.playCue(AudioCue.UI_TAP)
        return ViewActionResult(processor.recalculateDerived(ranchDelegate.livestockManager.feedAllAnimals(snap)), bannerSec = 2.5f)
    }

    fun interactAnimal(snap: GameStateSnapshot, animalId: String): ActionOutcome? =
        ranchDelegate.livestockManager.interactWithAnimal(snap, animalId)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun startMachineJob(snap: GameStateSnapshot, nodeId: String, inputItemId: String): ViewActionResult? {
        val next = ranchDelegate.startMachineJob(snap, nodeId, inputItemId) ?: return null
        audioEngine.playCue(AudioCue.UI_TAP, withHaptic = true)
        return ViewActionResult(next, bannerSec = 2.5f)
    }

    fun collectMachineJob(snap: GameStateSnapshot, nodeId: String): ViewActionResult? {
        val (next, name) = ranchDelegate.collectMachineJob(snap, nodeId) ?: return null
        if (name.isNotEmpty()) audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
        return ViewActionResult(next, bannerSec = 2.5f)
    }

    fun talkToNpc(snap: GameStateSnapshot, npcId: String) = socialDelegate.talkToNpc(snap, npcId)
    fun giftNpc(snap: GameStateSnapshot, npcId: String, slotIndex: Int) = socialDelegate.giftNpc(snap, npcId, slotIndex)
    fun readMail(snap: GameStateSnapshot, mailId: String) = socialDelegate.readMail(snap, mailId)
    fun claimMail(snap: GameStateSnapshot, mailId: String) = socialDelegate.claimMail(snap, mailId)
    fun transferBagToChest(snap: GameStateSnapshot, bagIdx: Int, qty: Int) = socialDelegate.transferBagToChest(snap, bagIdx, qty)
    fun transferChestToBag(snap: GameStateSnapshot, chestIdx: Int, qty: Int) = socialDelegate.transferChestToBag(snap, chestIdx, qty)
    fun renameChest(snap: GameStateSnapshot, label: String) = socialDelegate.renameChest(snap, label)
    fun upgradeHouseTier(snap: GameStateSnapshot, nextTier: Int) = socialDelegate.upgradeHouseTier(snap, nextTier)
    fun restoreGreenhouse(snap: GameStateSnapshot) = socialDelegate.restoreGreenhouse(snap)
    fun ageInCellar(snap: GameStateSnapshot, slotIdx: Int) = socialDelegate.ageInCellar(snap, slotIdx)
    fun acquireTailorGarment(snap: GameStateSnapshot, itemId: String, useMat: Boolean) = socialDelegate.acquireTailorGarment(snap, itemId, useMat)
    fun crackGeode(snap: GameStateSnapshot, slotIdx: Int) = socialDelegate.crackGeode(snap, slotIdx)
    fun startEggHunt(snap: GameStateSnapshot) = socialDelegate.startEggHunt(snap)
    fun submitLuauSoup(snap: GameStateSnapshot, slotIdx: Int) = socialDelegate.submitLuauSoup(snap, slotIdx)
    fun addFairEntry(snap: GameStateSnapshot, slotIdx: Int) = socialDelegate.addFairEntry(snap, slotIdx)
    fun returnFairEntries(snap: GameStateSnapshot) = socialDelegate.returnFairEntries(snap)
    fun judgeFair(snap: GameStateSnapshot) = socialDelegate.judgeFair(snap)
    fun sendWinterStarGift(snap: GameStateSnapshot, slotIdx: Int) = socialDelegate.sendWinterStarGift(snap, slotIdx)
    fun redeemFestivalPrize(snap: GameStateSnapshot, itemId: String, qty: Int, cost: Int) = socialDelegate.redeemFestivalPrize(snap, itemId, qty, cost)
}
