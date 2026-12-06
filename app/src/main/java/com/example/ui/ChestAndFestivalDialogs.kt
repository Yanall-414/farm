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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.FestivalKind
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.NpcCatalog
import com.example.simulation.FestivalManager
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface

@Composable
internal fun ChestModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onTransferBagToChest: (Int, Int) -> Unit,
    onTransferChestToBag: (Int, Int) -> Unit,
    onRenameChest: (String) -> Unit,
) {
    val cid = snapshot.activeChestNodeId ?: return
    val chest = snapshot.chests[cid] ?: return
    var nameEdit by remember(cid) { mutableStateOf(chest.label) }

    LandscapeModalShell(
        title = chest.label.ifBlank { stringResource(R.string.chest_title) },
        subtitle = "Tap chest item to withdraw • Tap pack item to store (20 chest slots)",
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameEdit,
                    onValueChange = { nameEdit = it.take(24) },
                    label = { Text("Chest Label") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { onRenameChest(nameEdit) }, modifier = Modifier.height(48.dp)) {
                    Text("Save Name")
                }
            }

            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight().border(1.dp, HarvestGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Chest (20)", style = MaterialTheme.typography.titleSmall, color = HarvestGold)
                        Spacer(Modifier.height(4.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            items(chest.slots, key = { "c_${it.slotIndex}" }) { slot ->
                                val def = slot.itemId?.let { ItemDatabase.get(it) }
                                Box(
                                    modifier = Modifier
                                        .height(50.dp)
                                        .background(WarmWoodSurface, RoundedCornerShape(8.dp))
                                        .border(1.dp, OutlineEarth, RoundedCornerShape(8.dp))
                                        .clickable(enabled = def != null) { onTransferChestToBag(slot.slotIndex, -1) }
                                        .padding(3.dp),
                                ) {
                                    if (def != null) {
                                        ItemIconCanvas(def, Modifier.size(26.dp).align(Alignment.Center))
                                        Text("x${slot.quantity}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = HarvestGold, modifier = Modifier.align(Alignment.BottomEnd))
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.1f).fillMaxHeight().border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Field Pack (${snapshot.slots.size})", style = MaterialTheme.typography.titleSmall, color = CrystalCyan)
                        Spacer(Modifier.height(4.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            items(snapshot.slots, key = { "b_${it.slotIndex}" }) { slot ->
                                val def = slot.itemId?.let { ItemDatabase.get(it) }
                                Box(
                                    modifier = Modifier
                                        .height(50.dp)
                                        .background(WarmWoodSurface, RoundedCornerShape(8.dp))
                                        .border(1.dp, OutlineEarth, RoundedCornerShape(8.dp))
                                        .clickable(enabled = def != null) { onTransferBagToChest(slot.slotIndex, -1) }
                                        .padding(3.dp),
                                ) {
                                    if (def != null) {
                                        ItemIconCanvas(def, Modifier.size(26.dp).align(Alignment.Center))
                                        Text("x${slot.quantity}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = HarvestGold, modifier = Modifier.align(Alignment.BottomEnd))
                                    }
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
internal fun FestivalModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onStartEggHunt: () -> Unit,
    onSubmitLuauSoup: (Int) -> Unit,
    onAddFairEntry: (Int) -> Unit,
    onReturnFairEntries: () -> Unit,
    onJudgeFair: () -> Unit,
    onSendWinterStarGift: (Int) -> Unit,
    onRedeemPrize: (String, Int, Int) -> Unit,
) {
    val fest = snapshot.festivalState ?: return
    LandscapeModalShell(
        title = fest.kind.title,
        subtitle = "${fest.kind.summary} • Tokens: ${snapshot.festivalTokens}",
        onDismiss = onDismiss,
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1.25f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (fest.kind) {
                    FestivalKind.FLOWER_EGG -> {
                        Surface(
                            color = WarmWoodCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, HarvestGold, RoundedCornerShape(12.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Willow Town Egg Hunt", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                                Text("Collected: ${fest.eggsCollected} / 8 Eggs", color = ParchmentLight)
                                if (fest.completedToday) {
                                    Text("Today's Egg Hunt Completed! Strawberry Seeds are now permanently stocked at Arthur's Store!", color = EmeraldBright)
                                } else {
                                    Button(
                                        onClick = onStartEggHunt,
                                        enabled = !fest.eggHuntRunning,
                                        modifier = Modifier.height(48.dp).testTag("start_egg_hunt_button"),
                                    ) {
                                        Text(if (fest.eggHuntRunning) "Hunt Active (${fest.eggHuntTimeLeftSec.toInt()}s)" else "Start 45s Egg Hunt!")
                                    }
                                }
                            }
                        }
                    }

                    FestivalKind.BEACH_LUAU -> {
                        val validFood = snapshot.slots.mapNotNull { slot ->
                            val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return@mapNotNull null
                            if (def.category in setOf(ItemCategory.CROP, ItemCategory.FOOD, ItemCategory.FISH, ItemCategory.ANIMAL_PRODUCT)) slot to def else null
                        }
                        Surface(
                            color = WarmWoodCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CrystalCyan, RoundedCornerShape(12.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Governor's Soup Cauldron", style = MaterialTheme.typography.titleMedium, color = CrystalCyan)
                                if (fest.completedToday) {
                                    Text(fest.luauVerdict, color = EmeraldBright)
                                } else {
                                    Text("Choose 1 prized ingredient from your pack:", color = ParchmentMuted)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                                        items(validFood, key = { it.first.slotIndex }) { (slot, def) ->
                                            Button(onClick = { onSubmitLuauSoup(slot.slotIndex) }, modifier = Modifier.height(48.dp)) {
                                                Text(def.name)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FestivalKind.HARVEST_FAIR -> {
                        val eligible = snapshot.slots.mapNotNull { slot ->
                            val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return@mapNotNull null
                            if (def.basePrice > 0 && def.category != ItemCategory.TOOL) slot to def else null
                        }
                        Surface(
                            color = WarmWoodCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, HarvestGold, RoundedCornerShape(12.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("9-Slot Grange Display (${fest.fairEntries.size}/9)", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                                if (fest.completedToday) {
                                    Text("Judged Score: ${fest.fairJudgedScore} pts!", color = EmeraldBright)
                                } else {
                                    Text(
                                        text = if (fest.fairEntries.isEmpty()) "Add up to 9 crops/artisan goods below." else fest.fairEntries.joinToString { it.name },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ParchmentLight,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = onJudgeFair,
                                            enabled = fest.fairEntries.isNotEmpty(),
                                            modifier = Modifier.height(48.dp).testTag("judge_fair_button"),
                                        ) { Text("Judge Display") }
                                        OutlinedButton(
                                            onClick = onReturnFairEntries,
                                            enabled = fest.fairEntries.isNotEmpty(),
                                            modifier = Modifier.height(48.dp),
                                        ) { Text("Return All", color = ParchmentLight) }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(eligible, key = { it.first.slotIndex }) { (slot, def) ->
                                            OutlinedButton(
                                                onClick = { onAddFairEntry(slot.slotIndex) },
                                                enabled = fest.fairEntries.size < 9,
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("+ ${def.name}", color = ParchmentLight)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FestivalKind.WINTER_STAR -> {
                        val secretNpc = NpcCatalog.byId[fest.winterSecretNpcId]
                        val giftable = snapshot.slots.mapNotNull { slot ->
                            val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return@mapNotNull null
                            if (def.category != ItemCategory.TOOL) slot to def else null
                        }
                        Surface(
                            color = WarmWoodCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CrystalCyan, RoundedCornerShape(12.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Secret Gift Partner: ${secretNpc?.name ?: "Villager"}", style = MaterialTheme.typography.titleMedium, color = CrystalCyan)
                                if (fest.completedToday) {
                                    Text("Winter Star gift exchanged! Check your pack for their thank-you present!", color = EmeraldBright)
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(giftable, key = { it.first.slotIndex }) { (slot, def) ->
                                            Button(onClick = { onSendWinterStarGift(slot.slotIndex) }, modifier = Modifier.height(48.dp)) {
                                                Text(def.name)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(modifier = Modifier.weight(0.95f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text("Festival Token Booth (${snapshot.festivalTokens} Tokens)", style = MaterialTheme.typography.titleMedium, color = HarvestGold) }
                items(FestivalManager.tokenPrizes, key = { it.first }) { (itemId, qty, cost) ->
                    val def = ItemDatabase.get(itemId) ?: return@items
                    Surface(
                        color = WarmWoodSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(10.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                ItemIconCanvas(def, Modifier.size(30.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${def.name} x$qty", color = ParchmentLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onRedeemPrize(itemId, qty, cost) },
                                enabled = snapshot.festivalTokens >= cost,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("${cost}T")
                            }
                        }
                    }
                }
            }
        }
    }
}
