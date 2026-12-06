package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CameraMode
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemDatabase
import com.example.domain.ToolType
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassHighlightBorder
import com.example.ui.theme.GlassIconOrb
import com.example.ui.theme.GlassSurfaceChip
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.IconCrispWhite
import com.example.ui.theme.TextSubtleLight
import com.example.ui.theme.glassPanel

@Composable
internal fun GlassHotbarStrip(
    snapshot: GameStateSnapshot,
    onSelectHotbar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        val gridAssistActive = snapshot.cameraMode == CameraMode.GRID_MODE ||
            (snapshot.activeZone == com.example.domain.ZoneId.HOMESTEAD && snapshot.selectedItemDef?.triggersGridMode == true)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .glassPanel(
                    shape = RoundedCornerShape(999.dp),
                    borderColor = if (gridAssistActive) EmeraldBright.copy(alpha = 0.72f) else GlassBorderSubtle,
                )
                .padding(horizontal = 9.dp, vertical = 2.dp),
        ) {
            if (gridAssistActive) {
                Icon(Icons.Rounded.GridOn, null, tint = EmeraldBright, modifier = Modifier.size(11.dp))
            }
            Text(
                text = if (gridAssistActive) "${stringResource(R.string.hud_orbit_mode)} • Grid"
                else stringResource(R.string.hud_orbit_mode),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (gridAssistActive) EmeraldBright else TextSubtleLight,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .glassPanel(shape = RoundedCornerShape(14.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 5.dp, vertical = 4.dp),
        ) {
            for (i in 0..9) {
                val slot = snapshot.slots.getOrNull(i)
                val def = slot?.itemId?.let { ItemDatabase.get(it) }
                val isSelected = snapshot.activeHotbarIndex == i
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) Color.White.copy(alpha = 0.16f) else GlassSurfaceChip,
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 0.75.dp,
                            color = if (isSelected) GlassHighlightBorder else GlassBorderSubtle,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { onSelectHotbar(i) }
                        .testTag("hotbar_slot_$i")
                        .padding(3.dp),
                ) {
                    if (def != null) {
                        ItemIconCanvas(
                            def = def,
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.TopCenter),
                        )
                        Text(
                            text = def.name.take(5),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = IconCrispWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.align(Alignment.BottomStart),
                        )
                        if (slot.quality.badgeShort.isNotEmpty()) {
                            Text(
                                text = slot.quality.badgeShort,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = HarvestGold,
                                modifier = Modifier.align(Alignment.TopEnd),
                            )
                        }
                        if (slot.quantity > 1) {
                            Text(
                                text = "${slot.quantity}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = HarvestGold,
                                modifier = Modifier.align(Alignment.BottomEnd),
                            )
                        } else if (slot.maxCharges > 0) {
                            val fill = (slot.fillCharges.toFloat() / slot.maxCharges.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .align(Alignment.BottomCenter)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.Black.copy(alpha = 0.55f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fill)
                                        .height(2.5.dp)
                                        .background(CrystalCyan),
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "${(i + 1) % 10}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TextSubtleLight.copy(alpha = 0.35f),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ErgonomicActionArc(
    snapshot: GameStateSnapshot,
    onJump: () -> Unit,
    onAttackSwing: () -> Unit,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    onToggleSprint: () -> Unit,
    onToggleLockOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val act = snapshot.contextualAction
    val showContextualPopup = act.enabled && act.targetKind !in setOf("NONE", "WEAPON_ATTACK")
    val hasWeaponSelected = snapshot.selectedItemDef?.toolType in setOf(ToolType.WEAPON, ToolType.BOW)

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        // Dynamic Floating Interact / Gift Popups — visible ONLY when near an interactable object
        AnimatedVisibility(
            visible = showContextualPopup || act.secondaryLabel != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f, animationSpec = spring(stiffness = 550f)),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (act.secondaryLabel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .glassPanel(shape = RoundedCornerShape(999.dp), borderColor = CrystalCyan.copy(alpha = 0.78f))
                            .clickable(onClick = onSecondaryAction)
                            .padding(horizontal = 12.dp)
                            .testTag("secondary_action_button"),
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, null, tint = CrystalCyan, modifier = Modifier.size(16.dp))
                        Text(act.secondaryLabel, style = MaterialTheme.typography.labelMedium, color = IconCrispWhite, maxLines = 1)
                    }
                }
                if (showContextualPopup) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xD61B2A38), Color(0xD6263F4D)),
                                ),
                            )
                            .border(1.1.dp, HarvestGold.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                            .clickable(onClick = onPrimaryAction)
                            .padding(horizontal = 14.dp)
                            .testTag("primary_action_button"),
                    ) {
                        Icon(Icons.Rounded.TouchApp, null, tint = HarvestGold, modifier = Modifier.size(17.dp))
                        Text(
                            text = act.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = IconCrispWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Utility orbs: Lock-On + Sprint
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassIconOrb(
                icon = Icons.Rounded.GpsFixed,
                contentDescription = stringResource(R.string.hud_lock_on),
                tag = "lock_on_button",
                onClick = onToggleLockOn,
                orbSize = 48.dp,
                iconSize = 20.dp,
                active = snapshot.lockOnTargetId != null,
                accentColor = CoralCrimson,
            )
            GlassIconOrb(
                icon = Icons.Rounded.DirectionsRun,
                contentDescription = stringResource(R.string.hud_sprint),
                tag = "sprint_toggle_button",
                onClick = onToggleSprint,
                orbSize = 48.dp,
                iconSize = 20.dp,
                active = snapshot.isSprinting,
                accentColor = EmeraldBright,
            )
        }

        // Ergonomic Thumb Arc: Jump orb (left-upper offset) + Sword/Tool Attack orb (primary lower-right)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            GlassIconOrb(
                icon = Icons.Rounded.ArrowUpward,
                contentDescription = "Jump",
                tag = "jump_action_button",
                onClick = onJump,
                orbSize = 50.dp,
                iconSize = 23.dp,
                active = !snapshot.isGrounded,
                accentColor = CrystalCyan,
                modifier = Modifier.padding(bottom = 14.dp),
            )
            SwordAttackOrb(
                isWeapon = hasWeaponSelected,
                onClick = onAttackSwing,
                modifier = Modifier.testTag("attack_action_button"),
            )
        }
    }
}

@Composable
private fun SwordAttackOrb(
    isWeapon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ringColor = if (isWeapon) CoralCrimson.copy(alpha = 0.85f) else GlassHighlightBorder
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(60.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        (if (isWeapon) CoralCrimson else HarvestGold).copy(alpha = 0.30f),
                        GlassSurfaceDark,
                    ),
                ),
            )
            .border(1.3.dp, ringColor, CircleShape)
            .clickable(onClick = onClick),
    ) {
        // Crisp white vector sword blade + crossguard + hilt
        Canvas(modifier = Modifier.size(28.dp)) {
            val w = size.width
            val h = size.height
            drawLine(
                color = IconCrispWhite,
                start = Offset(w * 0.20f, h * 0.80f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = w * 0.13f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = if (isWeapon) CoralCrimson else HarvestGold,
                start = Offset(w * 0.24f, h * 0.54f),
                end = Offset(w * 0.48f, h * 0.78f),
                strokeWidth = w * 0.11f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = IconCrispWhite,
                start = Offset(w * 0.14f, h * 0.86f),
                end = Offset(w * 0.32f, h * 0.68f),
                strokeWidth = w * 0.10f,
                cap = StrokeCap.Round,
            )
        }
    }
}
