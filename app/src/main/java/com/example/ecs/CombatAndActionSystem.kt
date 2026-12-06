package com.example.ecs

import com.example.domain.AudioCue
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.ToolType
import com.example.domain.ZoneId
import com.example.simulation.CavernManager
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.FishingAndHuntManager
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.HomesteadWorld

/**
 * Handles Attack/Tool Swing requests (sword slash vs tool swing vs bow shot vs free air swing)
 * and contextual Primary/Secondary interaction events dispatched on the EventBus.
 */
class CombatAndActionSystem(
    private val processor: HomesteadActionProcessor,
    private val coordinator: CombatZoneCoordinator,
    private val cavernManager: CavernManager,
    private val fishingAndHuntManager: FishingAndHuntManager,
    private val eventBus: EventBus,
    private val errorBoundary: SystemErrorBoundary,
) : EcsSystem {
    override val name: String = "CombatAndActionSystem"

    private var attackCooldownSec = 0f
    private var pendingAttack = false
    private var pendingPrimary = false
    private var pendingSecondary = false
    private val unsubscribers = mutableListOf<() -> Unit>()

    init {
        unsubscribers += eventBus.subscribe<GameEvent.AttackSwingRequestedEvent> {
            errorBoundary.runSafely(name) { pendingAttack = true }
        }
        unsubscribers += eventBus.subscribe<GameEvent.InteractRequestedEvent> {
            errorBoundary.runSafely(name) { pendingPrimary = true }
        }
        unsubscribers += eventBus.subscribe<GameEvent.SecondaryActionRequestedEvent> {
            errorBoundary.runSafely(name) { pendingSecondary = true }
        }
    }

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        attackCooldownSec = (attackCooldownSec - dtSec).coerceAtLeast(0f)

        if (pendingAttack) {
            pendingAttack = false
            executeAttackOrToolSwing(ctx)
        }
        if (pendingPrimary) {
            pendingPrimary = false
            executePrimaryInteract(ctx)
        }
        if (pendingSecondary) {
            pendingSecondary = false
            processor.executeSecondaryAction(ctx.snapshot)?.let { ctx.absorbOutcome(it) }
        }
    }

    private fun executeAttackOrToolSwing(ctx: EcsTickContext) {
        if (attackCooldownSec > 0f) return
        val snap = ctx.snapshot
        val def = snap.selectedItemDef
        val toolSpeed = snap.vitals.toolSpeedMultiplier.coerceIn(0.4f, 1.0f)
        val isSwordOrBow = def?.toolType == ToolType.WEAPON || def?.toolType == ToolType.BOW
        attackCooldownSec = (if (def?.toolType == ToolType.WEAPON) 0.28f else 0.34f) / toolSpeed

        // 1. If holding a weapon/bow, attack wildlife/monsters or free-swing sword
        if (isSwordOrBow) {
            val outcome = if (snap.activeZone in setOf(ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS) && def?.toolType == ToolType.WEAPON) {
                fishingAndHuntManager.attackWildlifeMelee(snap, processor::recalculateDerived)
                    ?: cavernManager.executeWeaponAttack(snap, processor::recalculateDerived)
            } else {
                cavernManager.executeWeaponAttack(snap, processor::recalculateDerived)
            }
            if (outcome != null) {
                ctx.absorbOutcome(outcome)
                return
            }
        }

        // 2. If contextual action is a node/farm/hay hit or Milk Pail/Shears animal collect, perform that action
        val act = snap.contextualAction
        val animalCollect = act.targetKind == "INTERACT_ANIMAL" &&
            def?.toolType in setOf(ToolType.MILK_PAIL, ToolType.SHEARS)
        if (act.enabled && (animalCollect || act.targetKind in setOf("HIT_NODE", "TILL_SOIL", "WATER_SOIL", "CUT_GRASS_HAY", "BREAK_RIVER_ICE"))) {
            processor.executePrimaryAction(snap)?.let {
                ctx.absorbOutcome(it)
                return
            }
        }

        // 3. Fallback: free directional attack/tool swing with subtle wind/slash FX so the attack button always feels responsive
        val nearbyMonster = snap.activeMonsters.firstOrNull {
            it.isAlive && HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 2.2f
        }
        val useSwordMotion = def?.toolType == ToolType.WEAPON || nearbyMonster != null
        val swingDuration = 0.28f / toolSpeed
        ctx.pendingSwings += useSwordMotion
        eventBus.enqueue(GameEvent.ToolSwingEvent(EcsWorld.PLAYER_ENTITY_ID, isSword = useSwordMotion, durationSec = swingDuration))
        eventBus.enqueue(GameEvent.AudioCueEvent(if (useSwordMotion) AudioCue.HOE_TILL else AudioCue.AXE_WOOD, withHaptic = false))
    }

    private fun executePrimaryInteract(ctx: EcsTickContext) {
        val snap = ctx.snapshot
        val act = snap.contextualAction
        if (!act.enabled) return
        val isToolAction = act.targetKind in setOf("HIT_NODE", "TILL_SOIL", "WATER_SOIL", "CUT_GRASS_HAY", "BREAK_RIVER_ICE", "HARVEST_CROP")
        if (isToolAction && attackCooldownSec > 0f) return
        if (isToolAction) {
            attackCooldownSec = 0.34f / snap.vitals.toolSpeedMultiplier.coerceIn(0.4f, 1.0f)
        }
        if (act.targetKind == "COLLECT_SMELT") {
            val (next, name) = coordinator.collectSmelter(snap, act.targetId) ?: return
            ctx.snapshot = processor.recalculateDerived(next)
            ctx.bannerDurationSec = maxOf(ctx.bannerDurationSec, 2.4f)
            if (name.isNotEmpty()) {
                eventBus.enqueue(GameEvent.AudioCueEvent(AudioCue.COIN_TRADE, withHaptic = true))
            }
            return
        }
        processor.executePrimaryAction(snap)?.let { ctx.absorbOutcome(it) }
    }

    fun release() {
        unsubscribers.forEach { it() }
        unsubscribers.clear()
    }
}
