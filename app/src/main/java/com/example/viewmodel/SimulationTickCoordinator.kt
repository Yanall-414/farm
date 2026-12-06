package com.example.viewmodel

import com.example.audio.AdaptiveAudioEngine
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ZoneId
import com.example.ecs.EcsTickRunner
import com.example.ecs.EventBus
import com.example.ecs.SystemErrorBoundary
import com.example.engine.ImpactEvent
import com.example.simulation.CavernManager
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.InventoryManager
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import com.example.simulation.WorldPopupEffect

internal class SimulationTickCoordinator(
    timeManager: TimeManager,
    vitalsManager: VitalsManager,
    inventoryManager: InventoryManager,
    coordinator: CombatZoneCoordinator,
    processor: HomesteadActionProcessor,
    ranchDelegate: RanchViewModelDelegate,
    audioEngine: AdaptiveAudioEngine,
    cavernManager: CavernManager,
) {
    val runner = EcsTickRunner(
        inventoryManager = inventoryManager,
        timeManager = timeManager,
        vitalsManager = vitalsManager,
        coordinator = coordinator,
        processor = processor,
        livestockManager = ranchDelegate.livestockManager,
        cavernManager = cavernManager,
        fishingAndHuntManager = ranchDelegate.fishingManager,
        audioEngine = audioEngine,
    )

    val eventBus: EventBus get() = runner.eventBus
    val errorBoundary: SystemErrorBoundary get() = runner.errorBoundary

    data class TickOutcome(
        val snapshot: GameStateSnapshot,
        val popups: List<WorldPopupEffect>,
        val impacts: List<ImpactEvent>,
        val swings: List<Boolean>,
        val openModal: HudModal?,
        val openPortalZone: ZoneId?,
        val descendFloor: Int?,
        val clinicRescuePenalty: Int?,
        val triggerCloudSync: Boolean,
        val newBannerDurationSec: Float,
    )

    fun requestJump() = runner.requestJump()
    fun requestAttackSwing() = runner.requestAttackSwing()
    fun requestPrimaryInteract() = runner.requestPrimaryInteract()
    fun requestSecondaryInteract() = runner.requestSecondaryInteract()

    fun step(
        initialSnap: GameStateSnapshot,
        dtSec: Float,
        joyX: Float,
        joyY: Float,
        cameraYawDeg: Float,
        isSprintHeld: Boolean,
    ): TickOutcome {
        val r = runner.step(initialSnap, dtSec, joyX, joyY, cameraYawDeg, isSprintHeld)
        return TickOutcome(
            snapshot = r.snapshot,
            popups = r.popups,
            impacts = r.impacts,
            swings = r.swings,
            openModal = r.openModal,
            openPortalZone = r.openPortalZone,
            descendFloor = r.descendFloor,
            clinicRescuePenalty = r.clinicRescuePenalty,
            triggerCloudSync = r.triggerCloudSync,
            newBannerDurationSec = r.newBannerDurationSec,
        )
    }

    fun release() {
        runner.release()
    }
}
