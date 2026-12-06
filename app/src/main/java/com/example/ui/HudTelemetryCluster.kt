package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.ui.map.LiveZoneMiniMap
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassIconOrb
import com.example.ui.theme.GlassSurfaceChip
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HpGradient
import com.example.ui.theme.HungerGradient
import com.example.ui.theme.IconCrispWhite
import com.example.ui.theme.StaminaAmber
import com.example.ui.theme.StaminaGradient
import com.example.ui.theme.TextSubtleLight
import com.example.ui.theme.ThirstGradient
import com.example.ui.theme.glassPanel
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun TopLeftTelemetryCluster(
    snapshot: GameStateSnapshot,
    onOpenModal: (HudModal) -> Unit,
) {
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    val zoneTitle = if (snapshot.activeZone == ZoneId.CAVERN) {
        "Cavern F-${snapshot.cavernFloor}"
    } else {
        snapshot.activeZone.displayName
    }
    val weatherIcon = when (snapshot.time.weather) {
        WeatherType.SUNNY, WeatherType.HEATWAVE -> Icons.Rounded.WbSunny
        WeatherType.RAINY, WeatherType.THUNDERSTORM -> Icons.Rounded.Thunderstorm
        WeatherType.SNOW, WeatherType.BLIZZARD, WeatherType.FREEZING_CLEAR -> Icons.Rounded.AcUnit
        WeatherType.CLOUDY, WeatherType.WINDY -> Icons.Rounded.Cloud
    }
    val weatherTint = when (snapshot.time.weather) {
        WeatherType.SUNNY, WeatherType.HEATWAVE -> HarvestGold
        WeatherType.RAINY, WeatherType.THUNDERSTORM -> CrystalCyan
        WeatherType.SNOW, WeatherType.BLIZZARD, WeatherType.FREEZING_CLEAR -> Color(0xFFB5EEFF)
        else -> IconCrispWhite
    }
    val tempColor = when {
        snapshot.vitals.isFreezing -> CrystalCyan
        snapshot.vitals.isOverheating -> CoralCrimson
        else -> TextSubtleLight
    }

    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box {
                GlassIconOrb(
                    icon = if (menuExpanded) Icons.Rounded.Close else Icons.Rounded.Menu,
                    contentDescription = "HUD Menu",
                    tag = "hud_menu_toggle",
                    onClick = { menuExpanded = !menuExpanded },
                    orbSize = 48.dp,
                    iconSize = 22.dp,
                    active = menuExpanded,
                    accentColor = CrystalCyan,
                )
                if (snapshot.unreadMailCount > 0 && !menuExpanded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CoralCrimson)
                            .border(1.dp, IconCrispWhite, CircleShape),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .glassPanel(shape = RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Icon(weatherIcon, contentDescription = snapshot.time.weather.displayName, tint = weatherTint, modifier = Modifier.size(15.dp))
                Text(
                    text = if (snapshot.isClockPaused) "${snapshot.time.formattedClock()} [${stringResource(R.string.hud_paused)}]"
                    else snapshot.time.formattedClock(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (snapshot.isClockPaused) StaminaAmber else IconCrispWhite,
                )
                Text("•", style = MaterialTheme.typography.labelSmall, color = GlassBorderSubtle)
                Text(
                    text = "${snapshot.time.season.displayName} D${snapshot.time.day} · ${snapshot.time.weather.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSubtleLight,
                )
                Text("•", style = MaterialTheme.typography.labelSmall, color = GlassBorderSubtle)
                Text(zoneTitle, style = MaterialTheme.typography.labelSmall, color = IconCrispWhite)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Rounded.Thermostat, contentDescription = "Temperature", tint = tempColor, modifier = Modifier.size(13.dp))
                    Text("${snapshot.vitals.bodyTempC.toInt()}°C", style = MaterialTheme.typography.labelSmall, color = tempColor)
                }
                Text(
                    text = "${snapshot.gold} G",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = HarvestGold,
                )
            }
        }

        AnimatedVisibility(
            visible = !menuExpanded,
            enter = fadeIn(tween(180)) + expandVertically(spring()),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(120)),
        ) {
            LiveZoneMiniMap(
                snapshot = snapshot,
                onOpenFullMap = { onOpenModal(HudModal.WORLD_MAP) },
            )
        }

        AnimatedVisibility(
            visible = menuExpanded,
            enter = fadeIn(tween(180)) + expandVertically(spring()),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(150)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .glassPanel(shape = RoundedCornerShape(16.dp), elevated = true)
                    .padding(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DrawerMenuButton(Icons.Rounded.Backpack, stringResource(R.string.hud_bag), "hud_bag_button") {
                        menuExpanded = false; onOpenModal(HudModal.BAG)
                    }
                    DrawerMenuButton(Icons.Rounded.Build, stringResource(R.string.hud_craft), "hud_craft_button") {
                        menuExpanded = false; onOpenModal(HudModal.CRAFT)
                    }
                    DrawerMenuButton(Icons.Rounded.Storefront, stringResource(R.string.hud_market), "hud_market_button") {
                        menuExpanded = false; onOpenModal(HudModal.MARKET)
                    }
                    DrawerMenuButton(Icons.Rounded.Map, stringResource(R.string.hud_map), "hud_map_button") {
                        menuExpanded = false; onOpenModal(HudModal.WORLD_MAP)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DrawerMenuButton(Icons.Rounded.Pets, stringResource(R.string.hud_ranch), "hud_ranch_button") {
                        menuExpanded = false; onOpenModal(HudModal.LIVESTOCK)
                    }
                    DrawerMenuButton(Icons.Rounded.Groups, stringResource(R.string.hud_social), "hud_social_button") {
                        menuExpanded = false; onOpenModal(HudModal.SOCIAL_DIRECTORY)
                    }
                    DrawerMenuButton(
                        icon = Icons.Rounded.Mail,
                        label = stringResource(R.string.hud_mailbox),
                        tag = "hud_mailbox_button",
                        badgeCount = snapshot.unreadMailCount,
                    ) {
                        menuExpanded = false; onOpenModal(HudModal.MAILBOX)
                    }
                    DrawerMenuButton(Icons.Rounded.Settings, stringResource(R.string.hud_settings), "hud_settings_button") {
                        menuExpanded = false; onOpenModal(HudModal.SETTINGS)
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuButton(
    icon: ImageVector,
    label: String,
    tag: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
) {
    Box {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(width = 56.dp, height = 52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GlassSurfaceChip)
                .border(0.8.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .testTag(tag),
        ) {
            Icon(icon, contentDescription = label, tint = IconCrispWhite, modifier = Modifier.size(19.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSubtleLight, maxLines = 1)
        }
        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CoralCrimson),
            ) {
                Text("$badgeCount", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = IconCrispWhite)
            }
        }
    }
}

@Composable
internal fun TopRightVitalsCluster(
    snapshot: GameStateSnapshot,
    fpsFlow: StateFlow<Int>,
    onOpenModal: (HudModal) -> Unit,
) {
    val v = snapshot.vitals
    val thirstAlert = v.thirst < 25f
    val pulseTransition = rememberInfiniteTransition(label = "thirst_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "thirst_pulse_alpha",
    )

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .glassPanel(shape = RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            SlimGradientVitalRow(
                label = stringResource(R.string.vital_hp),
                fraction = v.hp / v.maxHp,
                brush = HpGradient,
                labelColor = Color(0xFFFF9393),
            )
            SlimGradientVitalRow(
                label = stringResource(R.string.vital_stamina),
                fraction = v.stamina / v.maxStamina,
                brush = StaminaGradient,
                labelColor = Color(0xFFFFDE73),
            )
            SlimGradientVitalRow(
                label = stringResource(R.string.vital_hunger),
                fraction = v.hunger / 100f,
                brush = HungerGradient,
                labelColor = Color(0xFFFFB270),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SlimGradientVitalRow(
                    label = stringResource(R.string.vital_thirst),
                    fraction = v.thirst / 100f,
                    brush = ThirstGradient,
                    labelColor = CrystalCyan,
                    modifier = if (thirstAlert) Modifier.alpha(pulseAlpha) else Modifier,
                )
                if (thirstAlert) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = "Low Thirst",
                        tint = CrystalCyan,
                        modifier = Modifier
                            .size(13.dp)
                            .alpha(pulseAlpha),
                    )
                }
            }
        }

        // Subtle weight / FPS / sync pill
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .glassPanel(shape = RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 3.dp),
        ) {
            Text(
                text = "%.0f/%.0fkg".format(snapshot.totalWeightKg, snapshot.maxWeightKg),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (snapshot.isEncumbered) CoralCrimson else TextSubtleLight,
            )
            FpsMicroLabel(fpsFlow)
            Text(
                text = if (snapshot.isGuestMode) "Local" else "Cloud",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (snapshot.isSyncingCloud) StaminaAmber else EmeraldBright,
            )
        }

        val badges = buildList {
            if (snapshot.inHotSprings) add("Hot Springs" to CrystalCyan)
            if (v.isSicknessActive) add(stringResource(R.string.status_sickness) to AmethystGlow)
            if (v.isFreezing) add(stringResource(R.string.status_freezing) to CrystalCyan)
            if (v.isOverheating) add(stringResource(R.string.status_overheating) to CoralCrimson)
            if (snapshot.isEncumbered) add("Heavy" to CoralCrimson)
            if (v.isStaminaLow) add(stringResource(R.string.status_exhausted) to StaminaAmber)
            if (v.deepSleepBuff) add("Rested" to EmeraldBright)
        }
        if (badges.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                badges.take(3).forEach { (text, col) ->
                    Box(
                        modifier = Modifier
                            .glassPanel(shape = RoundedCornerShape(999.dp), borderColor = col.copy(alpha = 0.65f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = col)
                    }
                }
            }
        }

        snapshot.festivalState?.let { fest ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .glassPanel(shape = RoundedCornerShape(999.dp), borderColor = HarvestGold.copy(alpha = 0.78f))
                    .clickable { onOpenModal(HudModal.FESTIVAL) }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
                    .testTag("festival_banner_pill"),
            ) {
                Icon(Icons.Rounded.Celebration, null, tint = HarvestGold, modifier = Modifier.size(14.dp))
                val festText = if (fest.eggHuntRunning) {
                    "Eggs ${fest.eggsCollected}/8 (${fest.eggHuntTimeLeftSec.toInt()}s)"
                } else {
                    fest.kind.title
                }
                Text(festText, style = MaterialTheme.typography.labelSmall, color = IconCrispWhite)
            }
        }
    }
}

@Composable
private fun SlimGradientVitalRow(
    label: String,
    fraction: Float,
    brush: Brush,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val pct = fraction.coerceIn(0f, 1f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = labelColor,
            modifier = Modifier.width(26.dp),
        )
        Box(
            modifier = Modifier
                .width(84.dp)
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.42f))
                .border(0.6.dp, GlassBorderSubtle, RoundedCornerShape(999.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(brush),
            )
        }
    }
}

@Composable
private fun FpsMicroLabel(fpsFlow: StateFlow<Int>) {
    val fps by fpsFlow.collectAsStateWithLifecycle()
    Text("$fps FPS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = CrystalCyan)
}
