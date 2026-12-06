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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.R
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.GraphicsQuality
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.Season
import com.example.domain.TargetFpsMode
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface

@Composable
internal fun MarketModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onBuyItem: (String) -> Unit,
    onSellSlot: (Int) -> Unit,
    onUpgradePack: () -> Unit,
    onRecoverLost: (LostItemEntry) -> Unit,
) {
    var seasonFilter by remember(snapshot.time.season) {
        mutableStateOf<Season?>(snapshot.time.season)
    }

    LandscapeModalShell(
        title = stringResource(R.string.market_title),
        subtitle = "Gold: ${snapshot.gold} G • ${snapshot.time.season.displayName} • Pack Tier ${snapshot.backpackTier + 1}/3",
        onDismiss = onDismiss,
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(modifier = Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        listOf(
                            com.example.domain.Season.SPRING,
                            com.example.domain.Season.SUMMER,
                            com.example.domain.Season.AUTUMN,
                        ).forEach { s ->
                            FilterChip(
                                selected = seasonFilter == s,
                                onClick = { seasonFilter = s },
                                label = { Text(s.displayName) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
                items(ItemDatabase.marketItems(seasonFilter), key = { it.id }) { item ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentMuted)
                            }
                            Button(
                                onClick = { onBuyItem(item.id) },
                                enabled = snapshot.gold >= item.basePrice,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Buy ${item.basePrice}G")
                            }
                        }
                    }
                }
            }

            LazyColumn(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (snapshot.lostAndFound.isNotEmpty()) {
                    item {
                        Text("Hunter's Lost & Found", style = MaterialTheme.typography.titleMedium, color = CoralCrimson)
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
                        Text("Harvest crops or gather timber/stone to sell.", color = ParchmentMuted)
                    }
                } else {
                    items(sellable, key = { it.first.slotIndex }) { (slot, def) ->
                        val unitSell = if (def.category == ItemCategory.CROP) {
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
                                Text("${def.name}$badge (x${slot.quantity})", color = ParchmentLight, modifier = Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = { onSellSlot(slot.slotIndex) },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Sell +${unitSell}G", color = HarvestGold)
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
    onDismiss: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSyncCloud: () -> Unit,
    onSignOut: () -> Unit,
) {
    LandscapeModalShell(
        title = stringResource(R.string.settings_title),
        subtitle = "Render FPS: ${snapshot.currentFps} • Cloud: ${snapshot.lastCloudSyncLabel}",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(R.string.settings_graphics), style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        FilterChip(
                            selected = settings.graphicsQuality == q,
                            onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                            label = { Text(q.displayName) },
                            modifier = Modifier.height(48.dp).testTag("quality_${q.name.lowercase()}"),
                        )
                    }
                }
            }
            item {
                Text(stringResource(R.string.settings_fps), style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TargetFpsMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.targetFpsMode == mode,
                            onClick = { onUpdateSettings { it.copy(targetFpsMode = mode) } },
                            label = { Text(mode.displayName) },
                            modifier = Modifier.height(48.dp).testTag("fps_${mode.name.lowercase()}"),
                        )
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${stringResource(R.string.settings_audio_master)}: ${(settings.masterVolume * 100).toInt()}%", color = ParchmentLight)
                        Slider(value = settings.masterVolume, onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } })
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${stringResource(R.string.settings_audio_sfx)}: ${(settings.sfxVolume * 100).toInt()}%", color = ParchmentLight)
                        Slider(value = settings.sfxVolume, onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } })
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${stringResource(R.string.settings_audio_music)}: ${(settings.musicVolume * 100).toInt()}%", color = ParchmentLight)
                        Slider(value = settings.musicVolume, onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } })
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.settings_haptics), color = ParchmentLight)
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = settings.hapticsEnabled, onCheckedChange = { on -> onUpdateSettings { it.copy(hapticsEnabled = on) } })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onSyncCloud, modifier = Modifier.height(48.dp).testTag("sync_cloud_button")) {
                            Text(if (snapshot.isSyncingCloud) "Syncing…" else stringResource(R.string.settings_save_now))
                        }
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
                    append("Rest until morning and sync your Homestead to Cloud Firestore?\n\n")
                    append(if (beforeMidnight) "Before Midnight: Wake at 06:00 AM with 100% HP & Stamina + Deep Sleep (+15% work efficiency)."
                    else "Past Midnight: Wake at 06:00 AM with 75% Stamina.")
                    if (snapshot.shippingBinGoldPending > 0) {
                        append("\nPending Shipping Bin payout: +${snapshot.shippingBinGoldPending} G")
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
