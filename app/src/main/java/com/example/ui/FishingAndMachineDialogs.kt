package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ItemDatabase
import com.example.domain.MachineKind
import com.example.domain.RanchAndFishCatalog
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
internal fun FishingMiniGameModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onTickFishing: (Float) -> Unit,
    onSetReeling: (Boolean) -> Unit,
) {
    val game = snapshot.fishingGame ?: return

    LaunchedEffect(snapshot.activeModal, game.targetFish.id) {
        var lastNs = 0L
        while (snapshot.activeModal == HudModal.FISHING) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    onTickFishing(dt)
                }
                lastNs = now
            }
        }
    }

    LandscapeModalShell(
        title = "${stringResource(R.string.fishing_title)} — ${game.waterBody.displayName}",
        subtitle = "Target: ${game.targetFish.name} (${game.targetFish.basePrice} G) • Hold Reel to keep fish inside the green bar",
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = WarmWoodSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.width(120.dp).fillMaxHeight().border(1.5.dp, CrystalCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val laneW = size.width * 0.56f
                    drawRoundRect(
                        color = Color(0xFF0E2C3E),
                        topLeft = Offset.Zero,
                        size = Size(laneW, size.height),
                        cornerRadius = CornerRadius(18f, 18f),
                    )
                    val barH = size.height * game.barHeight
                    val barTop = size.height * (1f - game.barPos - game.barHeight)
                    val fishY = size.height * (1f - game.fishPos)
                    val inside = game.fishPos in game.barPos..(game.barPos + game.barHeight)
                    drawRoundRect(
                        color = if (inside) EmeraldBright.copy(alpha = 0.75f) else HarvestGold.copy(alpha = 0.55f),
                        topLeft = Offset(4f, barTop),
                        size = Size(laneW - 8f, barH),
                        cornerRadius = CornerRadius(14f, 14f),
                    )
                    drawCircle(
                        color = Color(game.targetFish.accentHex),
                        radius = 15.dp.toPx(),
                        center = Offset(laneW * 0.5f, fishY),
                    )
                    val meterX = laneW + 14.dp.toPx()
                    val meterW = (size.width - meterX).coerceAtLeast(12f)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(meterX, 0f),
                        size = Size(meterW, size.height),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    val pH = size.height * game.progress
                    drawRoundRect(
                        color = if (game.progress >= 0.7f) EmeraldBright else CrystalCyan,
                        topLeft = Offset(meterX, size.height - pH),
                        size = Size(meterW, pH),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = WarmWoodCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(game.targetFish.name, style = MaterialTheme.typography.titleMedium, color = CrystalCyan)
                        Text(game.targetFish.description, style = MaterialTheme.typography.bodyMedium, color = ParchmentLight)
                        Text(
                            text = "Rod: ${ItemDatabase.get(game.rodItemId)?.name ?: "Rod"} • " +
                                "Bait: ${if (game.hasBait) "Active" else "None"} • " +
                                "Tackle: ${if (game.hasTackle) "Trap Bobber" else "None"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarvestGold,
                        )
                        LinearProgressIndicator(
                            progress = { game.progress },
                            color = EmeraldBright,
                            trackColor = Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                        )
                        Text("Catch Progress: ${(game.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.6f)
                            .height(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (game.isReeling) EmeraldBright else HarvestGold)
                            .border(2.dp, ParchmentLight.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        onSetReeling(true)
                                        tryAwaitRelease()
                                        onSetReeling(false)
                                    }
                                )
                            }
                            .testTag("fishing_reel_button"),
                    ) {
                        Text(
                            text = if (game.isReeling) "REELING!" else "HOLD TO REEL",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmWood,
                        )
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.7f).height(60.dp),
                    ) {
                        Text("Release", color = CoralCrimson)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ArtisanMachineModal(
    snapshot: GameStateSnapshot,
    onDismiss: () -> Unit,
    onStartMachine: (String, String) -> Unit,
    onCollectMachine: (String) -> Unit,
) {
    val nodeId = snapshot.activeMachineNodeId
    val node = nodeId?.let { id -> snapshot.nodesForActiveZone().firstOrNull { it.id == id } }
    val kind = node?.let { MachineKind.fromNodeKind(it.kind) }
    val activeJob = nodeId?.let { id -> snapshot.machineJobs.firstOrNull { it.nodeId == id } }

    LandscapeModalShell(
        title = kind?.displayName ?: stringResource(R.string.machine_title),
        subtitle = kind?.summary,
        onDismiss = onDismiss,
    ) {
        if (nodeId == null || kind == null) {
            Text("Inspect an artisan machine on your Homestead.", color = ParchmentMuted)
            return@LandscapeModalShell
        }
        if (activeJob != null) {
            val ready = activeJob.isReady(snapshot.time.totalGameMinutes)
            val outName = ItemDatabase.get(activeJob.outputItemId)?.name ?: activeJob.outputItemId
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Output: $outName x${activeJob.outputQty}", style = MaterialTheme.typography.titleMedium, color = HarvestGold)
                LinearProgressIndicator(
                    progress = { activeJob.progress(snapshot.time.totalGameMinutes) },
                    color = if (ready) EmeraldBright else CrystalCyan,
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                )
                Button(
                    onClick = { onCollectMachine(nodeId) },
                    enabled = ready,
                    modifier = Modifier.height(50.dp).testTag("machine_collect_button"),
                ) { Text(if (ready) "Collect $outName" else "Processing…") }
            }
            return@LandscapeModalShell
        }

        if (kind == MachineKind.RAIN_COLLECTOR) {
            Text("Place outdoors on your Homestead — automatically fills a Spring Water Flask on Rainy or Thunderstorm mornings.", color = CrystalCyan)
            return@LandscapeModalShell
        }

        val uniqueInputs = snapshot.slots.mapNotNull { it.itemId }.distinct().mapNotNull { id ->
            val spec = RanchAndFishCatalog.resolveProcess(kind, id) ?: return@mapNotNull null
            id to spec
        }
        if (uniqueInputs.isEmpty()) {
            Text("No valid ingredients for ${kind.displayName} currently in your pack.", color = ParchmentMuted)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uniqueInputs, key = { it.first }) { (inputId, spec) ->
                    val have = snapshot.slots.filter { it.itemId == inputId }.sumOf { it.quantity }
                    val inName = ItemDatabase.get(inputId)?.name ?: inputId
                    val outName = ItemDatabase.get(spec.outputItemId)?.name ?: spec.outputItemId
                    Surface(
                        color = WarmWoodCard, shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$inName ($have/${spec.inputQty}) → $outName x${spec.outputQty}", style = MaterialTheme.typography.titleMedium, color = ParchmentLight)
                                Text("Time: ${spec.durationHours}h${if (spec.repeatable) " • Repeats forever" else ""}", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                            }
                            Button(
                                onClick = { onStartMachine(nodeId, inputId) },
                                enabled = have >= spec.inputQty,
                                modifier = Modifier.height(48.dp).testTag("machine_start_$inputId"),
                            ) { Text("Process") }
                        }
                    }
                }
            }
        }
    }
}
