package com.example.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.domain.CavernBiome
import com.example.domain.GameStateSnapshot
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.LivestockManager
import com.example.simulation.ZoneWorldBuilder
import com.example.ui.theme.AmethystGlow
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.IconCrispWhite
import com.example.ui.theme.StaminaAmber
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Interactive top-down topographical map drawn directly from world meter coordinates
 * (-X West, +X East, +Z North, -Z South).
 */
@Composable
internal fun RealWorldMapCanvas(
    zone: ZoneId,
    snapshot: GameStateSnapshot,
    landmarks: List<MapLandmark>,
    selectedLandmarkId: String?,
    onSelectLandmark: (MapLandmark?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = ZoneWorldBuilder.zoneHalfExtent(zone)

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0B141A))
            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
            .pointerInput(zone, landmarks) {
                detectTapGestures { tap ->
                    val pad = 16.dp.toPx()
                    val drawSide = minOf(size.width - pad * 2f, size.height - pad * 2f).coerceAtLeast(10f)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val worldX = ((tap.x - cx) / (drawSide * 0.5f)) * ext
                    val worldZ = -((tap.y - cy) / (drawSide * 0.5f)) * ext
                    val maxDistMeters = ext * 0.14f
                    val nearest = landmarks.minByOrNull { hypot((it.x - worldX).toDouble(), (it.z - worldZ).toDouble()) }
                    val dist = nearest?.let { hypot((it.x - worldX).toDouble(), (it.z - worldZ).toDouble()).toFloat() }
                    onSelectLandmark(if (dist != null && dist <= maxDistMeters) nearest else null)
                }
            },
    ) {
        val pad = 16.dp.toPx()
        val drawSide = minOf(size.width - pad * 2f, size.height - pad * 2f).coerceAtLeast(10f)
        val half = drawSide * 0.5f
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        fun toScreen(wx: Float, wz: Float): Offset =
            Offset(cx + (wx / ext) * half, cy - (wz / ext) * half)

        fun metersToPx(m: Float): Float = (m / ext) * half

        // 1. Terrain base & elevation contours
        val baseTerrainColor = when (zone) {
            ZoneId.HOMESTEAD -> Color(0xFF214628)
            ZoneId.WILLOW_TOWN -> Color(0xFF2E492D)
            ZoneId.MISTY_WOODS -> Color(0xFF173626)
            ZoneId.NORTHERN_PEAKS -> Color(0xFF394B57)
            ZoneId.CAVERN -> {
                val b = CavernBiome.forFloor(snapshot.cavernFloor)
                Color(b.floorR * 0.7f, b.floorG * 0.7f, b.floorB * 0.7f, 1f)
            }
        }
        drawRoundRect(
            color = baseTerrainColor,
            topLeft = Offset(cx - half, cy - half),
            size = Size(drawSide, drawSide),
            cornerRadius = CornerRadius(10f, 10f),
        )

        // Subtle topographic contour rings
        for (ring in 1..3) {
            val rFrac = ring * 0.28f
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = half * rFrac,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Metric 10m coordinate grid
        val stepM = 10
        var gm = -20
        while (gm <= 20) {
            if (gm.toFloat() in -ext..ext) {
                val pV = toScreen(gm.toFloat(), 0f)
                drawLine(Color.White.copy(alpha = 0.06f), Offset(pV.x, cy - half), Offset(pV.x, cy + half), strokeWidth = 1f)
                val pH = toScreen(0f, gm.toFloat())
                drawLine(Color.White.copy(alpha = 0.06f), Offset(cx - half, pH.y), Offset(cx + half, pH.y), strokeWidth = 1f)
            }
            gm += stepM
        }

        // 2. Zone-specific physical geography, water, roads, farm tiles & buildings
        drawZoneGeography(zone, snapshot, ::toScreen, ::metersToPx, half, cx, cy)

        // 3. Zone perimeter border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(cx - half, cy - half),
            size = Size(drawSide, drawSide),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // 4. Landmarks & live entities
        for (lm in landmarks) {
            val pt = toScreen(lm.x, lm.z)
            val isSelected = lm.id == selectedLandmarkId
            val markerColor = when (lm.kind) {
                MapMarkerKind.SHOP -> HarvestGold
                MapMarkerKind.PORTAL -> AmethystGlow
                MapMarkerKind.WATER_SPOT -> CrystalCyan
                MapMarkerKind.CAMPFIRE -> StaminaAmber
                MapMarkerKind.VILLAGER -> EmeraldBright
                MapMarkerKind.ANIMAL -> Color(0xFFFFE0B2)
                MapMarkerKind.MONSTER -> CoralCrimson
                MapMarkerKind.RESOURCE -> Color(0xFF7BD389)
                MapMarkerKind.BUILDING -> Color(0xFFE6D5B8)
            }
            val radius = when (lm.kind) {
                MapMarkerKind.RESOURCE -> 3.2.dp.toPx()
                MapMarkerKind.VILLAGER, MapMarkerKind.ANIMAL -> 4.2.dp.toPx()
                MapMarkerKind.SHOP, MapMarkerKind.PORTAL -> 6.0.dp.toPx()
                else -> 5.0.dp.toPx()
            }
            if (isSelected) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = radius + 4.dp.toPx(),
                    center = pt,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            drawCircle(color = markerColor, radius = radius, center = pt)
            if (lm.kind == MapMarkerKind.PORTAL || lm.kind == MapMarkerKind.SHOP) {
                drawCircle(color = Color(0xFF0A1014), radius = radius * 0.35f, center = pt)
            }
        }

        // 5. Live player directional arrow + view cone (when viewing active zone)
        if (zone == snapshot.activeZone) {
            val pPt = toScreen(snapshot.playerX, snapshot.playerZ)
            val rad = Math.toRadians(snapshot.playerYawDeg.toDouble())
            val dirX = sin(rad).toFloat()
            val dirY = -cos(rad).toFloat()
            val perpX = -dirY
            val perpY = dirX
            val tip = Offset(pPt.x + dirX * 12.dp.toPx(), pPt.y + dirY * 12.dp.toPx())
            val left = Offset(pPt.x - dirX * 6.dp.toPx() + perpX * 6.dp.toPx(), pPt.y - dirY * 6.dp.toPx() + perpY * 6.dp.toPx())
            val right = Offset(pPt.x - dirX * 6.dp.toPx() - perpX * 6.dp.toPx(), pPt.y - dirY * 6.dp.toPx() - perpY * 6.dp.toPx())

            // View cone glow
            val conePath = Path().apply {
                moveTo(pPt.x, pPt.y)
                lineTo(pPt.x + (dirX * 26f + perpX * 12f), pPt.y + (dirY * 26f + perpY * 12f))
                lineTo(pPt.x + (dirX * 26f - perpX * 12f), pPt.y + (dirY * 26f - perpY * 12f))
                close()
            }
            drawPath(conePath, color = IconCrispWhite.copy(alpha = 0.16f))

            val arrowPath = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(left.x, left.y)
                lineTo(right.x, right.y)
                close()
            }
            drawCircle(color = HarvestGold.copy(alpha = 0.28f), radius = 13.dp.toPx(), center = pPt)
            drawPath(arrowPath, color = IconCrispWhite)
            drawPath(arrowPath, color = HarvestGold, style = Stroke(width = 1.6.dp.toPx()))
        }

        // Scale bar (bottom-left of map square: 10 meters)
        val scaleLen = metersToPx(10f)
        val sbY = cy + half - 10.dp.toPx()
        val sbX = cx - half + 10.dp.toPx()
        drawLine(IconCrispWhite.copy(alpha = 0.85f), Offset(sbX, sbY), Offset(sbX + scaleLen, sbY), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(IconCrispWhite.copy(alpha = 0.85f), Offset(sbX, sbY - 3.dp.toPx()), Offset(sbX, sbY + 3.dp.toPx()), strokeWidth = 2.dp.toPx())
        drawLine(IconCrispWhite.copy(alpha = 0.85f), Offset(sbX + scaleLen, sbY - 3.dp.toPx()), Offset(sbX + scaleLen, sbY + 3.dp.toPx()), strokeWidth = 2.dp.toPx())
    }
}

