package com.example.viewmodel

import com.example.audio.AdaptiveAudioEngine
import com.example.domain.AudioCue
import com.example.domain.GameStateSnapshot
import com.example.simulation.ActionOutcome
import com.example.simulation.HomesteadActionProcessor

internal class SocialViewModelDelegate(
    private val processor: HomesteadActionProcessor,
    private val audioEngine: AdaptiveAudioEngine,
) {
    data class TxResult(
        val snapshot: GameStateSnapshot,
        val ledgerType: String? = null,
        val ledgerDelta: Int = 0,
        val ledgerNote: String = "",
        val syncCloud: Boolean = false,
        val bannerSec: Float = 2.6f,
    )

    fun talkToNpc(snap: GameStateSnapshot, npcId: String): ActionOutcome? =
        processor.socialManager.talkToNpc(snap, npcId)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun giftNpc(snap: GameStateSnapshot, npcId: String, slotIndex: Int): ActionOutcome? =
        processor.socialManager.giftToNpc(snap, npcId, slotIndex)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun readMail(snap: GameStateSnapshot, mailId: String): GameStateSnapshot {
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(processor.socialManager.readMail(snap, mailId))
    }

    fun claimMail(snap: GameStateSnapshot, mailId: String): ActionOutcome? =
        processor.socialManager.claimMail(snap, mailId)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun transferBagToChest(snap: GameStateSnapshot, bagIndex: Int, qty: Int): GameStateSnapshot? {
        val next = processor.chestAndHouseManager.transferBagToChest(snap, bagIndex, qty) ?: return null
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(next)
    }

    fun transferChestToBag(snap: GameStateSnapshot, chestIndex: Int, qty: Int): GameStateSnapshot? {
        val next = processor.chestAndHouseManager.transferChestToBag(snap, chestIndex, qty) ?: return null
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(next)
    }

    fun renameChest(snap: GameStateSnapshot, label: String): GameStateSnapshot {
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(processor.chestAndHouseManager.renameChest(snap, label))
    }

    fun upgradeHouseTier(snap: GameStateSnapshot, nextTier: Int): TxResult? {
        val (next, cost) = processor.chestAndHouseManager.upgradeHouseTier(snap, nextTier) ?: return null
        audioEngine.playCue(AudioCue.DOOR_BUILD, withHaptic = true)
        return TxResult(
            snapshot = processor.recalculateDerived(next),
            ledgerType = "UPGRADE",
            ledgerDelta = -cost,
            ledgerNote = "House Upgrade Tier $nextTier",
            syncCloud = true,
            bannerSec = 3.2f,
        )
    }

    fun restoreGreenhouse(snap: GameStateSnapshot): TxResult? {
        val (next, cost) = processor.chestAndHouseManager.restoreGreenhouse(snap) ?: return null
        audioEngine.playCue(AudioCue.DOOR_BUILD, withHaptic = true)
        return TxResult(
            snapshot = processor.recalculateDerived(next),
            ledgerType = "UPGRADE",
            ledgerDelta = -cost,
            ledgerNote = "Restore Homestead Greenhouse",
            syncCloud = true,
            bannerSec = 3.4f,
        )
    }

    fun ageInCellar(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? =
        processor.chestAndHouseManager.ageItemInCellar(snap, slotIndex)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun acquireTailorGarment(snap: GameStateSnapshot, itemId: String, useCraftMaterials: Boolean): TxResult? {
        val (next, goldSpent) = processor.chestAndHouseManager.acquireTailorGarment(snap, itemId, useCraftMaterials) ?: return null
        audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
        return TxResult(
            snapshot = processor.recalculateDerived(next),
            ledgerType = if (goldSpent > 0) "BUY" else null,
            ledgerDelta = -goldSpent,
            ledgerNote = "Tailor $itemId",
            syncCloud = true,
            bannerSec = 3.0f,
        )
    }

    fun crackGeode(snap: GameStateSnapshot, slotIndex: Int): Pair<ActionOutcome, Int>? {
        val (outcome, fee) = processor.chestAndHouseManager.crackGeode(snap, slotIndex) ?: return null
        return outcome.copy(snapshot = processor.recalculateDerived(outcome.snapshot)) to fee
    }

    fun startEggHunt(snap: GameStateSnapshot): ActionOutcome? =
        processor.festivalManager.startEggHunt(snap)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun submitLuauSoup(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? =
        processor.festivalManager.submitLuauSoupIngredient(snap, slotIndex)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun addFairEntry(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? =
        processor.festivalManager.addFairDisplaySlot(snap, slotIndex)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun returnFairEntries(snap: GameStateSnapshot): GameStateSnapshot {
        audioEngine.playCue(AudioCue.UI_TAP)
        return processor.recalculateDerived(processor.festivalManager.returnFairEntriesToBag(snap))
    }

    fun judgeFair(snap: GameStateSnapshot): ActionOutcome? =
        processor.festivalManager.judgeHarvestFair(snap)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun sendWinterStarGift(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? =
        processor.festivalManager.sendWinterStarGift(snap, slotIndex)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }

    fun redeemFestivalPrize(snap: GameStateSnapshot, itemId: String, qty: Int, tokenCost: Int): ActionOutcome? =
        processor.festivalManager.redeemTokenPrize(snap, itemId, qty, tokenCost)?.let {
            it.copy(snapshot = processor.recalculateDerived(it.snapshot))
        }
}
