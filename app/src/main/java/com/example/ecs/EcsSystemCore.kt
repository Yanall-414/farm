package com.example.ecs

import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
import com.example.simulation.ActionOutcome
import com.example.simulation.WorldPopupEffect

/**
 * Shared frame context passed between decoupled ECS Systems.
 */
class EcsTickContext(
    var snapshot: GameStateSnapshot,
    val world: EcsWorld,
    val eventBus: EventBus,
    var joyX: Float = 0f,
    var joyY: Float = 0f,
    var cameraYawDeg: Float = 25f,
    var isSprintHeld: Boolean = false,
    var shouldPassOutFromClock: Boolean = false,
    var collapseFromHp: Boolean = false,
    var collapseFromStamina: Boolean = false,
    var statusMessage: String? = null,
    val popups: MutableList<WorldPopupEffect> = mutableListOf(),
    val pendingImpacts: MutableList<ImpactEvent> = mutableListOf(),
    val pendingSwings: MutableList<Boolean> = mutableListOf(),
    var pendingModal: HudModal? = null,
    var pendingPortalZone: ZoneId? = null,
    var pendingDescendFloor: Int? = null,
    var triggerCloudSync: Boolean = false,
    var clinicRescuePenalty: Int? = null,
    var bannerDurationSec: Float = 0f,
) {
    fun absorbOutcome(outcome: ActionOutcome) {
        snapshot = outcome.snapshot
        popups += outcome.popups
        outcome.impact?.let { pendingImpacts += it }
        if (outcome.triggerSwing) {
            val isSword = snapshot.selectedItemDef?.toolType == com.example.domain.ToolType.WEAPON
            pendingSwings += isSword
            eventBus.enqueue(GameEvent.ToolSwingEvent(EcsWorld.PLAYER_ENTITY_ID, isSword = isSword))
        }
        outcome.cues.forEach { (cue, haptic) ->
            eventBus.enqueue(GameEvent.AudioCueEvent(cue = cue, withHaptic = haptic))
        }
        outcome.spatialCue?.let { (cue, wx, wz) ->
            eventBus.enqueue(
                GameEvent.AudioCueEvent(
                    cue = cue,
                    worldX = wx,
                    worldZ = wz,
                    listenerX = snapshot.playerX,
                    listenerZ = snapshot.playerZ,
                    listenerYawDeg = snapshot.playerYawDeg,
                    spatial = true,
                    withHaptic = true,
                )
            )
        }
        if (outcome.openModal != null) pendingModal = outcome.openModal
        if (outcome.openPortalTarget != null) pendingPortalZone = ZoneId.fromRaw(outcome.openPortalTarget)
        if (outcome.descendFloor != null) pendingDescendFloor = outcome.descendFloor
        if (outcome.staminaCollapse) collapseFromStamina = true
        if (outcome.triggerCloudSync) triggerCloudSync = true
        if (outcome.bannerDurationSec > bannerDurationSec) bannerDurationSec = outcome.bannerDurationSec
    }
}

interface EcsSystem {
    val name: String
    fun update(ctx: EcsTickContext, dtSec: Float)
}
