package com.example.simulation

import com.example.domain.ArtisanMachineJob
import com.example.domain.AudioCue
import com.example.domain.FarmTileState
import com.example.domain.GameStateSnapshot
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.MachineKind
import com.example.domain.NodeKind
import com.example.domain.RanchAndFishCatalog
import com.example.domain.Season
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import kotlin.math.abs
import kotlin.random.Random

class MachineManager(
    private val inventoryManager: InventoryManager,
) {
    fun placeItemFromHotbar(snap: GameStateSnapshot, slot: InventorySlot): ActionOutcome? {
        val itemId = slot.itemId ?: return null
        val kind = when (itemId) {
            "sprinkler_basic" -> NodeKind.SPRINKLER_BASIC
            "sprinkler_quality" -> NodeKind.SPRINKLER_QUALITY
            "sprinkler_iridium" -> NodeKind.SPRINKLER_IRIDIUM
            "scarecrow" -> NodeKind.SCARECROW
            "snare_trap" -> NodeKind.SNARE_TRAP
            else -> MachineKind.fromItemId(itemId)?.nodeKind
        } ?: return null

        val isFarmAuto = kind in setOf(NodeKind.SPRINKLER_BASIC, NodeKind.SPRINKLER_QUALITY, NodeKind.SPRINKLER_IRIDIUM, NodeKind.SCARECROW)
        if (kind == NodeKind.SNARE_TRAP && snap.activeZone !in setOf(ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS)) {
            return ActionOutcome(snap.copy(statusBanner = "Set Snare Traps in Misty Woods or Northern Peaks!"), bannerDurationSec = 2.5f)
        }
        if (kind != NodeKind.SNARE_TRAP && snap.activeZone != ZoneId.HOMESTEAD) {
            return ActionOutcome(snap.copy(statusBanner = "Place farm automation & machines on your Homestead!"), bannerDurationSec = 2.5f)
        }

        val (tx, tz) = if (isFarmAuto) {
            val (gx, gz) = HomesteadWorld.targetCellInFront(snap.playerX, snap.playerZ, snap.playerYawDeg)
            HomesteadWorld.gridCenterWorld(gx, gz)
        } else {
            val rad = Math.toRadians(snap.playerYawDeg.toDouble())
            val ext = ZoneWorldBuilder.zoneHalfExtent(snap.activeZone) - 2.5f
            (snap.playerX + kotlin.math.sin(rad).toFloat() * 2.0f).coerceIn(-ext, ext) to
                (snap.playerZ + kotlin.math.cos(rad).toFloat() * 2.0f).coerceIn(-ext, ext)
        }

        val node = WorldNode("${kind.name.lowercase()}_${System.currentTimeMillis() % 100000}", kind, tx, tz, 999, 999)
        val updatedSlots = inventoryManager.removeAtSlot(snap.slots, slot.slotIndex, 1)
        val name = ItemDatabase.get(itemId)?.name ?: itemId
        return ActionOutcome(
            snapshot = snap.withActiveZoneNodes(snap.nodesForActiveZone() + node)
                .copy(slots = updatedSlots, statusBanner = "Installed $name!"),
            cues = listOf(AudioCue.AXE_WOOD to true),
            bannerDurationSec = 2.5f,
            triggerCloudSync = true,
        )
    }

    fun startMachineJob(snap: GameStateSnapshot, nodeId: String, inputItemId: String): GameStateSnapshot? {
        if (snap.machineJobs.any { it.nodeId == nodeId }) return null
        val node = snap.nodesForActiveZone().firstOrNull { it.id == nodeId } ?: return null
        val machineKind = MachineKind.fromNodeKind(node.kind) ?: return null
        val spec = RanchAndFishCatalog.resolveProcess(machineKind, inputItemId) ?: return null
        if (inventoryManager.countItem(snap.slots, inputItemId) < spec.inputQty) return null

        val (afterTake, _) = inventoryManager.removeItem(snap.slots, inputItemId, spec.inputQty)
        val job = ArtisanMachineJob(
            nodeId = nodeId,
            machineKind = machineKind,
            inputItemId = inputItemId,
            outputItemId = spec.outputItemId,
            outputQty = spec.outputQty,
            startTotalGameMinutes = snap.time.totalGameMinutes,
            durationGameMinutes = spec.durationHours * 60f,
            repeatable = spec.repeatable,
        )
        val outName = ItemDatabase.get(spec.outputItemId)?.name ?: spec.outputItemId
        return snap.copy(
            slots = afterTake,
            machineJobs = snap.machineJobs + job,
            statusBanner = "${machineKind.displayName}: processing $outName…",
        )
    }

    fun collectMachineOutput(snap: GameStateSnapshot, nodeId: String): Pair<GameStateSnapshot, String>? {
        val job = snap.machineJobs.firstOrNull { it.nodeId == nodeId } ?: return null
        if (!job.isReady(snap.time.totalGameMinutes)) return null
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, job.outputItemId, job.outputQty)
        if (!added) return snap.copy(statusBanner = "Backpack full!") to ""

        val nextJobs = if (job.repeatable) {
            snap.machineJobs.map {
                if (it.nodeId == nodeId) it.copy(startTotalGameMinutes = snap.time.totalGameMinutes) else it
            }
        } else {
            snap.machineJobs.filterNot { it.nodeId == nodeId }
        }
        val outName = ItemDatabase.get(job.outputItemId)?.name ?: job.outputItemId
        return snap.copy(
            slots = nextSlots,
            machineJobs = nextJobs,
            statusBanner = "Collected $outName x${job.outputQty}!",
        ) to outName
    }

    fun collectSnareTrap(snap: GameStateSnapshot, nodeId: String): ActionOutcome? {
        val node = snap.nodesForActiveZone().firstOrNull { it.id == nodeId && it.kind == NodeKind.SNARE_TRAP && it.batteryReady } ?: return null
        var slots = snap.slots
        val r1 = inventoryManager.addItem(slots, "raw_meat", 1)
        if (!r1.second) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
        slots = inventoryManager.addItem(r1.first, "animal_pelt", 1).let { if (it.second) it.first else r1.first }
        val updated = snap.nodesForActiveZone().map { if (it.id == nodeId) it.copy(batteryReady = false) else it }
        return ActionOutcome(
            snapshot = snap.withActiveZoneNodes(updated).copy(slots = slots, statusBanner = "Collected Snare Trap (+1 Raw Meat, +1 Pelt)!"),
            cues = listOf(AudioCue.COIN_TRADE to true),
            bannerDurationSec = 2.6f,
        )
    }

    fun applySprinklersAndScarecrows(
        tiles: MutableMap<String, FarmTileState>,
        nodes: MutableList<WorldNode>,
        machineJobs: List<ArtisanMachineJob>,
        nextSeason: Season,
        nextWeather: WeatherType,
        nowTotalGameMinutes: Float,
        rng: Random,
    ): Pair<List<ArtisanMachineJob>, String?> {
        var note: String? = null
        val isWinter = nextSeason == Season.WINTER

        // Sprinklers automatically water tilled crops each morning (non-winter)
        if (!isWinter) {
            var wateredBySprinkler = 0
            for (n in nodes) {
                val (sx, sz) = HomesteadWorld.worldToGrid(n.x, n.z)
                val offsets = when (n.kind) {
                    NodeKind.SPRINKLER_BASIC -> listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
                    NodeKind.SPRINKLER_QUALITY -> (-1..1).flatMap { dx -> (-1..1).map { dz -> dx to dz } }.filter { it.first != 0 || it.second != 0 }
                    NodeKind.SPRINKLER_IRIDIUM -> (-2..2).flatMap { dx -> (-2..2).map { dz -> dx to dz } }.filter { it.first != 0 || it.second != 0 }
                    else -> emptyList()
                }
                for ((dx, dz) in offsets) {
                    val key = "${sx + dx}_${sz + dz}"
                    val t = tiles[key] ?: continue
                    if (t.tilled && !t.watered) {
                        tiles[key] = t.copy(watered = true)
                        wateredBySprinkler++
                    }
                }
            }
            if (wateredBySprinkler > 0) note = "Sprinklers watered $wateredBySprinkler tile(s)"

            // Scarecrow protection: rare crow check for unprotected mature/growing crops
            val scarecrows = nodes.filter { it.isActive && it.kind == NodeKind.SCARECROW }.map { HomesteadWorld.worldToGrid(it.x, it.z) }
            val unprotected = tiles.entries.filter { (_, t) ->
                t.seedId != null && !t.isGiant && scarecrows.none { (scx, scz) ->
                    val dx = t.gx - scx
                    val dz = t.gz - scz
                    dx * dx + dz * dz <= 64
                }
            }
            if (unprotected.size >= 6 && rng.nextFloat() < 0.20f) {
                val victim = unprotected[rng.nextInt(unprotected.size)]
                tiles[victim.key] = victim.value.copy(seedId = null, growthDays = 0, readyToHarvest = false)
                note = "A crow ate an unprotected crop — build a Scarecrow!"
            }
        }

        // Rain Collectors automatically produce Spring Water Flask on Rainy/Thunderstorm mornings
        var nextJobs = machineJobs
        if (nextWeather.autoWaters) {
            for (n in nodes.filter { it.isActive && it.kind == NodeKind.RAIN_COLLECTOR }) {
                if (nextJobs.none { it.nodeId == n.id }) {
                    nextJobs = nextJobs + ArtisanMachineJob(
                        nodeId = n.id,
                        machineKind = MachineKind.RAIN_COLLECTOR,
                        inputItemId = "rain",
                        outputItemId = "clean_water_flask",
                        outputQty = 1,
                        startTotalGameMinutes = nowTotalGameMinutes - 60f,
                        durationGameMinutes = 30f,
                    )
                }
            }
        }
        return nextJobs to note
    }

    fun triggerOvernightSnareTraps(explorationNodes: Map<ZoneId, List<WorldNode>>): Map<ZoneId, List<WorldNode>> =
        explorationNodes.mapValues { (zone, list) ->
            if (zone !in setOf(ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS)) list
            else list.map { n ->
                if (n.kind == NodeKind.SNARE_TRAP && !n.batteryReady) n.copy(batteryReady = true) else n
            }
        }
}
