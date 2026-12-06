package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AnimalSpecies
import com.example.domain.BuildingKind
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemDatabase
import com.example.simulation.LivestockManager
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWood
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface

@Composable
internal fun LivestockAndBuildModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onBuildOrUpgrade: (BuildingKind) -> Unit,
    onBuyAnimal: (AnimalSpecies) -> Unit,
    onDepositHay: () -> Unit,
    onFeedAll: () -> Unit,
    onInteractAnimal: (String) -> Unit,
    onBuyItem: (String) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val coopCap = snapshot.coopTier * 4
    val barnCap = snapshot.barnTier * 4
    val coopUsed = snapshot.animals.count { it.species.building == BuildingKind.COOP }
    val barnUsed = snapshot.animals.count { it.species.building == BuildingKind.BARN }

    LandscapeModalShell(
        title = stringResource(R.string.ranch_title),
        subtitle = "${snapshot.gold} G • Coop T${snapshot.coopTier} ($coopUsed/$coopCap) • Barn T${snapshot.barnTier} ($barnUsed/$barnCap) • Silo ${snapshot.siloHay}/${LivestockManager.MAX_SILO_HAY} Hay",
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab, containerColor = WarmWoodSurface, contentColor = HarvestGold) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Buildings & Animals") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Ranch & Tackle Shop") })
            }
            Spacer(Modifier.height(8.dp))

            if (tab == 0) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            BuildingCard(
                                title = "Coop (T${snapshot.coopTier}/3)",
                                nextTier = snapshot.coopTier + 1,
                                kind = BuildingKind.COOP,
                                snapshot = snapshot,
                                onBuild = { onBuildOrUpgrade(BuildingKind.COOP) },
                                modifier = Modifier.weight(1f),
                            )
                            BuildingCard(
                                title = "Barn (T${snapshot.barnTier}/3)",
                                nextTier = snapshot.barnTier + 1,
                                kind = BuildingKind.BARN,
                                snapshot = snapshot,
                                onBuild = { onBuildOrUpgrade(BuildingKind.BARN) },
                                modifier = Modifier.weight(1f),
                            )
                            BuildingCard(
                                title = if (snapshot.siloBuilt) "Hay Silo (${snapshot.siloHay}/240)" else "Hay Silo",
                                nextTier = if (snapshot.siloBuilt) 2 else 1,
                                kind = BuildingKind.SILO,
                                snapshot = snapshot,
                                onBuild = { onBuildOrUpgrade(BuildingKind.SILO) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onDepositHay,
                                enabled = snapshot.siloBuilt && snapshot.siloHay < LivestockManager.MAX_SILO_HAY,
                                modifier = Modifier.height(48.dp).testTag("ranch_deposit_hay"),
                            ) { Text("Store Bag Hay in Silo") }
                            Button(
                                onClick = onFeedAll,
                                enabled = snapshot.animals.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = WarmWood),
                                modifier = Modifier.height(48.dp).testTag("ranch_feed_all"),
                            ) { Text("Feed All Animals") }
                        }
                    }

                    item { Text("Adopt Livestock", style = MaterialTheme.typography.titleMedium, color = HarvestGold) }
                    items(AnimalSpecies.entries, key = { it.name }) { sp ->
                        val cap = if (sp.building == BuildingKind.COOP) coopCap else barnCap
                        val used = if (sp.building == BuildingKind.COOP) coopUsed else barnUsed
                        val canBuy = snapshot.gold >= sp.buyPrice && used < cap
                        Surface(
                            color = WarmWoodCard, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(Modifier.size(16.dp).clip(CircleShape).background(Color(sp.accentHex)))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text("${sp.displayName} (${sp.building.displayName})", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                        Text(
                                            "Matures ${sp.matureDays}d • Produces every ${sp.produceIntervalDays}d (${ItemDatabase.get(sp.produceId)?.name ?: sp.produceId})",
                                            style = MaterialTheme.typography.labelSmall, color = ParchmentMuted,
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onBuyAnimal(sp) },
                                    enabled = canBuy,
                                    modifier = Modifier.height(48.dp).testTag("buy_animal_${sp.name.lowercase()}"),
                                ) {
                                    Text(if (used >= cap) "Need ${sp.building.displayName}" else "${sp.buyPrice} G")
                                }
                            }
                        }
                    }

                    if (snapshot.animals.isNotEmpty()) {
                        item { Text("Your Animals (${snapshot.animals.size})", style = MaterialTheme.typography.titleMedium, color = HarvestGold) }
                        items(snapshot.animals, key = { it.id }) { a ->
                            Surface(
                                color = WarmWoodCard, shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, if (a.productReady) EmeraldBright else OutlineEarth, RoundedCornerShape(12.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${a.name} • ♥ ${a.hearts}/5", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                        Text(
                                            "${if (a.isMature) "Mature" else "Young (${a.ageDays}/${a.species.matureDays}d)"} • ${if (a.fedToday) "Fed" else "Hungry"} • ${if (a.productReady) "Produce Ready!" else "Growing"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (a.productReady) EmeraldBright else ParchmentMuted,
                                        )
                                    }
                                    Button(onClick = { onInteractAnimal(a.id) }, modifier = Modifier.height(48.dp)) {
                                        Text(if (a.productReady) "Collect" else "Pet")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ItemDatabase.ranchShopItems(), key = { it.id }) { def ->
                        Surface(
                            color = WarmWoodCard, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(def.name, style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                    Text(def.description, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                                }
                                Button(
                                    onClick = { onBuyItem(def.id) },
                                    enabled = snapshot.gold >= def.basePrice,
                                    modifier = Modifier.height(48.dp).testTag("ranch_buy_${def.id}"),
                                ) { Text("${def.basePrice} G") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildingCard(
    title: String,
    nextTier: Int,
    kind: BuildingKind,
    snapshot: GameStateSnapshot,
    onBuild: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = when (kind) {
        BuildingKind.COOP -> when (nextTier) {
            1 -> Triple(4000, 300, 100)
            2 -> Triple(10000, 400, 150)
            3 -> Triple(20000, 500, 200)
            else -> null
        }
        BuildingKind.BARN -> when (nextTier) {
            1 -> Triple(6000, 350, 150)
            2 -> Triple(12000, 450, 200)
            3 -> Triple(25000, 550, 300)
            else -> null
        }
        BuildingKind.SILO -> if (nextTier == 1) Triple(250, 60, 40) else null
    }
    val wood = snapshot.slots.filter { it.itemId == "wood" }.sumOf { it.quantity }
    val stone = snapshot.slots.filter { it.itemId == "stone" }.sumOf { it.quantity }
    val can = spec != null && snapshot.gold >= spec.first && wood >= spec.second && stone >= spec.third

    Surface(
        color = WarmWoodCard, shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = HarvestGold)
            if (spec != null) {
                Text("${spec.first} G • Wood ${wood}/${spec.second} • Stone ${stone}/${spec.third}", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                Button(
                    onClick = onBuild,
                    enabled = can,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("build_${kind.name.lowercase()}"),
                ) { Text(if (kind == BuildingKind.SILO) "Build Silo" else "Build T$nextTier") }
            } else {
                Text("Fully Built", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
            }
        }
    }
}
