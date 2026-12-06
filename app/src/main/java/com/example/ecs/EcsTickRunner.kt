package com.example.ecs

import com.example.audio.AdaptiveAudioEngine
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
import com.example.simulation.CavernManager
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.FishingAndHuntManager
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.InventoryManager
import com.example.simulation.LivestockManager
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import com.example.simulation.WorldPopupEffect

/**
 * Central pure-ECS loop runner. Executes every EcsSystem and drains the EventBus
 * inside SystemErrorBoundary so failures in any subsystem remain isolated.
 */
class EcsTickRunner(
    inventoryManager: InventoryManager,
    timeManager: TimeManager,
    vitalsManager: VitalsManager,
    private val coordinator: CombatZoneCoordinator,
    private val processor: HomesteadActionProcessor,
    livestockManager: LivestockManager,
    cavernManager: CavernManager,
    fishingAndHuntManager: FishingAndHuntManager,
    audioEngine: AdaptiveAudioEngine,
) {
    val world = EcsWorld()
    val eventBus = EventBus()
    val errorBoundary = SystemErrorBoundary(eventBus)

    private val movementSystem = MovementAndJumpSystem(world, eventBus, errorBoundary)
    private val combatAndActionSystem = CombatAndActionSystem(
        processor, coordinator, cavernManager, fishingAndHuntManager, eventBus, errorBoundary,
    )
    private val weatherSystem = WeatherSystem(timeManager)
    private val survivalSystem = SurvivalSystem(vitalsManager)
    private val buildingSystem = BuildingSystem()
    private val farmingSystem = FarmingSystem()
    private val ranchSystem = RanchSystem(livestockManager)
    private val cavernAndFishingSystem = CavernAndFishingSystem(coordinator, inventoryManager)
    private val socialAndFestivalSystem = SocialAndFestivalSystem(processor.socialManager, processor.festivalManager)
    private val audioSystem = AudioSystem(audioEngine, eventBus, errorBoundary)
    private val renderSystem = RenderSystem()

    private val orderedSystems: List<EcsSystem> = listOf(
        movementSystem,
        combatAndActionSystem,
        weatherSystem,
        survivalSystem,
        cavernAndFishingSystem,
        ranchSystem,
        farmingSystem,
        socialAndFestivalSystem,
        buildingSystem,
        audioSystem,
        renderSystem,
    )

    data class RunnerResult(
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

    fun requestJump() {
        eventBus.enqueue(GameEvent.JumpRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
    }

    fun requestAttackSwing() {
        eventBus.enqueue(GameEvent.AttackSwingRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
    }

    fun requestPrimaryInteract() {
        eventBus.enqueue(GameEvent.InteractRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
    }

    fun requestSecondaryInteract() {
        eventBus.enqueue(GameEvent.SecondaryActionRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
    }

    fun step(
        initialSnap: GameStateSnapshot,
        dtSec: Float,
        joyX: Float,
        joyY: Float,
        cameraYawDeg: Float,
        isSprintHeld: Boolean,
    ): RunnerResult {
        val ctx = EcsTickContext(
            snapshot = initialSnap,
            world = world,
            eventBus = eventBus,
            joyX = joyX,
            joyY = joyY,
            cameraYawDeg = cameraYawDeg,
            isSprintHeld = isSprintHeld,
        )

        eventBus.drainQueued(errorBoundary)

        for (system in orderedSystems) {
            errorBoundary.runSafely(system.name) {
                system.update(ctx, dtSec)
            }
            eventBus.drainQueued(errorBoundary)
        }

        // Handle collapse or 02:00 AM pass-out safely
        errorBoundary.runSafely("CollapseResolution") {
            if (ctx.collapseFromHp || ctx.snapshot.vitals.hp <= 0f) {
                val (rescued, penalty) = processor.applyClinicRescue(ctx.snapshot)
                ctx.snapshot = rescued
                ctx.clinicRescuePenalty = penalty
                ctx.triggerCloudSync = true
                movementSystem.resetPhysics()
            } else if (ctx.shouldPassOutFromClock || ctx.collapseFromStamina) {
                ctx.snapshot = processor.applyForcedPassOut(ctx.snapshot, ctx.collapseFromStamina, coordinator)
                ctx.triggerCloudSync = true
                movementSystem.resetPhysics()
            }
        }

        val derivedSnap = errorBoundary.runSafely("DerivedSnapshotRecalc", ctx.snapshot) {
            processor.recalculateDerived(ctx.snapshot)
        }
        errorBoundary.runSafely("EcsWorldPostSync") {
            world.syncFromSnapshot(derivedSnap)
        }

        return RunnerResult(
            snapshot = derivedSnap,
            popups = ctx.popups,
            impacts = ctx.pendingImpacts,
            swings = ctx.pendingSwings,
            openModal = ctx.pendingModal,
            openPortalZone = ctx.pendingPortalZone,
            descendFloor = ctx.pendingDescendFloor,
            clinicRescuePenalty = ctx.clinicRescuePenalty,
            triggerCloudSync = ctx.triggerCloudSync,
            newBannerDurationSec = ctx.bannerDurationSec,
        )
    }

    fun release() {
        movementSystem.release()
        combatAndActionSystem.release()
        audioSystem.release()
    }
}
