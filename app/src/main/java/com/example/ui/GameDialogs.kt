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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.AnimalSpecies
import com.example.domain.BuildingKind
import com.example.domain.CraftingRecipe
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.NodeKind
import com.example.domain.ToolType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWood
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface

@Composable
fun GameDialogs(
    snapshot: GameStateSnapshot,
    settings: GameSettings,
    onDismiss: () -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    onUseSlot: (Int) -> Unit,
    onDropSlot: (Int) -> Unit,
    onCraft: (CraftingRecipe) -> Unit,
    onBuyItem: (String) -> Unit,
    onSellSlot: (Int) -> Unit,
    onUpgradePack: () -> Unit,
    onRecoverLost: (LostItemEntry) -> Unit,
    onConfirmSleep: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSyncCloud: () -> Unit,
    onSignOut: () -> Unit,
    onTravelZone: (ZoneId) -> Unit,
    onEnterCavernFloor: (Int) -> Unit,
    onStartToolUpgrade: (ToolType) -> Unit,
    onStartSmelt: (String) -> Unit,
    onCollectSmelt: (String) -> Unit,
    onTickFishing: (Float) -> Unit,
    onSetFishingReeling: (Boolean) -> Unit,
    onBuildOrUpgradeRanch: (BuildingKind) -> Unit,
    onBuyAnimal: (AnimalSpecies) -> Unit,
    onDepositHay: () -> Unit,
    onFeedAllAnimals: () -> Unit,
    onInteractAnimal: (String) -> Unit,
    onStartMachine: (String, String) -> Unit,
    onCollectMachine: (String) -> Unit,
) {
    when (snapshot.activeModal) {
        HudModal.NONE -> Unit
        HudModal.BAG -> BagModal(snapshot, onDismiss, onSwapSlots, onUseSlot, onDropSlot)
        HudModal.CRAFT -> CraftModal(snapshot, onDismiss, onCraft)
        HudModal.MARKET -> MarketModal(snapshot, onDismiss, onBuyItem, onSellSlot, onUpgradePack, onRecoverLost)
        HudModal.SETTINGS -> SettingsModal(snapshot, settings, onDismiss, onUpdateSettings, onSyncCloud, onSignOut)
        HudModal.SLEEP_PROMPT -> SleepPromptDialog(snapshot, onDismiss, onConfirmSleep)
        HudModal.CLINIC_REPORT -> ClinicReportDialog(snapshot, onDismiss)
        HudModal.WORLD_MAP -> WorldMapModal(snapshot, onDismiss, onTravelZone)
        HudModal.SMITHY -> SmithyModal(snapshot, onDismiss, onStartToolUpgrade, onBuyItem)
        HudModal.CAVERN_ELEVATOR -> CavernElevatorModal(snapshot, onDismiss, onEnterCavernFloor)
        HudModal.SMELTER -> SmelterModal(snapshot, onDismiss, onStartSmelt, onCollectSmelt)
        HudModal.FISHING -> FishingMiniGameModal(snapshot, onDismiss, onTickFishing, onSetFishingReeling)
        HudModal.LIVESTOCK -> LivestockAndBuildModal(
            snapshot, onDismiss, onBuildOrUpgradeRanch, onBuyAnimal, onDepositHay, onFeedAllAnimals, onInteractAnimal, onBuyItem
        )
        HudModal.ARTISAN_MACHINE -> ArtisanMachineModal(snapshot, onDismiss, onStartMachine, onCollectMachine)
    }
}

