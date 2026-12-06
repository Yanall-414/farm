package com.example.ui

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.AnimalSpecies
import com.example.domain.BuildingKind
import com.example.domain.CraftCategory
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
import kotlinx.coroutines.flow.StateFlow

@Composable
fun GameDialogs(
    snapshot: GameStateSnapshot,
    settings: GameSettings,
    fpsFlow: StateFlow<Int>,
    onDismiss: () -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    onSplitSlot: (Int) -> Unit,
    onUseSlot: (Int) -> Unit,
    onDropSlot: (Int) -> Unit,
    onAgeInCellar: (Int) -> Unit,
    onCraft: (CraftingRecipe) -> Unit,
    onBuyItem: (String, Int) -> Unit,
    onSellSlot: (Int, Int) -> Unit,
    onUpgradePack: () -> Unit,
    onRecoverLost: (LostItemEntry) -> Unit,
    onConfirmSleep: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSyncCloud: () -> Unit,
    onExitToTitle: () -> Unit,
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
    onTalkNpc: (String) -> Unit,
    onGiftNpc: (String, Int) -> Unit,
    onReadMail: (String) -> Unit,
    onClaimMail: (String) -> Unit,
    onTransferBagToChest: (Int, Int) -> Unit,
    onTransferChestToBag: (Int, Int) -> Unit,
    onRenameChest: (String) -> Unit,
    onUpgradeHouse: (Int) -> Unit,
    onRestoreGreenhouse: () -> Unit,
    onAcquireTailorGear: (String, Boolean) -> Unit,
    onCrackGeode: (Int) -> Unit,
    onStartEggHunt: () -> Unit,
    onSubmitLuauSoup: (Int) -> Unit,
    onAddFairEntry: (Int) -> Unit,
    onReturnFairEntries: () -> Unit,
    onJudgeFair: () -> Unit,
    onSendWinterStarGift: (Int) -> Unit,
    onRedeemFestivalPrize: (String, Int, Int) -> Unit,
) {
    when (snapshot.activeModal) {
        HudModal.NONE -> Unit
        HudModal.BAG -> BagModal(snapshot, onDismiss, onSwapSlots, onSplitSlot, onUseSlot, onDropSlot, onAgeInCellar)
        HudModal.CRAFT -> CraftModal(snapshot, onDismiss, onCraft)
        HudModal.MARKET -> MarketModal(snapshot, onDismiss, onBuyItem, onSellSlot, onUpgradePack, onRecoverLost)
        HudModal.SETTINGS -> SettingsModal(snapshot, settings, fpsFlow, onDismiss, onUpdateSettings, onSyncCloud, onExitToTitle, onSignOut)
        HudModal.SLEEP_PROMPT -> SleepPromptDialog(snapshot, onDismiss, onConfirmSleep)
        HudModal.CLINIC_REPORT -> ClinicReportDialog(snapshot, onDismiss)
        HudModal.WORLD_MAP -> WorldMapModal(snapshot, onDismiss, onTravelZone)
        HudModal.SMITHY -> SmithyModal(snapshot, onDismiss, onStartToolUpgrade, { id -> onBuyItem(id, 1) }, onCrackGeode)
        HudModal.CAVERN_ELEVATOR -> CavernElevatorModal(snapshot, onDismiss, onEnterCavernFloor)
        HudModal.SMELTER -> SmelterModal(snapshot, onDismiss, onStartSmelt, onCollectSmelt)
        HudModal.FISHING -> FishingMiniGameModal(snapshot, onDismiss, onTickFishing, onSetFishingReeling)
        HudModal.LIVESTOCK -> LivestockAndBuildModal(
            snapshot, onDismiss, onBuildOrUpgradeRanch, onBuyAnimal, onDepositHay, onFeedAllAnimals, onInteractAnimal
        ) { id -> onBuyItem(id, 1) }
        HudModal.ARTISAN_MACHINE -> ArtisanMachineModal(snapshot, onDismiss, onStartMachine, onCollectMachine)
        HudModal.NPC_DIALOGUE -> NpcDialogueModal(snapshot, onDismiss, onTalkNpc, onGiftNpc)
        HudModal.SOCIAL_DIRECTORY -> SocialDirectoryModal(snapshot, onDismiss)
        HudModal.MAILBOX -> MailboxModal(snapshot, onDismiss, onReadMail, onClaimMail)
        HudModal.CARPENTRY -> CarpentryModal(snapshot, onDismiss, onUpgradeHouse, onRestoreGreenhouse)
        HudModal.TAILOR -> TailorModal(snapshot, onDismiss, onAcquireTailorGear)
        HudModal.FESTIVAL -> FestivalModal(
            snapshot, onDismiss, onStartEggHunt, onSubmitLuauSoup, onAddFairEntry,
            onReturnFairEntries, onJudgeFair, onSendWinterStarGift, onRedeemFestivalPrize,
        )
        HudModal.CHEST -> ChestModal(snapshot, onDismiss, onTransferBagToChest, onTransferChestToBag, onRenameChest)
        HudModal.SHIPPING_SUMMARY -> ShippingSummaryDialog(snapshot, onDismiss)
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
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.88f)
                .border(1.5.dp, OutlineEarth, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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
    onSplitSlot: (Int) -> Unit,
    onUseSlot: (Int) -> Unit,
    onDropSlot: (Int) -> Unit,
    onAgeInCellar: (Int) -> Unit,
) {
    var selectedIdx by remember { mutableIntStateOf(snapshot.activeHotbarIndex) }
    var swapPending by remember { mutableStateOf(false) }
    val selectedSlot = snapshot.slots.getOrNull(selectedIdx)
    val selectedDef = selectedSlot?.itemId?.let { ItemDatabase.get(it) }
    val ageable = selectedDef?.id in setOf("cheese", "gold_cheese", "artisan_wine", "melon_wine", "starfruit_wine")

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
                            .border(if (isSel) 2.dp else 1.dp, if (isSel) (if (swapPending) CrystalCyan else HarvestGold) else OutlineEarth, RoundedCornerShape(10.dp))
                            .clickable {
                                if (swapPending && !isSel) {
                                    onSwapSlots(selectedIdx, slot.slotIndex)
                                    swapPending = false
                                    selectedIdx = slot.slotIndex
                                } else {
                                    selectedIdx = slot.slotIndex
                                }
                            },
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            if (def != null) {
                                ItemIconCanvas(def = def, modifier = Modifier.size(28.dp).align(Alignment.TopCenter))
                                Text(
                                    text = def.name.take(7),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = ParchmentLight,
                                    maxLines = 1,
                                    modifier = Modifier.align(Alignment.BottomStart),
                                )
                                if (slot.quality.badgeShort.isNotEmpty()) {
                                    Text(slot.quality.badgeShort, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = HarvestGold, modifier = Modifier.align(Alignment.TopEnd))
                                }
                                Text("x${slot.quantity}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = HarvestGold, modifier = Modifier.align(Alignment.BottomEnd))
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
                modifier = Modifier.weight(0.95f).fillMaxHeight().border(1.dp, OutlineEarth, RoundedCornerShape(14.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    if (selectedDef != null && selectedSlot != null) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ItemIconCanvas(def = selectedDef, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.width(8.dp))
                                val qualityTag = if (selectedSlot.quality.badgeShort.isNotEmpty()) " (${selectedSlot.quality.badgeShort})" else ""
                                Text("${selectedDef.name}$qualityTag", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(selectedDef.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentLight)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Weight: %.2f kg each (%.2f kg stack)".format(selectedDef.weightKg, selectedDef.weightKg * selectedSlot.quantity),
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentMuted,
                            )
                            if (selectedDef.basePrice > 0) {
                                val unitVal = if (selectedDef.category == ItemCategory.CROP || selectedDef.category == ItemCategory.FISH) {
                                    (selectedDef.basePrice * selectedSlot.quality.priceMultiplier).toInt()
                                } else selectedDef.basePrice
                                Text("Sell Value: $unitVal G each", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                            }
                            if (selectedSlot.maxCharges > 0) {
                                Text("Charges: ${selectedSlot.fillCharges}/${selectedSlot.maxCharges}", style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (selectedDef.vitalEffects != null || selectedDef.armorTierGranted > 0) {
                                Button(
                                    onClick = { onUseSlot(selectedIdx) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bag_use_button"),
                                ) { Text(if (selectedDef.armorTierGranted > 0) "Equip Armor" else "Use / Consume") }
                            }
                            if (ageable && snapshot.houseCellarUnlocked) {
                                Button(
                                    onClick = { onAgeInCellar(selectedIdx) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bag_age_cellar_button"),
                                ) { Text("Age in Cellar (Iridium 2x)") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { swapPending = !swapPending },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("bag_swap_mode_button"),
                                ) {
                                    Text(if (swapPending) "Pick Slot…" else "Swap", color = if (swapPending) CrystalCyan else ParchmentLight)
                                }
                                if (selectedSlot.quantity >= 2) {
                                    OutlinedButton(
                                        onClick = { onSplitSlot(selectedIdx) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("bag_split_button"),
                                    ) { Text("Split ½", color = HarvestGold) }
                                }
                            }
                            if (selectedDef.category != ItemCategory.TOOL) {
                                OutlinedButton(
                                    onClick = { onDropSlot(selectedIdx) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) { Text("Drop 1", color = CoralCrimson) }
                            }
                        }
                    } else {
                        Text("Select an item slot to inspect, swap, split, or consume.", color = ParchmentMuted)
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
    var category by remember { mutableStateOf(CraftCategory.ALL) }
    val nearCampfire = snapshot.nodesForActiveZone().any {
        it.isActive && it.kind == NodeKind.CAMPFIRE && HomesteadWorld.distance(snapshot.playerX, snapshot.playerZ, it.x, it.z) <= 5.5f
    }
    val hasKitchen = snapshot.houseKitchenUnlocked
    val recipes = remember(category) {
        if (category == CraftCategory.ALL) ItemDatabase.recipes
        else ItemDatabase.recipes.filter { it.category == category }
    }

    LandscapeModalShell(
        title = stringResource(R.string.craft_title),
        subtitle = buildString {
            append(if (hasKitchen) "Kitchen Unlocked" else "Build Kitchen at Maya's (5,000 G)")
            append(" • ")
            append(if (nearCampfire || hasKitchen) "Cooking Active" else "Stand near Campfire to cook")
        },
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CraftCategory.entries, key = { it.name }) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.displayName) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recipes, key = { it.id }) { recipe ->
                    val outDef = ItemDatabase.get(recipe.outputItemId)
                    fun ownedCount(id: String): Int = if (id == ItemDatabase.ANY_FISH_INGREDIENT_KEY) {
                        snapshot.slots.sumOf { s ->
                            val sid = s.itemId ?: return@sumOf 0
                            if (ItemDatabase.get(sid)?.category == ItemCategory.FISH) s.quantity else 0
                        }
                    } else {
                        snapshot.slots.filter { it.itemId == id }.sumOf { it.quantity }
                    }

                    val hasIngredients = recipe.ingredients.all { (id, qty) -> ownedCount(id) >= qty }
                    val kitchenOk = !recipe.requiresKitchen || hasKitchen
                    val campfireOk = !recipe.requiresCampfire || nearCampfire || hasKitchen
                    val canCraft = hasIngredients && kitchenOk && campfireOk

                    Surface(
                        color = WarmWoodCard, shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            if (outDef != null) {
                                ItemIconCanvas(outDef, Modifier.size(34.dp))
                                Spacer(Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${outDef?.name ?: recipe.outputItemId} x${recipe.outputQty}", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text(recipe.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentMuted)
                                val reqText = recipe.ingredients.entries.joinToString(" • ") { (id, qty) ->
                                    val label = if (id == ItemDatabase.ANY_FISH_INGREDIENT_KEY) "Any Fish" else (ItemDatabase.get(id)?.name ?: id)
                                    "$label: ${ownedCount(id)}/$qty"
                                }
                                Text(reqText, style = MaterialTheme.typography.labelSmall, color = if (hasIngredients) EmeraldBright else CoralCrimson)
                            }
                            Button(
                                onClick = { onCraft(recipe) },
                                enabled = canCraft,
                                modifier = Modifier.height(48.dp).testTag("craft_${recipe.id}"),
                            ) {
                                Text(
                                    when {
                                        !kitchenOk -> "Kitchen"
                                        !campfireOk -> "Need Fire"
                                        else -> "Craft"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
