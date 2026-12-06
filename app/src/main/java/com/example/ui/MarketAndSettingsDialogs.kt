package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.Season
import com.example.domain.ZoneId
import com.example.simulation.ShopCoordinator
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun MarketModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onBuyItem: (String, Int) -> Unit,
    onSellSlot: (Int, Int) -> Unit,
    onUpgradePack: () -> Unit,
    onRecoverLost: (LostItemEntry) -> Unit,
) {
    var seasonFilter by remember(snapshot.time.season) {
        mutableStateOf<Season?>(snapshot.time.season)
    }
    val inTown = snapshot.activeZone == ZoneId.WILLOW_TOWN
    val isWednesday = ShopCoordinator.isWednesday(snapshot.time)
    val isOpen = !inTown || ShopCoordinator.isArthurOpen(snapshot.time)
    val hasDiscount = snapshot.hasGeneralShopDiscount

    LandscapeModalShell(
        title = stringResource(R.string.market_title),
        subtitle = buildString {
            append("Gold: ${snapshot.gold} G • ${snapshot.time.season.displayName} • Hours 09:00–17:00 (Wed Closed)")
            if (hasDiscount) append(" • 10% Neighbor Discount!")
        },
        onDismiss = onDismiss,
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isOpen) {
                    item {
                        Surface(
                            color = CoralCrimson.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CoralCrimson, RoundedCornerShape(10.dp)),
                        ) {
                            Text(
                                text = if (isWednesday) "Arthur's General Store is CLOSED on Wednesdays!"
                                else "Arthur's General Store is closed (Open 09:00 AM – 05:00 PM).",
                                color = CoralCrimson,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
                item {
                    val upgradeCost = when (snapshot.backpackTier) {
                        0 -> 2000
                        1 -> 10000
                        else -> null
                    }
                    Surface(
                        color = WarmWoodCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, HarvestGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Backpack Expansion", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                                Text(
                                    text = when (snapshot.backpackTier) {
                                        0 -> "Upgrade to 40 slots & 150 kg max load"
                                        1 -> "Upgrade to 50 slots & 250 kg max load"
                                        else -> "Max Tier Reached (50 slots / 250 kg)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ParchmentMuted,
                                )
                            }
                            if (upgradeCost != null) {
                                Button(
                                    onClick = onUpgradePack,
                                    enabled = snapshot.gold >= upgradeCost,
                                    modifier = Modifier.height(48.dp).testTag("upgrade_backpack_button"),
                                ) {
                                    Text("$upgradeCost G")
                                }
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = seasonFilter == null,
                            onClick = { seasonFilter = null },
                            label = { Text("All") },
                            modifier = Modifier.height(48.dp),
                        )
                        listOf(Season.SPRING, Season.SUMMER, Season.AUTUMN).forEach { s ->
                            FilterChip(
                                selected = seasonFilter == s,
                                onClick = { seasonFilter = s },
                                label = { Text(s.displayName) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                items(ItemDatabase.marketItems(seasonFilter, snapshot.festivalStrawberryUnlocked), key = { it.id }) { item ->
                    val unitCost = ShopCoordinator.effectiveBuyPrice(item.basePrice, hasDiscount)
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
                            ItemIconCanvas(def = item, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { onBuyItem(item.id, 1) },
                                    enabled = isOpen && snapshot.gold >= unitCost,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("${unitCost}G")
                                }
                                if (item.stackMax >= 5) {
                                    OutlinedButton(
                                        onClick = { onBuyItem(item.id, 5) },
                                        enabled = isOpen && snapshot.gold >= unitCost * 5,
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("x5", color = if (hasDiscount) EmeraldBright else HarvestGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyColumn(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (snapshot.lostAndFound.isNotEmpty()) {
                    item {
                        Text("Clinic Lost & Found", style = MaterialTheme.typography.titleMedium, color = CoralCrimson)
                    }
                    items(snapshot.lostAndFound) { entry ->
                        val def = ItemDatabase.get(entry.itemId)
                        Surface(
                            color = WarmWoodCard,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, CoralCrimson.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${def?.name ?: entry.itemId} x${entry.quantity}", color = ParchmentLight)
                                Button(
                                    onClick = { onRecoverLost(entry) },
                                    enabled = snapshot.gold >= entry.recoveryCostGold,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Recover ${entry.recoveryCostGold}G")
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Quick Sell Goods", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                }
                val sellable = snapshot.slots.mapNotNull { slot ->
                    val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return@mapNotNull null
                    if (def.basePrice > 0 && def.category != ItemCategory.TOOL) slot to def else null
                }
                if (sellable.isEmpty()) {
                    item {
                        Text("Harvest crops or catch fish to sell.", color = ParchmentMuted)
                    }
                } else {
                    items(sellable, key = { it.first.slotIndex }) { (slot, def) ->
                        val unitSell = if (def.category == ItemCategory.CROP || def.category == ItemCategory.FISH) {
                            (def.basePrice * slot.quality.priceMultiplier).toInt().coerceAtLeast(1)
                        } else def.basePrice
                        val badge = if (slot.quality.badgeShort.isNotEmpty()) " ${slot.quality.badgeShort}" else ""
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
                                ItemIconCanvas(def = def, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${def.name}$badge (x${slot.quantity})", color = ParchmentLight, modifier = Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = { onSellSlot(slot.slotIndex, 1) },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("+${unitSell}G", color = HarvestGold)
                                    }
                                    if (slot.quantity > 1) {
                                        OutlinedButton(
                                            onClick = { onSellSlot(slot.slotIndex, slot.quantity) },
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text("All", color = EmeraldBright)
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
}

@Composable
internal fun SettingsModal(
    snapshot: GameStateSnapshot,
    settings: GameSettings,
    fpsFlow: StateFlow<Int>,
    onDismiss: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSyncCloud: () -> Unit,
    onExitToTitle: () -> Unit,
    onSignOut: () -> Unit,
) {
    val fps by fpsFlow.collectAsStateWithLifecycle()
    val storagePrefix = if (snapshot.isGuestMode) "Device Save" else "Cloud"
    LandscapeModalShell(
        title = stringResource(R.string.settings_title),
        subtitle = "Render FPS: $fps • $storagePrefix: ${snapshot.lastCloudSyncLabel}",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SettingsControlsColumn(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onSyncCloud, modifier = Modifier.height(48.dp).testTag("sync_cloud_button")) {
                            Text(
                                when {
                                    snapshot.isSyncingCloud -> if (snapshot.isGuestMode) "Saving…" else "Syncing…"
                                    snapshot.isGuestMode -> stringResource(R.string.settings_save_local)
                                    else -> stringResource(R.string.settings_save_now)
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onExitToTitle,
                            modifier = Modifier.height(48.dp).testTag("exit_to_title_button"),
                        ) {
                            Text(stringResource(R.string.settings_exit_title), color = HarvestGold)
                        }
                        if (!snapshot.isGuestMode) {
                            OutlinedButton(
                                onClick = onSignOut,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralCrimson),
                                modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                            ) {
                                Text(stringResource(R.string.settings_sign_out))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TitleSettingsModal(
    settings: GameSettings,
    hasLocalSave: Boolean,
    onDismiss: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onDeleteLocalSave: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    LandscapeModalShell(
        title = stringResource(R.string.settings_title),
        subtitle = if (hasLocalSave) "Local Device Save Active • Graphics, FPS & Audio" else "Graphics, FPS & Audio",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SettingsControlsColumn(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                )
            }
            if (hasLocalSave) {
                item {
                    Surface(
                        color = WarmWoodCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, CoralCrimson.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Device Guest World File", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text(
                                    "Your Guest homestead auto-saves automatically to this device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ParchmentMuted,
                                )
                            }
                            OutlinedButton(
                                onClick = { confirmReset = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralCrimson),
                                modifier = Modifier.height(48.dp).testTag("reset_local_save_button"),
                            ) {
                                Text("Reset Save")
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset Guest World?", color = CoralCrimson) },
            text = {
                Text(
                    "This will delete your local device save file so your next Guest session starts fresh on Year 1 Spring Day 1.",
                    color = ParchmentMuted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        onDeleteLocalSave()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson),
                    modifier = Modifier.height(48.dp).testTag("confirm_reset_local_save_button"),
                ) {
                    Text("Delete Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmReset = false }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel")
                }
            },
            containerColor = WarmWoodSurface,
        )
    }
}

@Composable
internal fun SleepPromptDialog(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onConfirmSleep: () -> Unit,
) {
    val beforeMidnight = snapshot.time.minuteOfDay < 1440f
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_title), color = ParchmentLight) },
        text = {
            Text(
                text = buildString {
                    append(
                        if (snapshot.isGuestMode) "Rest until morning and save your Homestead to this device?\n\n"
                        else "Rest until morning and sync your Homestead to Cloud Firestore?\n\n"
                    )
                    val deepLabel = if (snapshot.houseNurseryUnlocked) "Nursery Rest (+25% efficiency)" else "Deep Sleep (+15% work efficiency)"
                    append(
                        if (beforeMidnight) "Before Midnight: Wake at 06:00 AM with 100% HP & Stamina + $deepLabel."
                        else "Past Midnight: Wake at 06:00 AM with 75% Stamina."
                    )
                    if (snapshot.shippingBinGoldPending > 0) {
                        append("\nPending Shipping Bin payout: +${snapshot.shippingBinGoldPending} G (${snapshot.shippingBinItems.sumOf { it.quantity }} items)")
                    }
                },
                color = ParchmentMuted,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmSleep, modifier = Modifier.height(48.dp).testTag("confirm_sleep_button")) {
                Text("Sleep & Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Stay Awake")
            }
        },
        containerColor = WarmWoodSurface,
    )
}

@Composable
internal fun ClinicReportDialog(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
) {
    val rep = snapshot.clinicReport ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(rep.title, color = CoralCrimson) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(rep.summary, color = ParchmentLight)
                if (rep.goldLost > 0) {
                    Text("Gold Deducted: -${rep.goldLost} G", color = HarvestGold)
                }
                Text(rep.recoveredNote, color = ParchmentMuted)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Continue")
            }
        },
        containerColor = WarmWoodSurface,
    )
}
