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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CavernBiome
import com.example.domain.ExplorationCatalog
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemDatabase
import com.example.domain.Step5Catalog
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.ZoneId
import com.example.simulation.ShopCoordinator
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
internal fun WorldMapModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onTravelZone: (ZoneId) -> Unit,
) {
    val zones = listOf(
        Triple(ZoneId.HOMESTEAD, "Home valley farm, Greenhouse, river, shipping bin & ranch.", "Temp: Seasonal • Farming"),
        Triple(ZoneId.WILLOW_TOWN, "20 Villagers, Arthur's Store, Garrick's Smithy, Maya's Carpentry, Lynda's Tailor & Festivals.", "Temp: Mild • Town Services"),
        Triple(ZoneId.MISTY_WOODS, "Ancient ruined temple, thick fog, timber, medicinal herbs & wild berries.", "Temp: -2.5°C • Forestry"),
        Triple(ZoneId.NORTHERN_PEAKS, "Alpine snow peaks (+26m), Mountain Lake, Hardwood Maples, Hot Springs (+10 HP/s) & Cavern.", "Temp: -11.5°C • Mining Gate"),
    )

    LandscapeModalShell(
        title = stringResource(R.string.world_map_title),
        subtitle = "Current: ${snapshot.activeZone.displayName}${if (snapshot.activeZone == ZoneId.CAVERN) " Floor ${snapshot.cavernFloor}" else ""}",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(zones, key = { it.first.name }) { (zone, desc, meta) ->
                val isCurrent = snapshot.activeZone == zone
                Surface(
                    color = if (isCurrent) WarmWoodCard else WarmWoodSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.2.dp, if (isCurrent) HarvestGold else OutlineEarth, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(zone.displayName, style = MaterialTheme.typography.titleMedium, color = if (isCurrent) HarvestGold else ParchmentLight)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = ParchmentMuted)
                            Text(meta, style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
                        }
                        Button(
                            onClick = { onTravelZone(zone) },
                            enabled = !isCurrent,
                            modifier = Modifier.height(48.dp).testTag("travel_${zone.name.lowercase()}"),
                        ) {
                            Text(if (isCurrent) "Here" else "Fast Travel")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SmithyModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onStartToolUpgrade: (ToolType) -> Unit,
    onBuyItem: (String) -> Unit,
    onCrackGeode: (Int) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val upgradableTools = listOf(ToolType.HOE, ToolType.WATERING_CAN, ToolType.AXE, ToolType.PICKAXE, ToolType.SCYTHE)
    val isOpen = snapshot.activeZone != ZoneId.WILLOW_TOWN || ShopCoordinator.isGarrickOpen(snapshot.time)

    LandscapeModalShell(
        title = stringResource(R.string.smithy_title),
        subtitle = "Gold: ${snapshot.gold} G • Hours: 09:00 AM – 04:00 PM • Artifacts: ${snapshot.museumArtifacts.size}/${Step5Catalog.artifactIds.size}",
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isOpen) {
                Surface(
                    color = CoralCrimson.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, CoralCrimson, RoundedCornerShape(10.dp)),
                ) {
                    Text("Garrick's Smithy is closed (Open 09:00 AM – 04:00 PM).", color = CoralCrimson, modifier = Modifier.padding(8.dp))
                }
                Spacer(Modifier.height(6.dp))
            }
            TabRow(selectedTabIndex = tab, containerColor = WarmWoodSurface, contentColor = HarvestGold) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Tool Reforging & Gear") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Geodes (25G) & Museum (${snapshot.museumArtifacts.size}/4)") })
            }
            Spacer(Modifier.height(8.dp))

            if (tab == 0) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyColumn(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        snapshot.pendingToolUpgrade?.let { job ->
                            val daysLeft = (job.completeAbsDay - snapshot.time.totalAbsoluteDay).coerceAtLeast(1)
                            item {
                                Surface(
                                    color = WarmWoodCard, shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.2.dp, CrystalCyan, RoundedCornerShape(12.dp)),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Forging: ${job.targetTier.displayName} ${job.toolType.name}", style = MaterialTheme.typography.titleMedium, color = CrystalCyan)
                                        Text("Ready in $daysLeft day(s) after rest.", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                                    }
                                }
                            }
                        }
                        items(upgradableTools, key = { it.name }) { tool ->
                            val cur = snapshot.toolTiers[tool] ?: ToolTier.PRIMITIVE
                            val next = cur.nextTier()
                            val cost = next?.let { ExplorationCatalog.upgradeCosts[it] }
                            val barsOwned = cost?.let { c -> snapshot.slots.filter { it.itemId == c.barItemId }.sumOf { it.quantity } } ?: 0
                            val canUpgrade = isOpen && cost != null && snapshot.pendingToolUpgrade == null && snapshot.gold >= cost.goldCost && barsOwned >= cost.barQty

                            Surface(
                                color = WarmWoodSurface, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(10.dp)),
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val title = tool.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
                                        Text("${cur.displayName} $title", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                        if (next != null && cost != null) {
                                            val barName = ItemDatabase.get(cost.barItemId)?.name ?: cost.barItemId
                                            val capNote = if (tool == ToolType.WATERING_CAN) " (Cap ${next.waterCapacity})" else ""
                                            Text("Next: ${next.displayName}$capNote • ${cost.goldCost}G + $barsOwned/${cost.barQty} $barName", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                                        } else {
                                            Text("Masterwork Iridium Tier Reached!", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
                                        }
                                    }
                                    if (next != null) {
                                        Button(
                                            onClick = { onStartToolUpgrade(tool) },
                                            enabled = canUpgrade,
                                            modifier = Modifier.height(48.dp).testTag("upgrade_tool_${tool.name.lowercase()}"),
                                        ) { Text("Reforge") }
                                    }
                                }
                            }
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Text("Weapons & Armor", style = MaterialTheme.typography.titleMedium, color = HarvestGold) }
                        items(ExplorationCatalog.smithyShopIds, key = { it }) { id ->
                            val def = ItemDatabase.get(id) ?: return@items
                            Surface(
                                color = WarmWoodSurface, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(10.dp)),
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    ItemIconCanvas(def, Modifier.size(30.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(def.name, style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                        Text(def.description, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                                    }
                                    Button(
                                        onClick = { onBuyItem(def.id) },
                                        enabled = isOpen && snapshot.gold >= def.basePrice,
                                        modifier = Modifier.height(48.dp).testTag("smithy_buy_${def.id}"),
                                    ) { Text("${def.basePrice}G") }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val geodeSlots = snapshot.slots.mapNotNull { s ->
                        val def = s.itemId?.takeIf { it in Step5Catalog.geodeIds }?.let { ItemDatabase.get(it) } ?: return@mapNotNull null
                        s to def
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Text("Crack Geodes (${Step5Catalog.GEODE_CRACK_FEE} G each)", style = MaterialTheme.typography.titleMedium, color = HarvestGold) }
                        if (geodeSlots.isEmpty()) {
                            item { Text("Mine Cave Rocks in Deep Cavern floors to find Geodes.", color = ParchmentMuted) }
                        } else {
                            items(geodeSlots, key = { it.first.slotIndex }) { (slot, def) ->
                                Surface(
                                    color = WarmWoodCard, shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, CrystalCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            ItemIconCanvas(def, Modifier.size(32.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("${def.name} (x${slot.quantity})", color = ParchmentLight)
                                        }
                                        Button(
                                            onClick = { onCrackGeode(slot.slotIndex) },
                                            enabled = isOpen && snapshot.gold >= Step5Catalog.GEODE_CRACK_FEE,
                                            modifier = Modifier.height(48.dp).testTag("crack_geode_${slot.slotIndex}"),
                                        ) { Text("Crack ${Step5Catalog.GEODE_CRACK_FEE}G") }
                                    }
                                }
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Text("Willow Valley Museum Archive", style = MaterialTheme.typography.titleMedium, color = HarvestGold) }
                        items(Step5Catalog.artifactIds.toList(), key = { it }) { artId ->
                            val found = artId in snapshot.museumArtifacts
                            val def = ItemDatabase.get(artId)
                            Surface(
                                color = if (found) WarmWoodCard else WarmWoodSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, if (found) EmeraldBright else OutlineEarth, RoundedCornerShape(10.dp)),
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (def != null) {
                                        ItemIconCanvas(def, Modifier.size(28.dp))
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Column {
                                        Text(if (found) (def?.name ?: artId) else "Undiscovered Relic", color = if (found) EmeraldBright else ParchmentMuted)
                                        Text(if (found) (def?.description ?: "") else "Crack Frozen/Magma/Omni Geodes to uncover.", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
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
internal fun CavernElevatorModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onEnterFloor: (Int) -> Unit,
) {
    val checkpoints = listOf(1) + (5..60 step 5).toList()

    LandscapeModalShell(
        title = stringResource(R.string.elevator_title),
        subtitle = "Deepest Elevator Checkpoint: Floor ${snapshot.unlockedElevatorFloor.coerceAtLeast(1)} / 60",
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CavernBiome.entries.forEach { b ->
                    Surface(
                        color = WarmWoodCard, shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).border(1.dp, OutlineEarth, RoundedCornerShape(8.dp)),
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("F${b.floorRange.first}–${b.floorRange.last}", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                            Text(b.displayName, style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                        }
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(checkpoints, key = { it }) { floor ->
                    val unlocked = floor == 1 || floor <= snapshot.unlockedElevatorFloor
                    Button(
                        onClick = { onEnterFloor(floor) },
                        enabled = unlocked,
                        modifier = Modifier.height(48.dp).testTag("elevator_floor_$floor"),
                    ) { Text(if (unlocked) "Floor $floor" else "Locked F$floor") }
                }
            }
        }
    }
}

@Composable
internal fun SmelterModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onStartSmelt: (String) -> Unit,
    onCollectSmelt: (String) -> Unit,
) {
    val nodeId = snapshot.activeSmelterNodeId ?: ""
    val activeJob = snapshot.activeSmelters.firstOrNull { it.nodeId == nodeId }

    LandscapeModalShell(
        title = stringResource(R.string.smelter_title),
        subtitle = "Smelt Ores + Coal into Bars for Garrick's Smithy",
        onDismiss = onDismiss,
    ) {
        if (activeJob != null) {
            val nowMin = snapshot.time.totalGameMinutes
            val progress = ((nowMin - activeJob.startTotalGameMinutes) / activeJob.durationGameMinutes).coerceIn(0f, 1f)
            val ready = activeJob.isReady(nowMin)
            val barName = ItemDatabase.get(activeJob.outputItemId)?.name ?: activeJob.outputItemId
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Smelting: $barName", style = MaterialTheme.typography.titleLarge, color = HarvestGold)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(10.dp))
                Text(if (ready) "Ingot complete and cooled!" else "Smelting (${(progress * 100).toInt()}%)…", color = if (ready) EmeraldBright else ParchmentMuted)
                Button(
                    onClick = { onCollectSmelt(nodeId) },
                    enabled = ready,
                    modifier = Modifier.height(48.dp).testTag("collect_smelt_button"),
                ) { Text(if (ready) "Collect $barName" else "Still Smelting…") }
            }
        } else {
            val coalCount = snapshot.slots.filter { it.itemId == "coal" }.sumOf { it.quantity }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExplorationCatalog.smeltRecipes, key = { it.id }) { recipe ->
                    val oreOwned = snapshot.slots.filter { it.itemId == recipe.oreItemId }.sumOf { it.quantity }
                    val canSmelt = oreOwned >= recipe.oreQty && coalCount >= recipe.coalQty
                    val oreName = ItemDatabase.get(recipe.oreItemId)?.name ?: recipe.oreItemId
                    val barName = ItemDatabase.get(recipe.barItemId)?.name ?: recipe.barItemId
                    Surface(
                        color = WarmWoodSurface, shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(10.dp)),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$barName (${recipe.durationGameHours.toInt()}h)", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text("$oreName: $oreOwned/${recipe.oreQty} • Coal: $coalCount/${recipe.coalQty}", style = MaterialTheme.typography.labelSmall, color = if (canSmelt) EmeraldBright else CoralCrimson)
                            }
                            Button(
                                onClick = { onStartSmelt(recipe.id) },
                                enabled = canSmelt,
                                modifier = Modifier.height(48.dp).testTag("smelt_${recipe.id}"),
                            ) { Text("Smelt") }
                        }
                    }
                }
            }
        }
    }
}
