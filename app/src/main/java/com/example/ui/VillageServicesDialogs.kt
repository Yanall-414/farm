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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemDatabase
import com.example.domain.Step5Catalog
import com.example.domain.ZoneId
import com.example.simulation.ShopCoordinator
import com.example.simulation.progression.TownBundleEvaluator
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
internal fun CarpentryModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onUpgradeHouse: (Int) -> Unit,
    onRestoreGreenhouse: () -> Unit,
) {
    val isOpen = snapshot.activeZone != ZoneId.WILLOW_TOWN || ShopCoordinator.isMayaOrLyndaOpen(snapshot.time)
    val woodCount = snapshot.slots.filter { it.itemId == "wood" }.sumOf { it.quantity }
    val hardwoodCount = snapshot.slots.filter { it.itemId == "hardwood" }.sumOf { it.quantity }
    val brickCount = snapshot.slots.filter { it.itemId == "stone_brick" }.sumOf { it.quantity }

    LandscapeModalShell(
        title = stringResource(R.string.carpentry_title),
        subtitle = "Gold: ${snapshot.gold} G • House Tier ${snapshot.houseTier}/3 • Hours: 09:00 AM – 05:00 PM",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isOpen) {
                item {
                    Surface(
                        color = CoralCrimson.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, CoralCrimson, RoundedCornerShape(10.dp)),
                    ) {
                        Text(
                            "Maya's Workshop is currently closed (Hours: 09:00 AM – 05:00 PM).",
                            color = CoralCrimson,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
            items(Step5Catalog.houseUpgrades, key = { it.tier }) { spec ->
                val alreadyBuilt = snapshot.houseTier >= spec.tier
                val isNext = snapshot.houseTier + 1 == spec.tier
                val hasMats = snapshot.gold >= spec.goldCost &&
                    woodCount >= spec.woodQty &&
                    hardwoodCount >= spec.hardwoodQty &&
                    brickCount >= spec.stoneBrickQty
                val canBuild = isOpen && isNext && hasMats

                Surface(
                    color = if (alreadyBuilt) WarmWoodSurface else WarmWoodCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.2.dp, if (alreadyBuilt) EmeraldBright else OutlineEarth, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Tier ${spec.tier}: ${spec.name}", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                            Text(spec.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentLight)
                            Text(
                                text = "${spec.goldCost} G • Wood $woodCount/${spec.woodQty} • Brick $brickCount/${spec.stoneBrickQty}" +
                                    if (spec.hardwoodQty > 0) " • Hardwood $hardwoodCount/${spec.hardwoodQty}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasMats) EmeraldBright else ParchmentMuted,
                            )
                        }
                        Button(
                            onClick = { onUpgradeHouse(spec.tier) },
                            enabled = canBuild,
                            modifier = Modifier.height(48.dp).testTag("house_upgrade_t${spec.tier}"),
                        ) {
                            Text(
                                when {
                                    alreadyBuilt -> "Built ✓"
                                    !isNext -> "Need T${spec.tier - 1}"
                                    else -> "Build"
                                }
                            )
                        }
                    }
                }
            }

            item {
                val bundle = TownBundleEvaluator.evaluate(snapshot)
                val canRestore = isOpen && TownBundleEvaluator.canRestoreGreenhouse(snapshot)
                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.2.dp, if (snapshot.greenhouseRestored) EmeraldBright else CrystalCyan, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Restore Homestead Greenhouse", style = MaterialTheme.typography.titleMedium, color = CrystalCyan)
                            Text("Walk-in year-round farm enclosure! Immune to Winter frost, crows, and lightning.", style = MaterialTheme.typography.bodyMedium, color = ParchmentLight)
                            Text("Year 2+ (${Step5Catalog.GREENHOUSE_RESTORE_GOLD} G) OR Complete Town Bundle (Free)", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                            Text(
                                bundle.summaryText(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bundle.isComplete) EmeraldBright else ParchmentMuted,
                            )
                        }
                        Button(
                            onClick = onRestoreGreenhouse,
                            enabled = canRestore,
                            modifier = Modifier.height(48.dp).testTag("restore_greenhouse_button"),
                        ) {
                            Text(
                                when {
                                    snapshot.greenhouseRestored -> "Restored ✓"
                                    bundle.isComplete -> "Bundle Free"
                                    snapshot.time.year < 2 -> "Year 2+"
                                    else -> "${Step5Catalog.GREENHOUSE_RESTORE_GOLD} G"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TailorModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onAcquireGarment: (String, Boolean) -> Unit,
) {
    val isOpen = snapshot.activeZone != ZoneId.WILLOW_TOWN || ShopCoordinator.isMayaOrLyndaOpen(snapshot.time)
    LandscapeModalShell(
        title = stringResource(R.string.tailor_title),
        subtitle = "Gold: ${snapshot.gold} G • Seasonal Thermal Garments • Hours: 09:00 AM – 05:00 PM",
        onDismiss = onDismiss,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isOpen) {
                item {
                    Surface(
                        color = CoralCrimson.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, CoralCrimson, RoundedCornerShape(10.dp)),
                    ) {
                        Text(
                            "Lynda's Tailor Boutique is closed (Hours: 09:00 AM – 05:00 PM).",
                            color = CoralCrimson,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
            items(Step5Catalog.tailorSpecs, key = { it.itemId }) { spec ->
                val def = ItemDatabase.get(spec.itemId) ?: return@items
                val owned = spec.itemId in snapshot.ownedTailorGearIds
                val hasMats = spec.ingredients.all { (id, qty) -> snapshot.slots.filter { it.itemId == id }.sumOf { it.quantity } >= qty }
                val matText = spec.ingredients.entries.joinToString(" + ") { (id, qty) ->
                    val have = snapshot.slots.filter { it.itemId == id }.sumOf { it.quantity }
                    "${ItemDatabase.get(id)?.name ?: id} $have/$qty"
                }

                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.2.dp, if (owned) EmeraldBright else OutlineEarth, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ItemIconCanvas(def = def, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(def.name, style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                            Text(spec.tempSummary, style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
                            Text("Cloth Craft: $matText", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                        }
                        if (owned) {
                            Text("Owned ✓", style = MaterialTheme.typography.titleSmall, color = EmeraldBright)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onAcquireGarment(spec.itemId, true) },
                                    enabled = isOpen && hasMats,
                                    modifier = Modifier.height(48.dp).testTag("tailor_craft_${spec.itemId}"),
                                ) {
                                    Text("Stitch", color = ParchmentLight)
                                }
                                Button(
                                    onClick = { onAcquireGarment(spec.itemId, false) },
                                    enabled = isOpen && snapshot.gold >= spec.goldPrice,
                                    colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = WarmWood),
                                    modifier = Modifier.height(48.dp).testTag("tailor_buy_${spec.itemId}"),
                                ) {
                                    Text("${spec.goldPrice} G")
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
internal fun ShippingSummaryDialog(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
) {
    val summary = snapshot.lastShippingSummary
    LandscapeModalShell(
        title = stringResource(R.string.shipping_title),
        subtitle = if (summary != null) "Morning Payout • ${summary.season.displayName} Day ${summary.dayNumber}, Year ${summary.year}" else null,
        onDismiss = onDismiss,
    ) {
        if (summary == null || summary.items.isEmpty()) {
            Text("No items shipped overnight.", color = ParchmentMuted)
            return@LandscapeModalShell
        }
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(summary.items) { line ->
                    val badge = if (line.quality.badgeShort.isNotEmpty()) " ${line.quality.badgeShort}" else ""
                    Surface(
                        color = WarmWoodSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(10.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                ItemDatabase.get(line.itemId)?.let { def ->
                                    ItemIconCanvas(def = def, modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("${line.name}$badge x${line.quantity}", color = ParchmentLight)
                            }
                            Text("+${line.subtotalGold} G", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total Credited: +${summary.totalGold} G", style = MaterialTheme.typography.headlineSmall, color = EmeraldBright)
                Button(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                    Text("Collect & Start Day")
                }
            }
        }
    }
}
