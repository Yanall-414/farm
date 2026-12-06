package com.example.data

import com.example.domain.ChestContainer
import com.example.domain.CropQuality
import com.example.domain.FestivalActiveState
import com.example.domain.FestivalKind
import com.example.domain.InventorySlot
import com.example.domain.MailMessage
import com.example.domain.NpcSocialState
import com.example.domain.Season
import com.example.domain.ShippingLineItem
import com.example.domain.ShippingSummary

object SocialChunkSerializer {

    fun serializeChests(chests: Map<String, ChestContainer>): List<Map<String, Any>> =
        chests.values.take(16).map { c ->
            mapOf(
                "nodeId" to c.nodeId,
                "label" to c.label.take(24),
                "slots" to c.slots.take(20).map { s ->
                    mapOf(
                        "slotIndex" to s.slotIndex.toLong(),
                        "itemId" to (s.itemId ?: ""),
                        "quantity" to s.quantity.toLong(),
                        "quality" to s.quality.name,
                    )
                },
            )
        }

    @Suppress("UNCHECKED_CAST")
    fun parseChests(raw: List<Map<String, Any>>?): Map<String, ChestContainer> {
        if (raw.isNullOrEmpty()) return emptyMap()
        val out = linkedMapOf<String, ChestContainer>()
        for (m in raw) {
            val nodeId = (m["nodeId"] as? String)?.takeIf { it.isNotBlank() } ?: continue
            val label = (m["label"] as? String)?.takeIf { it.isNotBlank() } ?: "Wooden Chest"
            val slots = MutableList(20) { InventorySlot(slotIndex = it) }
            val rawSlots = m["slots"] as? List<Map<String, Any>>
            rawSlots?.forEach { sm ->
                val idx = (sm["slotIndex"] as? Number)?.toInt() ?: return@forEach
                if (idx in 0 until 20) {
                    slots[idx] = InventorySlot(
                        slotIndex = idx,
                        itemId = (sm["itemId"] as? String)?.takeIf { it.isNotBlank() },
                        quantity = (sm["quantity"] as? Number)?.toInt() ?: 0,
                        quality = CropQuality.fromRaw(sm["quality"] as? String),
                    )
                }
            }
            out[nodeId] = ChestContainer(nodeId = nodeId, label = label, slots = slots)
        }
        return out
    }

    fun serializeShippingLines(items: List<ShippingLineItem>): List<Map<String, Any>> =
        items.take(40).map { l ->
            mapOf(
                "itemId" to l.itemId,
                "name" to l.name.take(48),
                "quantity" to l.quantity.toLong(),
                "quality" to l.quality.name,
                "unitPrice" to l.unitPrice.toLong(),
            )
        }

