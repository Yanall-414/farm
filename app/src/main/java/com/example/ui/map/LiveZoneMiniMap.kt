package com.example.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.ZoneWorldBuilder
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GlassHighlightBorder
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.IconCrispWhite
import kotlin.math.cos
import kotlin.math.sin

/**
 * Compact circular live radar minimap displayed in the HUD corner; tapping opens the full RealMapModal.
 */
@Composable
internal fun LiveZoneMiniMap(
    snapshot: GameStateSnapshot,
    onOpenFullMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = snapshot.activeZone
    val ext = ZoneWorldBuilder.zoneHalfExtent(zone)

    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(GlassSurfaceDark)
            .border(1.4.dp, GlassHighlightBorder, CircleShape)
            .clickable(onClick = onOpenFullMap)
            .testTag("hud_minimap_button"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(66.dp)) {
            val r = size.minDimension * 0.5f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            fun toPt(wx: Float, wz: Float): Offset =
                Offset(cx + (wx / ext) * (r * 0.88f), cy - (wz / ext) * (r * 0.88f))

            val bg = when (zone) {
                ZoneId.HOMESTEAD -> Color(0xFF1F4226)
                ZoneId.WILLOW_TOWN -> Color(0xFF2B432A)
                ZoneId.MISTY_WOODS -> Color(0xFF163224)
                ZoneId.NORTHERN_PEAKS -> Color(0xFF33434E)
                ZoneId.CAVERN -> Color(0xFF261E1D)
            }
            drawCircle(color = bg, radius = r, center = Offset(cx, cy))

            // Water bodies
            when (zone) {
                ZoneId.HOMESTEAD -> {
                    val riv = toPt(HomesteadWorld.RIVER_CENTER_X, 29f)
                    drawRect(Color(0xFF2485B8), topLeft = Offset(riv.x - 3f, 0f), size = Size(6f, size.height))
                    val farmCenter = toPt(-0.6f, 1.8f)
                    drawRect(Color(0xFF6A482A), topLeft = Offset(farmCenter.x - 9f, farmCenter.y - 7f), size = Size(18f, 14f))
                    val mkt = toPt(HomesteadWorld.MARKET_X, HomesteadWorld.MARKET_Z)
                    drawCircle(HarvestGold, radius = 3.2.dp.toPx(), center = mkt)
                }
                ZoneId.WILLOW_TOWN -> {
                    val oc = toPt(0f, -18.5f)
                    drawRect(Color(0xFF1C6591), topLeft = Offset(0f, oc.y), size = Size(size.width, size.height - oc.y))
                }
                ZoneId.NORTHERN_PEAKS -> {
                    drawCircle(CrystalCyan, radius = 5.dp.toPx(), center = toPt(ZoneWorldBuilder.HOT_SPRING_X, ZoneWorldBuilder.HOT_SPRING_Z))
                    drawCircle(Color(0xFF1D6291), radius = 5.5.dp.toPx(), center = toPt(ZoneWorldBuilder.MOUNTAIN_LAKE_X, ZoneWorldBuilder.MOUNTAIN_LAKE_Z))
                }
                else -> Unit
            }

            // Active nodes & portals
            for (n in snapshot.nodesForActiveZone()) {
                if (!n.isActive) continue
                val col = when (n.kind) {
                    NodeKind.PORTAL_GATE, NodeKind.CAVE_LADDER -> AmethystGlow
                    NodeKind.CAMPFIRE -> HarvestGold
                    else -> Color(0xFF68B67A).copy(alpha = 0.72f)
                }
                val rad = if (n.kind == NodeKind.PORTAL_GATE) 3.dp.toPx() else 1.7.dp.toPx()
                drawCircle(col, radius = rad, center = toPt(n.x, n.z))
            }

            // NPCs & Monsters
            snapshot.npcPoses.forEach { npc ->
                drawCircle(EmeraldBright, radius = 2.dp.toPx(), center = toPt(npc.x, npc.z))
            }
            snapshot.activeMonsters.filter { it.isAlive }.forEach { mon ->
                drawCircle(CoralCrimson, radius = 2.2.dp.toPx(), center = toPt(mon.x, mon.z))
            }

            // Player directional chevron
            val p = toPt(snapshot.playerX, snapshot.playerZ)
            val yaw = Math.toRadians(snapshot.playerYawDeg.toDouble())
            val dx = sin(yaw).toFloat()
            val dy = -cos(yaw).toFloat()
            val px = -dy
            val py = dx
            val arrow = Path().apply {
                moveTo(p.x + dx * 6.dp.toPx(), p.y + dy * 6.dp.toPx())
                lineTo(p.x - dx * 3.5.dp.toPx() + px * 3.5.dp.toPx(), p.y - dy * 3.5.dp.toPx() + py * 3.5.dp.toPx())
                lineTo(p.x - dx * 3.5.dp.toPx() - px * 3.5.dp.toPx(), p.y - dy * 3.5.dp.toPx() - py * 3.5.dp.toPx())
                close()
            }
            drawPath(arrow, IconCrispWhite)
            drawCircle(HarvestGold, radius = 6.dp.toPx(), center = p, style = Stroke(width = 1.dp.toPx()))
        }

        Text(
            text = "N",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
            color = HarvestGold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp),
        )
    }
}
