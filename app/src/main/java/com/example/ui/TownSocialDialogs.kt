package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.NpcCatalog
import com.example.domain.NpcSocialState
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface

@Composable
internal fun NpcDialogueModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onTalkNpc: (String) -> Unit,
    onGiftNpc: (String, Int) -> Unit,
) {
    val npcId = snapshot.activeNpcId ?: return
    val npc = NpcCatalog.byId[npcId] ?: return
    val social = snapshot.npcSocials[npcId] ?: NpcSocialState(npcId)
    val giftable = snapshot.slots.mapNotNull { slot ->
        val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return@mapNotNull null
        if (def.category != ItemCategory.TOOL && def.category != ItemCategory.WEAPON) slot to def else null
    }
    val canGift = social.giftsThisWeek < 2 && !social.giftedToday

    LandscapeModalShell(
        title = "${npc.name} — ${npc.title}",
        subtitle = "${npc.role.displayName} • ${social.hearts}/10 Hearts (${social.points} pts) • Gifts this week: ${social.giftsThisWeek}/2",
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Surface(
                color = WarmWoodCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.2.dp, Color(npc.role.accentHex), RoundedCornerShape(14.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (h in 1..10) {
                            Icon(
                                imageVector = if (h <= social.hearts) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = if (h <= social.hearts) CoralCrimson else ParchmentMuted.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (social.hasDiscountPerk) {
                            Spacer(Modifier.width(8.dp))
                            Text("6+ Hearts Perk!", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
                        }
                    }
                    Text(
                        text = "\"${snapshot.activeNpcLine.ifBlank { npc.dailyLines.first() }}\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentLight,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onTalkNpc(npcId) }, modifier = Modifier.height(48.dp)) {
                            Text("Chat Again", color = HarvestGold)
                        }
                        Text(
                            text = "Loves: ${npc.lovedItemIds.take(2).joinToString { ItemDatabase.get(it)?.name ?: it }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentMuted,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when {
                        social.giftsThisWeek >= 2 -> "Weekly Gift Limit Reached (2/2 — resets Sundays)"
                        social.giftedToday -> "Already gifted ${npc.name} today!"
                        else -> "Tap a Bag Item to Give as Gift:"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (canGift) HarvestGold else ParchmentMuted,
                )
                if (giftable.isEmpty()) {
                    Text("No giftable items in your pack.", color = ParchmentMuted)
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(giftable, key = { it.first.slotIndex }) { (slot, def) ->
                            Surface(
                                color = WarmWoodSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(104.dp)
                                    .border(1.dp, OutlineEarth, RoundedCornerShape(12.dp))
                                    .clickable(enabled = canGift) { onGiftNpc(npcId, slot.slotIndex) }
                                    .testTag("gift_slot_${slot.slotIndex}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    ItemIconCanvas(def = def, modifier = Modifier.size(30.dp))
                                    Text(
                                        text = def.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (canGift) ParchmentLight else ParchmentMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text("x${slot.quantity}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = HarvestGold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SocialDirectoryModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
) {
    val poses = snapshot.npcPoses.associateBy { it.npcId }
    LandscapeModalShell(
        title = stringResource(R.string.social_title),
        subtitle = if (snapshot.hasGeneralShopDiscount) "10% Neighbor Discount Active at Arthur's Store!" else "Reach 6 Hearts with a neighbor for 10% Store Discount",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(NpcCatalog.villagers, key = { it.id }) { npc ->
                val state = snapshot.npcSocials[npc.id] ?: NpcSocialState(npc.id)
                val pose = poses[npc.id]
                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(npc.role.accentHex).copy(alpha = 0.28f))
                                    .border(1.2.dp, Color(npc.role.accentHex), CircleShape),
                            ) {
                                Text(npc.name.take(2).uppercase(), style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("${npc.name} • ${npc.title}", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                val loc = if (pose != null) "${pose.zone.displayName} (${pose.activity})" else npc.homeZone.displayName
                                Text(loc, style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
                                Text(
                                    "Loves: ${npc.lovedItemIds.take(3).joinToString { ItemDatabase.get(it)?.name ?: it }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentMuted,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${state.hearts}/10 ♥", style = MaterialTheme.typography.titleMedium, color = CoralCrimson)
                            Text("Gifts: ${state.giftsThisWeek}/2 wk", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MailboxModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onReadMail: (String) -> Unit,
    onClaimMail: (String) -> Unit,
) {
    LandscapeModalShell(
        title = stringResource(R.string.mailbox_title),
        subtitle = "Letters & Friendship Milestone Gifts (${snapshot.unreadMailCount} unread/unclaimed)",
        onDismiss = onDismiss,
    ) {
        if (snapshot.mailbox.isEmpty()) {
            Text("Your Homestead Mailbox is empty.", color = ParchmentMuted)
            return@LandscapeModalShell
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(snapshot.mailbox, key = { it.id }) { msg ->
                val hasReward = (msg.attachedItemId != null && msg.attachedQty > 0) || msg.attachedGold > 0
                Surface(
                    color = if (!msg.read) WarmWoodCard else WarmWoodSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.2.dp, if (!msg.read) HarvestGold else OutlineEarth, RoundedCornerShape(12.dp)),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(msg.title, style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                                Text("From: ${msg.senderName}", style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!msg.read) {
                                    OutlinedButton(onClick = { onReadMail(msg.id) }, modifier = Modifier.height(48.dp)) {
                                        Text("Mark Read", color = ParchmentLight)
                                    }
                                }
                                if (hasReward && !msg.claimed) {
                                    Button(
                                        onClick = { onClaimMail(msg.id) },
                                        modifier = Modifier.height(48.dp).testTag("claim_mail_${msg.id}"),
                                    ) {
                                        Text("Claim Gift")
                                    }
                                } else if (msg.claimed) {
                                    Text("Claimed ✓", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
                                }
                            }
                        }
                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = ParchmentLight)
                        if (hasReward) {
                            val itemTxt = msg.attachedItemId?.let { "${ItemDatabase.get(it)?.name ?: it} x${msg.attachedQty}" }
                            val goldTxt = if (msg.attachedGold > 0) "+${msg.attachedGold} G" else null
                            Text(
                                text = "Enclosed: ${listOfNotNull(itemTxt, goldTxt).joinToString(" & ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright,
                            )
                        }
                    }
                }
            }
        }
    }
}
