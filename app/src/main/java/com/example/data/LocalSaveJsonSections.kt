package com.example.data

import com.example.domain.ActiveSmelter
import com.example.domain.AnimalSpecies
import com.example.domain.ArtisanMachineJob
import com.example.domain.CropQuality
import com.example.domain.FarmAnimalState
import com.example.domain.FarmTileState
import com.example.domain.FertilizerType
import com.example.domain.FestivalActiveState
import com.example.domain.FestivalKind
import com.example.domain.FruitTreeState
import com.example.domain.LostItemEntry
import com.example.domain.MachineKind
import com.example.domain.MailMessage
import com.example.domain.NodeKind
import com.example.domain.NpcSocialState
import com.example.domain.Season
import com.example.domain.ShippingLineItem
import com.example.domain.ShippingSummary
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.ZoneWorldBuilder
import org.json.JSONArray
import org.json.JSONObject

internal object LocalSaveJsonSections {

    fun encodeShippingLines(lines: List<ShippingLineItem>): JSONArray = JSONArray().apply {
        lines.forEach { l ->
            put(JSONObject().put("itemId", l.itemId).put("name", l.name).put("quantity", l.quantity).put("quality", l.quality.name).put("unitPrice", l.unitPrice))
        }
    }

    fun decodeShippingLines(arr: JSONArray?): List<ShippingLineItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("itemId").takeIf { it.isNotBlank() } ?: continue
                add(ShippingLineItem(id, o.optString("name", id).ifBlank { id }, o.optInt("quantity", 1).coerceAtLeast(1), CropQuality.fromRaw(o.optString("quality")), o.optInt("unitPrice", 0).coerceAtLeast(0)))
            }
        }
    }

    fun encodeShippingSummary(summary: ShippingSummary): JSONObject = JSONObject()
        .put("dayNumber", summary.dayNumber)
        .put("season", summary.season.name)
        .put("year", summary.year)
        .put("items", encodeShippingLines(summary.items))
        .put("totalGold", summary.totalGold)

    fun decodeShippingSummary(o: JSONObject): ShippingSummary = ShippingSummary(
        dayNumber = o.optInt("dayNumber", 1),
        season = Season.fromRaw(o.optString("season")),
        year = o.optInt("year", 1),
        items = decodeShippingLines(o.optJSONArray("items")),
        totalGold = o.optInt("totalGold", 0),
    )

    fun encodeFarmTiles(tiles: Map<String, FarmTileState>): JSONArray = JSONArray().apply {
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

    fun decodeFarmTiles(arr: JSONArray?): Map<String, FarmTileState> {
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

    fun encodeFruitTrees(trees: List<FruitTreeState>): JSONArray = JSONArray().apply {
        trees.forEach { ft ->
            put(JSONObject().put("id", ft.id).put("saplingId", ft.saplingId).put("gx", ft.gx).put("gz", ft.gz).put("ageDays", ft.ageDays).put("fruitReady", ft.fruitReady))
        }
    }

    fun decodeFruitTrees(arr: JSONArray?): List<FruitTreeState> {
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

    fun encodeNodes(nodes: List<WorldNode>): JSONArray = JSONArray().apply {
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

    fun decodeNodes(arr: JSONArray?): List<WorldNode> {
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

    fun encodeExplorationNodes(map: Map<ZoneId, List<WorldNode>>): JSONObject = JSONObject().apply {
        map.forEach { (zone, list) -> put(zone.name, encodeNodes(list)) }
    }

    fun decodeExplorationNodes(obj: JSONObject?): Map<ZoneId, List<WorldNode>> {
        val defaults = ZoneWorldBuilder.defaultExplorationNodes().toMutableMap()
        if (obj == null) return defaults
        defaults.keys.toList().forEach { zone ->
            val list = decodeNodes(obj.optJSONArray(zone.name))
            if (list.isNotEmpty()) defaults[zone] = list
        }
        return defaults
    }

    fun encodeSmelters(list: List<ActiveSmelter>): JSONArray = JSONArray().apply {
        list.forEach { s ->
            put(
                JSONObject()
                    .put("nodeId", s.nodeId).put("recipeId", s.recipeId).put("outputItemId", s.outputItemId)
                    .put("startTotalGameMinutes", s.startTotalGameMinutes.toDouble()).put("durationGameMinutes", s.durationGameMinutes.toDouble())
            )
        }
    }

    fun decodeSmelters(arr: JSONArray?): List<ActiveSmelter> {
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

    fun decodeLostAndFound(arr: JSONArray?): List<LostItemEntry> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("itemId").takeIf { it.isNotBlank() } ?: continue
                add(LostItemEntry(id, o.optInt("quantity", 1), o.optInt("recoveryCostGold", 25)))
            }
        }
    }

    fun encodeAnimals(animals: List<FarmAnimalState>): JSONArray = JSONArray().apply {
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

    fun decodeAnimals(arr: JSONArray?): List<FarmAnimalState> {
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

    fun encodeMachines(jobs: List<ArtisanMachineJob>): JSONArray = JSONArray().apply {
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

    fun decodeMachines(arr: JSONArray?): List<ArtisanMachineJob> {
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

    fun encodeNpcSocials(map: Map<String, NpcSocialState>): JSONObject = JSONObject().apply {
        map.forEach { (id, s) ->
            put(id, JSONObject().put("points", s.points).put("giftsThisWeek", s.giftsThisWeek).put("talkedToday", s.talkedToday).put("giftedToday", s.giftedToday).put("mailClaimedTier", s.mailClaimedTier))
        }
    }

    fun decodeNpcSocials(obj: JSONObject?): Map<String, NpcSocialState> {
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

    fun encodeMailbox(mail: List<MailMessage>): JSONArray = JSONArray().apply {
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

    fun decodeMailbox(arr: JSONArray?): List<MailMessage> {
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

    fun encodeFestival(f: FestivalActiveState): JSONObject = JSONObject()
        .put("kind", f.kind.name).put("completedToday", f.completedToday).put("eggsCollected", f.eggsCollected)
        .put("luauSubmittedItemId", f.luauSubmittedItemId ?: "").put("luauVerdict", f.luauVerdict)
        .put("fairEntries", encodeShippingLines(f.fairEntries)).put("fairJudgedScore", f.fairJudgedScore)
        .put("winterSecretNpcId", f.winterSecretNpcId).put("winterGiftSent", f.winterGiftSent)

    fun decodeFestival(o: JSONObject): FestivalActiveState? {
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