    fun parseShippingLines(raw: List<Map<String, Any>>?): List<ShippingLineItem> =
        raw?.mapNotNull { m ->
            val itemId = (m["itemId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ShippingLineItem(
                itemId = itemId,
                name = (m["name"] as? String).orEmpty().ifBlank { itemId },
                quantity = ((m["quantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                quality = CropQuality.fromRaw(m["quality"] as? String),
                unitPrice = ((m["unitPrice"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            )
        }.orEmpty()

    fun serializeNpcSocials(map: Map<String, NpcSocialState>): Map<String, Map<String, Any>> =
        map.entries.take(30).associate { (id, s) ->
            id to mapOf(
                "points" to s.points.toLong(),
                "giftsThisWeek" to s.giftsThisWeek.toLong(),
                "talkedToday" to s.talkedToday,
                "giftedToday" to s.giftedToday,
                "mailClaimedTier" to s.mailClaimedTier.toLong(),
            )
        }

    fun parseNpcSocials(raw: Map<String, Map<String, Any>>?): Map<String, NpcSocialState> {
        if (raw.isNullOrEmpty()) return emptyMap()
        return raw.mapValues { (id, m) ->
            NpcSocialState(
                npcId = id,
                points = ((m["points"] as? Number)?.toInt() ?: 0).coerceIn(0, 2500),
                giftsThisWeek = ((m["giftsThisWeek"] as? Number)?.toInt() ?: 0).coerceIn(0, 2),
                talkedToday = m["talkedToday"] as? Boolean ?: false,
                giftedToday = m["giftedToday"] as? Boolean ?: false,
                mailClaimedTier = ((m["mailClaimedTier"] as? Number)?.toInt() ?: 0).coerceIn(0, 10),
            )
        }
    }

    fun serializeMailbox(mail: List<MailMessage>): List<Map<String, Any>> =
        mail.take(40).map { m ->
            mapOf(
                "id" to m.id,
                "senderId" to m.senderId,
                "senderName" to m.senderName.take(40),
                "title" to m.title.take(64),
                "body" to m.body.take(320),
                "attachedItemId" to (m.attachedItemId ?: ""),
                "attachedQty" to m.attachedQty.toLong(),
                "attachedGold" to m.attachedGold.toLong(),
                "unlocksDiscount" to m.unlocksDiscount,
                "read" to m.read,
                "claimed" to m.claimed,
                "receivedAbsDay" to m.receivedAbsDay.toLong(),
            )
        }

    fun parseMailbox(raw: List<Map<String, Any>>?): List<MailMessage> =
        raw?.mapNotNull { m ->
            val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            MailMessage(
                id = id,
                senderId = (m["senderId"] as? String).orEmpty(),
                senderName = (m["senderName"] as? String).orEmpty(),
                title = (m["title"] as? String).orEmpty(),
                body = (m["body"] as? String).orEmpty(),
                attachedItemId = (m["attachedItemId"] as? String)?.takeIf { it.isNotBlank() },
                attachedQty = (m["attachedQty"] as? Number)?.toInt() ?: 0,
                attachedGold = (m["attachedGold"] as? Number)?.toInt() ?: 0,
                unlocksDiscount = m["unlocksDiscount"] as? Boolean ?: false,
                read = m["read"] as? Boolean ?: false,
                claimed = m["claimed"] as? Boolean ?: false,
                receivedAbsDay = (m["receivedAbsDay"] as? Number)?.toInt() ?: 1,
            )
        }.orEmpty()

    fun serializeFestivalState(fest: FestivalActiveState?): Map<String, Any> {
        if (fest == null) return emptyMap()
        return mapOf(
            "kind" to fest.kind.name,
            "completedToday" to fest.completedToday,
            "eggsCollected" to fest.eggsCollected.toLong(),
            "luauSubmittedItemId" to (fest.luauSubmittedItemId ?: ""),
            "luauVerdict" to fest.luauVerdict.take(120),
            "fairEntries" to serializeShippingLines(fest.fairEntries),
            "fairJudgedScore" to fest.fairJudgedScore.toLong(),
            "winterSecretNpcId" to fest.winterSecretNpcId,
            "winterGiftSent" to fest.winterGiftSent,
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun parseFestivalState(raw: Map<String, Any>?): FestivalActiveState? {
        if (raw.isNullOrEmpty()) return null
        val kind = FestivalKind.entries.firstOrNull { it.name == (raw["kind"] as? String) } ?: return null
        return FestivalActiveState(
            kind = kind,
            completedToday = raw["completedToday"] as? Boolean ?: false,
            eggsCollected = (raw["eggsCollected"] as? Number)?.toInt() ?: 0,
            luauSubmittedItemId = (raw["luauSubmittedItemId"] as? String)?.takeIf { it.isNotBlank() },
            luauVerdict = (raw["luauVerdict"] as? String).orEmpty(),
            fairEntries = parseShippingLines(raw["fairEntries"] as? List<Map<String, Any>>),
            fairJudgedScore = (raw["fairJudgedScore"] as? Number)?.toInt() ?: 0,
            winterSecretNpcId = (raw["winterSecretNpcId"] as? String)?.ifBlank { "npc_clara" } ?: "npc_clara",
            winterGiftSent = raw["winterGiftSent"] as? Boolean ?: false,
        )
    }

    fun serializeShippingSummary(summary: ShippingSummary?): Map<String, Any> {
        if (summary == null) return emptyMap()
        return mapOf(
            "dayNumber" to summary.dayNumber.toLong(),
            "season" to summary.season.name,
            "year" to summary.year.toLong(),
            "items" to serializeShippingLines(summary.items),
            "totalGold" to summary.totalGold.toLong(),
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun parseShippingSummary(raw: Map<String, Any>?): ShippingSummary? {
        if (raw.isNullOrEmpty()) return null
        val day = (raw["dayNumber"] as? Number)?.toInt() ?: return null
        return ShippingSummary(
            dayNumber = day,
            season = Season.fromRaw(raw["season"] as? String),
            year = (raw["year"] as? Number)?.toInt() ?: 1,
            items = parseShippingLines(raw["items"] as? List<Map<String, Any>>),
            totalGold = (raw["totalGold"] as? Number)?.toInt() ?: 0,
        )
    }
}
