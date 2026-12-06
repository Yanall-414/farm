package com.example.data

import com.example.domain.ChestContainer
import com.example.domain.CropQuality
import com.example.domain.GameStateSnapshot
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.TimeState
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.ToolUpgradeJob
import com.example.domain.VitalsState
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.TimeManager
import org.json.JSONArray
import org.json.JSONObject

internal object LocalSaveJsonCodec {

    fun encode(snapshot: GameStateSnapshot, updatedAtMillis: Long): JSONObject {
        val root = JSONObject()
        root.put("version", 1)
        root.put("updatedAtMillis", updatedAtMillis)
        root.put("gold", snapshot.gold.coerceAtLeast(0))
        root.put("festivalTokens", snapshot.festivalTokens.coerceAtLeast(0))
        root.put("year", snapshot.time.year.coerceAtLeast(1))
        root.put("season", snapshot.time.season.name)
        root.put("day", snapshot.time.day.coerceIn(1, 28))
        root.put("minuteOfDay", snapshot.time.minuteOfDay.toDouble())
        root.put("weather", snapshot.time.weather.name)
        root.put("activeZone", snapshot.activeZone.name)
        root.put("cavernFloor", snapshot.cavernFloor.coerceIn(0, 60))
        root.put("unlockedElevatorFloor", snapshot.unlockedElevatorFloor.coerceIn(0, 60))
        root.put("playerX", snapshot.playerX.toDouble())
        root.put("playerZ", snapshot.playerZ.toDouble())
        root.put("playerYawDeg", snapshot.playerYawDeg.toDouble())

        root.put("hp", snapshot.vitals.hp.toDouble())
        root.put("maxHp", snapshot.vitals.maxHp.toDouble())
        root.put("stamina", snapshot.vitals.stamina.toDouble())
        root.put("maxStamina", snapshot.vitals.maxStamina.toDouble())
        root.put("hunger", snapshot.vitals.hunger.toDouble())
        root.put("thirst", snapshot.vitals.thirst.toDouble())
        root.put("bodyTempC", snapshot.vitals.bodyTempC.toDouble())
        root.put("sicknessMinutes", snapshot.vitals.sicknessRemainingMinutes.toDouble())
        root.put("deepSleepBuff", snapshot.vitals.deepSleepBuff)
        root.put("miningSpeedBuff", snapshot.vitals.miningSpeedBuff)

        root.put("backpackTier", snapshot.backpackTier.coerceIn(0, 2))
        root.put("armorTier", snapshot.armorTier.coerceIn(0, 3))
        root.put("houseTier", snapshot.houseTier.coerceIn(0, 3))
        root.put("greenhouseRestored", snapshot.greenhouseRestored)
        root.put("festivalStrawberryUnlocked", snapshot.festivalStrawberryUnlocked)
        root.put("activeHotbarIndex", snapshot.activeHotbarIndex.coerceIn(0, 9))
        root.put("shippingBinGoldPending", snapshot.shippingBinGoldPending.coerceAtLeast(0))
        root.put("lanternLit", snapshot.isLanternLit)
        root.put("riverIceBroken", snapshot.riverIceBroken)
        root.put("snowCoverAmount", snapshot.snowCoverAmount.toDouble())
        root.put("coopTier", snapshot.coopTier.coerceIn(0, 3))
        root.put("barnTier", snapshot.barnTier.coerceIn(0, 3))
        root.put("siloBuilt", snapshot.siloBuilt)
        root.put("siloHay", snapshot.siloHay.coerceIn(0, 240))

        root.put("ownedTailorGearIds", JSONArray(snapshot.ownedTailorGearIds.toList()))
        root.put("museumArtifacts", JSONArray(snapshot.museumArtifacts.toList()))
        root.put("toolTiers", JSONObject().apply {
            listOf(ToolType.HOE, ToolType.WATERING_CAN, ToolType.AXE, ToolType.PICKAXE, ToolType.SCYTHE).forEach { t ->
                put(t.name, snapshot.toolTiers[t]?.level ?: 0)
            }
        })
        root.put("slots", encodeSlots(snapshot.slots))
        root.put("chests", encodeChests(snapshot.chests))
        root.put("shippingBinItems", LocalSaveJsonSections.encodeShippingLines(snapshot.shippingBinItems))
        root.put("lastShippingSummary", snapshot.lastShippingSummary?.let(LocalSaveJsonSections::encodeShippingSummary) ?: JSONObject.NULL)
        root.put("farmTiles", LocalSaveJsonSections.encodeFarmTiles(snapshot.farmTiles))
        root.put("fruitTrees", LocalSaveJsonSections.encodeFruitTrees(snapshot.fruitTrees))
        root.put("worldNodes", LocalSaveJsonSections.encodeNodes(snapshot.worldNodes))
        root.put("explorationNodes", LocalSaveJsonSections.encodeExplorationNodes(snapshot.explorationNodes))
        root.put("smelters", LocalSaveJsonSections.encodeSmelters(snapshot.activeSmelters))
        root.put("pendingUpgrade", snapshot.pendingToolUpgrade?.let {
            JSONObject().put("toolType", it.toolType.name).put("targetTier", it.targetTier.level).put("completeAbsDay", it.completeAbsDay)
        } ?: JSONObject.NULL)
        root.put("lostAndFound", JSONArray().apply {
            snapshot.lostAndFound.forEach { e ->
                put(JSONObject().put("itemId", e.itemId).put("quantity", e.quantity).put("recoveryCostGold", e.recoveryCostGold))
            }
        })
        root.put("animals", LocalSaveJsonSections.encodeAnimals(snapshot.animals))
        root.put("machines", LocalSaveJsonSections.encodeMachines(snapshot.machineJobs))
        root.put("npcSocials", LocalSaveJsonSections.encodeNpcSocials(snapshot.npcSocials))
        root.put("mailbox", LocalSaveJsonSections.encodeMailbox(snapshot.mailbox))
        root.put("festivalState", snapshot.festivalState?.let(LocalSaveJsonSections::encodeFestival) ?: JSONObject.NULL)
        return root
    }

