package com.example.viewmodel

import com.example.domain.AnimalSpecies
import com.example.domain.AudioCue
import com.example.domain.BuildingKind
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.simulation.ActionOutcome
import com.example.simulation.FishingAndHuntManager
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.InventoryManager
import com.example.simulation.LivestockManager
import com.example.simulation.MachineManager

internal class RanchViewModelDelegate(
    private val inventoryManager: InventoryManager,
    private val processor: HomesteadActionProcessor,
) {
    val livestockManager = LivestockManager(inventoryManager)
    val fishingManager = FishingAndHuntManager(inventoryManager)
    val machineManager = MachineManager(inventoryManager)

    fun tickFishing(snap: GameStateSnapshot, dtSec: Float): Pair<GameStateSnapshot, ActionOutcome?> {
        val game = snap.fishingGame ?: return snap to null
        if (snap.activeModal != HudModal.FISHING) return snap to null
        val ticked = fishingManager.tickMiniGame(game, dtSec)
        return when {
            ticked.progress >= 1f -> snap to fishingManager.finishMiniGame(snap.copy(fishingGame = ticked), won = true)
            ticked.progress <= 0f -> snap to fishingManager.finishMiniGame(snap.copy(fishingGame = ticked), won = false)
            else -> snap.copy(fishingGame = ticked) to null
        }
    }

    fun setReeling(snap: GameStateSnapshot, held: Boolean): GameStateSnapshot {
        val g = snap.fishingGame ?: return snap
        return snap.copy(fishingGame = g.copy(isReeling = held))
    }

    fun cancelFishing(snap: GameStateSnapshot): GameStateSnapshot =
        if (snap.fishingGame != null) snap.copy(fishingGame = null, activeModal = HudModal.NONE) else snap

    fun buildOrUpgrade(snap: GameStateSnapshot, kind: BuildingKind): Triple<GameStateSnapshot, Int, AudioCue>? {
        val (next, cost) = livestockManager.buildOrUpgrade(snap, kind) ?: return null
        return Triple(processor.recalculateDerived(next), cost, AudioCue.COIN_TRADE)
    }

    fun buyAnimal(snap: GameStateSnapshot, species: AnimalSpecies): Pair<GameStateSnapshot, Int>? {
        val (next, cost) = livestockManager.buyAnimal(snap, species) ?: return null
        return processor.recalculateDerived(next) to cost
    }

    fun startMachineJob(snap: GameStateSnapshot, nodeId: String, inputItemId: String): GameStateSnapshot? =
        machineManager.startMachineJob(snap, nodeId, inputItemId)?.let { processor.recalculateDerived(it) }

    fun collectMachineJob(snap: GameStateSnapshot, nodeId: String): Pair<GameStateSnapshot, String>? {
        val (next, name) = machineManager.collectMachineOutput(snap, nodeId) ?: return null
        return processor.recalculateDerived(next) to name
    }
}
