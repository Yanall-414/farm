package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.CropQuality
import com.example.domain.FishSpecies
import com.example.domain.FishingMiniGameState
import com.example.domain.GameStateSnapshot
import com.example.domain.HudModal
import com.example.domain.NodeKind
import com.example.domain.ProjectileArrow
import com.example.domain.RanchAndFishCatalog
import com.example.domain.ToolType
import com.example.domain.WaterBody
import com.example.domain.WeatherType
import com.example.domain.WildCreatureEntity
import com.example.domain.WildlifeKind
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.random.Random

class FishingAndHuntManager(
    private val inventoryManager: InventoryManager,
) {
    fun detectWaterBody(snap: GameStateSnapshot): WaterBody? = when (snap.activeZone) {
        ZoneId.HOMESTEAD -> if (abs(snap.playerX - HomesteadWorld.RIVER_CENTER_X) <= HomesteadWorld.RIVER_HALF_WIDTH + 2.4f) WaterBody.RIVER else null
        ZoneId.WILLOW_TOWN -> if (snap.playerZ <= -16.0f) WaterBody.OCEAN_SHORE else null
        ZoneId.MISTY_WOODS -> if (snap.playerX >= 11.5f) WaterBody.RIVER else null
        ZoneId.NORTHERN_PEAKS -> if (ZoneWorldBuilder.isNearMountainLake(snap.activeZone, snap.playerX, snap.playerZ)) WaterBody.MOUNTAIN_LAKE else null
        ZoneId.CAVERN -> if (snap.nodesForActiveZone().any { it.kind == NodeKind.FISHING_SPOT && snap.distanceTo(it.x, it.z) <= 3.4f }) WaterBody.CAVERN_POOL else null
    }

    fun startFishing(snap: GameStateSnapshot, body: WaterBody): ActionOutcome {
        val rodId = snap.selectedItemDef?.takeIf { it.toolType == ToolType.FISHING_ROD }?.id
            ?: return ActionOutcome(snap.copy(statusBanner = "Equip a Fishing Rod in your hotbar!"), bannerDurationSec = 2.4f)
        var workingSlots = snap.slots
        val supportsBait = rodId == "rod_fiberglass" || rodId == "rod_iridium"
        val hasBait = supportsBait && inventoryManager.countItem(workingSlots, "fish_bait") > 0
        if (hasBait) workingSlots = inventoryManager.removeItem(workingSlots, "fish_bait", 1).first
        val hasTackle = rodId == "rod_iridium" && inventoryManager.countItem(workingSlots, "trap_bobber") > 0

        val fish = pickFishForConditions(snap, body, hasBait)
        val barH = when (rodId) {
            "rod_iridium" -> 0.35f
            "rod_fiberglass" -> 0.29f
            else -> 0.24f
        }
        val state = FishingMiniGameState(
            waterBody = body, targetFish = fish, rodItemId = rodId,
            hasBait = hasBait, hasTackle = hasTackle, barHeight = barH,
        )
        return ActionOutcome(
            snapshot = snap.copy(slots = workingSlots, fishingGame = state, activeModal = HudModal.FISHING),
            cues = listOf(AudioCue.FISH_SPLASH to true),
            openModal = HudModal.FISHING,
        )
    }

    private fun pickFishForConditions(snap: GameStateSnapshot, body: WaterBody, hasBait: Boolean): FishSpecies {
        val isRainy = snap.time.weather in setOf(WeatherType.RAINY, WeatherType.THUNDERSTORM)
        val hour24 = ((snap.time.minuteOfDay.toInt() % 1440) / 60).coerceIn(0, 23)
        val candidates = RanchAndFishCatalog.fishSpecies.filter { f ->
            if (f.waterBody != body) return@filter false
            if (snap.time.season !in f.seasons) return@filter false
            if (f.requiresRain && !isRainy) return@filter false
            if (hour24 !in f.minHour24..f.maxHour24) return@filter false
            when (f.id) {
                "fish_ice_pip" -> snap.cavernFloor >= 15
                "fish_void_salmon" -> snap.cavernFloor >= 30
                "fish_lava_eel" -> snap.cavernFloor >= 45
                else -> true
            }
        }
        val pool = candidates.ifEmpty { RanchAndFishCatalog.fishSpecies.filter { it.waterBody == body } }
        return if (hasBait && pool.size > 1 && Random.nextFloat() < 0.55f) {
            pool.sortedByDescending { it.basePrice }.take((pool.size + 1) / 2).random()
        } else pool.random()
    }

    fun tickMiniGame(game: FishingMiniGameState, dtSec: Float): FishingMiniGameState {
        var timer = game.fishTimerSec - dtSec
        var target = game.fishTarget
        if (timer <= 0f) {
            timer = (0.45f + (1f - game.targetFish.difficulty) * 0.9f).coerceIn(0.35f, 1.4f)
            val swing = 0.25f + game.targetFish.difficulty * 0.55f
            target = (game.fishPos + (Random.nextFloat() * 2f - 1f) * swing).coerceIn(0.07f, 0.93f)
        }
        val moveRate = 0.55f + game.targetFish.difficulty * 1.15f
        val nextFishPos = if (target > game.fishPos) minOf(target, game.fishPos + moveRate * dtSec)
        else maxOf(target, game.fishPos - moveRate * dtSec)

        var nextVel = game.barVel + (if (game.isReeling) 2.5f else -1.8f) * dtSec
        nextVel = nextVel.coerceIn(-1.15f, 1.15f)
        var nextBar = game.barPos + nextVel * dtSec
        val maxBar = 1f - game.barHeight
        if (nextBar <= 0f) { nextBar = 0f; nextVel = 0f }
        else if (nextBar >= maxBar) { nextBar = maxBar; nextVel = 0f }

        val inside = nextFishPos in nextBar..(nextBar + game.barHeight)
        val deltaProg = if (inside) 0.34f * dtSec else -(if (game.hasTackle) 0.11f else 0.22f) * dtSec
        return game.copy(
            fishPos = nextFishPos, fishTarget = target, fishTimerSec = timer,
            barPos = nextBar, barVel = nextVel, progress = (game.progress + deltaProg).coerceIn(0f, 1f),
        )
    }

    fun finishMiniGame(snap: GameStateSnapshot, won: Boolean): ActionOutcome {
        val game = snap.fishingGame ?: return ActionOutcome(snap.copy(activeModal = HudModal.NONE))
        if (!won) {
            return ActionOutcome(
                snapshot = snap.copy(fishingGame = null, activeModal = HudModal.NONE, statusBanner = "${game.targetFish.name} slipped off the hook!"),
                bannerDurationSec = 2.4f,
            )
        }
        val quality = when {
            game.rodItemId == "rod_iridium" -> CropQuality.GOLD
            game.hasBait -> CropQuality.SILVER
            else -> CropQuality.NORMAL
        }
        val (nextSlots, added) = inventoryManager.addItem(snap.slots, game.targetFish.id, 1, quality)
        val py = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ, snap.activeZone)
        val banner = if (added) "Caught ${game.targetFish.name} (${game.targetFish.basePrice} G)!" else "Backpack full — released fish!"
        return ActionOutcome(
            snapshot = snap.copy(slots = nextSlots, fishingGame = null, activeModal = HudModal.NONE, statusBanner = banner),
            cues = listOf(AudioCue.FISH_SPLASH to true),
            popups = if (added) listOf(WorldPopupEffect(snap.playerX, py + 1.8f, snap.playerZ, "+1 ${game.targetFish.name}", 0xFF42D7F5)) else emptyList(),
            bannerDurationSec = 3.0f,
        )
    }

    fun spawnWildlifeForZone(zone: ZoneId, absDay: Int): List<WildCreatureEntity> {
        val rng = Random(zone.ordinal * 409 + absDay * 17)
        val specs = when (zone) {
            ZoneId.MISTY_WOODS -> listOf(
                WildlifeKind.DEER, WildlifeKind.DEER, WildlifeKind.DEER,
                WildlifeKind.WILD_RABBIT, WildlifeKind.WILD_RABBIT, WildlifeKind.WILD_RABBIT,
                WildlifeKind.WOLF, WildlifeKind.WOLF,
            )
            ZoneId.NORTHERN_PEAKS -> listOf(
                WildlifeKind.DEER, WildlifeKind.DEER,
                WildlifeKind.WILD_RABBIT, WildlifeKind.WILD_RABBIT,
                WildlifeKind.WOLF, WildlifeKind.WOLF, WildlifeKind.WOLF,
            )
            else -> return emptyList()
        }
        return specs.mapIndexed { idx, kind ->
            val rawX = (rng.nextFloat() - 0.5f) * 30f
            val rawZ = (rng.nextFloat() - 0.5f) * 28f
            val safe = ZoneWorldBuilder.resolveCollision(zone, rawX, rawZ, emptyList(), radius = 0.55f)
            WildCreatureEntity(
                id = "wild_${zone.name.lowercase()}_${kind.name.lowercase()}_$idx",
                zone = zone, kind = kind, x = safe.first, z = safe.second,
                yawDeg = rng.nextFloat() * 360f, hp = kind.maxHp, maxHp = kind.maxHp,
            )
        }
    }

    fun attackWildlifeMelee(snap: GameStateSnapshot, recalculate: (GameStateSnapshot) -> GameStateSnapshot): ActionOutcome? {
        val def = snap.selectedItemDef ?: return null
        if (def.toolType != ToolType.WEAPON || snap.wildlife.none { it.isAlive }) return null
        val target = snap.wildlife.firstOrNull { it.isAlive && snap.distanceTo(it.x, it.z) <= def.weaponRange + 0.5f } ?: return null
        val dmg = Random.nextInt(def.weaponMinDmg, def.weaponMaxDmg + 1)
        val newHp = (target.hp - dmg).coerceAtLeast(0)
        var slots = snap.slots
        val ty = HomesteadWorld.terrainHeightAt(target.x, target.z, snap.activeZone)
        val popups = mutableListOf(WorldPopupEffect(target.x, ty + 1.3f, target.z, "-$dmg", 0xFFF06458))
        if (newHp == 0) slots = grantHuntLoot(slots, target, ty, popups)
        val nextList = snap.wildlife.map { if (it.id == target.id) it.copy(hp = newHp, hitFlashSec = 0.22f) else it }
        return ActionOutcome(
            snapshot = recalculate(snap.copy(slots = slots, wildlife = nextList)),
            spatialCue = Triple(AudioCue.MONSTER_HIT, target.x, target.z),
            impact = ImpactEvent(target.x, ty + 0.8f, target.z, 0.96f, 0.35f, 0.35f, 12, 0.12f),
            popups = popups, triggerSwing = true,
        )
    }

    data class HuntTickResult(
        val wildlife: List<WildCreatureEntity>,
        val arrows: List<ProjectileArrow>,
        val slots: List<com.example.domain.InventorySlot>,
        val playerDamageTaken: Float,
        val popups: List<WorldPopupEffect>,
        val hitCue: Triple<AudioCue, Float, Float>?,
    )

    fun tickWildlifeAndArrows(snap: GameStateSnapshot, dtSec: Float): HuntTickResult {
        if (snap.activeZone !in setOf(ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS)) {
            return HuntTickResult(emptyList(), emptyList(), snap.slots, 0f, emptyList(), null)
        }
        var slots = snap.slots
        val popups = mutableListOf<WorldPopupEffect>()
        var hitCue: Triple<AudioCue, Float, Float>? = null
        val zoneNodes = snap.nodesForActiveZone()
        val working = snap.wildlife.map { w ->
            if (!w.isAlive) w else w.copy(
                hitFlashSec = (w.hitFlashSec - dtSec).coerceAtLeast(0f),
                attackCooldownSec = (w.attackCooldownSec - dtSec).coerceAtLeast(0f),
            )
        }.toMutableList()

        val remainingArrows = mutableListOf<ProjectileArrow>()
        for (arr in snap.activeArrows) {
            val nx = arr.x + arr.vx * dtSec; val nz = arr.z + arr.vz * dtSec; val nl = arr.lifeSec - dtSec
            if (nl <= 0f || nx !in -28.5f..28.5f || nz !in -28.5f..28.5f) continue
            val hitIdx = working.indexOfFirst { w -> w.isAlive && sqrt((w.x - nx) * (w.x - nx) + (w.z - nz) * (w.z - nz)) <= 0.95f }
            if (hitIdx >= 0) {
                val w = working[hitIdx]
                val wy = HomesteadWorld.terrainHeightAt(w.x, w.z, snap.activeZone)
                val newHp = (w.hp - arr.damage).coerceAtLeast(0)
                popups += WorldPopupEffect(w.x, wy + 1.4f, w.z, "-${arr.damage}", 0xFFF06458)
                hitCue = Triple(AudioCue.MONSTER_HIT, w.x, w.z)
                if (newHp == 0) slots = grantHuntLoot(slots, w, wy, popups)
                working[hitIdx] = w.copy(hp = newHp, hitFlashSec = 0.22f)
            } else remainingArrows += arr.copy(x = nx, z = nz, lifeSec = nl)
        }

        var dmgTaken = 0f
        val py = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ, snap.activeZone)
        for (i in working.indices) {
            val w = working[i]
            if (!w.isAlive) continue
            val dx = snap.playerX - w.x; val dz = snap.playerZ - w.z
            val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            if (w.kind.isAggressive && dist <= 9.5f) {
                val yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                if (dist > 1.35f) {
                    val resolved = ZoneWorldBuilder.resolveCollision(
                        snap.activeZone, w.x + (dx / dist) * w.kind.moveSpeed * dtSec, w.z + (dz / dist) * w.kind.moveSpeed * dtSec,
                        zoneNodes, radius = 0.42f,
                    )
                    working[i] = w.copy(x = resolved.first, z = resolved.second, yawDeg = yaw)
                } else if (w.attackCooldownSec <= 0f) {
                    val mitigated = w.kind.attackDamage * (1f - snap.armorReductionFraction)
                    dmgTaken += mitigated
                    popups += WorldPopupEffect(snap.playerX, py + 1.8f, snap.playerZ, "-${mitigated.toInt()} HP", 0xFFFF453A)
                    hitCue = Triple(AudioCue.MONSTER_HIT, w.x, w.z)
                    working[i] = w.copy(yawDeg = yaw, attackCooldownSec = 1.55f)
                }
            } else if (!w.kind.isAggressive && dist <= 7.5f) {
                val yaw = Math.toDegrees(atan2((-dx).toDouble(), (-dz).toDouble())).toFloat()
                val resolved = ZoneWorldBuilder.resolveCollision(
                    snap.activeZone, w.x - (dx / dist) * w.kind.moveSpeed * dtSec, w.z - (dz / dist) * w.kind.moveSpeed * dtSec,
                    zoneNodes, radius = 0.38f,
                )
                working[i] = w.copy(x = resolved.first, z = resolved.second, yawDeg = yaw)
            }
        }
        return HuntTickResult(working, remainingArrows, slots, dmgTaken, popups, hitCue)
    }

    private fun grantHuntLoot(
        slots: List<com.example.domain.InventorySlot>,
        w: WildCreatureEntity,
        wy: Float,
        popups: MutableList<WorldPopupEffect>,
    ): List<com.example.domain.InventorySlot> {
        var cur = slots
        val res1 = inventoryManager.addItem(cur, "raw_meat", w.kind.meatDrop)
        if (res1.second) { cur = res1.first; popups += WorldPopupEffect(w.x, wy + 1.7f, w.z, "+${w.kind.meatDrop} Raw Meat", 0xFFE9AE38) }
        val res2 = inventoryManager.addItem(cur, "animal_pelt", w.kind.peltDrop)
        if (res2.second) { cur = res2.first; popups += WorldPopupEffect(w.x, wy + 2.0f, w.z, "+${w.kind.peltDrop} Pelt", 0xFFB87642) }
        return cur
    }
}
