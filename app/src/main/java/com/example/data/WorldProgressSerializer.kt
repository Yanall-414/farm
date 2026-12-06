package com.example.data

import com.example.domain.ActiveSmelter
import com.example.domain.NodeKind
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.ToolUpgradeJob
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.simulation.ZoneWorldBuilder

object WorldProgressSerializer {

    fun serializeNode(n: WorldNode, zoneId: ZoneId? = null): Map<String, Any> {
        val m = mutableMapOf<String, Any>(
            "id" to n.id,
            "kind" to n.kind.name,
            "x" to n.x.toDouble(),
            "z" to n.z.toDouble(),
            "hp" to n.hp.toLong(),
            "maxHp" to n.maxHp.toLong(),
            "scale" to n.scale.toDouble(),
            "respawnDay" to n.respawnDay.toLong(),
            "batteryReady" to n.batteryReady,
            "hasTapper" to n.hasTapper,
            "tapperReadyAbsDay" to n.tapperReadyAbsDay.toLong(),
            "oreVariant" to n.oreVariant,
            "portalTarget" to n.portalTarget,
        )
        if (zoneId != null) m["zoneId"] = zoneId.name
        return m
    }

    fun parseNode(m: Map<String, Any>): WorldNode? {
        val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val kind = NodeKind.entries.firstOrNull { it.name == (m["kind"] as? String) } ?: NodeKind.STONE_BOULDER
        return WorldNode(
            id = id,
            kind = kind,
            x = (m["x"] as? Number)?.toFloat() ?: 0f,
            z = (m["z"] as? Number)?.toFloat() ?: 0f,
            hp = (m["hp"] as? Number)?.toInt() ?: 1,
            maxHp = (m["maxHp"] as? Number)?.toInt() ?: 1,
            scale = (m["scale"] as? Number)?.toFloat() ?: 1f,
            respawnDay = (m["respawnDay"] as? Number)?.toInt() ?: 0,
            batteryReady = m["batteryReady"] as? Boolean ?: false,
            hasTapper = m["hasTapper"] as? Boolean ?: false,
            tapperReadyAbsDay = (m["tapperReadyAbsDay"] as? Number)?.toInt() ?: 0,
            oreVariant = m["oreVariant"] as? String ?: "",
            portalTarget = m["portalTarget"] as? String ?: "",
        )
    }

    fun serializeToolTiers(map: Map<ToolType, ToolTier>): Map<String, Long> =
        listOf(ToolType.HOE, ToolType.WATERING_CAN, ToolType.AXE, ToolType.PICKAXE, ToolType.SCYTHE)
            .associate { t -> t.name to (map[t]?.level ?: 0).toLong() }

    fun parseToolTiers(raw: Map<String, Long>?): Map<ToolType, ToolTier> {
        val defaults = mutableMapOf(
            ToolType.HOE to ToolTier.PRIMITIVE,
            ToolType.WATERING_CAN to ToolTier.PRIMITIVE,
            ToolType.AXE to ToolTier.PRIMITIVE,
            ToolType.PICKAXE to ToolTier.PRIMITIVE,
            ToolType.SCYTHE to ToolTier.PRIMITIVE,
        )
        raw?.forEach { (k, v) ->
            val tool = ToolType.entries.firstOrNull { it.name == k } ?: return@forEach
            defaults[tool] = ToolTier.fromLevel(v.toInt())
        }
        return defaults
    }

    fun serializePendingUpgrade(job: ToolUpgradeJob?): Map<String, Any> {
        if (job == null) return emptyMap()
        return mapOf(
            "toolType" to job.toolType.name,
            "targetTier" to job.targetTier.level.toLong(),
            "completeAbsDay" to job.completeAbsDay.toLong(),
        )
    }

    fun parsePendingUpgrade(raw: Map<String, Any>?): ToolUpgradeJob? {
        if (raw.isNullOrEmpty()) return null
        val tool = ToolType.entries.firstOrNull { it.name == (raw["toolType"] as? String) } ?: return null
        val tierLvl = (raw["targetTier"] as? Number)?.toInt() ?: return null
        val absDay = (raw["completeAbsDay"] as? Number)?.toInt() ?: return null
        return ToolUpgradeJob(tool, ToolTier.fromLevel(tierLvl), absDay)
    }

    fun serializeSmelters(list: List<ActiveSmelter>): List<Map<String, Any>> =
        list.take(16).map { s ->
            mapOf(
                "nodeId" to s.nodeId,
                "recipeId" to s.recipeId,
                "outputItemId" to s.outputItemId,
                "startTotalGameMinutes" to s.startTotalGameMinutes.toDouble(),
                "durationGameMinutes" to s.durationGameMinutes.toDouble(),
            )
        }

    fun parseSmelters(raw: List<Map<String, Any>>?): List<ActiveSmelter> =
        raw?.mapNotNull { m ->
            val nodeId = (m["nodeId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val recipeId = (m["recipeId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val outId = (m["outputItemId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ActiveSmelter(
                nodeId = nodeId,
                recipeId = recipeId,
                outputItemId = outId,
                startTotalGameMinutes = (m["startTotalGameMinutes"] as? Number)?.toFloat() ?: 0f,
                durationGameMinutes = (m["durationGameMinutes"] as? Number)?.toFloat() ?: 60f,
            )
        }.orEmpty()

    fun serializeExplorationNodes(map: Map<ZoneId, List<WorldNode>>): List<Map<String, Any>> =
        map.entries.flatMap { (zone, list) ->
            list.map { node -> serializeNode(node, zone) }
        }.take(120)

    fun parseExplorationNodes(raw: List<Map<String, Any>>?): Map<ZoneId, List<WorldNode>> {
        val defaults = ZoneWorldBuilder.defaultExplorationNodes().toMutableMap()
        if (raw.isNullOrEmpty()) return defaults
        val grouped = linkedMapOf<ZoneId, MutableList<WorldNode>>()
        for (m in raw) {
            val z = ZoneId.fromRaw(m["zoneId"] as? String)
            val node = parseNode(m) ?: continue
            grouped.getOrPut(z) { mutableListOf() } += node
        }
        for ((z, list) in grouped) {
            if (list.isNotEmpty()) defaults[z] = list
        }
        return defaults
    }
}