    fun decode(root: JSONObject, inventoryManager: InventoryManager): GameStateSnapshot {
        val backpackTier = root.optInt("backpackTier", 0).coerceIn(0, 2)
        val toolTiers = decodeToolTiers(root.optJSONObject("toolTiers"))
        var parsedSlots = decodeSlots(root.optJSONArray("slots"), inventoryManager.maxSlotsForTier(backpackTier))
        if (parsedSlots.none { it.itemId == "scythe_primitive" }) {
            parsedSlots = inventoryManager.addItem(parsedSlots, "scythe_primitive", 1).first
        }
        if (parsedSlots.none { it.itemId in setOf("sword_rusty", "sword_iron", "rapier_silver", "sword_sun") }) {
            parsedSlots = inventoryManager.addItem(parsedSlots, "sword_rusty", 1).first
        }
        val canCap = toolTiers[ToolType.WATERING_CAN]?.waterCapacity ?: 20
        parsedSlots = parsedSlots.map { s ->
            if (s.itemId == "watering_can_primitive") s.copy(maxCharges = canCap, fillCharges = s.fillCharges.coerceAtMost(canCap))
            else s
        }

        val timeState = TimeState(
            year = root.optInt("year", 1).coerceAtLeast(1),
            season = Season.fromRaw(root.optString("season", "SPRING")),
            day = root.optInt("day", 1).coerceIn(1, 28),
            minuteOfDay = root.optDouble("minuteOfDay", 360.0).toFloat(),
            weather = WeatherType.fromRaw(root.optString("weather", "SUNNY")),
        )

        val loadedNodes = LocalSaveJsonSections.decodeNodes(root.optJSONArray("worldNodes")).ifEmpty { HomesteadWorld.defaultWorldNodes() }.let { existing ->
            val required = listOf(NodeKind.PORTAL_GATE, NodeKind.MAILBOX, NodeKind.GREENHOUSE)
            val kinds = existing.map { it.kind }.toSet()
            val missing = HomesteadWorld.defaultWorldNodes().filter { it.kind in required && it.kind !in kinds }
            existing + missing
        }

        val snow = root.optDouble("snowCoverAmount", 0.0).toFloat()
        return GameStateSnapshot(
            gold = root.optInt("gold", 500).coerceAtLeast(0),
            festivalTokens = root.optInt("festivalTokens", 0).coerceAtLeast(0),
            time = timeState,
            vitals = VitalsState(
                hp = root.optDouble("hp", 100.0).toFloat(),
                maxHp = root.optDouble("maxHp", 100.0).toFloat().coerceIn(100f, 200f),
                stamina = root.optDouble("stamina", 100.0).toFloat(),
                maxStamina = root.optDouble("maxStamina", 100.0).toFloat().coerceIn(100f, 250f),
                hunger = root.optDouble("hunger", 100.0).toFloat(),
                thirst = root.optDouble("thirst", 100.0).toFloat(),
                bodyTempC = root.optDouble("bodyTempC", 24.5).toFloat(),
                sicknessRemainingMinutes = root.optDouble("sicknessMinutes", 0.0).toFloat(),
                deepSleepBuff = root.optBoolean("deepSleepBuff", false),
                miningSpeedBuff = root.optBoolean("miningSpeedBuff", false),
            ),
            activeZone = ZoneId.fromRaw(root.optString("activeZone", "HOMESTEAD")),
            cavernFloor = root.optInt("cavernFloor", 0).coerceIn(0, 60),
            unlockedElevatorFloor = root.optInt("unlockedElevatorFloor", 0).coerceIn(0, 60),
            playerX = root.optDouble("playerX", -4.0).toFloat(),
            playerZ = root.optDouble("playerZ", -6.0).toFloat(),
            playerYawDeg = root.optDouble("playerYawDeg", 0.0).toFloat(),
            backpackTier = backpackTier,
            armorTier = root.optInt("armorTier", 0).coerceIn(0, 3),
            houseTier = root.optInt("houseTier", 0).coerceIn(0, 3),
            greenhouseRestored = root.optBoolean("greenhouseRestored", false),
            festivalStrawberryUnlocked = root.optBoolean("festivalStrawberryUnlocked", false),
            ownedTailorGearIds = decodeStringSet(root.optJSONArray("ownedTailorGearIds")),
            museumArtifacts = decodeStringSet(root.optJSONArray("museumArtifacts")),
            activeHotbarIndex = root.optInt("activeHotbarIndex", 0).coerceIn(0, 9),
            slots = parsedSlots,
            chests = decodeChests(root.optJSONArray("chests")),
            shippingBinGoldPending = root.optInt("shippingBinGoldPending", 0).coerceAtLeast(0),
            shippingBinItems = LocalSaveJsonSections.decodeShippingLines(root.optJSONArray("shippingBinItems")),
            lastShippingSummary = root.optJSONObject("lastShippingSummary")?.let(LocalSaveJsonSections::decodeShippingSummary),
            farmTiles = LocalSaveJsonSections.decodeFarmTiles(root.optJSONArray("farmTiles")),
            fruitTrees = LocalSaveJsonSections.decodeFruitTrees(root.optJSONArray("fruitTrees")),
            worldNodes = loadedNodes,
            explorationNodes = LocalSaveJsonSections.decodeExplorationNodes(root.optJSONObject("explorationNodes")),
            activeSmelters = LocalSaveJsonSections.decodeSmelters(root.optJSONArray("smelters")),
            pendingToolUpgrade = root.optJSONObject("pendingUpgrade")?.let {
                val tool = ToolType.entries.firstOrNull { t -> t.name == it.optString("toolType") } ?: return@let null
                ToolUpgradeJob(tool, ToolTier.fromLevel(it.optInt("targetTier", 0)), it.optInt("completeAbsDay", 1))
            },
            lostAndFound = LocalSaveJsonSections.decodeLostAndFound(root.optJSONArray("lostAndFound")),
            animals = LocalSaveJsonSections.decodeAnimals(root.optJSONArray("animals")),
            machineJobs = LocalSaveJsonSections.decodeMachines(root.optJSONArray("machines")),
            npcSocials = LocalSaveJsonSections.decodeNpcSocials(root.optJSONObject("npcSocials")),
            mailbox = LocalSaveJsonSections.decodeMailbox(root.optJSONArray("mailbox")),
            festivalState = root.optJSONObject("festivalState")?.let(LocalSaveJsonSections::decodeFestival),
            riverIceBroken = root.optBoolean("riverIceBroken", false),
            snowCoverAmount = if (timeState.season == Season.WINTER && snow <= 0f) TimeManager.snowAmountFor(timeState) else snow.coerceIn(0f, 1f),
            toolTiers = toolTiers,
            totalWeightKg = inventoryManager.totalWeightKg(parsedSlots),
            maxWeightKg = inventoryManager.maxWeightForTier(backpackTier),
            isLanternLit = root.optBoolean("lanternLit", false),
            coopTier = root.optInt("coopTier", 0).coerceIn(0, 3),
            barnTier = root.optInt("barnTier", 0).coerceIn(0, 3),
            siloBuilt = root.optBoolean("siloBuilt", false),
            siloHay = root.optInt("siloHay", 0).coerceIn(0, 240),
            isGuestMode = true,
            lastCloudSyncLabel = "Device Saved",
        )
    }

