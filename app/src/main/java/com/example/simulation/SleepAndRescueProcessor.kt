package com.example.simulation

import com.example.domain.ClinicIncidentReport
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ShippingSummary
import com.example.domain.ZoneId

/**
 * Handles overnight day rollover, shipping bin payout resolution, clinic emergency rescue,
 * and forced late-night / exhaustion pass-out. Extracted from HomesteadActionProcessor to
 * keep file sizes modular (< 500 lines).
 */
internal class SleepAndRescueProcessor(
    private val inventoryManager: InventoryManager,
    private val timeManager: TimeManager,
    private val farmSeasonManager: FarmSeasonManager,
    private val machineManager: MachineManager,
    private val socialManager: SocialManager,
    private val festivalManager: FestivalManager,
    private val recalculate: (GameStateSnapshot) -> GameStateSnapshot,
) {
    fun applySleep(snap: GameStateSnapshot, coordinator: CombatZoneCoordinator): Pair<GameStateSnapshot, Int> {
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = false)
        val payout = snap.shippingBinGoldPending
        val summary = if (payout > 0 || snap.shippingBinItems.isNotEmpty()) {
            ShippingSummary(outcome.nextTime.day, outcome.nextTime.season, outcome.nextTime.year, snap.shippingBinItems, payout)
        } else null
        val farmOvernight = farmSeasonManager.processOvernight(
            snap.time, outcome.nextTime, snap.farmTiles, snap.fruitTrees, snap.worldNodes,
            snap.machineJobs, snap.animals, snap.siloHay, greenhouseRestored = snap.greenhouseRestored,
        )
        val upg = coordinator.resolvePendingToolUpgrade(snap, outcome.nextTime.totalAbsoluteDay)
        val nextExploration = machineManager.triggerOvernightSnareTraps(
            coordinator.respawnExplorationNodes(snap.explorationNodes, outcome.nextTime.day)
        )
        var overnightSnap = snap.copy(
            gold = (snap.gold - outcome.goldPenalty + payout).coerceAtLeast(0),
            shippingBinGoldPending = 0, shippingBinItems = emptyList(), lastShippingSummary = summary,
            time = outcome.nextTime,
            vitals = snap.vitals.copy(
                hp = snap.vitals.maxHp * outcome.hpFraction,
                stamina = snap.vitals.maxStamina * outcome.staminaFraction,
                deepSleepBuff = outcome.deepSleepBuff,
                miningSpeedBuff = false,
            ),
            slots = upg.slots, toolTiers = upg.toolTiers, pendingToolUpgrade = upg.pendingJob,
            farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
            machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
            explorationNodes = nextExploration, riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
            activeModal = if (summary != null) HudModal.SHIPPING_SUMMARY else HudModal.NONE,
        )
        overnightSnap = socialManager.processOvernight(overnightSnap, outcome.nextTime)
        overnightSnap = festivalManager.prepareFestivalForDay(overnightSnap, outcome.nextTime)
        val festBanner = overnightSnap.festivalState?.let { "Today: ${it.kind.title} in Willow Town!" }
        return recalculate(
            overnightSnap.copy(
                statusBanner = listOfNotNull(
                    festBanner,
                    "${outcome.nextTime.season.displayName} Day ${outcome.nextTime.day} (${outcome.nextTime.weather.displayName})",
                    if (outcome.deepSleepBuff) (if (snap.houseNurseryUnlocked) "Nursery Rest +25%" else "Deep Sleep +15%") else null,
                    if (payout > 0) "+$payout G Shipped" else null,
                    upg.note, farmOvernight.extraBanner,
                ).joinToString(" • "),
            )
        ) to payout
    }

    fun applyClinicRescue(snap: GameStateSnapshot): Pair<GameStateSnapshot, Int> {
        val penalty = (snap.gold * 0.15f).toInt()
        val (keptSlots, dropped) = inventoryManager.dropItemsForClinicPenalty(snap.slots, 3)
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = true)
        val farmOvernight = farmSeasonManager.processOvernight(
            snap.time, outcome.nextTime, snap.farmTiles, snap.fruitTrees, snap.worldNodes,
            snap.machineJobs, snap.animals, snap.siloHay, greenhouseRestored = snap.greenhouseRestored,
        )
        val report = ClinicIncidentReport(
            title = "Village Clinic Rescue",
            summary = "You collapsed and were carried to Willow Clinic from ${snap.activeZone.displayName}.",
            goldLost = penalty,
            recoveredNote = if (dropped.isNotEmpty()) "${dropped.size} items stored at Lost & Found." else "All tools safely kept.",
        )
        var next = snap.copy(
            gold = (snap.gold - penalty).coerceAtLeast(0), time = outcome.nextTime,
            vitals = snap.vitals.copy(
                hp = snap.vitals.maxHp * 0.75f,
                stamina = snap.vitals.maxStamina * 0.65f,
                hunger = 60f, thirst = 65f, bodyTempC = 24.0f,
                sicknessRemainingMinutes = 0f, miningSpeedBuff = false,
            ),
            activeZone = ZoneId.HOMESTEAD, cavernFloor = 0, playerX = -4.0f, playerZ = -6.0f,
            playerVerticalY = 0f, isGrounded = true,
            cavernNodes = emptyList(), activeMonsters = emptyList(), wildlife = emptyList(), activeArrows = emptyList(), lockOnTargetId = null,
            slots = keptSlots, farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
            machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
            riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
            lostAndFound = (snap.lostAndFound + dropped).take(15), activeModal = HudModal.CLINIC_REPORT, clinicReport = report,
        )
        next = socialManager.processOvernight(next, outcome.nextTime)
        next = festivalManager.prepareFestivalForDay(next, outcome.nextTime)
        return recalculate(next) to penalty
    }

    fun applyForcedPassOut(snap: GameStateSnapshot, fromStamina: Boolean, coordinator: CombatZoneCoordinator): GameStateSnapshot {
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = true)
        val farmOvernight = farmSeasonManager.processOvernight(
            snap.time, outcome.nextTime, snap.farmTiles, snap.fruitTrees, snap.worldNodes,
            snap.machineJobs, snap.animals, snap.siloHay, greenhouseRestored = snap.greenhouseRestored,
        )
        val upg = coordinator.resolvePendingToolUpgrade(snap, outcome.nextTime.totalAbsoluteDay)
        val report = ClinicIncidentReport(
            title = if (fromStamina) "Exhaustion Collapse" else "Late Night Pass-Out (02:00 AM)",
            summary = "You passed out in the wild and woke at 08:00 AM inside the Homestead.",
            goldLost = outcome.goldPenalty,
            recoveredNote = "Woke with 50% Stamina. Rest before midnight for Deep Sleep (+15% efficiency).",
        )
        var next = snap.copy(
            gold = (snap.gold - outcome.goldPenalty).coerceAtLeast(0), time = outcome.nextTime,
            vitals = snap.vitals.copy(hp = snap.vitals.maxHp * 0.85f, stamina = snap.vitals.maxStamina * 0.50f, deepSleepBuff = false, miningSpeedBuff = false),
            activeZone = ZoneId.HOMESTEAD, cavernFloor = 0, playerX = -4.0f, playerZ = -6.0f,
            playerVerticalY = 0f, isGrounded = true,
            cavernNodes = emptyList(), activeMonsters = emptyList(), wildlife = emptyList(), activeArrows = emptyList(), lockOnTargetId = null,
            slots = upg.slots, toolTiers = upg.toolTiers, pendingToolUpgrade = upg.pendingJob,
            farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
            machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
            riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
            activeModal = HudModal.CLINIC_REPORT, clinicReport = report,
        )
        next = socialManager.processOvernight(next, outcome.nextTime)
        next = festivalManager.prepareFestivalForDay(next, outcome.nextTime)
        return recalculate(next)
    }
}
