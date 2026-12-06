package com.example.data

import com.example.domain.ActiveSmelter
import com.example.domain.AnimalSpecies
import com.example.domain.ArtisanMachineJob
import com.example.domain.ChestContainer
import com.example.domain.CropQuality
import com.example.domain.FarmAnimalState
import com.example.domain.FarmTileState
import com.example.domain.FertilizerType
import com.example.domain.FestivalActiveState
import com.example.domain.FestivalKind
import com.example.domain.FruitTreeState
import com.example.domain.GameStateSnapshot
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.MachineKind
import com.example.domain.MailMessage
import com.example.domain.NodeKind
import com.example.domain.NpcSocialState
import com.example.domain.Season
import com.example.domain.ShippingLineItem
import com.example.domain.ShippingSummary
import com.example.domain.TimeState
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.ToolUpgradeJob
import com.example.domain.VitalsState
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.TimeManager
import com.example.simulation.ZoneWorldBuilder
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
        root.put("shippingBinItems", encodeShippingLines(snapshot.shippingBinItems))
        root.put("lastShippingSummary", snapshot.lastShippingSummary?.let(::encodeShippingSummary) ?: JSONObject.NULL)
        root.put("farmTiles", encodeFarmTiles(snapshot.farmTiles))
        root.put("fruitTrees", encodeFruitTrees(snapshot.fruitTrees))
        root.put("worldNodes", encodeNodes(snapshot.worldNodes))
        root.put("explorationNodes", encodeExplorationNodes(snapshot.explorationNodes))
        root.put("smelters", encodeSmelters(snapshot.activeSmelters))
        root.put("pendingUpgrade", snapshot.pendingToolUpgrade?.let {
            JSONObject().put("toolType", it.toolType.name).put("targetTier", it.targetTier.level).put("completeAbsDay", it.completeAbsDay)
        } ?: JSONObject.NULL)
        root.put("lostAndFound", JSONArray().apply {
            snapshot.lostAndFound.forEach { e ->
                put(JSONObject().put("itemId", e.itemId).put("quantity", e.quantity).put("recoveryCostGold", e.recoveryCostGold))
            }
        })
        root.put("animals", encodeAnimals(snapshot.animals))
        root.put("machines", encodeMachines(snapshot.machineJobs))
        root.put("npcSocials", encodeNpcSocials(snapshot.npcSocials))
        root.put("mailbox", encodeMailbox(snapshot.mailbox))
        root.put("festivalState", snapshot.festivalState?.let(::encodeFestival) ?: JSONObject.NULL)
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

        val loadedNodes = decodeNodes(root.optJSONArray("worldNodes")).ifEmpty { HomesteadWorld.defaultWorldNodes() }.let { existing ->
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
            shippingBinItems = decodeShippingLines(root.optJSONArray("shippingBinItems")),
            lastShippingSummary = root.optJSONObject("lastShippingSummary")?.let(::decodeShippingSummary),
            farmTiles = decodeFarmTiles(root.optJSONArray("farmTiles")),
            fruitTrees = decodeFruitTrees(root.optJSONArray("fruitTrees")),
            worldNodes = loadedNodes,
            explorationNodes = decodeExplorationNodes(root.optJSONObject("explorationNodes")),
            activeSmelters = decodeSmelters(root.optJSONArray("smelters")),
            pendingToolUpgrade = root.optJSONObject("pendingUpgrade")?.let {
                val tool = ToolType.entries.firstOrNull { t -> t.name == it.optString("toolType") } ?: return@let null
                ToolUpgradeJob(tool, ToolTier.fromLevel(it.optInt("targetTier", 0)), it.optInt("completeAbsDay", 1))
            },
            lostAndFound = decodeLostAndFound(root.optJSONArray("lostAndFound")),
            animals = decodeAnimals(root.optJSONArray("animals")),
            machineJobs = decodeMachines(root.optJSONArray("machines")),
            npcSocials = decodeNpcSocials(root.optJSONObject("npcSocials")),
            mailbox = decodeMailbox(root.optJSONArray("mailbox")),
            festivalState = root.optJSONObject("festivalState")?.let(::decodeFestival),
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

    private fun encodeShippingLines(lines: List<ShippingLineItem>): JSONArray = JSONArray().apply {
        lines.forEach { l ->
            put(JSONObject().put("itemId", l.itemId).put("name", l.name).put("quantity", l.quantity).put("quality", l.quality.name).put("unitPrice", l.unitPrice))
        }
    }

    private fun decodeShippingLines(arr: JSONArray?): List<ShippingLineItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("itemId").takeIf { it.isNotBlank() } ?: continue
                add(ShippingLineItem(id, o.optString("name", id).ifBlank { id }, o.optInt("quantity", 1).coerceAtLeast(1), CropQuality.fromRaw(o.optString("quality")), o.optInt("unitPrice", 0).coerceAtLeast(0)))
            }
        }
    }

    private fun encodeShippingSummary(summary: ShippingSummary): JSONObject = JSONObject()
        .put("dayNumber", summary.dayNumber)
        .put("season", summary.season.name)
        .put("year", summary.year)
        .put("items", encodeShippingLines(summary.items))
        .put("totalGold", summary.totalGold)

    private fun decodeShippingSummary(o: JSONObject): ShippingSummary = ShippingSummary(
        dayNumber = o.optInt("dayNumber", 1),
        season = Season.fromRaw(o.optString("season")),
        year = o.optInt("year", 1),
        items = decodeShippingLines(o.optJSONArray("items")),
        totalGold = o.optInt("totalGold", 0),
    )

    private fun encodeFarmTiles(tiles: Map<String, FarmTileState>): JSONArray = JSONArray().apply {
        tiles.values.forEach { t ->
            put(
                JSONObject()
                    .put("gx", t.gx).put("gz", t.gz).put("tilled", t.tilled).put("watered", t.watered)
                    .put("frozen", t.frozen).put("seedId", t.seedId ?: "").put("fertilizer", t.fertilizer.name)
                    .put("growthDays", t.growthDays).put("maxGrowthDays", t.maxGrowthDays)
                    .put("readyToHarvest", t.readyToHarvest).put("isGiant", t.isGiant)
            )
        }
    }

    private fun decodeFarmTiles(arr: JSONArray?): Map<String, FarmTileState> {
        if (arr == null || arr.length() == 0) return HomesteadWorld.defaultFarmTiles()
        val map = linkedMapOf<String, FarmTileState>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val tile = FarmTileState(
                gx = o.optInt("gx"), gz = o.optInt("gz"),
                tilled = o.optBoolean("tilled"), watered = o.optBoolean("watered"), frozen = o.optBoolean("frozen"),
                seedId = o.optString("seedId").takeIf { it.isNotBlank() },
                fertilizer = FertilizerType.fromRaw(o.optString("fertilizer")),
                growthDays = o.optInt("growthDays", 0), maxGrowthDays = o.optInt("maxGrowthDays", 4),
                readyToHarvest = o.optBoolean("readyToHarvest"), isGiant = o.optBoolean("isGiant"),
            )
            map[tile.key] = tile
        }
        return map
    }

    private fun encodeFruitTrees(trees: List<FruitTreeState>): JSONArray = JSONArray().apply {
        trees.forEach { ft ->
            put(JSONObject().put("id", ft.id).put("saplingId", ft.saplingId).put("gx", ft.gx).put("gz", ft.gz).put("ageDays", ft.ageDays).put("fruitReady", ft.fruitReady))
        }
    }

    private fun decodeFruitTrees(arr: JSONArray?): List<FruitTreeState> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val sapling = o.optString("saplingId").takeIf { it.isNotBlank() } ?: continue
                add(FruitTreeState(id, sapling, o.optInt("gx"), o.optInt("gz"), o.optInt("ageDays"), o.optBoolean("fruitReady")))
            }
        }
    }

    private fun encodeNodes(nodes: List<WorldNode>): JSONArray = JSONArray().apply {
        nodes.forEach { n ->
            put(
                JSONObject()
                    .put("id", n.id).put("kind", n.kind.name).put("x", n.x.toDouble()).put("z", n.z.toDouble())
                    .put("hp", n.hp).put("maxHp", n.maxHp).put("scale", n.scale.toDouble()).put("respawnDay", n.respawnDay)
                    .put("batteryReady", n.batteryReady).put("hasTapper", n.hasTapper)
                    .put("tapperReadyAbsDay", n.tapperReadyAbsDay).put("oreVariant", n.oreVariant).put("portalTarget", n.portalTarget)
            )
        }
    }

    private fun decodeNodes(arr: JSONArray?): List<WorldNode> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val kind = NodeKind.entries.firstOrNull { it.name == o.optString("kind") } ?: NodeKind.STONE_BOULDER
                add(
                    WorldNode(
                        id = id, kind = kind, x = o.optDouble("x").toFloat(), z = o.optDouble("z").toFloat(),
                        hp = o.optInt("hp", 1), maxHp = o.optInt("maxHp", 1), scale = o.optDouble("scale", 1.0).toFloat(),
                        respawnDay = o.optInt("respawnDay", 0), batteryReady = o.optBoolean("batteryReady"),
                        hasTapper = o.optBoolean("hasTapper"), tapperReadyAbsDay = o.optInt("tapperReadyAbsDay", 0),
                        oreVariant = o.optString("oreVariant"), portalTarget = o.optString("portalTarget"),
                    )
                )
            }
        }
    }

    private fun encodeExplorationNodes(map: Map<ZoneId, List<WorldNode>>): JSONObject = JSONObject().apply {
        map.forEach { (zone, list) -> put(zone.name, encodeNodes(list)) }
    }

    private fun decodeExplorationNodes(obj: JSONObject?): Map<ZoneId, List<WorldNode>> {
        val defaults = ZoneWorldBuilder.defaultExplorationNodes().toMutableMap()
        if (obj == null) return defaults
        defaults.keys.toList().forEach { zone ->
            val list = decodeNodes(obj.optJSONArray(zone.name))
            if (list.isNotEmpty()) defaults[zone] = list
        }
        return defaults
    }

    private fun encodeSmelters(list: List<ActiveSmelter>): JSONArray = JSONArray().apply {
        list.forEach { s ->
            put(
                JSONObject()
                    .put("nodeId", s.nodeId).put("recipeId", s.recipeId).put("outputItemId", s.outputItemId)
                    .put("startTotalGameMinutes", s.startTotalGameMinutes.toDouble()).put("durationGameMinutes", s.durationGameMinutes.toDouble())
            )
        }
    }

    private fun decodeSmelters(arr: JSONArray?): List<ActiveSmelter> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val nodeId = o.optString("nodeId").takeIf { it.isNotBlank() } ?: continue
                val recipeId = o.optString("recipeId").takeIf { it.isNotBlank() } ?: continue
                val outId = o.optString("outputItemId").takeIf { it.isNotBlank() } ?: continue
                add(ActiveSmelter(nodeId, recipeId, outId, o.optDouble("startTotalGameMinutes").toFloat(), o.optDouble("durationGameMinutes", 60.0).toFloat()))
            }
        }
    }

    private fun decodeLostAndFound(arr: JSONArray?): List<LostItemEntry> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("itemId").takeIf { it.isNotBlank() } ?: continue
                add(LostItemEntry(id, o.optInt("quantity", 1), o.optInt("recoveryCostGold", 25)))
            }
        }
    }

    private fun encodeAnimals(animals: List<FarmAnimalState>): JSONArray = JSONArray().apply {
        animals.forEach { a ->
            put(
                JSONObject()
                    .put("id", a.id).put("species", a.species.name).put("name", a.name).put("ageDays", a.ageDays)
                    .put("daysSinceProduce", a.daysSinceProduce).put("hearts", a.hearts).put("fedToday", a.fedToday)
                    .put("pettedToday", a.pettedToday).put("productReady", a.productReady).put("largeProduct", a.largeProduct)
                    .put("x", a.x.toDouble()).put("z", a.z.toDouble()).put("yawDeg", a.yawDeg.toDouble())
            )
        }
    }

    private fun decodeAnimals(arr: JSONArray?): List<FarmAnimalState> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val sp = AnimalSpecies.fromRaw(o.optString("species"))
                add(
                    FarmAnimalState(
                        id = id, species = sp, name = o.optString("name", sp.displayName).ifBlank { sp.displayName },
                        ageDays = o.optInt("ageDays"), daysSinceProduce = o.optInt("daysSinceProduce"),
                        hearts = o.optInt("hearts", 1).coerceIn(0, 5), fedToday = o.optBoolean("fedToday"),
                        pettedToday = o.optBoolean("pettedToday"), productReady = o.optBoolean("productReady"),
                        largeProduct = o.optBoolean("largeProduct"),
                        x = o.optDouble("x", -10.0).toFloat(), z = o.optDouble("z", -15.5).toFloat(), yawDeg = o.optDouble("yawDeg", 0.0).toFloat(),
                    )
                )
            }
        }
    }

    private fun encodeMachines(jobs: List<ArtisanMachineJob>): JSONArray = JSONArray().apply {
        jobs.forEach { j ->
            put(
                JSONObject()
                    .put("nodeId", j.nodeId).put("machineKind", j.machineKind.name).put("inputItemId", j.inputItemId)
                    .put("outputItemId", j.outputItemId).put("outputQty", j.outputQty)
                    .put("startTotalGameMinutes", j.startTotalGameMinutes.toDouble())
                    .put("durationGameMinutes", j.durationGameMinutes.toDouble()).put("repeatable", j.repeatable)
            )
        }
    }

    private fun decodeMachines(arr: JSONArray?): List<ArtisanMachineJob> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val nid = o.optString("nodeId").takeIf { it.isNotBlank() } ?: continue
                val kind = MachineKind.fromRaw(o.optString("machineKind")) ?: continue
                val inId = o.optString("inputItemId").takeIf { it.isNotBlank() } ?: continue
                val outId = o.optString("outputItemId").takeIf { it.isNotBlank() } ?: continue
                add(ArtisanMachineJob(nid, kind, inId, outId, o.optInt("outputQty", 1).coerceAtLeast(1), o.optDouble("startTotalGameMinutes").toFloat(), o.optDouble("durationGameMinutes", 60.0).toFloat(), o.optBoolean("repeatable")))
            }
        }
    }

    private fun encodeNpcSocials(map: Map<String, NpcSocialState>): JSONObject = JSONObject().apply {
        map.forEach { (id, s) ->
            put(id, JSONObject().put("points", s.points).put("giftsThisWeek", s.giftsThisWeek).put("talkedToday", s.talkedToday).put("giftedToday", s.giftedToday).put("mailClaimedTier", s.mailClaimedTier))
        }
    }

    private fun decodeNpcSocials(obj: JSONObject?): Map<String, NpcSocialState> {
        if (obj == null) return emptyMap()
        val out = linkedMapOf<String, NpcSocialState>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val o = obj.optJSONObject(id) ?: continue
            out[id] = NpcSocialState(id, o.optInt("points", 0).coerceIn(0, 2500), o.optInt("giftsThisWeek", 0).coerceIn(0, 2), o.optBoolean("talkedToday"), o.optBoolean("giftedToday"), o.optInt("mailClaimedTier", 0).coerceIn(0, 10))
        }
        return out
    }

    private fun encodeMailbox(mail: List<MailMessage>): JSONArray = JSONArray().apply {
        mail.forEach { m ->
            put(
                JSONObject()
                    .put("id", m.id).put("senderId", m.senderId).put("senderName", m.senderName)
                    .put("title", m.title).put("body", m.body).put("attachedItemId", m.attachedItemId ?: "")
                    .put("attachedQty", m.attachedQty).put("attachedGold", m.attachedGold)
                    .put("unlocksDiscount", m.unlocksDiscount).put("read", m.read).put("claimed", m.claimed).put("receivedAbsDay", m.receivedAbsDay)
            )
        }
    }

    private fun decodeMailbox(arr: JSONArray?): List<MailMessage> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                add(
                    MailMessage(
                        id = id, senderId = o.optString("senderId"), senderName = o.optString("senderName"),
                        title = o.optString("title"), body = o.optString("body"),
                        attachedItemId = o.optString("attachedItemId").takeIf { it.isNotBlank() },
                        attachedQty = o.optInt("attachedQty"), attachedGold = o.optInt("attachedGold"),
                        unlocksDiscount = o.optBoolean("unlocksDiscount"), read = o.optBoolean("read"),
                        claimed = o.optBoolean("claimed"), receivedAbsDay = o.optInt("receivedAbsDay", 1),
                    )
                )
            }
        }
    }

    private fun encodeFestival(f: FestivalActiveState): JSONObject = JSONObject()
        .put("kind", f.kind.name).put("completedToday", f.completedToday).put("eggsCollected", f.eggsCollected)
        .put("luauSubmittedItemId", f.luauSubmittedItemId ?: "").put("luauVerdict", f.luauVerdict)
        .put("fairEntries", encodeShippingLines(f.fairEntries)).put("fairJudgedScore", f.fairJudgedScore)
        .put("winterSecretNpcId", f.winterSecretNpcId).put("winterGiftSent", f.winterGiftSent)

    private fun decodeFestival(o: JSONObject): FestivalActiveState? {
        val kind = FestivalKind.entries.firstOrNull { it.name == o.optString("kind") } ?: return null
        return FestivalActiveState(
            kind = kind, completedToday = o.optBoolean("completedToday"), eggsCollected = o.optInt("eggsCollected"),
            luauSubmittedItemId = o.optString("luauSubmittedItemId").takeIf { it.isNotBlank() },
            luauVerdict = o.optString("luauVerdict"),
            fairEntries = decodeShippingLines(o.optJSONArray("fairEntries")),
            fairJudgedScore = o.optInt("fairJudgedScore"),
            winterSecretNpcId = o.optString("winterSecretNpcId", "npc_clara").ifBlank { "npc_clara" },
            winterGiftSent = o.optBoolean("winterGiftSent"),
        )
    }
}
