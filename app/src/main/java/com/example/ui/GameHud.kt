package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.ProjectedIndicator
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.IconCrispWhite
import com.example.ui.theme.glassPanel
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

@Composable
fun GameHud(
    snapshot: GameStateSnapshot,
    cameraSensitivity: Float,
    fpsFlow: StateFlow<Int>,
    projectedIndicatorsFlow: StateFlow<List<ProjectedIndicator>>,
    onJoystickChange: (Float, Float) -> Unit,
    onCameraOrbit: (deltaYawDeg: Float, deltaPitchDeg: Float) -> Unit,
    onPinchZoom: (scaleFactor: Float) -> Unit,
    onJump: () -> Unit,
    onAttackSwing: () -> Unit,
    onSelectHotbar: (Int) -> Unit,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    onToggleSprint: () -> Unit,
    onToggleLockOn: () -> Unit,
    onOpenModal: (HudModal) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        DualZoneTouchOverlay(
            cameraSensitivity = cameraSensitivity,
            onJoystickChange = onJoystickChange,
            onCameraOrbit = onCameraOrbit,
            onPinchZoom = onPinchZoom,
            modifier = Modifier.fillMaxSize(),
        )

        ProjectedIndicatorsOverlay(projectedIndicatorsFlow = projectedIndicatorsFlow)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // Top bar: slim telemetry + collapsible drawer on left, slim gradient vitals on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                TopLeftTelemetryCluster(snapshot = snapshot, onOpenModal = onOpenModal)
                TopRightVitalsCluster(snapshot = snapshot, fpsFlow = fpsFlow, onOpenModal = onOpenModal)
            }

            // Center-top floating glass status banner (temporary feedback)
            AnimatedVisibility(
                visible = snapshot.statusBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp),
            ) {
                Box(
                    modifier = Modifier
                        .glassPanel(
                            shape = RoundedCornerShape(999.dp),
                            elevated = true,
                            borderColor = HarvestGold.copy(alpha = 0.72f),
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = snapshot.statusBanner ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = IconCrispWhite,
                    )
                }
            }

            // Bottom-edge slim hotbar strip centered with right-thumb action arc clearance
            GlassHotbarStrip(
                snapshot = snapshot,
                onSelectHotbar = onSelectHotbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(end = 132.dp),
            )

            // Right-edge ergonomic action arc (Attack, Jump, Sprint, Lock-On + dynamic Interact popup)
            ErgonomicActionArc(
                snapshot = snapshot,
                onJump = onJump,
                onAttackSwing = onAttackSwing,
                onPrimaryAction = onPrimaryAction,
                onSecondaryAction = onSecondaryAction,
                onToggleSprint = onToggleSprint,
                onToggleLockOn = onToggleLockOn,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun ProjectedIndicatorsOverlay(projectedIndicatorsFlow: StateFlow<List<ProjectedIndicator>>) {
    val indicators by projectedIndicatorsFlow.collectAsStateWithLifecycle()
    if (indicators.isEmpty()) return
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        indicators.forEach { ind ->
            Surface(
                color = GlassSurfaceDark.copy(alpha = 0.82f * ind.alpha),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (ind.screenX * wPx - 48f).roundToInt(),
                            (ind.screenY * hPx - 18f).roundToInt(),
                        )
                    }
                    .alpha(ind.alpha)
                    .border(0.8.dp, Color(ind.colorArgb).copy(alpha = 0.75f), RoundedCornerShape(999.dp)),
            ) {
                Text(
                    text = ind.text,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(ind.colorArgb),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
    }
}
