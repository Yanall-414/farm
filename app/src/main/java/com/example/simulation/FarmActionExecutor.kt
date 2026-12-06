package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.CropCatalog
import com.example.domain.CropQuality
import com.example.domain.FarmTileState
import com.example.domain.FertilizerType
import com.example.domain.FruitTreeState
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class FarmActionExecutor(
    private val inventoryManager: InventoryManager,
    private val vitalsManager: VitalsManager,
    private val farmSeasonManager: FarmSeasonManager,
) {
    fun executeHarvestCrop(
        snap: GameStateSnapshot,
        recalculate: (GameStateSnapshot) -> GameStateSnapshot,
    ): ActionOutcome? {
        val (baseGx, baseGz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        val holdingScythe = snap.selectedItemDef?.toolType == ToolType.SCYTHE
        val scytheTier = snap.toolTiers[ToolType.SCYTHE] ?: ToolTier.PRIMITIVE
        val offsets = if (holdingScythe) scytheTier.aoeOffsets(ToolType.SCYTHE, snap.playerYawDeg) else listOf(0 to 0)

        val tiles = snap.farmTiles.toMutableMap()
        var nextSlots = snap.slots
        val popups = mutableListOf<WorldPopupEffect>()
        var harvestedAny = false
        var lastWx = snap.playerX
        var lastWz = snap.playerZ

        for ((dx, dz) in offsets) {
            val gx = baseGx + dx; val gz = baseGz + dz
            val key = "${gx}_$gz"
            val tile = tiles[key] ?: continue
            if (!tile.readyToHarvest) continue
            val species = CropCatalog.cropBySeed(tile.seedId) ?: continue

            if (species.scytheHarvested && !holdingScythe) {
                if (!harvestedAny) {
                    return ActionOutcome(snap.copy(statusBanner = "Equip Steel-Edge Scythe to harvest ${species.name}!"), bannerDurationSec = 2.6f)
                }
                continue
            }

            val (wx, wz) = HomesteadWorld.gridCenterWorld(gx, gz)
            lastWx = wx; lastWz = wz
            val wy = HomesteadWorld.terrainHeightAt(wx, wz)

            val yieldQty = when {
                tile.isGiant -> Random.nextInt(15, 22)
                species.harvestQtyMax > species.harvestQtyMin -> Random.nextInt(species.harvestQtyMin, species.harvestQtyMax + 1)
                else -> {
                    var q = species.harvestQtyMin
                    if (species.bonusChance > 0f && Random.nextFloat() < species.bonusChance) q += 1
                    q
                }
            }
            val quality = if (tile.isGiant) CropQuality.GOLD else farmSeasonManager.rollCropQuality(tile.fertilizer)
            val addRes = inventoryManager.addItem(nextSlots, species.cropId, yieldQty, quality)
            if (!addRes.second) {
                return if (harvestedAny) {
                    ActionOutcome(recalculate(snap.copy(slots = nextSlots, farmTiles = tiles, statusBanner = "Backpack full!")), bannerDurationSec = 2.2f)
                } else ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
            }
            nextSlots = addRes.first
            if (holdingScythe && scytheTier == ToolTier.IRIDIUM && Random.nextFloat() < 0.25f) {
                nextSlots = inventoryManager.addItem(nextSlots, species.seedId, 1).first
            }

            tiles[key] = if (species.regrowDays > 0 && !tile.isGiant) {
                tile.copy(growthDays = (tile.maxGrowthDays - species.regrowDays).coerceAtLeast(0), readyToHarvest = false)
            } else {
                tile.copy(seedId = null, fertilizer = FertilizerType.NONE, growthDays = 0, readyToHarvest = false, isGiant = false)
            }
            val badge = if (quality.badgeShort.isNotEmpty()) " ${quality.badgeShort}" else ""
            popups += WorldPopupEffect(wx, wy + 1.25f, wz, "+$yieldQty ${species.name}$badge", 0xFF5CE08E)
            harvestedAny = true
        }

        if (!harvestedAny) return null
        val wy = HomesteadWorld.terrainHeightAt(lastWx, lastWz)
        return ActionOutcome(
            snapshot = recalculate(snap.copy(slots = nextSlots, farmTiles = tiles)),
            cues = listOf(AudioCue.HOE_TILL to true),
            impact = ImpactEvent(lastWx, wy + 0.45f, lastWz, 0.35f, 0.90f, 0.45f, 14, 0.08f),
            popups = popups.take(4),
            triggerSwing = holdingScythe,
        )
    }

    fun executeHarvestFruitTree(
        snap: GameStateSnapshot,
        treeId: String,
        recalculate: (GameStateSnapshot) -> GameStateSnapshot,
    ): ActionOutcome? {
        val tree = snap.fruitTrees.firstOrNull { it.id == treeId && it.fruitReady } ?: return null
        val species = CropCatalog.treeBySapling(tree.saplingId) ?: return null
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, species.fruitId, 1, CropQuality.SILVER)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
        val updatedTrees = snap.fruitTrees.map { if (it.id == tree.id) it.copy(fruitReady = false) else it }
        val (tx, tz) = HomesteadWorld.gridCenterWorld(tree.gx, tree.gz)
        val ty = HomesteadWorld.terrainHeightAt(tx, tz)
        return ActionOutcome(
            snapshot = recalculate(snap.copy(slots = nextSlots, fruitTrees = updatedTrees)),
            cues = listOf(AudioCue.HOE_TILL to true),
            popups = listOf(WorldPopupEffect(tx, ty + 2.4f, tz, "+1 ${species.name} ★", 0xFFE9AE38)),
        )
    }

    fun executeFarmTileAction(
        snap: GameStateSnapshot,
        kind: String,
        recalculate: (GameStateSnapshot) -> GameStateSnapshot,
    ): ActionOutcome? {
        val selSlot = snap.selectedSlot
        if (kind == "PLANT_WILDCARD_TREE" && selSlot != null) {
            val isAcorn = selSlot.itemId == "acorn"
            val rad = Math.toRadians(snap.playerYawDeg.toDouble())
            val ext = ZoneWorldBuilder.zoneHalfExtent(snap.activeZone) - 2.5f
            val tx = (snap.playerX + sin(rad).toFloat() * 2.1f).coerceIn(-ext, ext)
            val tz = (snap.playerZ + cos(rad).toFloat() * 2.1f).coerceIn(-ext, ext)
            val nKind = if (isAcorn) NodeKind.OAK_TREE else NodeKind.PINE_TREE
            val treeNode = WorldNode("planted_${nKind.name.lowercase()}_${System.currentTimeMillis() % 100000}", nKind, tx, tz, 2, 4, scale = 0.45f)
            val updatedSlots = inventoryManager.removeAtSlot(snap.slots, selSlot.slotIndex, 1)
            val wy = HomesteadWorld.terrainHeightAt(tx, tz, snap.activeZone)
            return ActionOutcome(
                snapshot = recalculate(snap.withActiveZoneNodes(snap.nodesForActiveZone() + treeNode).copy(slots = updatedSlots, statusBanner = "Planted ${if (isAcorn) "Oak" else "Pine"} Sapling!")),
                cues = listOf(AudioCue.HOE_TILL to true),
                popups = listOf(WorldPopupEffect(tx, wy + 1.0f, tz, "Planted Tree Seed", 0xFF5CE08E)),
                triggerCloudSync = true,
            )
        }

        val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
        if (!HomesteadWorld.isFarmCellValid(gx, gz, snap.greenhouseRestored)) return null
        val inGh = snap.greenhouseRestored && HomesteadWorld.isGreenhouseCell(gx, gz)
        val key = "${gx}_$gz"
        val existing = snap.farmTiles[key] ?: FarmTileState(gx, gz)
        val (wx, wz) = HomesteadWorld.gridCenterWorld(gx, gz)
        val wy = HomesteadWorld.terrainHeightAt(wx, wz)

        return when (kind) {
            "TILL_SOIL" -> {
                val tier = snap.toolTiers[ToolType.HOE] ?: ToolTier.PRIMITIVE
                val (nextVitals, collapsed) = vitalsManager.spendToolStamina(snap.vitals, tier)
                val tiles = snap.farmTiles.toMutableMap()
                for ((dx, dz) in tier.aoeOffsets(ToolType.HOE, snap.playerYawDeg)) {
                    val tx = gx + dx; val tz = gz + dz
                    if (!HomesteadWorld.isFarmCellValid(tx, tz, snap.greenhouseRestored)) continue
                    val tk = "${tx}_$tz"
                    val cur = tiles[tk] ?: FarmTileState(tx, tz)
                    tiles[tk] = cur.copy(tilled = true, frozen = false)
                }
                ActionOutcome(
                    snapshot = recalculate(snap.copy(vitals = nextVitals, farmTiles = tiles)),
                    spatialCue = Triple(AudioCue.HOE_TILL, wx, wz),
                    impact = ImpactEvent(wx, wy + 0.15f, wz, 0.48f, 0.31f, 0.18f, 12, 0.10f),
                    triggerSwing = true, staminaCollapse = collapsed,
                )
            }
            "WATER_SOIL" -> {
                if (!inGh && (snap.time.season == Season.WINTER || existing.frozen)) {
                    return ActionOutcome(snap.copy(statusBanner = "Soil is frozen in Winter (Restore Greenhouse to farm year-round)!"), bannerDurationSec = 2.6f)
                }
                val tier = snap.toolTiers[ToolType.WATERING_CAN] ?: ToolTier.PRIMITIVE
                val canSlot = selSlot ?: return null
                val isInfinite = tier == ToolTier.IRIDIUM
                if (!isInfinite && canSlot.fillCharges <= 0) {
                    return ActionOutcome(snap.copy(statusBanner = "Watering Can empty! Refill at Well or River."), triggerSwing = true, bannerDurationSec = 2.5f)
                }
                val (nextVitals, collapsed) = vitalsManager.spendToolStamina(snap.vitals, tier)
                val updatedSlots = if (isInfinite) snap.slots else snap.slots.toMutableList().apply {
                    this[canSlot.slotIndex] = canSlot.copy(fillCharges = canSlot.fillCharges - 1)
                }
                val tiles = snap.farmTiles.toMutableMap()
                for ((dx, dz) in tier.aoeOffsets(ToolType.WATERING_CAN, snap.playerYawDeg)) {
                    val tx = gx + dx; val tz = gz + dz
                    if (!HomesteadWorld.isFarmCellValid(tx, tz, snap.greenhouseRestored)) continue
                    val tk = "${tx}_$tz"
                    val cur = tiles[tk] ?: continue
                    val tileGh = snap.greenhouseRestored && HomesteadWorld.isGreenhouseCell(tx, tz)
                    if (cur.tilled && (!cur.frozen || tileGh)) tiles[tk] = cur.copy(watered = true, frozen = false)
                }
                ActionOutcome(
                    snapshot = recalculate(snap.copy(vitals = nextVitals, slots = updatedSlots, farmTiles = tiles)),
                    spatialCue = Triple(AudioCue.WATER_SPLASH, wx, wz),
                    impact = ImpactEvent(wx, wy + 0.25f, wz, 0.25f, 0.85f, 1.0f, 14, 0.04f),
                    triggerSwing = true, staminaCollapse = collapsed,
                )
            }
            "FERTILIZE_TILE" -> {
                val fertSlot = selSlot ?: return null
                val fertType = FertilizerType.fromItemId(fertSlot.itemId)
                if (!existing.tilled || existing.fertilizer != FertilizerType.NONE || fertType == FertilizerType.NONE) return null
                val updatedSlots = inventoryManager.removeAtSlot(snap.slots, fertSlot.slotIndex, 1)
                val adjustedMax = if (fertType == FertilizerType.SPEED_GRO && existing.seedId != null) {
                    (existing.maxGrowthDays * 0.85f).roundToInt().coerceAtLeast(1)
                } else existing.maxGrowthDays
                val tiles = snap.farmTiles.toMutableMap().apply { this[key] = existing.copy(fertilizer = fertType, maxGrowthDays = adjustedMax) }
                ActionOutcome(
                    snapshot = recalculate(snap.copy(slots = updatedSlots, farmTiles = tiles)),
                    cues = listOf(AudioCue.HOE_TILL to true),
                    popups = listOf(WorldPopupEffect(wx, wy + 0.9f, wz, fertType.displayName, 0xFFE9AE38)),
                )
            }
            "PLANT_SEED" -> {
                val seedSlot = selSlot ?: return null
                val species = CropCatalog.cropBySeed(seedSlot.itemId) ?: return null
                if (!inGh && (snap.time.season == Season.WINTER || snap.time.season !in species.seasons)) {
                    val allowed = species.seasons.joinToString("/") { it.displayName }
                    return ActionOutcome(snap.copy(statusBanner = "${species.seedName} grows in $allowed only (or inside Greenhouse)!"), bannerDurationSec = 2.8f)
                }
                if (!existing.tilled || existing.seedId != null) return null
                val updatedSlots = inventoryManager.removeAtSlot(snap.slots, seedSlot.slotIndex, 1)
                val finalDays = if (existing.fertilizer == FertilizerType.SPEED_GRO) {
                    (species.growthDays * 0.85f).roundToInt().coerceAtLeast(1)
                } else species.growthDays
                val tiles = snap.farmTiles.toMutableMap().apply {
                    this[key] = existing.copy(seedId = species.seedId, growthDays = 0, maxGrowthDays = finalDays, readyToHarvest = false, isGiant = false)
                }
                ActionOutcome(
                    snapshot = recalculate(snap.copy(slots = updatedSlots, farmTiles = tiles)),
                    cues = listOf(AudioCue.HOE_TILL to true),
                    popups = listOf(WorldPopupEffect(wx, wy + 0.8f, wz, if (inGh) "Greenhouse: ${species.name}" else "Planted ${species.name}!", 0xFF5CE08E)),
                    triggerSwing = true,
                )
            }
            "PLANT_SAPLING" -> {
                val sapSlot = selSlot ?: return null
                val species = CropCatalog.treeBySapling(sapSlot.itemId) ?: return null
                if (snap.fruitTrees.any { it.gx == gx && it.gz == gz } || existing.seedId != null) {
                    return ActionOutcome(snap.copy(statusBanner = "Clear farm plot first to plant Sapling!"), bannerDurationSec = 2.4f)
                }
                val updatedSlots = inventoryManager.removeAtSlot(snap.slots, sapSlot.slotIndex, 1)
                val newTree = FruitTreeState("ft_${species.saplingId}_${gx}_$gz", species.saplingId, gx, gz, ageDays = 0, fruitReady = false)
                ActionOutcome(
                    snapshot = recalculate(snap.copy(slots = updatedSlots, fruitTrees = snap.fruitTrees + newTree, statusBanner = "Planted ${species.saplingName} (28d)")),
                    cues = listOf(AudioCue.HOE_TILL to true),
                    popups = listOf(WorldPopupEffect(wx, wy + 1.1f, wz, species.saplingName, 0xFF5CE08E)),
                    triggerCloudSync = true,
                )
            }
            else -> null
        }
    }
}
