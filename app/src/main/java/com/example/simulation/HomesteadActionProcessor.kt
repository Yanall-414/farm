package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.CameraMode
import com.example.domain.ClinicIncidentReport
import com.example.domain.ContextualAction
import com.example.domain.CraftingRecipe
import com.example.domain.FarmTileState
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.NodeKind
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import com.example.engine.ImpactEvent
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class WorldPopupEffect(
    val x: Float,
    val y: Float,
    val z: Float,
    val text: String,
    val colorArgb: Long,
)

data class ActionOutcome(
    val snapshot: GameStateSnapshot,
    val cues: List<Pair<AudioCue, Boolean>> = emptyList(),
    val spatialCue: Triple<AudioCue, Float, Float>? = null,
    val impact: ImpactEvent? = null,
    val popups: List<WorldPopupEffect> = emptyList(),
    val triggerSwing: Boolean = false,
    val openModal: HudModal? = null,
    val bannerDurationSec: Float = 0f,
    val triggerCloudSync: Boolean = false,
    val staminaCollapse: Boolean = false,
)

class HomesteadActionProcessor(
    private val inventoryManager: InventoryManager,
    private val vitalsManager: VitalsManager,
    private val timeManager: TimeManager,
) {
    fun recalculateDerived(snap: GameStateSnapshot): GameStateSnapshot {
        val def = snap.selectedItemDef
        val cameraMode = if (def?.triggersGridMode == true) CameraMode.GRID_MODE else CameraMode.ORBIT
        return snap.copy(
            cameraMode = cameraMode,
            contextualAction = resolveContextualAction(snap),
            totalWeightKg = inventoryManager.totalWeightKg(snap.slots),
        )
    }

    fun resolveContextualAction(snap: GameStateSnapshot): ContextualAction {
        val def = snap.selectedItemDef
        val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        val tile = snap.farmTiles["${gx}_$gz"]

        if (HomesteadWorld.distance(snap.playerX, snap.playerZ, HomesteadWorld.FARMHOUSE_DOOR_X, HomesteadWorld.FARMHOUSE_DOOR_Z) <= 2.4f) {
            return ContextualAction("Sleep (Home)", true, "SLEEP_HOME")
        }
        val nearTent = snap.worldNodes.firstOrNull {
            it.isActive && it.kind == NodeKind.TENT && HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 2.4f
        }
        if (nearTent != null) return ContextualAction("Sleep (Tent)", true, "SLEEP_TENT", nearTent.id)
        if (HomesteadWorld.distance(snap.playerX, snap.playerZ, HomesteadWorld.MARKET_X, HomesteadWorld.MARKET_Z) <= 3.3f) {
            return ContextualAction("Outpost Shop", true, "OPEN_MARKET")
        }
        if (HomesteadWorld.distance(snap.playerX, snap.playerZ, HomesteadWorld.WELL_X, HomesteadWorld.WELL_Z) <= 2.4f) {
            return ContextualAction("Drink & Refill", true, "REFILL_WELL")
        }
        if (abs(snap.playerX - HomesteadWorld.RIVER_CENTER_X) <= HomesteadWorld.RIVER_HALF_WIDTH + 1.8f) {
            return ContextualAction("River Water", true, "REFILL_RIVER")
        }
        if (HomesteadWorld.distance(snap.playerX, snap.playerZ, HomesteadWorld.PUDDLE_X, HomesteadWorld.PUDDLE_Z) <= 2.0f) {
            return ContextualAction("Drink Puddle?", true, "DRINK_PUDDLE")
        }
        if (HomesteadWorld.distance(snap.playerX, snap.playerZ, HomesteadWorld.SHIPPING_BIN_X, HomesteadWorld.SHIPPING_BIN_Z) <= 2.2f &&
            def != null && def.basePrice > 0 && def.category != ItemCategory.TOOL && def.category != ItemCategory.GEAR
        ) {
            return ContextualAction("Ship ${def.name}", true, "SHIP_BIN")
        }

        if (tile?.readyToHarvest == true) return ContextualAction("Harvest Crop", true, "HARVEST_CROP")

        when (def?.toolType) {
            ToolType.HOE -> if (HomesteadWorld.isFarmCellValid(gx, gz)) {
                return ContextualAction("Till Soil", true, "TILL_SOIL")
            }
            ToolType.WATERING_CAN -> if (HomesteadWorld.isFarmCellValid(gx, gz) && tile?.tilled == true) {
                return ContextualAction("Water Tile", true, "WATER_SOIL")
            }
            ToolType.AXE -> {
                val tree = snap.worldNodes.firstOrNull {
                    it.isActive && (it.kind == NodeKind.OAK_TREE || it.kind == NodeKind.PINE_TREE) &&
                        HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 2.7f
                }
                if (tree != null) return ContextualAction("Chop Tree", true, "HIT_NODE", tree.id)
            }
            ToolType.PICKAXE -> {
                val rock = snap.worldNodes.firstOrNull {
                    it.isActive && (it.kind == NodeKind.STONE_BOULDER || it.kind == NodeKind.COPPER_NODE) &&
                        HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 2.5f
                }
                if (rock != null) return ContextualAction("Mine Rock", true, "HIT_NODE", rock.id)
            }
            ToolType.CANTEEN -> return ContextualAction("Sip Canteen", true, "CONSUME_ITEM")
            ToolType.LANTERN -> return ContextualAction(if (snap.isLanternLit) "Lantern Off" else "Lantern On", true, "TOGGLE_LANTERN")
            else -> {}
        }

        if (def?.category == ItemCategory.SEED && tile?.tilled == true && tile.seedId == null) {
            return ContextualAction("Plant Seed", true, "PLANT_SEED")
        }
        if (def?.id == "camping_tent") return ContextualAction("Pitch Tent", true, "PITCH_TENT")
        if (def?.id == "campfire_kit") return ContextualAction("Light Campfire", true, "PLACE_CAMPFIRE")
        if (def?.vitalEffects != null) return ContextualAction("Use ${def.name}", true, "CONSUME_ITEM")

        val bush = snap.worldNodes.firstOrNull {
            it.isActive && it.kind == NodeKind.WILD_BERRY_BUSH &&
                HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 2.3f
        }
        if (bush != null) return ContextualAction("Forage Berries", true, "HIT_NODE", bush.id)

        return ContextualAction("Interact", false, "NONE")
    }

    fun executePrimaryAction(initialSnap: GameStateSnapshot): ActionOutcome? {
        val act = initialSnap.contextualAction
        if (!act.enabled) return null

        val py = HomesteadWorld.terrainHeightAt(initialSnap.playerX, initialSnap.playerZ)
        val selected = initialSnap.selectedSlot
        val selectedDef = initialSnap.selectedItemDef

        return when (act.targetKind) {
            "SLEEP_HOME", "SLEEP_TENT" -> ActionOutcome(initialSnap, openModal = HudModal.SLEEP_PROMPT)
            "OPEN_MARKET" -> ActionOutcome(initialSnap, openModal = HudModal.MARKET)
            "SHIP_BIN" -> {
                val slot = selected ?: return null
                val def = selectedDef ?: return null
                if (def.basePrice <= 0 || def.category == ItemCategory.TOOL || def.category == ItemCategory.GEAR) return null
                val updatedSlots = inventoryManager.removeAtSlot(initialSnap.slots, slot.slotIndex, 1)
                val earned = def.basePrice
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(slots = updatedSlots, shippingBinGoldPending = initialSnap.shippingBinGoldPending + earned)),
                    cues = listOf(AudioCue.COIN_TRADE to true),
                    popups = listOf(WorldPopupEffect(HomesteadWorld.SHIPPING_BIN_X, 1.4f, HomesteadWorld.SHIPPING_BIN_Z, "+$earned G Queued", 0xFFE9AE38)),
                )
            }
            "REFILL_WELL", "REFILL_RIVER" -> {
                val updated = initialSnap.slots.map { slot ->
                    if (slot.itemId == "watering_can_primitive" || slot.itemId == "water_canteen") slot.copy(fillCharges = slot.maxCharges) else slot
                }
                val newVitals = initialSnap.vitals.copy(thirst = (initialSnap.vitals.thirst + 40f).coerceAtMost(100f))
                ActionOutcome(
                    snapshot = recalculateDerived(initialSnap.copy(slots = updated, vitals = newVitals, statusBanner = "Refilled Canteen & Watering Can!")),
                    cues = listOf(AudioCue.WATER_SPLASH to true),
                    impact = ImpactEvent(initialSnap.playerX, py + 0.5f, initialSnap.playerZ, 0.25f, 0.85f, 1.0f, 16, 0.05f),
                    bannerDurationSec = 2.8f,
                )
            }
            "DRINK_PUDDLE" -> ActionOutcome(
                snapshot = recalculateDerived(
                    initialSnap.copy(
                        vitals = initialSnap.vitals.copy(thirst = (initialSnap.vitals.thirst + 20f).coerceAtMost(100f), sicknessRemainingMinutes = 60f),
                        statusBanner = "Drank murky puddle water — Waterborne Sickness!",
                    )
                ),
                cues = listOf(AudioCue.WATER_SPLASH to true),
                bannerDurationSec = 3.5f,
            )
            "CONSUME_ITEM" -> consumeSlot(initialSnap, selected?.slotIndex ?: return null, bannerOnSuccess = false)
            "TOGGLE_LANTERN" -> {
                val nextLit = !initialSnap.isLanternLit
                ActionOutcome(
                    snapshot = recalculateDerived(
                        initialSnap.copy(
                            isLanternLit = nextLit,
                            statusBanner = if (nextLit) "Oil Lantern Lit (+3°C)" else "Oil Lantern Extinguished",
                        )
                    ),
                    cues = listOf(AudioCue.CAMPFIRE_LIGHT to false),
                    bannerDurationSec = 2.2f,
                )
            }
            "PITCH_TENT", "PLACE_CAMPFIRE" -> {
                val slot = selected ?: return null
                val rad = Math.toRadians(initialSnap.playerYawDeg.toDouble())
                val tx = (initialSnap.playerX + sin(rad).toFloat() * 2.1f).coerceIn(-25f, 14f)
                val tz = (initialSnap.playerZ + cos(rad).toFloat() * 2.1f).coerceIn(-25f, 25f)
                val kind = if (act.targetKind == "PITCH_TENT") NodeKind.TENT else NodeKind.CAMPFIRE
                val node = WorldNode("${kind.name.lowercase()}_${System.currentTimeMillis()}", kind, tx, tz, 999, 999)
                val updatedSlots = inventoryManager.removeAtSlot(initialSnap.slots, slot.slotIndex, 1)
                val cue = if (kind == NodeKind.TENT) AudioCue.TENT_PITCH else AudioCue.CAMPFIRE_LIGHT
                ActionOutcome(
                    snapshot = recalculateDerived(
                        initialSnap.copy(
                            slots = updatedSlots,
                            worldNodes = initialSnap.worldNodes + node,
                            statusBanner = if (kind == NodeKind.TENT) "Camping Tent pitched!" else "Campfire lit!",
                        )
                    ),
                    cues = listOf(cue to true),
                    bannerDurationSec = 2.5f,
                    triggerCloudSync = true,
                )
            }
            "HARVEST_CROP" -> executeHarvestCrop(initialSnap)
            "TILL_SOIL", "WATER_SOIL", "PLANT_SEED" -> executeFarmTileAction(initialSnap, act.targetKind)
            "HIT_NODE" -> executeHitNode(initialSnap, act.targetId ?: return null)
            else -> null
        }
    }

    fun consumeSlot(snap: GameStateSnapshot, slotIndex: Int, bannerOnSuccess: Boolean = true): ActionOutcome? {
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return null
        val eff = def.vitalEffects ?: return null
        val py = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ)

        val updatedSlots = if (def.id == "water_canteen") {
            if (slot.fillCharges <= 0) {
                return ActionOutcome(snap.copy(statusBanner = "Canteen empty! Refill at Well or River."), bannerDurationSec = 2.5f)
            }
            snap.slots.toMutableList().apply { this[slotIndex] = slot.copy(fillCharges = slot.fillCharges - 1) }
        } else inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)

        val v = snap.vitals
        val nextVitals = v.copy(
            hp = (v.hp + eff.hpDelta).coerceIn(0f, v.maxHp),
            stamina = (v.stamina + eff.staminaDelta).coerceIn(0f, v.maxStamina),
            hunger = (v.hunger + eff.hungerDelta).coerceIn(0f, 100f),
            thirst = (v.thirst + eff.thirstDelta).coerceIn(0f, 100f),
            bodyTempC = (v.bodyTempC + eff.tempDeltaC).coerceIn(-10f, 55f),
            sicknessRemainingMinutes = if (eff.causesSickness) 60f else v.sicknessRemainingMinutes,
        )
        val nextSnap = recalculateDerived(
            snap.copy(slots = updatedSlots, vitals = nextVitals, statusBanner = if (bannerOnSuccess) "Consumed ${def.name}" else snap.statusBanner)
        )
        return ActionOutcome(
            snapshot = nextSnap,
            cues = listOf(def.audioCue to true),
            popups = listOf(WorldPopupEffect(snap.playerX, py + 1.9f, snap.playerZ, "Used ${def.name}", 0xFF5CE08E)),
            bannerDurationSec = if (bannerOnSuccess) 2.5f else 0f,
        )
    }

    fun applySleep(snap: GameStateSnapshot): Pair<GameStateSnapshot, Int> {
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = false)
        val payout = snap.shippingBinGoldPending
        val nextGold = (snap.gold - outcome.goldPenalty + payout).coerceAtLeast(0)
        val isRain = outcome.nextTime.weather == WeatherType.RAINY

        val grownTiles = snap.farmTiles.mapValues { (_, t) ->
            if (t.seedId != null && t.watered && !t.readyToHarvest) {
                val gd = t.growthDays + 1
                t.copy(growthDays = gd, watered = isRain, readyToHarvest = gd >= t.maxGrowthDays)
            } else {
                t.copy(watered = isRain && t.tilled)
            }
        }
        val respawnedNodes = snap.worldNodes.map { n ->
            if (!n.isActive && outcome.nextTime.day >= n.respawnDay) n.copy(hp = n.maxHp) else n
        }
        val nextSnap = recalculateDerived(
            snap.copy(
                gold = nextGold,
                shippingBinGoldPending = 0,
                time = outcome.nextTime,
                vitals = snap.vitals.copy(
                    hp = snap.vitals.maxHp * outcome.hpFraction,
                    stamina = snap.vitals.maxStamina * outcome.staminaFraction,
                    deepSleepBuff = outcome.deepSleepBuff,
                ),
                farmTiles = grownTiles,
                worldNodes = respawnedNodes,
                activeModal = HudModal.NONE,
                statusBanner = buildString {
                    append("Day ${outcome.nextTime.day} (${outcome.nextTime.weather.displayName})")
                    if (outcome.deepSleepBuff) append(" • Deep Sleep +15%!")
                    if (payout > 0) append(" • +$payout G Shipped!")
                },
            )
        )
        return nextSnap to payout
    }

    fun applyClinicRescue(snap: GameStateSnapshot): Pair<GameStateSnapshot, Int> {
        val penalty = (snap.gold * 0.15f).toInt()
        val (keptSlots, dropped) = inventoryManager.dropItemsForClinicPenalty(snap.slots, 3)
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = true)
        val report = ClinicIncidentReport(
            title = "Village Clinic Rescue",
            summary = "You collapsed from vital exhaustion and were carried to Willow Clinic.",
            goldLost = penalty,
            recoveredNote = if (dropped.isNotEmpty()) "${dropped.size} items stored at Village Hunter's Lost & Found." else "All tools safely kept.",
        )
        val next = recalculateDerived(
            snap.copy(
                gold = (snap.gold - penalty).coerceAtLeast(0),
                time = outcome.nextTime,
                vitals = snap.vitals.copy(
                    hp = snap.vitals.maxHp * 0.75f,
                    stamina = snap.vitals.maxStamina * 0.65f,
                    hunger = 60f,
                    thirst = 65f,
                    bodyTempC = 24.0f,
                    sicknessRemainingMinutes = 0f,
                ),
                playerX = -4.0f,
                playerZ = -6.0f,
                slots = keptSlots,
                lostAndFound = (snap.lostAndFound + dropped).take(15),
                activeModal = HudModal.CLINIC_REPORT,
                clinicReport = report,
            )
        )
        return next to penalty
    }

    fun applyForcedPassOut(snap: GameStateSnapshot, fromStamina: Boolean): GameStateSnapshot {
        val outcome = timeManager.resolveSleep(snap.time, snap.gold, forcePassOut = true)
        val report = ClinicIncidentReport(
            title = if (fromStamina) "Exhaustion Collapse" else "Late Night Pass-Out (02:00 AM)",
            summary = "You passed out in the field and woke at 08:00 AM inside the Homestead.",
            goldLost = outcome.goldPenalty,
            recoveredNote = "Woke with 50% Stamina. Rest before midnight for Deep Sleep (+15% efficiency).",
        )
        return recalculateDerived(
            snap.copy(
                gold = (snap.gold - outcome.goldPenalty).coerceAtLeast(0),
                time = outcome.nextTime,
                vitals = snap.vitals.copy(
                    hp = snap.vitals.maxHp * 0.85f,
                    stamina = snap.vitals.maxStamina * 0.50f,
                    deepSleepBuff = false,
                ),
                playerX = -4.0f,
                playerZ = -6.0f,
                activeModal = HudModal.CLINIC_REPORT,
                clinicReport = report,
            )
        )
    }

    fun applyCraft(snap: GameStateSnapshot, recipe: CraftingRecipe): ActionOutcome? {
        val nearFire = snap.worldNodes.any {
            it.isActive && it.kind == NodeKind.CAMPFIRE && HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 5.5f
        }
        if (recipe.requiresCampfire && !nearFire) {
            return ActionOutcome(snap.copy(statusBanner = "Stand near an active Campfire to cook this!"), bannerDurationSec = 2.5f)
        }
        for ((ingId, reqQty) in recipe.ingredients) {
            if (inventoryManager.countItem(snap.slots, ingId) < reqQty) return null
        }
        var workingSlots = snap.slots
        for ((ingId, reqQty) in recipe.ingredients) {
            workingSlots = inventoryManager.removeItem(workingSlots, ingId, reqQty).first
        }
        val (finalSlots, added) = inventoryManager.addItem(workingSlots, recipe.outputItemId, recipe.outputQty)
        if (!added) {
            return ActionOutcome(snap.copy(statusBanner = "No free slot in pack!"), bannerDurationSec = 2.5f)
        }
        val outName = ItemDatabase.get(recipe.outputItemId)?.name ?: recipe.outputItemId
        return ActionOutcome(
            snapshot = recalculateDerived(snap.copy(slots = finalSlots, statusBanner = "Crafted $outName!")),
            cues = listOf(AudioCue.CAMPFIRE_LIGHT to true),
            bannerDurationSec = 2.5f,
        )
    }

    private fun executeHarvestCrop(snap: GameStateSnapshot): ActionOutcome? {
        val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        val key = "${gx}_$gz"
        val tile = snap.farmTiles[key] ?: return null
        val seedDef = tile.seedId?.let { ItemDatabase.get(it) } ?: return null
        val cropId = seedDef.seedCropId ?: return null
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, cropId, 1)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
        val tiles = snap.farmTiles.toMutableMap().apply {
            this[key] = tile.copy(seedId = null, growthDays = 0, readyToHarvest = false)
        }
        val (wx, wz) = HomesteadWorld.gridCenterWorld(gx, gz)
        return ActionOutcome(
            snapshot = recalculateDerived(snap.copy(slots = nextSlots, farmTiles = tiles)),
            cues = listOf(AudioCue.HOE_TILL to true),
            popups = listOf(WorldPopupEffect(wx, 1.2f, wz, "+1 ${ItemDatabase.get(cropId)?.name ?: "Crop"}", 0xFF5CE08E)),
        )
    }

    private fun executeFarmTileAction(snap: GameStateSnapshot, kind: String): ActionOutcome? {
        val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        if (!HomesteadWorld.isFarmCellValid(gx, gz)) return null
        val key = "${gx}_$gz"
        val existing = snap.farmTiles[key] ?: FarmTileState(gx, gz)
        val (wx, wz) = HomesteadWorld.gridCenterWorld(gx, gz)
        val wy = HomesteadWorld.terrainHeightAt(wx, wz)

        return when (kind) {
            "TILL_SOIL" -> {
                val (nextVitals, collapsed) = vitalsManager.spendToolStamina(snap.vitals, ToolTier.PRIMITIVE)
                val tiles = snap.farmTiles.toMutableMap().apply { this[key] = existing.copy(tilled = true) }
                ActionOutcome(
                    snapshot = recalculateDerived(snap.copy(vitals = nextVitals, farmTiles = tiles)),
                    spatialCue = Triple(AudioCue.HOE_TILL, wx, wz),
                    impact = ImpactEvent(wx, wy + 0.15f, wz, 0.48f, 0.31f, 0.18f, 12, 0.10f),
                    triggerSwing = true,
                    staminaCollapse = collapsed,
                )
            }
            "WATER_SOIL" -> {
                val canSlot = snap.selectedSlot ?: return null
                if (canSlot.fillCharges <= 0) {
                    return ActionOutcome(snap.copy(statusBanner = "Watering Can empty! Refill at Well or River."), triggerSwing = true, bannerDurationSec = 2.5f)
                }
                val (nextVitals, collapsed) = vitalsManager.spendToolStamina(snap.vitals, ToolTier.PRIMITIVE)
                val updatedSlots = snap.slots.toMutableList().apply { this[canSlot.slotIndex] = canSlot.copy(fillCharges = canSlot.fillCharges - 1) }
                val tiles = snap.farmTiles.toMutableMap().apply { this[key] = existing.copy(watered = true) }
                ActionOutcome(
                    snapshot = recalculateDerived(snap.copy(vitals = nextVitals, slots = updatedSlots, farmTiles = tiles)),
                    spatialCue = Triple(AudioCue.WATER_SPLASH, wx, wz),
                    impact = ImpactEvent(wx, wy + 0.25f, wz, 0.25f, 0.85f, 1.0f, 14, 0.04f),
                    triggerSwing = true,
                    staminaCollapse = collapsed,
                )
            }
            "PLANT_SEED" -> {
                val seedSlot = snap.selectedSlot ?: return null
                val seedDef = snap.selectedItemDef ?: return null
                if (!existing.tilled || existing.seedId != null) return null
                val updatedSlots = inventoryManager.removeAtSlot(snap.slots, seedSlot.slotIndex, 1)
                val tiles = snap.farmTiles.toMutableMap().apply {
                    this[key] = existing.copy(seedId = seedDef.id, growthDays = 0, maxGrowthDays = seedDef.growthDays.coerceAtLeast(1), readyToHarvest = false)
                }
                ActionOutcome(
                    snapshot = recalculateDerived(snap.copy(slots = updatedSlots, farmTiles = tiles)),
                    cues = listOf(AudioCue.HOE_TILL to true),
                    popups = listOf(WorldPopupEffect(wx, wy + 0.8f, wz, "Planted!", 0xFF5CE08E)),
                    triggerSwing = true,
                )
            }
            else -> null
        }
    }

    private fun executeHitNode(snap: GameStateSnapshot, targetId: String): ActionOutcome? {
        val node = snap.worldNodes.firstOrNull { it.id == targetId && it.isActive } ?: return null
        val (nextVitals, collapsed) = vitalsManager.spendToolStamina(snap.vitals, ToolTier.PRIMITIVE)
        val newHp = (node.hp - 1).coerceAtLeast(0)
        val ny = HomesteadWorld.terrainHeightAt(node.x, node.z)
        var nextSlots = snap.slots
        val popups = mutableListOf<WorldPopupEffect>()

        if (newHp == 0) {
            val drops = when (node.kind) {
                NodeKind.OAK_TREE, NodeKind.PINE_TREE -> listOf("wood" to 4, "sap" to 1)
                NodeKind.STONE_BOULDER -> listOf("stone" to 4)
                NodeKind.COPPER_NODE -> listOf("copper_ore" to 2, "stone" to 2)
                NodeKind.WILD_BERRY_BUSH -> listOf("wild_berry" to 2)
                else -> emptyList()
            }
            for ((itemId, qty) in drops) {
                nextSlots = inventoryManager.addItem(nextSlots, itemId, qty).first
                popups += WorldPopupEffect(node.x, ny + 1.3f, node.z, "+$qty ${ItemDatabase.get(itemId)?.name ?: itemId}", 0xFFE9AE38)
            }
        }
        val updatedNodes = snap.worldNodes.map { if (it.id == node.id) it.copy(hp = newHp, respawnDay = snap.time.day + 2) else it }
        val cue = when (node.kind) {
            NodeKind.OAK_TREE, NodeKind.PINE_TREE -> AudioCue.AXE_WOOD
            NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE -> AudioCue.PICK_ORE
            else -> AudioCue.HOE_TILL
        }
        val impact = when (node.kind) {
            NodeKind.OAK_TREE, NodeKind.PINE_TREE -> ImpactEvent(node.x, ny + 1.1f, node.z, 0.68f, 0.46f, 0.25f, 14, 0.14f)
            NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE -> ImpactEvent(node.x, ny + 0.5f, node.z, 0.96f, 0.72f, 0.35f, 16, 0.18f)
            else -> ImpactEvent(node.x, ny + 0.4f, node.z, 0.72f, 0.42f, 0.88f, 10, 0.05f)
        }
        return ActionOutcome(
            snapshot = recalculateDerived(snap.copy(vitals = nextVitals, slots = nextSlots, worldNodes = updatedNodes)),
            spatialCue = Triple(cue, node.x, node.z),
            impact = impact,
            popups = popups,
            triggerSwing = true,
            staminaCollapse = collapsed,
        )
    }
}
