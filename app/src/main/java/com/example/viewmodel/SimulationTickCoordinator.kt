package com.example.viewmodel

import com.example.audio.AdaptiveAudioEngine
import com.example.domain.AudioCue
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.ZoneId
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import com.example.simulation.WorldPopupEffect
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal class SimulationTickCoordinator(
    private val timeManager: TimeManager,
    private val vitalsManager: VitalsManager,
    private val inventoryManager: InventoryManager,
    private val coordinator: CombatZoneCoordinator,
    private val processor: HomesteadActionProcessor,
    private val ranchDelegate: RanchViewModelDelegate,
    private val audioEngine: AdaptiveAudioEngine,
) {
    private var footstepAccum = 0f

    data class TickOutcome(
        val snapshot: GameStateSnapshot,
        val popups: List<WorldPopupEffect>,
        val clinicRescuePenalty: Int?,
        val triggerCloudSync: Boolean,
        val newBannerDurationSec: Float,
    )

    fun step(
        initialSnap: GameStateSnapshot,
        dtSec: Float,
        joyX: Float,
        joyY: Float,
        cameraYawDeg: Float,
        isSprintHeld: Boolean,
    ): TickOutcome {
        var snap = initialSnap
        val mag = sqrt(joyX * joyX + joyY * joyY)
        var nextX = snap.playerX
        var nextZ = snap.playerZ
        var nextYaw = snap.playerYawDeg
        val moving = mag > 0.08f
        val actuallySprinting = moving && (isSprintHeld || snap.isSprinting) && snap.vitals.stamina > 1f

        if (moving) {
            val speed = 4.2f * snap.speedMultiplier
            val camRad = Math.toRadians(cameraYawDeg.toDouble())
            val worldMoveX = sin(camRad).toFloat() * (-joyY) + cos(camRad).toFloat() * joyX
            val worldMoveZ = cos(camRad).toFloat() * (-joyY) + (-sin(camRad).toFloat()) * joyX
            val mLen = sqrt(worldMoveX * worldMoveX + worldMoveZ * worldMoveZ).coerceAtLeast(0.001f)
            val dirX = worldMoveX / mLen
            val dirZ = worldMoveZ / mLen
            val resolved = HomesteadWorld.resolveCollision(
                targetX = snap.playerX + dirX * speed * dtSec,
                targetZ = snap.playerZ + dirZ * speed * dtSec,
                nodes = snap.nodesForActiveZone(),
                farmTiles = snap.farmTiles,
                fruitTrees = snap.fruitTrees,
                zone = snap.activeZone,
                greenhouseRestored = snap.greenhouseRestored,
            )
            nextX = resolved.first
            nextZ = resolved.second
            nextYaw = Math.toDegrees(atan2(dirX.toDouble(), dirZ.toDouble())).toFloat()
            footstepAccum += dtSec * (if (actuallySprinting) 1.45f else 1.0f)
            if (footstepAccum >= 0.40f) {
                footstepAccum = 0f
                audioEngine.playCue(
                    if (snap.activeZone == ZoneId.WILLOW_TOWN || snap.activeZone == ZoneId.CAVERN) {
                        AudioCue.FOOTSTEP_STONE
                    } else {
                        AudioCue.FOOTSTEP_GRASS
                    }
                )
            }
        }

        val (nextTime, shouldPassOut) = timeManager.advance(snap.time, dtSec, isPaused = false)
        val nearCampfire = snap.nodesForActiveZone().any {
            it.isActive && it.kind == NodeKind.CAMPFIRE && HomesteadWorld.distance(nextX, nextZ, it.x, it.z) <= 5.5f
        }
        var workingSlots = snap.slots
        val hasFlask = workingSlots.any { it.itemId == "insulated_flask" }
        val vitalResult = vitalsManager.tick(
            current = snap.vitals,
            time = nextTime,
            realDeltaSec = dtSec,
            isSprinting = actuallySprinting,
            isEncumbered = snap.isEncumbered,
            nearCampfire = nearCampfire,
            lanternLit = snap.isLanternLit,
            zone = snap.activeZone,
            cavernFloor = snap.cavernFloor,
            armorTier = snap.armorTier,
            inHotSprings = snap.inHotSprings,
            hasInsulatedFlask = hasFlask,
            clothingColdBonusC = snap.clothingColdBonusC,
            clothingHeatCoolingC = snap.clothingHeatCoolingC,
            tryConsumeAutoSip = {
                val idx = workingSlots.indexOfFirst { it.itemId in setOf("water_canteen", "insulated_flask") && it.fillCharges > 0 }
                if (idx >= 0) {
                    val s = workingSlots[idx]
                    workingSlots = workingSlots.toMutableList().apply { this[idx] = s.copy(fillCharges = s.fillCharges - 1) }
                    true
                } else false
            },
        )
        vitalResult.triggeredCues.forEach { audioEngine.playCue(it) }

        val combat = coordinator.tickCombat(snap.copy(playerX = nextX, playerZ = nextZ, slots = workingSlots), dtSec)
        workingSlots = combat.slots
        combat.hitCue?.let { (c, hx, hz) ->
            audioEngine.playCue(c, hx, hz, nextX, nextZ, nextYaw, spatial = true, withHaptic = true)
        }

        val postCombatHp = (vitalResult.vitals.hp - combat.playerDamageTaken).coerceIn(0f, vitalResult.vitals.maxHp)
        val finalVitals = vitalResult.vitals.copy(hp = postCombatHp)

        val nearestMonsterDist = combat.monsters.filter { it.isAlive }.minOfOrNull { HomesteadWorld.distance(nextX, nextZ, it.x, it.z) } ?: 99f
        val tension = when {
            finalVitals.hp < 25f || finalVitals.hunger < 25f -> 0.85f
            nearestMonsterDist < 6.0f -> 0.72f
            finalVitals.thirst < 20f -> 0.55f
            else -> 0f
        }
        val riverProx = if (snap.activeZone == ZoneId.HOMESTEAD) (1f - abs(nextX - HomesteadWorld.RIVER_CENTER_X) / 16f).coerceIn(0f, 1f) else 0f
        audioEngine.updateEnvironment(tension, riverProx, snap.activeZone)

        val tickedAnimals = ranchDelegate.livestockManager.tickAnimals(snap.copy(time = nextTime), dtSec)
        val tickedNpcs = processor.socialManager.tickNpcMovement(snap.copy(time = nextTime), dtSec)

        snap = snap.copy(
            time = nextTime,
            vitals = finalVitals,
            playerX = nextX,
            playerZ = nextZ,
            playerYawDeg = nextYaw,
            isMoving = moving,
            isSprinting = actuallySprinting,
            slots = workingSlots,
            cavernNodes = combat.cavernNodes,
            activeMonsters = combat.monsters,
            wildlife = combat.wildlife,
            activeArrows = combat.arrows,
            animals = tickedAnimals,
            npcPoses = tickedNpcs,
            totalWeightKg = inventoryManager.totalWeightKg(workingSlots),
            statusBanner = vitalResult.statusMessage ?: snap.statusBanner,
        )

        val wasEggDone = snap.festivalState?.completedToday == true
        val festSnap = processor.festivalManager.tickFestival(snap, dtSec)
        val festJustCompleted = !wasEggDone && festSnap.festivalState?.completedToday == true
        snap = festSnap
        if (festJustCompleted) {
            audioEngine.playCue(AudioCue.FESTIVAL, withHaptic = true)
        }

        var clinicPenalty: Int? = null
        var cloudSync = festJustCompleted
        if (vitalResult.collapseFromHp || postCombatHp <= 0f) {
            val (rescued, penalty) = processor.applyClinicRescue(snap)
            snap = rescued
            clinicPenalty = penalty
            cloudSync = true
        } else if (shouldPassOut || vitalResult.collapseFromStamina) {
            snap = processor.applyForcedPassOut(snap, vitalResult.collapseFromStamina, coordinator)
            cloudSync = true
        }

        val bannerDur = when {
            festJustCompleted -> 3.6f
            vitalResult.statusMessage != null -> 3.2f
            else -> 0f
        }

        return TickOutcome(
            snapshot = processor.recalculateDerived(snap),
            popups = combat.popups,
            clinicRescuePenalty = clinicPenalty,
            triggerCloudSync = cloudSync,
            newBannerDurationSec = bannerDur,
        )
    }
}
