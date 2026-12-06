package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.CameraMode
import com.example.domain.ClinicIncidentReport
import com.example.domain.ContextualAction
import com.example.domain.CraftingRecipe
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.ShippingLineItem
import com.example.domain.ShippingSummary
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.WaterBody
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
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
    val socialManager: SocialManager = SocialManager(inventoryManager),
    val festivalManager: FestivalManager = FestivalManager(inventoryManager),
    val chestAndHouseManager: ChestAndHouseManager = ChestAndHouseManager(inventoryManager),
) {
    private val farmExecutor = FarmActionExecutor(inventoryManager, vitalsManager, farmSeasonManager)

    fun recalculateDerived(snap: GameStateSnapshot): GameStateSnapshot {
        val socialReady = socialManager.ensureInitialized(snap)
        val def = socialReady.selectedItemDef
        val cameraMode = if (socialReady.activeZone == ZoneId.HOMESTEAD && def?.triggersGridMode == true) CameraMode.GRID_MODE else CameraMode.ORBIT
        return socialReady.copy(
            cameraMode = cameraMode,
            contextualAction = ContextualActionResolver.resolve(socialReady),
            totalWeightKg = inventoryManager.totalWeightKg(socialReady.slots),
            inHotSprings = ZoneWorldBuilder.isInHotSprings(socialReady.activeZone, socialReady.playerX, socialReady.playerZ),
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
            "OPEN_CARPENTRY" -> ActionOutcome(initialSnap, openModal = HudModal.CARPENTRY)
            "OPEN_TAILOR" -> ActionOutcome(initialSnap, openModal = HudModal.TAILOR)
            "OPEN_MAILBOX" -> ActionOutcome(initialSnap, openModal = HudModal.MAILBOX)
            "OPEN_FESTIVAL" -> ActionOutcome(initialSnap, openModal = HudModal.FESTIVAL)
            "OPEN_LIVESTOCK" -> ActionOutcome(initialSnap, openModal = HudModal.LIVESTOCK)
            "OPEN_CHEST" -> chestAndHouseManager.openChest(initialSnap, act.targetId)
            "OPEN_MACHINE" -> ActionOutcome(initialSnap.copy(activeMachineNodeId = act.targetId), openModal = HudModal.ARTISAN_MACHINE)
            "OPEN_SMELTER" -> ActionOutcome(initialSnap.copy(activeSmelterNodeId = act.targetId), openModal = HudModal.SMELTER)
            "TALK_NPC" -> socialManager.talkToNpc(initialSnap, act.targetId)?.let { it.copy(snapshot = recalculateDerived(it.snapshot)) }
            "COLLECT_EGG" -> festivalManager.collectEggTarget(initialSnap, act.targetId)?.let { it.copy(snapshot = recalculateDerived(it.snapshot)) }
            "INSPECT_GREENHOUSE" -> {
                val msg = if (initialSnap.time.year >= 2) "Visit Maya's Carpentry in Willow Town to restore Greenhouse (35,000 G)!"
                else "Collapsed Glasshouse — Maya can restore this starting Year 2 (35,000 G)."
                ActionOutcome(initialSnap.copy(statusBanner = msg), bannerDurationSec = 3.2f)
            }
            "COLLECT_MACHINE" -> {
                val (nextSnap, itemName) = machineManager.collectMachineOutput(initialSnap, act.targetId) ?: return null
                ActionOutcome(recalculateDerived(nextSnap), cues = if (itemName.isNotEmpty()) listOf(AudioCue.COIN_TRADE to true) else emptyList(), bannerDurationSec = 2.5f)
            }
            "INTERACT_ANIMAL" -> livestockManager.interactWithAnimal(initialSnap, act.targetId)?.let { it.copy(snapshot = recalculateDerived(it.snapshot)) }
            "START_FISHING" -> fishingAndHuntManager.startFishing(initialSnap, WaterBody.fromRaw(act.targetId))
            "COLLECT_SNARE" -> machineManager.collectSnareTrap(initialSnap, act.targetId)?.let { it.copy(snapshot = recalculateDerived(it.snapshot)) }
            "PLACE_TECH" -> machineManager.placeItemFromHotbar(initialSnap, selected ?: return null)?.let { it.copy(snapshot = recalculateDerived(it.snapshot)) }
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
            "USE_PORTAL" -> if (act.targetId == "CAVERN") ActionOutcome(initialSnap, openModal = HudModal.CAVERN_ELEVATOR)
            else ActionOutcome(initialSnap, openPortalTarget = act.targetId)
            "DESCEND_LADDER" -> ActionOutcome(initialSnap, descendFloor = (initialSnap.cavernFloor + 1).coerceAtMost(60))
            "WEAPON_ATTACK" -> if (initialSnap.activeZone in setOf(ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS) && selectedDef?.toolType == ToolType.WEAPON) {
                fishingAndHuntManager.attackWildlifeMelee(initialSnap, ::recalculateDerived) ?: cavernManager.executeWeaponAttack(initialSnap, ::recalculateDerived)
            } else cavernManager.executeWeaponAttack(initialSnap, ::recalculateDerived)
            "SHIP_BIN" -> shipSelectedItem(initialSnap, selected ?: return null)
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
            "TILL_SOIL", "WATER_SOIL", "FERTILIZE_TILE", "PLANT_SEED", "PLANT_SAPLING", "PLANT_WILDCARD_TREE" ->
                farmExecutor.executeFarmTileAction(initialSnap, act.targetKind, ::recalculateDerived)
            "HIT_NODE" -> executeHitNode(initialSnap, act.targetId)
            else -> null
        }
    }

    fun executeSecondaryAction(initialSnap: GameStateSnapshot): ActionOutcome? {
        val act = initialSnap.contextualAction
        if (act.secondaryLabel == null) return null
        return when (act.secondaryTargetKind) {
            "GIFT_NPC" -> {
                val slotIdx = initialSnap.selectedSlot?.slotIndex ?: return null
                socialManager.giftToNpc(initialSnap, act.secondaryTargetId, slotIdx)?.let {
                    it.copy(snapshot = recalculateDerived(it.snapshot))
                }
            }
            "PICK_UP_NODE" -> machineManager.reclaimDeployable(initialSnap, act.secondaryTargetId)?.let {
                it.copy(snapshot = recalculateDerived(it.snapshot))
            }
            else -> null
        }
    }

    private fun shipSelectedItem(snap: GameStateSnapshot, slot: InventorySlot): ActionOutcome? {
        val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return null
        val updatedSlots = inventoryManager.removeAtSlot(snap.slots, slot.slotIndex, 1)
        val unitPrice = inventoryManager.sellPricePerUnit(slot, def)
        val curItems = snap.shippingBinItems.toMutableList()
        val matchIdx = curItems.indexOfFirst { it.itemId == def.id && it.quality == slot.quality && it.unitPrice == unitPrice }
        if (matchIdx >= 0) {
            val prev = curItems[matchIdx]
            curItems[matchIdx] = prev.copy(quantity = prev.quantity + 1)
        } else {
            curItems += ShippingLineItem(def.id, def.name, 1, slot.quality, unitPrice)
        }
        return ActionOutcome(
            snapshot = recalculateDerived(
                snap.copy(slots = updatedSlots, shippingBinGoldPending = snap.shippingBinGoldPending + unitPrice, shippingBinItems = curItems)
            ),
            cues = listOf(AudioCue.COIN_TRADE to true),
            popups = listOf(WorldPopupEffect(HomesteadWorld.SHIPPING_BIN_X, 1.4f, HomesteadWorld.SHIPPING_BIN_Z, "+$unitPrice G Queued", 0xFFE9AE38)),
        )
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
        val nextMaxHp = (v.maxHp + eff.maxHpDelta).coerceIn(100f, 200f)
        val nextMaxStam = (v.maxStamina + eff.maxStaminaDelta).coerceIn(100f, 250f)
        val nextVitals = v.copy(
            maxHp = nextMaxHp,
            maxStamina = nextMaxStam,
            hp = (v.hp + eff.hpDelta).coerceIn(0f, nextMaxHp),
            stamina = (v.stamina + eff.staminaDelta).coerceIn(0f, nextMaxStam),
            hunger = (v.hunger + eff.hungerDelta).coerceIn(0f, 100f),
            thirst = (v.thirst + eff.thirstDelta).coerceIn(0f, 100f),
            bodyTempC = (v.bodyTempC + eff.tempDeltaC).coerceIn(-10f, 55f),
            sicknessRemainingMinutes = when {
                eff.curesSickness -> 0f; eff.causesSickness -> 60f; else -> v.sicknessRemainingMinutes
            },
            miningSpeedBuff = v.miningSpeedBuff || eff.grantsMiningBuff,
        )
        val bonusNote = when {
            eff.maxStaminaDelta > 0f -> "Max Stamina -> ${nextMaxStam.toInt()}!"
            eff.maxHpDelta > 0f -> "Max HP -> ${nextMaxHp.toInt()}!"
            else -> null
        }
        return ActionOutcome(
            snapshot = recalculateDerived(snap.copy(slots = updatedSlots, vitals = nextVitals, statusBanner = bonusNote ?: if (bannerOnSuccess) "Consumed ${def.name}" else snap.statusBanner)),
            cues = listOf(def.audioCue to true),
            popups = listOf(WorldPopupEffect(snap.playerX, py + 1.9f, snap.playerZ, bonusNote ?: "Used ${def.name}", 0xFF5CE08E)),
            bannerDurationSec = if (bonusNote != null || bannerOnSuccess) 2.8f else 0f,
            triggerCloudSync = bonusNote != null,
        )
    }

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
        val nextExploration = machineManager.triggerOvernightSnareTraps(coordinator.respawnExplorationNodes(snap.explorationNodes, outcome.nextTime.day))
        var overnightSnap = snap.copy(
            gold = (snap.gold - outcome.goldPenalty + payout).coerceAtLeast(0),
            shippingBinGoldPending = 0, shippingBinItems = emptyList(), lastShippingSummary = summary,
            time = outcome.nextTime,
            vitals = snap.vitals.copy(hp = snap.vitals.maxHp * outcome.hpFraction, stamina = snap.vitals.maxStamina * outcome.staminaFraction, deepSleepBuff = outcome.deepSleepBuff, miningSpeedBuff = false),
            slots = upg.slots, toolTiers = upg.toolTiers, pendingToolUpgrade = upg.pendingJob,
            farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
            machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
            explorationNodes = nextExploration, riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
            activeModal = if (summary != null) HudModal.SHIPPING_SUMMARY else HudModal.NONE,
        )
        overnightSnap = socialManager.processOvernight(overnightSnap, outcome.nextTime)
        overnightSnap = festivalManager.prepareFestivalForDay(overnightSnap, outcome.nextTime)
        val festBanner = overnightSnap.festivalState?.let { "Today: ${it.kind.title} in Willow Town!" }
        return recalculateDerived(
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
            vitals = snap.vitals.copy(hp = snap.vitals.maxHp * 0.75f, stamina = snap.vitals.maxStamina * 0.65f, hunger = 60f, thirst = 65f, bodyTempC = 24.0f, sicknessRemainingMinutes = 0f, miningSpeedBuff = false),
            activeZone = ZoneId.HOMESTEAD, cavernFloor = 0, playerX = -4.0f, playerZ = -6.0f,
            cavernNodes = emptyList(), activeMonsters = emptyList(), wildlife = emptyList(), activeArrows = emptyList(), lockOnTargetId = null,
            slots = keptSlots, farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
            machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
            riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
            lostAndFound = (snap.lostAndFound + dropped).take(15), activeModal = HudModal.CLINIC_REPORT, clinicReport = report,
        )
        next = socialManager.processOvernight(next, outcome.nextTime)
        next = festivalManager.prepareFestivalForDay(next, outcome.nextTime)
        return recalculateDerived(next) to penalty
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
            cavernNodes = emptyList(), activeMonsters = emptyList(), wildlife = emptyList(), activeArrows = emptyList(), lockOnTargetId = null,
            slots = upg.slots, toolTiers = upg.toolTiers, pendingToolUpgrade = upg.pendingJob,
            farmTiles = farmOvernight.farmTiles, fruitTrees = farmOvernight.fruitTrees, worldNodes = farmOvernight.worldNodes,
            machineJobs = farmOvernight.machineJobs, animals = farmOvernight.animals, siloHay = farmOvernight.siloHay,
            riverIceBroken = farmOvernight.riverIceBroken, snowCoverAmount = farmOvernight.snowCoverAmount,
            activeModal = HudModal.CLINIC_REPORT, clinicReport = report,
        )
        next = socialManager.processOvernight(next, outcome.nextTime)
        next = festivalManager.prepareFestivalForDay(next, outcome.nextTime)
        return recalculateDerived(next)
    }

    fun applyCraft(snap: GameStateSnapshot, recipe: CraftingRecipe): ActionOutcome? {
        if (recipe.requiresKitchen && !snap.houseKitchenUnlocked) {
            return ActionOutcome(snap.copy(statusBanner = "Build Farmhouse Kitchen at Maya's Carpentry (5,000 G) to cook this!"), bannerDurationSec = 2.8f)
        }
        val nearFire = snap.nodesForActiveZone().any {
            it.isActive && it.kind == NodeKind.CAMPFIRE && HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 5.5f
        }
        if (recipe.requiresCampfire && !nearFire && !snap.houseKitchenUnlocked) {
            return ActionOutcome(snap.copy(statusBanner = "Stand near an active Campfire (or build Kitchen) to cook this!"), bannerDurationSec = 2.6f)
        }
        for ((ingId, reqQty) in recipe.ingredients) {
            if (inventoryManager.countItem(snap.slots, ingId) < reqQty) return null
        }
        var workingSlots = snap.slots
        for ((ingId, reqQty) in recipe.ingredients) workingSlots = inventoryManager.removeItem(workingSlots, ingId, reqQty).first
        val (finalSlots, added) = inventoryManager.addItem(workingSlots, recipe.outputItemId, recipe.outputQty)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "No free slot in pack!"), bannerDurationSec = 2.5f)
        val outName = ItemDatabase.get(recipe.outputItemId)?.name ?: recipe.outputItemId
        return ActionOutcome(
            snapshot = recalculateDerived(snap.copy(slots = finalSlots, statusBanner = "Crafted $outName x${recipe.outputQty}!")),
            cues = listOf(AudioCue.CAMPFIRE_LIGHT to true), bannerDurationSec = 2.5f,
        )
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
            val drops = mutableListOf<Pair<String, Int>>()
            when (node.kind) {
                NodeKind.OAK_TREE -> { drops += "wood" to Random.nextInt(12, 16); drops += "sap" to 2; drops += "acorn" to 1 }
                NodeKind.PINE_TREE -> { drops += "wood" to Random.nextInt(12, 16); drops += "pine_tar" to 1; drops += "pinecone" to 1 }
                NodeKind.HARDWOOD_MAPLE -> drops += "hardwood" to Random.nextInt(8, 11)
                NodeKind.STONE_BOULDER -> drops += "stone" to 4
                NodeKind.COPPER_NODE -> { drops += "copper_ore" to 2; drops += "stone" to 2 }
                NodeKind.CAVE_ROCK -> {
                    drops += (node.oreVariant.ifBlank { "stone" }) to Random.nextInt(1, 3)
                    drops += "stone" to 1
                    cavernManager.rollGeodeDropForFloor(snap.cavernFloor)?.let { drops += it to 1 }
                }
                NodeKind.WILD_BERRY_BUSH -> drops += "wild_berry" to 2
                NodeKind.WILD_FLOWER -> drops += "wild_flower" to 1
                NodeKind.MEDICINAL_HERB -> drops += "medicinal_herb" to 1
                NodeKind.EDIBLE_MUSHROOM -> drops += "edible_mushroom" to 1
                NodeKind.TOXIC_MUSHROOM -> drops += "toxic_mushroom" to 1
                else -> {}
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
            isTree -> AudioCue.AXE_WOOD; isMining -> AudioCue.PICK_ORE; else -> AudioCue.HOE_TILL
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
