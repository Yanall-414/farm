package com.example.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.R
import com.example.domain.GameStateSnapshot
import com.example.domain.ZoneId
import com.example.ui.LandscapeModalShell
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.IconCrispWhite
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWoodCard
import com.example.ui.theme.WarmWoodSurface

@Composable
internal fun RealWorldMapModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onTravelZone: (ZoneId) -> Unit,
) {
    var inspectedZone by remember(snapshot.activeZone) { mutableStateOf(snapshot.activeZone) }
    var selectedLandmark by remember(inspectedZone) { mutableStateOf<MapLandmark?>(null) }

    val landmarks = remember(inspectedZone, snapshot) {
        MapLandmarkProvider.landmarksFor(inspectedZone, snapshot)
    }
    val inspectableZones = buildList {
        add(ZoneId.HOMESTEAD)
        add(ZoneId.WILLOW_TOWN)
        add(ZoneId.MISTY_WOODS)
        add(ZoneId.NORTHERN_PEAKS)
        if (snapshot.activeZone == ZoneId.CAVERN) add(ZoneId.CAVERN)
    }

    val fastTravelZones = listOf(
        Triple(ZoneId.HOMESTEAD, "Farm, Market Stall, Greenhouse & Ranch", "Seasonal • Farming"),
        Triple(ZoneId.WILLOW_TOWN, "Arthur's Store, Garrick's Smithy, Maya & Lynda", "Mild • 20 Villagers"),
        Triple(ZoneId.MISTY_WOODS, "Ancient Ruins, Timber, Herbs & River", "-2.5°C • Forestry"),
        Triple(ZoneId.NORTHERN_PEAKS, "Hot Springs, Alpine Lake & Cavern Gate", "-11.5°C • Peaks"),
    )

    LandscapeModalShell(
        title = stringResource(R.string.world_map_title),
        subtitle = buildString {
            append("You: ${snapshot.activeZone.displayName}")
            if (snapshot.activeZone == ZoneId.CAVERN) append(" F-${snapshot.cavernFloor}")
            append(" (${snapshot.playerX.toInt()}m, ${snapshot.playerZ.toInt()}m)")
        },
        onDismiss = onDismiss,
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Real topographical map canvas + legend + tapped landmark card
            Column(modifier = Modifier.weight(1.45f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    inspectableZones.forEach { z ->
                        FilterChip(
                            selected = inspectedZone == z,
                            onClick = { inspectedZone = z },
                            label = { Text(if (z == ZoneId.CAVERN) "Cavern F${snapshot.cavernFloor}" else z.displayName) },
                            modifier = Modifier.height(40.dp).testTag("map_tab_${z.name.lowercase()}"),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    RealWorldMapCanvas(
                        zone = inspectedZone,
                        snapshot = snapshot,
                        landmarks = landmarks,
                        selectedLandmarkId = selectedLandmark?.id,
                        onSelectLandmark = { selectedLandmark = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        text = "N ↑",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = HarvestGold,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                    )
                    Text(
                        text = "W",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = ParchmentMuted,
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp),
                    )
                    Text(
                        text = "E",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = ParchmentMuted,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                    )
                }

                // Tapped landmark readout OR map legend
                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(10.dp)),
                ) {
                    val sel = selectedLandmark
                    if (sel != null) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${sel.title} (${sel.x.toInt()}m, ${sel.z.toInt()}m)", style = MaterialTheme.typography.labelMedium, color = HarvestGold)
                                Text(sel.subtitle, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                            }
                            if (sel.targetZone != null && sel.targetZone != snapshot.activeZone) {
                                Button(
                                    onClick = { onTravelZone(sel.targetZone) },
                                    modifier = Modifier.height(40.dp),
                                ) { Text("Travel") }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LegendDot(IconCrispWhite, "You")
                            LegendDot(HarvestGold, "Shops")
                            LegendDot(AmethystGlow, "Portals")
                            LegendDot(CrystalCyan, "Water")
                            LegendDot(EmeraldBright, "NPCs")
                            Text("Tap any icon on map", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                        }
                    }
                }
            }

            // Right: Fast Travel Zone List (also switches map preview on tap)
            LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(fastTravelZones, key = { it.first.name }) { (zone, desc, meta) ->
                    val isCurrent = snapshot.activeZone == zone
                    val isPreview = inspectedZone == zone
                    Surface(
                        color = if (isPreview) WarmWoodCard else WarmWoodSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.3.dp, if (isCurrent) HarvestGold else if (isPreview) CrystalCyan else OutlineEarth, RoundedCornerShape(12.dp))
                            .clickable { inspectedZone = zone },
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(zone.displayName, style = MaterialTheme.typography.titleMedium, color = if (isCurrent) HarvestGold else ParchmentLight)
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
                            }
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = ParchmentMuted)
                            Spacer(Modifier.height(2.dp))
                            Button(
                                onClick = { onTravelZone(zone) },
                                enabled = !isCurrent,
                                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("travel_${zone.name.lowercase()}"),
                            ) {
                                Text(if (isCurrent) "Current Location" else "Fast Travel")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ParchmentLight)
    }
}
