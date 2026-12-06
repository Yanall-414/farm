package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CameraMode
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemDatabase
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmWood
import com.example.ui.theme.WarmWoodSurface
import kotlin.math.sqrt

@Composable
internal fun VirtualJoystick(
    onJoystickChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 92f

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(WarmWood.copy(alpha = 0.55f))
            .border(1.5.dp, OutlineEarth.copy(alpha = 0.85f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onJoystickChange(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onJoystickChange(0f, 0f)
                    },
                ) { change, dragAmount ->
                    change.consume()
                    val cand = knobOffset + dragAmount
                    val len = sqrt(cand.x * cand.x + cand.y * cand.y)
                    knobOffset = if (len > maxRadiusPx) {
                        Offset(cand.x * maxRadiusPx / len, cand.y * maxRadiusPx / len)
                    } else cand
                    onJoystickChange(knobOffset.x / maxRadiusPx, knobOffset.y / maxRadiusPx)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = HarvestGold.copy(alpha = 0.85f),
                radius = 22.dp.toPx(),
                center = center + knobOffset,
            )
            drawCircle(
                color = ParchmentLight.copy(alpha = 0.35f),
                radius = 44.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5f),
            )
        }
    }
}

@Composable
internal fun HotbarPanel(
    snapshot: GameStateSnapshot,
    onSelectHotbar: (Int) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = if (snapshot.cameraMode == CameraMode.GRID_MODE) ForestDeep.copy(alpha = 0.9f) else WarmWood.copy(alpha = 0.78f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.border(
                1.dp,
                if (snapshot.cameraMode == CameraMode.GRID_MODE) EmeraldBright else OutlineEarth,
                RoundedCornerShape(999.dp),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (snapshot.cameraMode == CameraMode.GRID_MODE) {
                    Icon(Icons.Default.GridOn, null, tint = EmeraldBright, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = if (snapshot.cameraMode == CameraMode.GRID_MODE) stringResource(R.string.hud_grid_mode)
                    else stringResource(R.string.hud_orbit_mode),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (snapshot.cameraMode == CameraMode.GRID_MODE) EmeraldBright else ParchmentMuted,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Surface(
            color = WarmWood.copy(alpha = 0.88f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.border(1.2.dp, OutlineEarth, RoundedCornerShape(14.dp)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (i in 0..9) {
                    val slot = snapshot.slots.getOrNull(i)
                    val def = slot?.itemId?.let { ItemDatabase.get(it) }
                    val isSelected = snapshot.activeHotbarIndex == i
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isSelected) HarvestGold.copy(alpha = 0.25f) else WarmWoodSurface)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) HarvestGold else OutlineEarth,
                                shape = RoundedCornerShape(9.dp),
                            )
                            .clickable { onSelectHotbar(i) }
                            .testTag("hotbar_slot_$i")
                            .padding(3.dp),
                    ) {
                        if (def != null) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .align(Alignment.TopStart)
                                    .clip(CircleShape)
                                    .background(Color(def.accentHex)),
                            )
                            Text(
                                text = def.name.take(5),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ParchmentLight,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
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
                            if (slot.quantity > 1) {
                                Text(
                                    text = "${slot.quantity}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = HarvestGold,
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                )
                            } else if (slot.maxCharges > 0) {
                                val fill = (slot.fillCharges.toFloat() / slot.maxCharges.toFloat()).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(Color.Black.copy(alpha = 0.6f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fill)
                                            .height(3.dp)
                                            .background(CrystalCyan),
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "${(i + 1) % 10}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ParchmentMuted.copy(alpha = 0.35f),
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActionControlCluster(
    snapshot: GameStateSnapshot,
    onPrimaryAction: () -> Unit,
    onToggleSprint: () -> Unit,
    onToggleLockOn: () -> Unit,
    onZoomChange: (Float) -> Unit,
) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = if (snapshot.lockOnTargetId != null) CoralCrimson.copy(alpha = 0.28f) else WarmWoodSurface.copy(alpha = 0.90f),
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, if (snapshot.lockOnTargetId != null) CoralCrimson else OutlineEarth, CircleShape)
                    .testTag("lock_on_button"),
            ) {
                IconButton(onClick = onToggleLockOn) {
                    Icon(
                        Icons.Default.GpsFixed,
                        stringResource(R.string.hud_lock_on),
                        tint = if (snapshot.lockOnTargetId != null) CoralCrimson else ParchmentLight,
                    )
                }
            }
            Surface(
                color = WarmWoodSurface.copy(alpha = 0.90f),
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, OutlineEarth, CircleShape)
                    .testTag("zoom_in_button"),
            ) {
                IconButton(onClick = { onZoomChange(-0.15f) }) {
                    Icon(Icons.Default.ZoomIn, "Zoom In", tint = ParchmentLight)
                }
            }
            Surface(
                color = WarmWoodSurface.copy(alpha = 0.90f),
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, OutlineEarth, CircleShape)
                    .testTag("zoom_out_button"),
            ) {
                IconButton(onClick = { onZoomChange(0.15f) }) {
                    Icon(Icons.Default.ZoomOut, "Zoom Out", tint = ParchmentLight)
                }
            }
            Surface(
                color = if (snapshot.isSprinting) EmeraldBright.copy(alpha = 0.28f) else WarmWoodSurface.copy(alpha = 0.90f),
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, if (snapshot.isSprinting) EmeraldBright else OutlineEarth, CircleShape)
                    .testTag("sprint_toggle_button"),
            ) {
                IconButton(onClick = onToggleSprint) {
                    Icon(
                        Icons.Default.DirectionsRun,
                        stringResource(R.string.hud_sprint),
                        tint = if (snapshot.isSprinting) EmeraldBright else ParchmentLight,
                    )
                }
            }
        }

        val act = snapshot.contextualAction
        Button(
            onClick = onPrimaryAction,
            enabled = act.enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (act.enabled) HarvestGold else WarmWoodSurface,
                contentColor = if (act.enabled) WarmWood else ParchmentMuted,
                disabledContainerColor = WarmWoodSurface.copy(alpha = 0.6f),
                disabledContentColor = ParchmentMuted.copy(alpha = 0.55f),
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .height(54.dp)
                .width(164.dp)
                .border(1.5.dp, if (act.enabled) ParchmentLight.copy(alpha = 0.5f) else OutlineEarth, RoundedCornerShape(16.dp))
                .testTag("primary_action_button"),
        ) {
            Text(
                text = act.label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