private fun DrawScope.drawZoneGeography(
    zone: ZoneId,
    snapshot: GameStateSnapshot,
    toScreen: (Float, Float) -> Offset,
    metersToPx: (Float) -> Float,
    half: Float,
    cx: Float,
    cy: Float,
) {
    when (zone) {
        ZoneId.HOMESTEAD -> {
            // Valley River along East edge (x = 18.5 ± 2.6)
            val rivL = toScreen(HomesteadWorld.RIVER_CENTER_X - HomesteadWorld.RIVER_HALF_WIDTH, 29f)
            val rivW = metersToPx(HomesteadWorld.RIVER_HALF_WIDTH * 2.2f)
            drawRect(Color(0xFF1D6E96), topLeft = rivL, size = Size(rivW, half * 2f))
            // Puddle
            drawCircle(Color(0xFF3E6254), radius = metersToPx(1.8f), center = toScreen(HomesteadWorld.PUDDLE_X, HomesteadWorld.PUDDLE_Z))

            // Dirt paths connecting Farmhouse -> Farm -> Market & Town/Woods gates
            val roadColor = Color(0xFF6B533B)
            val roadW = metersToPx(2.2f)
            drawLine(roadColor, toScreen(-26f, 0f), toScreen(12f, 0f), strokeWidth = roadW)
            drawLine(roadColor, toScreen(0f, -12f), toScreen(0f, 25.5f), strokeWidth = roadW)
            drawLine(roadColor, toScreen(HomesteadWorld.FARMHOUSE_DOOR_X, HomesteadWorld.FARMHOUSE_DOOR_Z), toScreen(HomesteadWorld.MARKET_X, HomesteadWorld.MARKET_Z), strokeWidth = metersToPx(1.5f))

            // Farm Plot tiles (live state)
            val cellPx = metersToPx(HomesteadWorld.CELL_SIZE_METERS)
            for (gx in HomesteadWorld.GRID_MIN_X..HomesteadWorld.GRID_MAX_X) {
                for (gz in HomesteadWorld.GRID_MIN_Z..HomesteadWorld.GRID_MAX_Z) {
                    val (wx, wz) = HomesteadWorld.gridCenterWorld(gx, gz)
                    val center = toScreen(wx, wz)
                    val tile = snapshot.farmTiles["${gx}_$gz"]
                    val col = when {
                        tile == null || !tile.tilled -> Color(0xFF2D5B34).copy(alpha = 0.5f)
                        tile.readyToHarvest -> HarvestGold
                        tile.seedId != null -> EmeraldBright
                        tile.watered -> Color(0xFF3A5C82)
                        else -> Color(0xFF6A482A)
                    }
                    drawRect(col, topLeft = Offset(center.x - cellPx * 0.44f, center.y - cellPx * 0.44f), size = Size(cellPx * 0.88f, cellPx * 0.88f))
                }
            }

            // Building footprints
            drawFootprint(toScreen(HomesteadWorld.FARMHOUSE_X, HomesteadWorld.FARMHOUSE_Z), metersToPx(HomesteadWorld.FARMHOUSE_W), metersToPx(HomesteadWorld.FARMHOUSE_D), Color(0xFF8C5332))
            drawFootprint(toScreen(HomesteadWorld.GREENHOUSE_CENTER_X, HomesteadWorld.GREENHOUSE_CENTER_Z), metersToPx(6.8f), metersToPx(5.4f), if (snapshot.greenhouseRestored) Color(0xFF47B8A6) else Color(0xFF5D534B))
            drawFootprint(toScreen(HomesteadWorld.MARKET_X, HomesteadWorld.MARKET_Z), metersToPx(4.4f), metersToPx(2.6f), Color(0xFFD19338))
            if (snapshot.coopTier > 0) drawFootprint(toScreen(LivestockManager.COOP_X, LivestockManager.COOP_Z), metersToPx(4.5f), metersToPx(4.0f), Color(0xFFB36A42))
            if (snapshot.barnTier > 0) drawFootprint(toScreen(LivestockManager.BARN_X, LivestockManager.BARN_Z), metersToPx(8.5f), metersToPx(6.5f), Color(0xFFA63E34))
        }
        ZoneId.WILLOW_TOWN -> {
            // Southern Ocean Shore (z <= -18.5)
            val oceanTop = toScreen(-29f, -18.5f)
            drawRect(Color(0xFF1A5E8A), topLeft = oceanTop, size = Size(half * 2f, (cy + half) - oceanTop.y))
            // Town plaza & roads
            val stoneRoad = Color(0xFF63686E)
            drawLine(stoneRoad, toScreen(-25f, 0f), toScreen(25f, 0f), strokeWidth = metersToPx(3.6f))
            drawLine(stoneRoad, toScreen(0f, -18f), toScreen(0f, 25f), strokeWidth = metersToPx(3.6f))
            drawCircle(stoneRoad, radius = metersToPx(6.5f), center = toScreen(0f, 4f))
            // 6 real town buildings
            drawFootprint(toScreen(-13f, 11f), metersToPx(9f), metersToPx(6f), Color(0xFFD19338))   // Arthur
            drawFootprint(toScreen(12f, 10.5f), metersToPx(9.5f), metersToPx(6f), Color(0xFF8A5035)) // Garrick
            drawFootprint(toScreen(-13.5f, -10.5f), metersToPx(10f), metersToPx(6.5f), Color(0xFFD96459)) // Clinic
            drawFootprint(toScreen(13f, -10.5f), metersToPx(11f), metersToPx(6.5f), Color(0xFF7B573A))   // Tavern
            drawFootprint(toScreen(-2.5f, 15.5f), metersToPx(8.2f), metersToPx(5.5f), Color(0xFFA67449)) // Maya
            drawFootprint(toScreen(-19f, 2f), metersToPx(6.8f), metersToPx(5.2f), Color(0xFF9C5FA8))     // Lynda
        }
        ZoneId.MISTY_WOODS -> {
            val rivL = toScreen(16.5f, 29f)
            drawRect(Color(0xFF1C607B), topLeft = rivL, size = Size((cx + half) - rivL.x, half * 2f))
            val trail = Color(0xFF42543B)
            drawLine(trail, toScreen(0f, -25f), toScreen(0f, 25.5f), strokeWidth = metersToPx(2.4f))
            drawLine(trail, toScreen(-25f, 0f), toScreen(0f, 0f), strokeWidth = metersToPx(2.2f))
            drawFootprint(toScreen(0f, 10f), metersToPx(8f), metersToPx(6f), Color(0xFF767F77))
        }
        ZoneId.NORTHERN_PEAKS -> {
            drawCircle(Color(0xFF2ED9C3).copy(alpha = 0.72f), radius = metersToPx(ZoneWorldBuilder.HOT_SPRING_RADIUS), center = toScreen(ZoneWorldBuilder.HOT_SPRING_X, ZoneWorldBuilder.HOT_SPRING_Z))
            drawCircle(Color(0xFF1A5A82), radius = metersToPx(ZoneWorldBuilder.MOUNTAIN_LAKE_RADIUS), center = toScreen(ZoneWorldBuilder.MOUNTAIN_LAKE_X, ZoneWorldBuilder.MOUNTAIN_LAKE_Z))
            val snowPath = Color(0xFF6B7B85)
            drawLine(snowPath, toScreen(0f, -25f), toScreen(8f, 16f), strokeWidth = metersToPx(2.2f))
        }
        ZoneId.CAVERN -> {
            drawCircle(Color.White.copy(alpha = 0.08f), radius = half * 0.75f, center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
        }
    }
}

private fun DrawScope.drawFootprint(center: Offset, w: Float, h: Float, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1.dp.toPx()),
    )
}