@Composable
internal fun LandscapeModalShell(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = WarmWood,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.86f)
                .border(1.5.dp, OutlineEarth, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(title, style = MaterialTheme.typography.headlineSmall, color = ParchmentLight)
                        if (subtitle != null) {
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp).testTag("modal_close_button"),
                    ) {
                        Text(stringResource(R.string.close), color = ParchmentLight)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun BagModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    onUseSlot: (Int) -> Unit,
    onDropSlot: (Int) -> Unit,
) {
    var selectedIdx by remember { mutableIntStateOf(snapshot.activeHotbarIndex) }
    val selectedSlot = snapshot.slots.getOrNull(selectedIdx)
    val selectedDef = selectedSlot?.itemId?.let { ItemDatabase.get(it) }

    val tierSummary = listOf(ToolType.HOE, ToolType.AXE, ToolType.PICKAXE).joinToString("/") {
        (snapshot.toolTiers[it]?.displayName ?: "Primitive").take(4)
    }
    LandscapeModalShell(
        title = stringResource(R.string.bag_title),
        subtitle = "Slots: ${snapshot.slots.size} • %.1f/%.0fkg • Tools: $tierSummary • Armor T${snapshot.armorTier}".format(snapshot.totalWeightKg, snapshot.maxWeightKg),
        onDismiss = onDismiss,
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.weight(1.4f).fillMaxHeight(),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(snapshot.slots, key = { it.slotIndex }) { slot ->
                    val def = slot.itemId?.let { ItemDatabase.get(it) }
                    val isSel = selectedIdx == slot.slotIndex
                    Surface(
                        color = if (isSel) HarvestGold.copy(alpha = 0.25f) else WarmWoodSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(58.dp)
                            .border(if (isSel) 2.dp else 1.dp, if (isSel) HarvestGold else OutlineEarth, RoundedCornerShape(10.dp))
                            .clickable {
                                if (!isSel && snapshot.slots.getOrNull(selectedIdx)?.itemId != null && def == null) {
                                    onSwapSlots(selectedIdx, slot.slotIndex)
                                }
                                selectedIdx = slot.slotIndex
                            },
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            if (def != null) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(def.accentHex)),
                                )
                                Text(
                                    text = def.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = ParchmentLight,
                                    maxLines = 2,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                                if (slot.quality.badgeShort.isNotEmpty()) {
                                    Text(
                                        text = slot.quality.badgeShort,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = HarvestGold,
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    )
                                }
                                Text(
                                    text = "x${slot.quantity}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = HarvestGold,
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                )
                            } else {
                                Text(
                                    text = if (slot.slotIndex < 10) "H${slot.slotIndex + 1}" else "#${slot.slotIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = ParchmentMuted.copy(alpha = 0.35f),
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = WarmWoodCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(0.9f).fillMaxHeight().border(1.dp, OutlineEarth, RoundedCornerShape(14.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    if (selectedDef != null && selectedSlot != null) {
                        Column {
                            val qualityTag = if (selectedSlot.quality.badgeShort.isNotEmpty()) " (${selectedSlot.quality.displayName} ${selectedSlot.quality.badgeShort})" else ""
                            Text("${selectedDef.name}$qualityTag", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                            Spacer(Modifier.height(4.dp))
                            Text(selectedDef.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentLight)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Weight: %.2f kg each (%.2f kg stack)".format(selectedDef.weightKg, selectedDef.weightKg * selectedSlot.quantity),
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentMuted,
                            )
                            if (selectedDef.basePrice > 0) {
                                val unitVal = if (selectedDef.category == ItemCategory.CROP) {
                                    (selectedDef.basePrice * selectedSlot.quality.priceMultiplier).toInt()
                                } else selectedDef.basePrice
                                Text("Sell Value: $unitVal G each", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                            }
                            if (selectedSlot.maxCharges > 0) {
                                Text(
                                    text = "Charges: ${selectedSlot.fillCharges}/${selectedSlot.maxCharges}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrystalCyan,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedDef.vitalEffects != null || selectedDef.armorTierGranted > 0) {
                                Button(
                                    onClick = { onUseSlot(selectedIdx) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bag_use_button"),
                                ) {
                                    Text(if (selectedDef.armorTierGranted > 0) "Equip Armor" else "Use / Consume")
                                }
                            }
                            if (selectedIdx >= 10) {
                                OutlinedButton(
                                    onClick = {
                                        onSwapSlots(selectedIdx, snapshot.activeHotbarIndex)
                                        selectedIdx = snapshot.activeHotbarIndex
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text("Swap to Hotbar #${snapshot.activeHotbarIndex + 1}", color = ParchmentLight)
                                }
                            }
                            if (selectedDef.category != ItemCategory.TOOL) {
                                OutlinedButton(
                                    onClick = { onDropSlot(selectedIdx) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text("Drop 1", color = CoralCrimson)
                                }
                            }
                        }
                    } else {
                        Text("Select an item slot to inspect, equip to hotbar, or consume.", color = ParchmentMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun CraftModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onCraft: (CraftingRecipe) -> Unit,
) {
    val nearCampfire = snapshot.nodesForActiveZone().any {
        it.isActive && it.kind == NodeKind.CAMPFIRE && HomesteadWorld.distance(snapshot.playerX, snapshot.playerZ, it.x, it.z) <= 5.5f
    }

    LandscapeModalShell(
        title = stringResource(R.string.craft_title),
        subtitle = if (nearCampfire) "Campfire Nearby — Cooking Unlocked" else "Stand near a Campfire for Campfire Cooking",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ItemDatabase.recipes, key = { it.id }) { recipe ->
                val outDef = ItemDatabase.get(recipe.outputItemId)
                val hasIngredients = recipe.ingredients.all { (id, qty) ->
                    snapshot.slots.filter { it.itemId == id }.sumOf { it.quantity } >= qty
                }
                val campfireOk = !recipe.requiresCampfire || nearCampfire
                val canCraft = hasIngredients && campfireOk

                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${outDef?.name ?: recipe.outputItemId} x${recipe.outputQty}", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                            Text(recipe.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentMuted)
                            Spacer(Modifier.height(4.dp))
                            val reqText = recipe.ingredients.entries.joinToString(" • ") { (id, qty) ->
                                val have = snapshot.slots.filter { it.itemId == id }.sumOf { it.quantity }
                                "${ItemDatabase.get(id)?.name ?: id}: $have/$qty"
                            }
                            Text(reqText, style = MaterialTheme.typography.labelSmall, color = if (hasIngredients) EmeraldBright else CoralCrimson)
                        }
                        Button(
                            onClick = { onCraft(recipe) },
                            enabled = canCraft,
                            modifier = Modifier.height(48.dp).testTag("craft_${recipe.id}"),
                        ) {
                            Text(if (!campfireOk) "Need Fire" else "Craft")
                        }
                    }
                }
            }
        }
    }
}
