package com.example.ecs

import com.example.domain.AudioCue
import com.example.domain.ZoneId
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.InventoryManager
import com.example.simulation.LivestockManager
import com.example.simulation.SocialManager
import com.example.simulation.FestivalManager

/**
 * Keeps farming crops/trees projected into ECS and reacts to overnight DayRolledOverEvent.
 */
class FarmingSystem : EcsSystem {
    override val name: String = "FarmingSystem"

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        // CropPlotComponent and FruitTreeComponent are projected via EcsSnapshotMapper in RenderSystem;
        // check any greenhouse status shifts cleanly.
        val snap = ctx.snapshot
        if (snap.activeZone == ZoneId.HOMESTEAD && snap.greenhouseRestored) {
            ctx.world.ensureEntity("building_greenhouse", "building")
        }
    }
}

/**
 * Updates ranch animals wandering/following behavior and artisan machine readiness state.
 */
class RanchSystem(
    private val livestockManager: LivestockManager,
) : EcsSystem {
    override val name: String = "RanchSystem"

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val tickedAnimals = livestockManager.tickAnimals(snap, dtSec)
        ctx.snapshot = snap.copy(animals = tickedAnimals)
    }
}

/**
 * Runs real-time Cavern monster AI, Northern Peaks/Misty Woods wildlife AI, projectile flight, and combat damage.
 */
class CavernAndFishingSystem(
    private val coordinator: CombatZoneCoordinator,
    private val inventoryManager: InventoryManager,
) : EcsSystem {
    override val name: String = "CavernAndFishingSystem"

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val combat = coordinator.tickCombat(snap, dtSec)
        combat.hitCue?.let { (cue, hx, hz) ->
            ctx.eventBus.enqueue(
                GameEvent.AudioCueEvent(
                    cue = cue,
                    worldX = hx,
                    worldZ = hz,
                    listenerX = snap.playerX,
                    listenerZ = snap.playerZ,
                    listenerYawDeg = snap.playerYawDeg,
                    spatial = true,
                    withHaptic = true,
                )
            )
        }
        ctx.popups += combat.popups

        val postCombatHp = (snap.vitals.hp - combat.playerDamageTaken).coerceIn(0f, snap.vitals.maxHp)
        if (postCombatHp <= 0f) ctx.collapseFromHp = true

        ctx.snapshot = snap.copy(
            vitals = snap.vitals.copy(hp = postCombatHp),
            slots = combat.slots,
            cavernNodes = combat.cavernNodes,
            activeMonsters = combat.monsters,
            wildlife = combat.wildlife,
            activeArrows = combat.arrows,
            totalWeightKg = inventoryManager.totalWeightKg(combat.slots),
        )
    }
}

/**
 * Updates NPC schedules, storm shelter seeking, greetings, and active Festival countdowns.
 */
class SocialAndFestivalSystem(
    private val socialManager: SocialManager,
    private val festivalManager: FestivalManager,
) : EcsSystem {
    override val name: String = "SocialAndFestivalSystem"

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val tickedNpcs = socialManager.tickNpcMovement(snap, dtSec)
        val wasDone = snap.festivalState?.completedToday == true
        val festSnap = festivalManager.tickFestival(snap.copy(npcPoses = tickedNpcs), dtSec)
        val festJustCompleted = !wasDone && festSnap.festivalState?.completedToday == true
        if (festJustCompleted) {
            ctx.eventBus.enqueue(GameEvent.AudioCueEvent(AudioCue.FESTIVAL, withHaptic = true))
            ctx.triggerCloudSync = true
            ctx.bannerDurationSec = maxOf(ctx.bannerDurationSec, 3.6f)
        }
        ctx.snapshot = festSnap
    }
}
