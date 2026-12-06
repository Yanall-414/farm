package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ItemDatabase
import com.example.domain.MailMessage
import com.example.domain.NpcCatalog
import com.example.domain.NpcDefinition
import com.example.domain.NpcRole
import com.example.domain.NpcRuntimePose
import com.example.domain.NpcSocialState
import com.example.domain.TimeState
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import kotlin.math.atan2
import kotlin.math.sqrt

class SocialManager(
    private val inventoryManager: InventoryManager,
) {
    fun ensureInitialized(snap: GameStateSnapshot): GameStateSnapshot {
        val socials = if (snap.npcSocials.size >= NpcCatalog.villagers.size) snap.npcSocials
        else NpcCatalog.villagers.associate { npc ->
            npc.id to (snap.npcSocials[npc.id] ?: NpcSocialState(npcId = npc.id))
        }
        val poses = if (snap.npcPoses.size >= NpcCatalog.villagers.size) snap.npcPoses
        else NpcCatalog.villagers.map { NpcCatalog.resolvePose(it, snap.time.minuteOfDay) }

        val mail = if (snap.mailbox.isNotEmpty()) snap.mailbox
        else listOf(
            MailMessage(
                id = "welcome_barnaby_1",
                senderId = "npc_barnaby",
                senderName = "Old Barnaby",
                title = "Welcome to Willow Valley!",
                body = "Your grandfather's Homestead awaits! Visit Willow Town west of your gate to meet all 20 neighbors, crack Geodes with Garrick, upgrade your house with Maya, and celebrate Seasonal Festivals.",
                attachedItemId = "seed_radish",
                attachedQty = 4,
                receivedAbsDay = 1,
            )
        )
        return snap.copy(npcSocials = socials, npcPoses = poses, mailbox = mail)
    }

    fun tickNpcMovement(snap: GameStateSnapshot, dtSec: Float): List<NpcRuntimePose> {
        val existingMap = snap.npcPoses.associateBy { it.npcId }
        val severeWeather = snap.time.weather in setOf(
            WeatherType.RAINY, WeatherType.THUNDERSTORM, WeatherType.BLIZZARD
        )
        return NpcCatalog.villagers.map { npc ->
            val scheduled = NpcCatalog.resolvePose(npc, snap.time.minuteOfDay)
            val target = if (severeWeather) resolveShelterPose(npc, scheduled) else scheduled
            val prev = existingMap[npc.id]
            if (prev == null || prev.zone != target.zone) {
                target
            } else {
                val pDx = snap.playerX - prev.x
                val pDz = snap.playerZ - prev.z
                val playerDist = sqrt(pDx * pDx + pDz * pDz)
                val playerNear = prev.zone == snap.activeZone && playerDist <= 3.6f

                val dx = target.x - prev.x
                val dz = target.z - prev.z
                val dist = sqrt(dx * dx + dz * dz)
                if (dist > 0.25f && snap.activeNpcId != npc.id && (!playerNear || severeWeather)) {
                    val speed = if (severeWeather) 2.35f else 1.85f
                    val step = minOf(dist, speed * dtSec)
                    val nx = prev.x + (dx / dist) * step
                    val nz = prev.z + (dz / dist) * step
                    val yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                    prev.copy(x = nx, z = nz, yawDeg = yaw, activity = target.activity)
                } else if (playerNear) {
                    val lookYaw = Math.toDegrees(atan2(pDx.toDouble(), pDz.toDouble())).toFloat()
                    val act = if (snap.activeNpcId == npc.id) "Chatting" else "Greeting"
                    prev.copy(yawDeg = lookYaw, activity = act)
                } else {
                    prev.copy(activity = target.activity)
                }
            }
        }
    }

    private fun resolveShelterPose(npc: NpcDefinition, scheduled: NpcRuntimePose): NpcRuntimePose {
        // Shopkeepers and craftspeople shelter under their shop awnings/interiors; outdoor townsfolk gather under Tavern/Clinic eaves
        return when (npc.role) {
            NpcRole.SHOPKEEPER, NpcRole.BLACKSMITH, NpcRole.CARPENTER, NpcRole.TAILOR, NpcRole.HEALER, NpcRole.CHEF -> {
                val homeStop = npc.schedule.first()
                NpcRuntimePose(npc.id, homeStop.zone, homeStop.x, homeStop.z, homeStop.yawDeg, "Sheltering Indoors")
            }
            else -> when (scheduled.zone) {
                ZoneId.WILLOW_TOWN -> NpcRuntimePose(npc.id, ZoneId.WILLOW_TOWN, 11.4f, -6.2f, 180f, "Tavern Shelter")
                ZoneId.MISTY_WOODS -> NpcRuntimePose(npc.id, ZoneId.MISTY_WOODS, 0.2f, 9.2f, 180f, "Temple Shelter")
                ZoneId.NORTHERN_PEAKS -> NpcRuntimePose(npc.id, ZoneId.NORTHERN_PEAKS, -4.5f, 1.5f, 330f, "Campfire Shelter")
                else -> scheduled.copy(activity = "Taking Shelter")
            }
        }
    }

    fun talkToNpc(snap: GameStateSnapshot, npcId: String): ActionOutcome? {
        val npc = NpcCatalog.byId[npcId] ?: return null
        val base = ensureInitialized(snap)
        val cur = base.npcSocials[npcId] ?: NpcSocialState(npcId)
        val alreadyTalked = cur.talkedToday
        val nextPoints = if (alreadyTalked) cur.points else (cur.points + 20).coerceAtMost(2500)
        val nextState = cur.copy(points = nextPoints, talkedToday = true)
        val socials = base.npcSocials + (npcId to nextState)

        val lineIdx = (base.time.day + nextState.hearts) % npc.dailyLines.size
        val customLine = buildDialogueLine(npc, nextState, base.time, lineIdx)
        val (mailUpdated, newMailNote) = checkMilestoneMail(npc, nextState, base.mailbox, base.time.totalAbsoluteDay)
        val finalSocials = if (newMailNote != null) {
            socials + (npcId to nextState.copy(mailClaimedTier = nextState.hearts))
        } else socials

        val banner = when {
            newMailNote != null -> "$newMailNote!"
            !alreadyTalked -> "Talked to ${npc.name} (+20 ♥)"
            else -> "${npc.name} (${nextState.hearts}/10 ♥)"
        }
        return ActionOutcome(
            snapshot = base.copy(
                npcSocials = finalSocials,
                mailbox = mailUpdated,
                activeNpcId = npcId,
                activeNpcLine = customLine,
                activeModal = HudModal.NPC_DIALOGUE,
                statusBanner = banner,
            ),
            cues = listOf(AudioCue.UI_TAP to false),
            openModal = HudModal.NPC_DIALOGUE,
            bannerDurationSec = 2.6f,
        )
    }

    fun giftToNpc(snap: GameStateSnapshot, npcId: String, slotIndex: Int): ActionOutcome? {
        val npc = NpcCatalog.byId[npcId] ?: return null
        val base = ensureInitialized(snap)
        val cur = base.npcSocials[npcId] ?: NpcSocialState(npcId)
        if (cur.giftsThisWeek >= 2) {
            return ActionOutcome(base.copy(statusBanner = "Already gave ${npc.name} 2 gifts this week!"), bannerDurationSec = 2.6f)
        }
        if (cur.giftedToday) {
            return ActionOutcome(base.copy(statusBanner = "${npc.name} already received a gift today!"), bannerDurationSec = 2.5f)
        }
        val slot = base.slots.getOrNull(slotIndex) ?: return null
        val itemId = slot.itemId ?: return null
        val def = ItemDatabase.get(itemId) ?: return null

        val (deltaPts, reaction) = when {
            itemId in npc.lovedItemIds -> 80 to "I truly love ${def.name}! Thank you so much!"
            itemId in npc.likedItemIds -> 45 to "Oh, ${def.name} is lovely. Thank you!"
            itemId in npc.dislikedItemIds -> -20 to "Ugh… why would you hand me ${def.name}?"
            else -> 15 to "That's thoughtful of you. Thanks for the ${def.name}."
        }
        val nextSlots = inventoryManager.removeAtSlot(base.slots, slotIndex, 1)
        val nextPts = (cur.points + deltaPts).coerceIn(0, 2500)
        val nextState = cur.copy(points = nextPts, giftsThisWeek = cur.giftsThisWeek + 1, giftedToday = true)
        val (mailUpdated, mailBanner) = checkMilestoneMail(npc, nextState, base.mailbox, base.time.totalAbsoluteDay)
        val committedState = if (mailBanner != null) nextState.copy(mailClaimedTier = nextState.hearts) else nextState
        val nextSocials = base.npcSocials + (npcId to committedState)

        val pose = base.npcPoses.firstOrNull { it.npcId == npcId }
        val wy = if (pose != null) HomesteadWorld.terrainHeightAt(pose.x, pose.z, pose.zone) else 0f
        val popups = if (pose != null && pose.zone == base.activeZone) {
            listOf(WorldPopupEffect(pose.x, wy + 2.1f, pose.z, "${if (deltaPts >= 0) "+" else ""}$deltaPts ♥", if (deltaPts >= 45) 0xFFFF5268 else 0xFFE9AE38))
        } else emptyList()

        return ActionOutcome(
            snapshot = base.copy(
                slots = nextSlots,
                npcSocials = nextSocials,
                mailbox = mailUpdated,
                activeNpcId = npcId,
                activeNpcLine = reaction,
                statusBanner = "${npc.name}: ${if (deltaPts >= 0) "+" else ""}$deltaPts ♥ (${committedState.hearts}/10)${if (mailBanner != null) " • Mail sent!" else ""}",
            ),
            cues = listOf((if (deltaPts >= 0) AudioCue.GIFT else AudioCue.UI_TAP) to true),
            popups = popups,
            bannerDurationSec = 3.0f,
            triggerCloudSync = true,
        )
    }

    fun readMail(snap: GameStateSnapshot, mailId: String): GameStateSnapshot {
        val next = snap.mailbox.map { if (it.id == mailId) it.copy(read = true) else it }
        return snap.copy(mailbox = next)
    }

    fun claimMail(snap: GameStateSnapshot, mailId: String): ActionOutcome? {
        val msg = snap.mailbox.firstOrNull { it.id == mailId } ?: return null
        if (msg.claimed) return null
        var slots = snap.slots
        if (msg.attachedItemId != null && msg.attachedQty > 0) {
            val res = inventoryManager.addItem(slots, msg.attachedItemId, msg.attachedQty)
            if (!res.second) return ActionOutcome(snap.copy(statusBanner = "Backpack full to claim mail gift!"), bannerDurationSec = 2.4f)
            slots = res.first
        }
        val nextMail = snap.mailbox.map { if (it.id == mailId) it.copy(read = true, claimed = true) else it }
        val rewardNote = buildString {
            if (msg.attachedItemId != null) append("+${msg.attachedQty} ${ItemDatabase.get(msg.attachedItemId)?.name ?: msg.attachedItemId}")
            if (msg.attachedGold > 0) {
                if (isNotEmpty()) append(" & ")
                append("+${msg.attachedGold} G")
            }
            if (msg.unlocksDiscount) {
                if (isNotEmpty()) append(" • ")
                append("10% Store Discount Unlocked!")
            }
        }
        return ActionOutcome(
            snapshot = snap.copy(
                gold = snap.gold + msg.attachedGold,
                slots = slots,
                mailbox = nextMail,
                statusBanner = if (rewardNote.isNotBlank()) rewardNote else "Mail archived",
            ),
            cues = listOf(AudioCue.COIN_TRADE to true),
            bannerDurationSec = 3.0f,
            triggerCloudSync = true,
        )
    }

    fun processOvernight(snap: GameStateSnapshot, nextTime: TimeState): GameStateSnapshot {
        val isSundayReset = nextTime.day % 7 == 1
        var updatedMail = snap.mailbox
        val updatedSocials = snap.npcSocials.mapValues { (id, state) ->
            val reset = state.copy(
                talkedToday = false,
                giftedToday = false,
                giftsThisWeek = if (isSundayReset) 0 else state.giftsThisWeek,
            )
            val npc = NpcCatalog.byId[id]
            if (npc != null) {
                val (mail2, banner) = checkMilestoneMail(npc, reset, updatedMail, nextTime.totalAbsoluteDay)
                updatedMail = mail2
                if (banner != null) reset.copy(mailClaimedTier = reset.hearts) else reset
            } else reset
        }
        val poses = NpcCatalog.villagers.map { NpcCatalog.resolvePose(it, nextTime.minuteOfDay) }
        return snap.copy(npcSocials = updatedSocials, mailbox = updatedMail, npcPoses = poses)
    }

    private fun checkMilestoneMail(
        npc: NpcDefinition,
        state: NpcSocialState,
        mailbox: List<MailMessage>,
        absDay: Int,
    ): Pair<List<MailMessage>, String?> {
        val h = state.hearts
        if (h < 2 || h <= state.mailClaimedTier) return mailbox to null
        val milestone = when {
            h >= 10 -> 10
            h >= 8 -> 8
            h >= 6 -> 6
            h >= 4 -> 4
            else -> 2
        }
        val mailId = "mail_${npc.id}_h$milestone"
        if (mailbox.any { it.id == mailId }) return mailbox to null
        val msg = when (milestone) {
            6 -> MailMessage(
                id = mailId, senderId = npc.id, senderName = npc.name,
                title = "${npc.name}'s Neighbor Privilege",
                body = "At 6 Hearts of friendship, Willow Town honors your bond! Arthur's General Store now grants you a permanent 10% Neighbor Discount, plus this token of appreciation.",
                attachedItemId = npc.milestone2GiftItemId, attachedQty = 2, attachedGold = 250,
                unlocksDiscount = true, receivedAbsDay = absDay,
            )
            10 -> MailMessage(
                id = mailId, senderId = npc.id, senderName = npc.name,
                title = "Best Friends with ${npc.name}!",
                body = "Thank you for being the heart of Willow Valley. Please accept this golden gift and eternal gratitude!",
                attachedItemId = npc.milestone2GiftItemId, attachedQty = 3, attachedGold = 600,
                unlocksDiscount = true, receivedAbsDay = absDay,
            )
            else -> MailMessage(
                id = mailId, senderId = npc.id, senderName = npc.name,
                title = "${npc.milestone2Title} from ${npc.name}",
                body = "I tucked a little gift in with this note—thank you for brightening ${npc.homeZone.displayName}!",
                attachedItemId = npc.milestone2GiftItemId, attachedQty = 1,
                receivedAbsDay = absDay,
            )
        }
        return (listOf(msg) + mailbox) to "${npc.name} sent you a Mailbox letter"
    }

    private fun buildDialogueLine(npc: NpcDefinition, state: NpcSocialState, time: TimeState, lineIdx: Int): String {
        val fest = FestivalManager.festivalForDate(time.season, time.day)
        if (fest != null && lineIdx == 0) {
            return "Happy ${fest.title}! Meet everyone by the Town Square Totem today!"
        }
        val weatherPrefix = when (time.weather) {
            WeatherType.THUNDERSTORM -> "What a fierce storm rolling over the valley—stay safe indoors! "
            WeatherType.RAINY -> "Nothing waters the meadow like a steady valley rain. "
            WeatherType.BLIZZARD -> "Bundle up in warm wool—that mountain blizzard is biting! "
            WeatherType.HEATWAVE -> "Stay hydrated under this blazing sun! "
            else -> ""
        }
        val friendPrefix = if (state.hearts >= 6 && lineIdx == 0) "Always wonderful seeing a dear friend! " else ""
        return friendPrefix + weatherPrefix + npc.dailyLines[lineIdx]
    }
}
