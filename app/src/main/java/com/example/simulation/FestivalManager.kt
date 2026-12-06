package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.EggHuntNode
import com.example.domain.FestivalActiveState
import com.example.domain.FestivalKind
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.NpcCatalog
import com.example.domain.Season
import com.example.domain.ShippingLineItem
import com.example.domain.TimeState
import com.example.domain.ZoneId

class FestivalManager(
    private val inventoryManager: InventoryManager,
) {
    companion object {
        fun festivalForDate(season: Season, day: Int): FestivalKind? =
            FestivalKind.entries.firstOrNull { it.season == season && it.day == day }

        private val defaultEggSpawns = listOf(
            -6.5f to 4.5f, 6.2f to 4.0f, -8.0f to -3.8f, 7.2f to -4.2f,
            0.0f to 11.2f, -15.0f to -3.5f, 15.0f to 3.5f, 2.5f to -13.0f,
        )

        val tokenPrizes: List<Triple<String, Int, Int>> = listOf(
            Triple("seed_strawberry", 4, 30),
            Triple("fert_quality", 4, 25),
            Triple("sprinkler_iridium", 1, 140),
            Triple("battery_pack", 1, 75),
            Triple("diamond", 1, 90),
            Triple("starfruit_wine", 1, 180),
            Triple("vitality_tonic", 1, 160),
            Triple("fruit_of_life", 1, 220),
        )
    }

    fun prepareFestivalForDay(snap: GameStateSnapshot, nextTime: TimeState): GameStateSnapshot {
        val kind = festivalForDate(nextTime.season, nextTime.day) ?: return snap.copy(festivalState = null)
        val targets = if (kind == FestivalKind.FLOWER_EGG) {
            defaultEggSpawns.mapIndexed { idx, (x, z) -> EggHuntNode("egg_${nextTime.year}_$idx", x, z) }
        } else emptyList()
        val villagers = NpcCatalog.villagers
        val secretNpc = villagers[(nextTime.year * 7 + nextTime.day) % villagers.size].id
        return snap.copy(
            festivalState = FestivalActiveState(
                kind = kind,
                eggTargets = targets,
                winterSecretNpcId = secretNpc,
            )
        )
    }

    fun tickFestival(snap: GameStateSnapshot, dtSec: Float): GameStateSnapshot {
        val fest = snap.festivalState ?: return snap
        if (fest.kind != FestivalKind.FLOWER_EGG || !fest.eggHuntRunning || fest.completedToday) return snap
        val nextLeft = (fest.eggHuntTimeLeftSec - dtSec).coerceAtLeast(0f)
        if (nextLeft > 0f) {
            return snap.copy(festivalState = fest.copy(eggHuntTimeLeftSec = nextLeft))
        }
        val tokensEarned = fest.eggsCollected * 10
        val goldEarned = fest.eggsCollected * 60
        return snap.copy(
            gold = snap.gold + goldEarned,
            festivalTokens = snap.festivalTokens + tokensEarned,
            festivalStrawberryUnlocked = true,
            festivalState = fest.copy(eggHuntRunning = false, eggHuntTimeLeftSec = 0f, completedToday = true),
            statusBanner = "Egg Hunt Finished! ${fest.eggsCollected}/8 Eggs (+$goldEarned G, +$tokensEarned Tokens, Strawberry Seeds Unlocked!)",
        )
    }

    fun startEggHunt(snap: GameStateSnapshot): ActionOutcome? {
        val fest = snap.festivalState ?: return null
        if (fest.kind != FestivalKind.FLOWER_EGG || fest.completedToday || fest.eggHuntRunning) return null
        if (snap.activeZone != ZoneId.WILLOW_TOWN) {
            return ActionOutcome(snap.copy(statusBanner = "Travel to Willow Town to start the Egg Hunt!"), bannerDurationSec = 2.6f)
        }
        return ActionOutcome(
            snapshot = snap.copy(
                activeModal = HudModal.NONE,
                festivalState = fest.copy(eggHuntRunning = true, eggHuntTimeLeftSec = 45f),
                statusBanner = "Egg Hunt Started! Find all 8 Eggs in 45s!",
            ),
            cues = listOf(AudioCue.FESTIVAL to true),
            bannerDurationSec = 3.2f,
        )
    }

    fun collectEggTarget(snap: GameStateSnapshot, eggId: String): ActionOutcome? {
        val fest = snap.festivalState ?: return null
        if (fest.kind != FestivalKind.FLOWER_EGG || !fest.eggHuntRunning) return null
        val target = fest.eggTargets.firstOrNull { it.id == eggId && !it.collected } ?: return null
        val nextTargets = fest.eggTargets.map { if (it.id == eggId) it.copy(collected = true) else it }
        val count = fest.eggsCollected + 1
        val allFound = count >= nextTargets.size
        val nextFest = if (allFound) {
            fest.copy(eggTargets = nextTargets, eggsCollected = count, eggHuntRunning = false, eggHuntTimeLeftSec = 0f, completedToday = true)
        } else fest.copy(eggTargets = nextTargets, eggsCollected = count)

        val ey = HomesteadWorld.terrainHeightAt(target.x, target.z, ZoneId.WILLOW_TOWN)
        val bonusGold = if (allFound) 600 else 0
        val bonusTokens = if (allFound) 100 else 0
        return ActionOutcome(
            snapshot = snap.copy(
                gold = snap.gold + bonusGold,
                festivalTokens = snap.festivalTokens + bonusTokens,
                festivalStrawberryUnlocked = snap.festivalStrawberryUnlocked || allFound,
                festivalState = nextFest,
                statusBanner = if (allFound) "Champion Egg Hunter! +$bonusGold G, +$bonusTokens Tokens & Strawberry Seeds!" else "Found Painted Egg ($count/${nextTargets.size})!",
            ),
            cues = listOf((if (allFound) AudioCue.FESTIVAL else AudioCue.COIN_TRADE) to true),
            popups = listOf(WorldPopupEffect(target.x, ey + 1.2f, target.z, "Egg $count/${nextTargets.size}", 0xFFF2C94C)),
            bannerDurationSec = 3.0f,
            triggerCloudSync = allFound,
        )
    }

    fun submitLuauSoupIngredient(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? {
        val fest = snap.festivalState ?: return null
        if (fest.kind != FestivalKind.BEACH_LUAU || fest.completedToday) return null
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val itemId = slot.itemId ?: return null
        val def = ItemDatabase.get(itemId) ?: return null
        if (def.category !in setOf(ItemCategory.CROP, ItemCategory.FOOD, ItemCategory.FISH, ItemCategory.ANIMAL_PRODUCT)) return null

        val unitPrice = inventoryManager.sellPricePerUnit(slot, def)
        val (ptsEach, verdict, tokens) = when {
            itemId == "toxic_mushroom" -> Triple(-10, "Agh!! The Governor fainted from Red Cap Toadstool!", 0)
            unitPrice >= 260 -> Triple(120, "Exquisite!! Best Beach Luau Pot in Willow Valley history! (+120 ♥ all)", 80)
            unitPrice >= 110 -> Triple(75, "Delicious! Everyone praised your contribution! (+75 ♥ all)", 45)
            else -> Triple(40, "Warm & pleasant soup! (+40 ♥ all)", 25)
        }
        val nextSlots = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
        val nextSocials = snap.npcSocials.mapValues { (_, s) ->
            s.copy(points = (s.points + ptsEach).coerceIn(0, 2500))
        }
        return ActionOutcome(
            snapshot = snap.copy(
                slots = nextSlots,
                npcSocials = nextSocials,
                festivalTokens = snap.festivalTokens + tokens,
                festivalState = fest.copy(completedToday = true, luauSubmittedItemId = itemId, luauVerdict = verdict),
                statusBanner = verdict,
            ),
            cues = listOf(AudioCue.FESTIVAL to true),
            bannerDurationSec = 3.6f,
            triggerCloudSync = true,
        )
    }

    fun addFairDisplaySlot(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? {
        val fest = snap.festivalState ?: return null
        if (fest.kind != FestivalKind.HARVEST_FAIR || fest.completedToday || fest.fairEntries.size >= 9) return null
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return null
        if (def.basePrice <= 0 || def.category == ItemCategory.TOOL) return null
        val unitPrice = inventoryManager.sellPricePerUnit(slot, def)
        val entry = ShippingLineItem(def.id, def.name, 1, slot.quality, unitPrice)
        val nextSlots = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
        return ActionOutcome(
            snapshot = snap.copy(slots = nextSlots, festivalState = fest.copy(fairEntries = fest.fairEntries + entry)),
            cues = listOf(AudioCue.UI_TAP to false),
        )
    }

    fun returnFairEntriesToBag(snap: GameStateSnapshot): GameStateSnapshot {
        val fest = snap.festivalState ?: return snap
        var slots = snap.slots
        val leftover = mutableListOf<ShippingLineItem>()
        for (item in fest.fairEntries) {
            val res = inventoryManager.addItem(slots, item.itemId, item.quantity, item.quality)
            if (res.second) slots = res.first else leftover += item
        }
        return snap.copy(slots = slots, festivalState = fest.copy(fairEntries = leftover))
    }

    fun judgeHarvestFair(snap: GameStateSnapshot): ActionOutcome? {
        val fest = snap.festivalState ?: return null
        if (fest.kind != FestivalKind.HARVEST_FAIR || fest.completedToday || fest.fairEntries.isEmpty()) return null
        val cats = fest.fairEntries.mapNotNull { ItemDatabase.get(it.itemId)?.category }.toSet().size
        val valScore = fest.fairEntries.sumOf { (it.unitPrice / 12).coerceIn(2, 14) }
        val totalScore = (valScore + cats * 6 + fest.fairEntries.size * 3).coerceIn(10, 125)
        val tokensEarned = when {
            totalScore >= 90 -> 450
            totalScore >= 65 -> 260
            totalScore >= 40 -> 140
            else -> 65
        }
        val returned = returnFairEntriesToBag(snap)
        val finalFest = (returned.festivalState ?: fest).copy(completedToday = true, fairJudgedScore = totalScore)
        return ActionOutcome(
            snapshot = returned.copy(
                festivalTokens = returned.festivalTokens + tokensEarned,
                festivalState = finalFest,
                statusBanner = "Harvest Fair Score: $totalScore pts! Won +$tokensEarned Festival Tokens (items returned to pack)!",
            ),
            cues = listOf(AudioCue.FESTIVAL to true),
            bannerDurationSec = 3.8f,
            triggerCloudSync = true,
        )
    }

    fun sendWinterStarGift(snap: GameStateSnapshot, slotIndex: Int): ActionOutcome? {
        val fest = snap.festivalState ?: return null
        if (fest.kind != FestivalKind.WINTER_STAR || fest.completedToday) return null
        val npc = NpcCatalog.byId[fest.winterSecretNpcId] ?: NpcCatalog.villagers.first()
        val slot = snap.slots.getOrNull(slotIndex) ?: return null
        val itemId = slot.itemId ?: return null
        val def = ItemDatabase.get(itemId) ?: return null

        val bonusPts = when {
            itemId in npc.lovedItemIds -> 160
            itemId in npc.likedItemIds -> 95
            else -> 40
        }
        var workingSlots = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
        val returnGifts = listOf("iridium_wine", "diamond", "gold_bar", "pumpkin_pie")
        val returnId = returnGifts[(snap.time.year + bonusPts) % returnGifts.size]
        val added = inventoryManager.addItem(workingSlots, returnId, 1)
        if (added.second) workingSlots = added.first

        val curSocial = snap.npcSocials[npc.id] ?: com.example.domain.NpcSocialState(npc.id)
        val nextSocials = snap.npcSocials + (npc.id to curSocial.copy(points = (curSocial.points + bonusPts).coerceAtMost(2500)))
        val retName = ItemDatabase.get(returnId)?.name ?: returnId
        return ActionOutcome(
            snapshot = snap.copy(
                slots = workingSlots,
                npcSocials = nextSocials,
                festivalTokens = snap.festivalTokens + 60,
                festivalState = fest.copy(completedToday = true, winterGiftSent = true),
                statusBanner = "${npc.name} loved the Winter Star ${def.name} (+$bonusPts ♥) & gifted $retName!",
            ),
            cues = listOf(AudioCue.FESTIVAL to true),
            bannerDurationSec = 3.8f,
            triggerCloudSync = true,
        )
    }

    fun redeemTokenPrize(snap: GameStateSnapshot, itemId: String, qty: Int, tokenCost: Int): ActionOutcome? {
        if (snap.festivalTokens < tokenCost) {
            return ActionOutcome(snap.copy(statusBanner = "Need $tokenCost Festival Tokens!"), bannerDurationSec = 2.4f)
        }
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, itemId, qty)
        if (!added) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
        val name = ItemDatabase.get(itemId)?.name ?: itemId
        return ActionOutcome(
            snapshot = snap.copy(
                slots = nextSlots,
                festivalTokens = snap.festivalTokens - tokenCost,
                festivalStrawberryUnlocked = snap.festivalStrawberryUnlocked || itemId == "seed_strawberry",
                statusBanner = "Redeemed $name x$qty (-$tokenCost Tokens)!",
            ),
            cues = listOf(AudioCue.COIN_TRADE to true),
            bannerDurationSec = 2.6f,
            triggerCloudSync = true,
        )
    }
}
