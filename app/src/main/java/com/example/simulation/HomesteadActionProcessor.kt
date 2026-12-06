package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.CameraMode
import com.example.domain.ClinicIncidentReport
import com.example.domain.ContextualAction
import com.example.domain.CraftingRecipe
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.InventorySlot
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.WaterBody
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class WorldPopupEffect(val x: Float, val y: Float, val z: Float, val text: String, val colorArgb: Long)

data class ActionOutcome(
    val snapshot: GameStateSnapshot,
    val cues: List<Pair<AudioCue, Boolean>> = emptyList(),
    val spatialCue: Triple<AudioCue, Float, Float>? = null,
    val impact: ImpactEvent? = null,
    val popups: List<WorldPopupEffect> = emptyList(),
    val triggerSwing: Boolean = false,
    val openModal: HudModal? = null,
    val openPortalTarget: String? = null,
    val descendFloor: Int? = null,
    val bannerDurationSec: Float = 0f,
    val triggerCloudSync: Boolean = false,
    val staminaCollapse: Boolean = false,
)

class HomesteadActionProcessor(
    private val inventoryManager: InventoryManager,
    private val vitalsManager: VitalsManager,
    private val timeManager: TimeManager,
    private val farmSeasonManager: FarmSeasonManager = FarmSeasonManager(),
    private val cavernManager: CavernManager = CavernManager(inventoryManager),
    private val livestockManager: LivestockManager = LivestockManager(inventoryManager),
    private val fishingAndHuntManager: FishingAndHuntManager = FishingAndHuntManager(inventoryManager),
    private val machineManager: MachineManager = MachineManager(inventoryManager),
) {
    private val farmExecutor = FarmActionExecutor(inventoryManager, vitalsManager, farmSeasonManager)

    fun recalculateDerived(snap: GameStateSnapshot): GameStateSnapshot {
        val def = snap.selectedItemDef
        val cameraMode = if (snap.activeZone == ZoneId.HOMESTEAD && def?.triggersGridMode == true) CameraMode.GRID_MODE else CameraMode.ORBIT
        return snap.copy(
            cameraMode = cameraMode,
            contextualAction = ContextualActionResolver.resolve(snap),
            totalWeightKg = inventoryManager.totalWeightKg(snap.slots),
            inHotSprings = ZoneWorldBuilder.isInHotSprings(snap.activeZone, snap.playerX, snap.playerZ),
        )
    }

    fun resolveContextualAction(snap: GameStateSnapshot): ContextualAction = ContextualActionResolver.resolve(snap)

    fun executePrimaryAction(initialSnap: GameStateSnapshot): ActionOutcome? {
        val act = initialSnap.contextualAction
        if (!act.enabled) return null
        val py = HomesteadWorld.terrainHeightAt(initialSnap.playerX, initialSnap.playerZ, initialSnap.activeZone)
        val selected = initialSnap.selectedSlot
        val selectedDef = initialSnap.selectedItemDef

        return when (act.targetKind) {
            "SLEEP_HOME", "SLEEP_TENT" -> ActionOutcome(initialSnap, openModal = HudModal.SLEEP_PROMPT)
            "OPEN_MARKET" -> ActionOutcome(initialSnap, openModal = HudModal.MARKET)
            "OPEN_SMITHY" -> ActionOutcome(initialSnap, openModal = HudModal.SMITHY)
            "OPEN_LIVESTOCK" -> ActionOutcome(initialSnap, openModal = HudModal.LIVESTOCK)
            "OPEN_MACHINE" -> ActionOutcome(initialSnap.copy(activeMachineNodeId = act.targetId), openModal = HudModal.ARTISAN_MACHINE)
            "COLLECT_MACHINE" -> {
                val (nextSnap, itemName) = machineManager.collectMachineOutput(initialSnap, act.targetId) ?: return null
                ActionOutcome(recalculateDerived(nextSnap), cues = if (itemName.isNotEmpty()) listOf(AudioCue.COIN_TRADE to true) else emptyList(), bannerDurationSec = 2.5f)
            }
            "INTERACT_ANIMAL" -> livestockManager.interactWithAnimal(initialSnap, act.targetId)?.let {
                it.copy(snapshot = recalculateDerived(it.snapshot))
            }
            "START_FISHING" -> fishingAndHuntManager.startFishing(initialSnap, WaterBody.fromRaw(act.targetId))
            "COLLECT_SNARE" -> machineManager.collectSnareTrap(initialSnap, act.targetId)?.let {
                it.copy(snapshot = recalculateDerived(it.snapshot))
            }
            "PLACE_TECH" -> machineManager.placeItemFromHotbar(initialSnap, selected ?: return null)?.let {
                it.copy(snapshot = recalculateDerived(it.snapshot))
            }
            "CUT_GRASS_HAY" -> {
                val (nextSlots, added) = inventoryManager.addItem(initialSnap.slots, "hay", 1)
                val nextHay = if (!added && initialSnap.siloBuilt && initialSnap.siloHay < LivestockManager.MAX_SILO_HAY) initialSnap.siloHay + 1 else initialSnap.siloHay
                val tier = initialSnap.toolTiers[ToolType.SCYTHE] ?: ToolTier.PRIMITIVE
                val (nextVitals, collapsed) = vitalsManager.spendToolStamina(initialSnap.vitals, tier, false)
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(slots = nextSlots, siloHay = nextHay, vitals = nextVitals, statusBanner = "Cut +1 Pasture Hay!")),
                    cues = listOf(AudioCue.HOE_TILL to false),
                    popups = listOf(WorldPopupEffect(initialSnap.playerX, py + 1.4f, initialSnap.playerZ, "+1 Hay", 0xFFF2C94C)),
                    triggerSwing = true, bannerDurationSec = 2.0f, staminaCollapse = collapsed,
                )
            }
            "OPEN_SMELTER" -> ActionOutcome(initialSnap.copy(activeSmelterNodeId = act.targetId), openModal = HudModal.SMELTER)
            "COLLECT_SMELT" -> null
            "USE_PORTAL" -> if (act.targetId == "CAVERN") {
                ActionOutcome(initialSnap, openModal = HudModal.CAVERN_ELEVATOR)
            } else {
                ActionOutcome(initialSnap, openPortalTarget = act.targetId)
            }
            "DESCEND_LADDER" -> ActionOutcome(initialSnap, descendFloor = (initialSnap.cavernFloor + 1).coerceAtMost(60))
            "WEAPON_ATTACK" -> if (initialSnap.activeZone in setOf(ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS) && selectedDef?.toolType == ToolType.WEAPON) {
                fishingAndHuntManager.attackWildlifeMelee(initialSnap, ::recalculateDerived) ?: cavernManager.executeWeaponAttack(initialSnap, ::recalculateDerived)
            } else cavernManager.executeWeaponAttack(initialSnap, ::recalculateDerived)
            "SHIP_BIN" -> {
                val slot = selected ?: return null
                val def = selectedDef ?: return null
                val updatedSlots = inventoryManager.removeAtSlot(initialSnap.slots, slot.slotIndex, 1)
                val earned = inventoryManager.sellPricePerUnit(slot, def)
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(slots = updatedSlots, shippingBinGoldPending = initialSnap.shippingBinGoldPending + earned)),
                    cues = listOf(AudioCue.COIN_TRADE to true),
                    popups = listOf(WorldPopupEffect(HomesteadWorld.SHIPPING_BIN_X, 1.4f, HomesteadWorld.SHIPPING_BIN_Z, "+$earned G Queued", 0xFFE9AE38)),
                )
            }
            "BREAK_RIVER_ICE" -> {
                val tier = initialSnap.toolTiers[ToolType.PICKAXE] ?: ToolTier.PRIMITIVE
                val (nextVitals, collapsed) = vitalsManager.spendToolStamina(initialSnap.vitals, tier, isMining = true)
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(vitals = nextVitals, riverIceBroken = true, statusBanner = "River ice broken — fresh water accessible!")),
                    spatialCue = Triple(AudioCue.PICK_ORE, HomesteadWorld.RIVER_CENTER_X, initialSnap.playerZ),
                    impact = ImpactEvent(HomesteadWorld.RIVER_CENTER_X - 2.2f, 0.2f, initialSnap.playerZ, 0.78f, 0.94f, 1.0f, 18, 0.16f),
                    triggerSwing = true, bannerDurationSec = 2.8f, staminaCollapse = collapsed,
                )
            }
            "REFILL_WELL", "REFILL_RIVER" -> {
                val updated = initialSnap.slots.map { slot ->
                    if (slot.itemId in setOf("watering_can_primitive", "water_canteen", "insulated_flask")) slot.copy(fillCharges = slot.maxCharges) else slot
                }
                val newVitals = initialSnap.vitals.copy(thirst = (initialSnap.vitals.thirst + 40f).coerceAtMost(100f))
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(slots = updated, vitals = newVitals, statusBanner = "Refilled Watering Can & Canteen/Flask!")),
                    cues = listOf(AudioCue.WATER_SPLASH to true),
                    impact = ImpactEvent(initialSnap.playerX, py + 0.5f, initialSnap.playerZ, 0.25f, 0.85f, 1.0f, 16, 0.05f),
                    bannerDurationSec = 2.8f,
                )
            }
            "DRINK_PUDDLE" -> ActionOutcome(
                snapshot = recalculateDerived(initialSnap.copy(vitals = initialSnap.vitals.copy(thirst = (initialSnap.vitals.thirst + 20f).coerceAtMost(100f), sicknessRemainingMinutes = 60f), statusBanner = "Drank murky puddle water — Sickness!")),
                cues = listOf(AudioCue.WATER_SPLASH to true), bannerDurationSec = 3.5f,
            )
            "COLLECT_BATTERY" -> {
                val (nextSlots, added) = inventoryManager.addItem(initialSnap.slots, "battery_pack", 1)
                if (!added) return ActionOutcome(initialSnap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
                val updatedNodes = initialSnap.worldNodes.map { if (it.id == act.targetId) it.copy(batteryReady = false) else it }
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(slots = nextSlots, worldNodes = updatedNodes, statusBanner = "Collected Battery Pack (500 G)!")),
                    cues = listOf(AudioCue.COIN_TRADE to true),
                    popups = listOf(WorldPopupEffect(initialSnap.playerX, py + 1.8f, initialSnap.playerZ, "+1 Battery Pack", 0xFF42D7F5)),
                    bannerDurationSec = 2.5f,
                )
            }
            "ATTACH_TAPPER" -> attachTapper(initialSnap, act.targetId, selected ?: return null)
            "COLLECT_TAP" -> collectTapper(initialSnap, act.targetId)
            "CONSUME_ITEM" -> consumeSlot(initialSnap, selected?.slotIndex ?: return null, bannerOnSuccess = false)
            "TOGGLE_LANTERN" -> {
                val nextLit = !initialSnap.isLanternLit
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(isLanternLit = nextLit, statusBanner = if (nextLit) "Oil Lantern Lit (+3°C)" else "Oil Lantern Extinguished")),
                    cues = listOf(AudioCue.CAMPFIRE_LIGHT to false), bannerDurationSec = 2.2f,
                )
            }
            "PITCH_TENT", "PLACE_CAMPFIRE", "PLACE_LIGHTNING_ROD", "PLACE_FURNACE" -> placeWorldDeployable(initialSnap, act.targetKind, selected ?: return null)
            "HARVEST_CROP" -> farmExecutor.executeHarvestCrop(initialSnap, ::recalculateDerived)
            "HARVEST_TREE" -> farmExecutor.executeHarvestFruitTree(initialSnap, act.targetId, ::recalculateDerived)
            "TILL_SOIL", "WATER_SOIL", "FERTILIZE_TILE", "PLANT_SEED", "PLANT_SAPLING" -> farmExecutor.executeFarmTileAction(initialSnap, act.targetKind, ::recalculateDerived)
            "HIT_NODE" -> executeHitNode(initialSnap, act.targetId)
            else -> null
        }
    }

    private fun attachTapper(snap: GameStateSnapshot, treeId: String, slot: InventorySlot): ActionOutcome {
        val updatedSlots = inventoryManager.removeAtSlot(snap.slots, slot.slotIndex, 1)
        val readyDay = snap.time.totalAbsoluteDay + 3
        val updatedNodes = snap.nodesForActiveZone().map {
            if (it.id == treeId) it.copy(hasTapper = true, tapperReadyAbsDay = readyDay) else it
        }
        return ActionOutcome(
            snapshot = recalculateDerived(snap.withActiveZoneNodes(updatedNodes).copy(slots = updatedSlots, statusBanner = "Tapper attached! Ready in 3 days.")),
            cues = listOf(AudioCue.AXE_WOOD to true), bannerDurationSec = 2.5f, triggerCloudSync = true,
        )
    }

    private fun collectTapper(snap: GameStateSnapshot, treeId: String): ActionOutcome? {
        val node = snap.nodesForActiveZone().firstOrNull { it.id == treeId } ?: return null
        val outId = when (node.kind) {
            NodeKind.HARDWOOD_MAPLE -> "maple_syrup"
            NodeKind.PINE_TREE -> "pine_tar"
            else -> "oak_resin"
        }
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, outId, 1)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
        val updatedNodes = snap.nodesForActiveZone().map {
            if (it.id == treeId) it.copy(tapperReadyAbsDay = snap.time.totalAbsoluteDay + 3) else it
        }
        val ny = HomesteadWorld.terrainHeightAt(node.x, node.z, snap.activeZone)
        val name = ItemDatabase.get(outId)?.name ?: outId
        return ActionOutcome(
            snapshot = recalculateDerived(snap.withActiveZoneNodes(updatedNodes).copy(slots = nextSlots, statusBanner = "Collected $name!")),
            cues = listOf(AudioCue.COIN_TRADE to true),
            popups = listOf(WorldPopupEffect(node.x, ny + 1.7f, node.z, "+1 $name", 0xFFE9AE38)),
            bannerDurationSec = 2.5f,
        )
    }

    private fun placeWorldDeployable(snap: GameStateSnapshot, kindStr: String, slot: InventorySlot): ActionOutcome {
        val rad = Math.toRadians(snap.playerYawDeg.toDouble())
        val ext = ZoneWorldBuilder.zoneHalfExtent(snap.activeZone) - 2.5f
        val tx = (snap.playerX + sin(rad).toFloat() * 2.1f).coerceIn(-ext, ext)
        val tz = (snap.playerZ + cos(rad).toFloat() * 2.1f).coerceIn(-ext, ext)
        val kind = when (kindStr) {
            "PITCH_TENT" -> NodeKind.TENT
            "PLACE_LIGHTNING_ROD" -> NodeKind.LIGHTNING_ROD
            "PLACE_FURNACE" -> NodeKind.FURNACE
            else -> NodeKind.CAMPFIRE
        }
        val node = WorldNode("${kind.name.lowercase()}_${System.currentTimeMillis()}", kind, tx, tz, 999, 999)
        val updatedSlots = inventoryManager.removeAtSlot(snap.slots, slot.slotIndex, 1)
        val label = when (kind) {
            NodeKind.TENT -> "Camping Tent pitched!"
            NodeKind.LIGHTNING_ROD -> "Lightning Rod installed!"
            NodeKind.FURNACE -> "Stone Furnace installed!"
            else -> "Campfire lit!"
        }
        return ActionOutcome(
            snapshot = recalculateDerived(snap.withActiveZoneNodes(snap.nodesForActiveZone() + node).copy(slots = updatedSlots, statusBanner = label)),
            cues = listOf((if (kind == NodeKind.TENT) AudioCue.TENT_PITCH else AudioCue.CAMPFIRE_LIGHT) to true),
            bannerDurationSec = 2.5f, triggerCloudSync = true,
        )
    }

    fun consumeSlot(snap: GameStateSnapshot, slotIndex: Int, bannerOnSuccess: Boolean = true): ActionOutcome? {
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return null
        if (def.armorTierGranted > 0) {
            val nextArmor = maxOf(snap.armorTier, def.armorTierGranted)
            return ActionOutcome(
                snapshot = recalculateDerived(snap.copy(armorTier = nextArmor, statusBanner = "Equipped ${def.name}!")),
                cues = listOf(AudioCue.UI_TAP to true), bannerDurationSec = 2.6f, triggerCloudSync = true,
            )
        }
        val eff = def.vitalEffects ?: return null
        val py = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ, snap.activeZone)
        val updatedSlots = if (def.toolType == ToolType.CANTEEN) {
            if (slot.fillCharges <= 0) return ActionOutcome(snap.copy(statusBanner = "${def.name} empty! Refill at Well or River."), bannerDurationSec = 2.5f)
            snap.slots.toMutableList().apply { this[slotIndex] = slot.copy(fillCharges = slot.fillCharges - 1) }
        } else inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)

        val v = snap.vitals
        val nextVitals = v.copy(
            hp = (v.hp + eff.hpDelta).coerceIn(0f, v.maxHp),
            stamina = (v.stamina + eff.staminaDelta).coerceIn(0f, v.maxStamina),
            hunger = (v.hunger + eff.hungerDelta).coerceIn(0f, 100f),
            thirst = (v.thirst + eff.thirstDelta).coerceIn(0f, 100f),
            bodyTempC = (v.bodyTempC + eff.tempDeltaC).coerceIn(-10f, 55f),
            sicknessRemainingMinutes = when {
                eff.curesSickness -> 0f
                eff.causesSickness -> 60f
                else -> v.sicknessRemainingMinutes
            },
            miningSpeedBuff = v.miningSpeedBuff || eff.grantsMiningBuff,
        )
        return ActionOutcome(
            snapshot = recalculateDerived(snap.copy(slots = updatedSlots, vitals = nextVitals, statusBanner = if (bannerOnSuccess) "Consumed ${def.name}" else snap.statusBanner)),
            cues = listOf(def.audioCue to true),
            popups = listOf(WorldPopupEffect(snap.playerX, py + 1.9f, snap.playerZ, "Used ${def.name}", 0xFF5CE08E)),
            bannerDurationSec = if (bannerOnSuccess) 2.5f else 0f,
        )
    }

    fun applySleep(snap: GameStateSnapshot, coordinator: CombatZoneCoordinator): Pair<GameStateSnapshot, Int> {
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = false)
        val payout = snap.shippingBinGoldPending
        val farmOvernight = farmSeasonManager.processOvernight(
            snap.time, outcome.nextTime, snap.farmTiles, snap.fruitTrees, snap.worldNodes,
            snap.machineJobs, snap.animals, snap.siloHay,
        )
        val upg = coordinator.resolvePendingToolUpgrade(snap, outcome.nextTime.totalAbsoluteDay)
        val nextExploration = machineManager.triggerOvernightSnareTraps(coordinator.respawnExplorationNodes(snap.explorationNodes, outcome.nextTime.day))
        val nextSnap = recalculateDerived(
            snap.copy(
                gold = (snap.gold - outcome.goldPenalty + payout).coerceAtLeast(0),
                shippingBinGoldPending = 0,
                time = outcome.nextTime,
                vitals = snap.vitals.copy(hp = snap.vitals.maxHp * outcome.hpFraction, stamina = snap.vitals.maxStamina * outcome.staminaFraction, deepSleepBuff = outcome.deepSleepBuff, miningSpeedBuff = false),
                slots = upg.slots, toolTiers = upg.toolTiers, pendingToolUpgrade = upg.pendingJob,
                farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
                machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
                explorationNodes = nextExploration, riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
                activeModal = HudModal.NONE,
                statusBanner = listOfNotNull(
                    "${outcome.nextTime.season.displayName} Day ${outcome.nextTime.day} (${outcome.nextTime.weather.displayName})",
                    if (outcome.deepSleepBuff) "Deep Sleep +15%" else null,
                    if (payout > 0) "+$payout G Shipped" else null,
                    upg.note, farmOvernight.extraBanner,
                ).joinToString(" • "),
            )
        )
        return nextSnap to payout
    }

    fun applyClinicRescue(snap: GameStateSnapshot): Pair<GameStateSnapshot, Int> {
        val penalty = (snap.gold * 0.15f).toInt()
        val (keptSlots, dropped) = inventoryManager.dropItemsForClinicPenalty(snap.slots, 3)
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = true)
        val farmOvernight = farmSeasonManager.processOvernight(
            snap.time, outcome.nextTime, snap.farmTiles, snap.fruitTrees, snap.worldNodes,
            snap.machineJobs, snap.animals, snap.siloHay,
        )
        val report = ClinicIncidentReport(
            title = "Village Clinic Rescue",
            summary = "You collapsed and were carried to Willow Clinic from ${snap.activeZone.displayName}.",
            goldLost = penalty,
            recoveredNote = if (dropped.isNotEmpty()) "${dropped.size} items stored at Lost & Found." else "All tools safely kept.",
        )
        val next = recalculateDerived(
            snap.copy(
                gold = (snap.gold - penalty).coerceAtLeast(0), time = outcome.nextTime,
                vitals = snap.vitals.copy(hp = snap.vitals.maxHp * 0.75f, stamina = snap.vitals.maxStamina * 0.65f, hunger = 60f, thirst = 65f, bodyTempC = 24.0f, sicknessRemainingMinutes = 0f, miningSpeedBuff = false),
                activeZone = ZoneId.HOMESTEAD, cavernFloor = 0, playerX = -4.0f, playerZ = -6.0f,
                cavernNodes = emptyList(), activeMonsters = emptyList(), wildlife = emptyList(), activeArrows = emptyList(), lockOnTargetId = null,
                slots = keptSlots, farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
                machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
                riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
                lostAndFound = (snap.lostAndFound + dropped).take(15), activeModal = HudModal.CLINIC_REPORT, clinicReport = report,
            )
        )
        return next to penalty
    }

    fun applyForcedPassOut(snap: GameStateSnapshot, fromStamina: Boolean, coordinator: CombatZoneCoordinator): GameStateSnapshot {
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = true)
        val farmOvernight = farmSeasonManager.processOvernight(
            snap.time, outcome.nextTime, snap.farmTiles, snap.fruitTrees, snap.worldNodes,
            snap.machineJobs, snap.animals, snap.siloHay,
        )
        val upg = coordinator.resolvePendingToolUpgrade(snap, outcome.nextTime.totalAbsoluteDay)
        val report = ClinicIncidentReport(
            title = if (fromStamina) "Exhaustion Collapse" else "Late Night Pass-Out (02:00 AM)",
            summary = "You passed out in the wild and woke at 08:00 AM inside the Homestead.",
            goldLost = outcome.goldPenalty,
            recoveredNote = "Woke with 50% Stamina. Rest before midnight for Deep Sleep (+15% efficiency).",
        )
        return recalculateDerived(
            snap.copy(
                gold = (snap.gold - outcome.goldPenalty).coerceAtLeast(0), time = outcome.nextTime,
                vitals = snap.vitals.copy(hp = snap.vitals.maxHp * 0.85f, stamina = snap.vitals.maxStamina * 0.50f, deepSleepBuff = false, miningSpeedBuff = false),
                activeZone = ZoneId.HOMESTEAD, cavernFloor = 0, playerX = -4.0f, playerZ = -6.0f,
                cavernNodes = emptyList(), activeMonsters = emptyList(), wildlife = emptyList(), activeArrows = emptyList(), lockOnTargetId = null,
                slots = upg.slots, toolTiers = upg.toolTiers, pendingToolUpgrade = upg.pendingJob,
                farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
                machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
                riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
                activeModal = HudModal.CLINIC_REPORT, clinicReport = report,
            )
        )
    }

    fun applyCraft(snap: GameStateSnapshot, recipe: CraftingRecipe): ActionOutcome? {
        val nearFire = snap.nodesForActiveZone().any {
            it.isActive && it.kind == NodeKind.CAMPFIRE && HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 5.5f
        }
        if (recipe.requiresCampfire && !nearFire) return ActionOutcome(snap.copy(statusBanner = "Stand near an active Campfire to cook this!"), bannerDurationSec = 2.5f)
        for ((ingId, reqQty) in recipe.ingredients) {
            if (inventoryManager.countItem(snap.slots, ingId) < reqQty) return null
        }
        var workingSlots = snap.slots
        for ((ingId, reqQty) in recipe.ingredients) workingSlots = inventoryManager.removeItem(workingSlots, ingId, reqQty).first
        val (finalSlots, added) = inventoryManager.addItem(workingSlots, recipe.outputItemId, recipe.outputQty)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "No free slot in pack!"), bannerDurationSec = 2.5f)
        val outName = ItemDatabase.get(recipe.outputItemId)?.name ?: recipe.outputItemId
        return ActionOutcome(snapshot = recalculateDerived(snap.copy(slots = finalSlots, statusBanner = "Crafted $outName x${recipe.outputQty}!")), cues = listOf(AudioCue.CAMPFIRE_LIGHT to true), bannerDurationSec = 2.5f)
    }

    private fun executeHitNode(snap: GameStateSnapshot, targetId: String): ActionOutcome? {
        val zoneNodes = snap.nodesForActiveZone()
        val node = zoneNodes.firstOrNull { it.id == targetId && it.isActive } ?: return null
        val axeTier = snap.toolTiers[ToolType.AXE] ?: ToolTier.PRIMITIVE
        val pickTier = snap.toolTiers[ToolType.PICKAXE] ?: ToolTier.PRIMITIVE
        if (node.kind == NodeKind.HARDWOOD_MAPLE && axeTier.level < ToolTier.IRON.level) {
            return ActionOutcome(snap.copy(statusBanner = "Requires Iron+ Axe for Hardwood Maple!"), bannerDurationSec = 2.8f, triggerSwing = true)
        }
        val isTree = node.kind in setOf(NodeKind.OAK_TREE, NodeKind.PINE_TREE, NodeKind.HARDWOOD_MAPLE)
        val isMining = node.kind in setOf(NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE, NodeKind.CAVE_ROCK)
        val activeTier = if (isTree) axeTier else if (isMining) pickTier else ToolTier.PRIMITIVE
        val (nextVitals, collapsed) = vitalsManager.spendToolStamina(snap.vitals, activeTier, isMining)
        val baseDmg = 1 + (activeTier.level / 2)
        val dmg = if (isMining && snap.vitals.miningSpeedBuff && Random.nextFloat() < 0.35f) baseDmg + 1 else baseDmg
        val newHp = (node.hp - dmg).coerceAtLeast(0)
        val ny = HomesteadWorld.terrainHeightAt(node.x, node.z, snap.activeZone)
        var nextSlots = snap.slots
        val popups = mutableListOf<WorldPopupEffect>()
        var updatedNodes = zoneNodes.map { if (it.id == node.id) it.copy(hp = newHp, respawnDay = snap.time.day + 2) else it }

        if (newHp == 0) {
            val drops = when (node.kind) {
                NodeKind.OAK_TREE -> listOf("wood" to Random.nextInt(12, 16), "sap" to 2)
                NodeKind.PINE_TREE -> listOf("wood" to Random.nextInt(12, 16), "pine_tar" to 1)
                NodeKind.HARDWOOD_MAPLE -> listOf("hardwood" to Random.nextInt(8, 11))
                NodeKind.STONE_BOULDER -> listOf("stone" to 4)
                NodeKind.COPPER_NODE -> listOf("copper_ore" to 2, "stone" to 2)
                NodeKind.CAVE_ROCK -> listOf((node.oreVariant.ifBlank { "stone" }) to Random.nextInt(1, 3), "stone" to 1)
                NodeKind.WILD_BERRY_BUSH -> listOf("wild_berry" to 2)
                NodeKind.WILD_FLOWER -> listOf("wild_flower" to 1)
                NodeKind.MEDICINAL_HERB -> listOf("medicinal_herb" to 1)
                NodeKind.EDIBLE_MUSHROOM -> listOf("edible_mushroom" to 1)
                NodeKind.TOXIC_MUSHROOM -> listOf("toxic_mushroom" to 1)
                else -> emptyList()
            }
            for ((itemId, qty) in drops) {
                val res = inventoryManager.addItem(nextSlots, itemId, qty)
                if (res.second) {
                    nextSlots = res.first
                    popups += WorldPopupEffect(node.x, ny + 1.3f, node.z, "+$qty ${ItemDatabase.get(itemId)?.name ?: itemId}", 0xFFE9AE38)
                }
            }
            if (node.kind == NodeKind.CAVE_ROCK && snap.cavernFloor in 1..59 && updatedNodes.none { it.kind == NodeKind.CAVE_LADDER }) {
                val anyRocksLeft = updatedNodes.any { it.isActive && it.kind == NodeKind.CAVE_ROCK }
                if (!anyRocksLeft || Random.nextFloat() < 0.30f) {
                    updatedNodes = updatedNodes + WorldNode("ladder_${snap.cavernFloor}", NodeKind.CAVE_LADDER, node.x, node.z, 999, 999)
                    popups += WorldPopupEffect(node.x, 2.1f, node.z, "Ladder Found!", 0xFF5CE08E)
                }
            }
        }
        val cue = when {
            isTree -> AudioCue.AXE_WOOD
            isMining -> AudioCue.PICK_ORE
            else -> AudioCue.HOE_TILL
        }
        val impact = when {
            isTree -> ImpactEvent(node.x, ny + 1.1f, node.z, 0.68f, 0.46f, 0.25f, 14, 0.14f)
            isMining -> ImpactEvent(node.x, ny + 0.5f, node.z, 0.96f, 0.72f, 0.35f, 16, 0.18f)
            else -> ImpactEvent(node.x, ny + 0.4f, node.z, 0.72f, 0.42f, 0.88f, 10, 0.05f)
        }
        return ActionOutcome(
            snapshot = recalculateDerived(snap.withActiveZoneNodes(updatedNodes).copy(vitals = nextVitals, slots = nextSlots)),
            spatialCue = Triple(cue, node.x, node.z), impact = impact, popups = popups, triggerSwing = true, staminaCollapse = collapsed,
        )
    }
}
