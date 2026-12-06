package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.FloatingIndicator
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ZoneId
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HungerWarm
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.StaminaAmber
import com.example.ui.theme.WarmWood
import com.example.ui.theme.WarmWoodSurface

@Composable
fun GameHud(
    snapshot: GameStateSnapshot,
    indicators: List<FloatingIndicator>,
    onJoystickChange: (Float, Float) -> Unit,
    onCameraOrbit: (Float) -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectHotbar: (Int) -> Unit,
    onPrimaryAction: () -> Unit,
    onToggleSprint: () -> Unit,
    onToggleLockOn: () -> Unit,
    onOpenModal: (HudModal) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onCameraOrbit(-dragAmount.x * 0.28f)
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                VitalsCluster(snapshot = snapshot)

                Column(horizontalAlignment = Alignment.End) {
                    TopTelemetryCluster(snapshot = snapshot, onOpenModal = onOpenModal)
                    Spacer(Modifier.height(6.dp))
                    AnimatedVisibility(visible = snapshot.statusBanner != null) {
                        Surface(
                            color = WarmWood.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.border(1.dp, HarvestGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                        ) {
                            Text(
                                text = snapshot.statusBanner ?: "",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentLight,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            if (indicators.isNotEmpty()) {
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    indicators.takeLast(3).forEach { ind ->
                        Surface(
                            color = WarmWood.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = ind.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(ind.colorArgb),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                VirtualJoystick(
                    onJoystickChange = onJoystickChange,
                    modifier = Modifier.testTag("movement_joystick"),
                )
                HotbarPanel(snapshot = snapshot, onSelectHotbar = onSelectHotbar)
                ActionControlCluster(
                    snapshot = snapshot,
                    onPrimaryAction = onPrimaryAction,
                    onToggleSprint = onToggleSprint,
                    onToggleLockOn = onToggleLockOn,
                    onZoomChange = onZoomChange,
                )
            }
        }
    }
}

@Composable
private fun VitalsCluster(snapshot: GameStateSnapshot) {
    val v = snapshot.vitals
    Surface(
        color = WarmWood.copy(alpha = 0.86f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.border(1.dp, OutlineEarth, RoundedCornerShape(14.dp)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            val zoneTitle = if (snapshot.activeZone == ZoneId.CAVERN) "Cavern • F-${snapshot.cavernFloor}" else snapshot.activeZone.displayName
            val armorTxt = if (snapshot.armorTier > 0) " • Armor -${(snapshot.armorReductionFraction * 100).toInt()}%" else ""
            Text("$zoneTitle$armorTxt", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                VitalBar(stringResource(R.string.vital_hp), v.hp / v.maxHp, CoralCrimson)
                VitalBar(stringResource(R.string.vital_stamina), v.stamina / v.maxStamina, StaminaAmber)
            }
            Spacer(Modifier.height(5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                VitalBar(stringResource(R.string.vital_hunger), v.hunger / 100f, HungerWarm)
                VitalBar(stringResource(R.string.vital_thirst), v.thirst / 100f, CrystalCyan)
                Surface(
                    color = WarmWoodSurface,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(
                        1.dp,
                        when {
                            v.isFreezing -> CrystalCyan
                            v.isOverheating -> CoralCrimson
                            else -> OutlineEarth
                        },
                        RoundedCornerShape(6.dp),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Thermostat, null, tint = ParchmentLight, modifier = Modifier.size(13.dp))
                        Text("${v.bodyTempC.toInt()}°C", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                    }
                }
            }
            val badges = buildList {
                if (snapshot.inHotSprings) add("Hot Springs +Regen" to CrystalCyan)
                if (v.isSatiated) add(stringResource(R.string.status_satiated) to EmeraldBright)
                if (snapshot.isEncumbered) add(stringResource(R.string.status_encumbered) to CoralCrimson)
                if (v.isStaminaLow) add(stringResource(R.string.status_exhausted) to StaminaAmber)
                if (v.isSicknessActive) add(stringResource(R.string.status_sickness) to AmethystGlow)
                if (v.deepSleepBuff) add(stringResource(R.string.status_deep_sleep) to EmeraldBright)
                if (v.miningSpeedBuff) add(stringResource(R.string.status_mining_buff) to HarvestGold)
                if (v.isFreezing) add(stringResource(R.string.status_freezing) to CrystalCyan)
                if (v.isOverheating) add(stringResource(R.string.status_overheating) to CoralCrimson)
            }
            if (badges.isNotEmpty()) {
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    badges.take(3).forEach { (text, col) ->
                        Surface(
                            color = col.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.border(0.8.dp, col.copy(alpha = 0.65f), RoundedCornerShape(6.dp)),
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = col,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalBar(label: String, fraction: Float, barColor: Color) {
    val pct = fraction.coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = ParchmentMuted,
            modifier = Modifier.width(26.dp),
        )
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(9.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .border(0.6.dp, OutlineEarth, RoundedCornerShape(5.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .height(9.dp)
                    .background(barColor),
            )
        }
    }
}

@Composable
private fun TopTelemetryCluster(
    snapshot: GameStateSnapshot,
    onOpenModal: (HudModal) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            color = WarmWood.copy(alpha = 0.88f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.border(1.dp, OutlineEarth, RoundedCornerShape(12.dp)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WbSunny, null, tint = HarvestGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${snapshot.time.season.displayName} D${snapshot.time.day} • ${snapshot.time.weather.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentLight,
                    )
                }
                Text(
                    text = if (snapshot.isClockPaused) "${snapshot.time.formattedClock()} [${stringResource(R.string.hud_paused)}]"
                    else snapshot.time.formattedClock(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (snapshot.isClockPaused) StaminaAmber else EmeraldBright,
                )
                Text("${snapshot.gold} G", style = MaterialTheme.typography.labelSmall, color = HarvestGold)
                Text(
                    text = "%.1f/%.0fkg".format(snapshot.totalWeightKg, snapshot.maxWeightKg),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (snapshot.isEncumbered) CoralCrimson else ParchmentMuted,
                )
                Text("${snapshot.currentFps} FPS", style = MaterialTheme.typography.labelSmall, color = CrystalCyan)
            }
        }

        HudIconButton(Icons.Default.Map, stringResource(R.string.hud_map), "hud_map_button") {
            onOpenModal(HudModal.WORLD_MAP)
        }
        HudIconButton(Icons.Default.Pets, stringResource(R.string.hud_ranch), "hud_ranch_button") {
            onOpenModal(HudModal.LIVESTOCK)
        }
        HudIconButton(Icons.Default.Backpack, stringResource(R.string.hud_bag), "hud_bag_button") {
            onOpenModal(HudModal.BAG)
        }
        HudIconButton(Icons.Default.Build, stringResource(R.string.hud_craft), "hud_craft_button") {
            onOpenModal(HudModal.CRAFT)
        }
        HudIconButton(Icons.Default.Storefront, stringResource(R.string.hud_market), "hud_market_button") {
            onOpenModal(HudModal.MARKET)
        }
        HudIconButton(Icons.Default.Settings, stringResource(R.string.hud_settings), "hud_settings_button") {
            onOpenModal(HudModal.SETTINGS)
        }
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    description: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = WarmWoodSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, OutlineEarth, RoundedCornerShape(12.dp))
            .testTag(tag),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(icon, contentDescription = description, tint = ParchmentLight, modifier = Modifier.size(22.dp))
        }
    }
}