    private fun decodeStringSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        return buildSet {
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }

    private fun decodeToolTiers(obj: JSONObject?): Map<ToolType, ToolTier> {
        val defaults = mutableMapOf(
            ToolType.HOE to ToolTier.PRIMITIVE,
            ToolType.WATERING_CAN to ToolTier.PRIMITIVE,
            ToolType.AXE to ToolTier.PRIMITIVE,
            ToolType.PICKAXE to ToolTier.PRIMITIVE,
            ToolType.SCYTHE to ToolTier.PRIMITIVE,
        )
        if (obj == null) return defaults
        defaults.keys.forEach { t ->
            if (obj.has(t.name)) defaults[t] = ToolTier.fromLevel(obj.optInt(t.name, 0))
        }
        return defaults
    }

    private fun encodeSlots(slots: List<InventorySlot>): JSONArray = JSONArray().apply {
        slots.forEach { s ->
            put(
                JSONObject()
                    .put("slotIndex", s.slotIndex)
                    .put("itemId", s.itemId ?: "")
                    .put("quantity", s.quantity)
                    .put("fillCharges", s.fillCharges)
                    .put("maxCharges", s.maxCharges)
                    .put("quality", s.quality.name)
            )
        }
    }

    private fun decodeSlots(arr: JSONArray?, targetSize: Int): List<InventorySlot> {
        if (arr == null || arr.length() == 0) return ItemDatabase.starterSlots(targetSize)
        val out = MutableList(targetSize) { InventorySlot(it) }
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val idx = o.optInt("slotIndex", -1)
            if (idx !in 0 until targetSize) continue
            out[idx] = InventorySlot(
                slotIndex = idx,
                itemId = o.optString("itemId").takeIf { it.isNotBlank() },
                quantity = o.optInt("quantity", 0),
                fillCharges = o.optInt("fillCharges", 0),
                maxCharges = o.optInt("maxCharges", 0),
                quality = CropQuality.fromRaw(o.optString("quality")),
            )
        }
        return out
    }

    private fun encodeChests(chests: Map<String, ChestContainer>): JSONArray = JSONArray().apply {
        chests.values.forEach { c ->
            put(JSONObject().put("nodeId", c.nodeId).put("label", c.label).put("slots", encodeSlots(c.slots)))
        }
    }

    private fun decodeChests(arr: JSONArray?): Map<String, ChestContainer> {
        if (arr == null) return emptyMap()
        val out = linkedMapOf<String, ChestContainer>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val nodeId = o.optString("nodeId").takeIf { it.isNotBlank() } ?: continue
            val label = o.optString("label", "Wooden Chest").ifBlank { "Wooden Chest" }
            val slots = decodeSlots(o.optJSONArray("slots"), 20).map { it.copy(fillCharges = 0, maxCharges = 0) }
            out[nodeId] = ChestContainer(nodeId, label, slots)
        }
        return out
    }

}
