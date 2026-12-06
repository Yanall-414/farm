package com.example.simulation

import com.example.domain.AnimalSpecies
import com.example.domain.AudioCue
import com.example.domain.BuildingKind
import com.example.domain.FarmAnimalState
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemDatabase
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.ToolType
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class BuildingCostSpec(
    val gold: Int,
    val wood: Int,
    val stone: Int,
    val capacity: Int,
)

class LivestockManager(
    private val inventoryManager: InventoryManager,
) {
    companion object {
        const val COOP_X = -15.0f
        const val COOP_Z = -17.5f
        const val BARN_X = 2.0f
        const val BARN_Z = -18.0f
        const val SILO_X = -5.0f
        const val SILO_Z = -18.5f
        const val RANCH_SIGN_X = -2.2f
        const val RANCH_SIGN_Z = -15.2f
        const val MAX_SILO_HAY = 240
    }

    fun buildingCost(kind: BuildingKind, nextTier: Int): BuildingCostSpec? = when (kind) {
        BuildingKind.COOP -> when (nextTier) {
            1 -> BuildingCostSpec(4000, 300, 100, 4)
            2 -> BuildingCostSpec(10000, 400, 150, 8)
            3 -> BuildingCostSpec(20000, 500, 200, 12)
            else -> null
        }
        BuildingKind.BARN -> when (nextTier) {
            1 -> BuildingCostSpec(6000, 350, 150, 4)
            2 -> BuildingCostSpec(12000, 450, 200, 8)
            3 -> BuildingCostSpec(25000, 550, 300, 12)
            else -> null
        }
        BuildingKind.SILO -> if (nextTier == 1) BuildingCostSpec(250, 60, 40, MAX_SILO_HAY) else null
    }

    fun coopCapacity(tier: Int): Int = (tier.coerceIn(0, 3)) * 4
    fun barnCapacity(tier: Int): Int = (tier.coerceIn(0, 3)) * 4

    fun buildOrUpgrade(snap: GameStateSnapshot, kind: BuildingKind): Pair<GameStateSnapshot, Int>? {
        val nextTier = when (kind) {
            BuildingKind.COOP -> snap.coopTier + 1
            BuildingKind.BARN -> snap.barnTier + 1
            BuildingKind.SILO -> if (snap.siloBuilt) return null else 1
        }
        val spec = buildingCost(kind, nextTier) ?: return null
        if (snap.gold < spec.gold) return null
        if (inventoryManager.countItem(snap.slots, "wood") < spec.wood) return null
        if (inventoryManager.countItem(snap.slots, "stone") < spec.stone) return null

        var slots = inventoryManager.removeItem(snap.slots, "wood", spec.wood).first
        slots = inventoryManager.removeItem(slots, "stone", spec.stone).first

        var nodes = snap.worldNodes
        val (nodeKind, nodeId, bx, bz) = when (kind) {
            BuildingKind.COOP -> Quadruple(NodeKind.COOP_BUILDING, "coop_building", COOP_X, COOP_Z)
            BuildingKind.BARN -> Quadruple(NodeKind.BARN_BUILDING, "barn_building", BARN_X, BARN_Z)
            BuildingKind.SILO -> Quadruple(NodeKind.SILO_BUILDING, "silo_building", SILO_X, SILO_Z)
        }
        if (nodes.none { it.kind == nodeKind }) {
            nodes = nodes + WorldNode(nodeId, nodeKind, bx, bz, 999, 999, scale = 1f)
        }

        val updated = snap.copy(
            gold = snap.gold - spec.gold,
            slots = slots,
            worldNodes = nodes,
            coopTier = if (kind == BuildingKind.COOP) nextTier else snap.coopTier,
            barnTier = if (kind == BuildingKind.BARN) nextTier else snap.barnTier,
            siloBuilt = snap.siloBuilt || kind == BuildingKind.SILO,
            statusBanner = "${kind.displayName} Tier $nextTier constructed on Homestead!",
        )
        return updated to spec.gold
    }

    fun buyAnimal(snap: GameStateSnapshot, species: AnimalSpecies): Pair<GameStateSnapshot, Int>? {
        if (snap.gold < species.buyPrice) return null
        val cap = if (species.building == BuildingKind.COOP) coopCapacity(snap.coopTier) else barnCapacity(snap.barnTier)
        val currentCount = snap.animals.count { it.species.building == species.building }
        if (currentCount >= cap) return null

        val idx = snap.animals.size + 1
        val baseX = if (species.building == BuildingKind.COOP) COOP_X + 2.5f else BARN_X - 2.0f
        val baseZ = -13.2f + (idx % 3) * 0.9f
        val safe = ZoneWorldBuilder.resolveCollision(
            ZoneId.HOMESTEAD, baseX + ((idx % 4) - 1.5f) * 1.1f, baseZ,
            snap.worldNodes, snap.farmTiles, snap.fruitTrees, radius = 0.45f,
            greenhouseRestored = snap.greenhouseRestored,
        )
        val animal = FarmAnimalState(
            id = "anim_${species.name.lowercase()}_${System.currentTimeMillis() % 100000}_$idx",
            species = species, name = "${species.displayName} #$idx",
            x = safe.first, z = safe.second,
        )
        val next = snap.copy(
            gold = snap.gold - species.buyPrice,
            animals = snap.animals + animal,
            statusBanner = "Welcomed ${animal.name} to your ${species.building.displayName}!",
        )
        return next to species.buyPrice
    }

    fun depositHayToSilo(snap: GameStateSnapshot): GameStateSnapshot? {
        if (!snap.siloBuilt || snap.siloHay >= MAX_SILO_HAY) return null
        val owned = inventoryManager.countItem(snap.slots, "hay")
        if (owned <= 0) return null
        val toAdd = minOf(owned, MAX_SILO_HAY - snap.siloHay)
        val (nextSlots, _) = inventoryManager.removeItem(snap.slots, "hay", toAdd)
        return snap.copy(
            slots = nextSlots,
            siloHay = snap.siloHay + toAdd,
            statusBanner = "Stored +$toAdd Hay in Silo (${snap.siloHay + toAdd}/$MAX_SILO_HAY)",
        )
    }

    fun feedAllAnimals(snap: GameStateSnapshot): GameStateSnapshot {
        var hayInSilo = snap.siloHay
        var workingSlots = snap.slots
        var fedCount = 0
        val nextAnimals = snap.animals.map { a ->
            if (a.fedToday) a
            else if (hayInSilo > 0) { hayInSilo--; fedCount++; a.copy(fedToday = true) }
            else if (inventoryManager.countItem(workingSlots, "hay") > 0) {
                workingSlots = inventoryManager.removeItem(workingSlots, "hay", 1).first
                fedCount++; a.copy(fedToday = true)
            } else a
        }
        return snap.copy(
            slots = workingSlots, siloHay = hayInSilo, animals = nextAnimals,
            statusBanner = if (fedCount > 0) "Fed $fedCount animal(s)!" else "All animals fed or need Hay!",
        )
    }

    fun interactWithAnimal(snap: GameStateSnapshot, animalId: String): ActionOutcome? {
        val animal = snap.animals.firstOrNull { it.id == animalId } ?: return null
        var workingSlots = snap.slots
        var updatedAnimal = animal
        val messages = mutableListOf<String>()
        val popups = mutableListOf<WorldPopupEffect>()
        val ay = HomesteadWorld.terrainHeightAt(animal.x, animal.z, ZoneId.HOMESTEAD)

        if (!animal.pettedToday) {
            val nextHearts = (animal.hearts + 1).coerceAtMost(5)
            updatedAnimal = updatedAnimal.copy(pettedToday = true, hearts = nextHearts)
            messages += "Petted ${animal.name} (♥ $nextHearts/5)"
            popups += WorldPopupEffect(animal.x, ay + 1.4f, animal.z, "♥ +1", 0xFFFF5268)
        }

        if (animal.productReady) {
            val reqTool = animal.species.collectionTool
            val hasTool = when (reqTool) {
                ToolType.MILK_PAIL -> workingSlots.any { it.itemId == "milk_pail" }
                ToolType.SHEARS -> workingSlots.any { it.itemId == "shears" }
                else -> true
            }
            if (!hasTool) {
                val toolName = if (reqTool == ToolType.MILK_PAIL) "Milk Pail" else "Shears"
                val nextAnimals = snap.animals.map { if (it.id == animalId) updatedAnimal else it }
                return ActionOutcome(
                    snapshot = snap.copy(animals = nextAnimals, statusBanner = "Buy $toolName in Ranch Shop to collect from ${animal.name}!"),
                    popups = popups, bannerDurationSec = 2.6f,
                )
            }
            val itemId = if (animal.largeProduct) animal.species.largeProduceId else animal.species.produceId
            val (afterAdd, added) = inventoryManager.addItem(workingSlots, itemId, 1)
            if (!added) return ActionOutcome(snap.copy(statusBanner = "Backpack full!"), bannerDurationSec = 2.2f)
            workingSlots = afterAdd
            updatedAnimal = updatedAnimal.copy(productReady = false, largeProduct = false, daysSinceProduce = 0)
            val prodName = ItemDatabase.get(itemId)?.name ?: itemId
            messages += "Collected $prodName!"
            popups += WorldPopupEffect(animal.x, ay + 1.7f, animal.z, "+1 $prodName", 0xFFE9AE38)
        }

        val nextAnimals = snap.animals.map { if (it.id == animalId) updatedAnimal else it }
        return ActionOutcome(
            snapshot = snap.copy(
                slots = workingSlots, animals = nextAnimals,
                statusBanner = messages.joinToString(" • ").ifBlank { "${animal.name} (${if (animal.fedToday) "Fed" else "Hungry"})" },
            ),
            cues = listOf(AudioCue.UI_TAP to true), popups = popups, bannerDurationSec = 2.6f,
        )
    }

    fun tickAnimals(snap: GameStateSnapshot, dtSec: Float): List<FarmAnimalState> {
        if (snap.activeZone != ZoneId.HOMESTEAD || snap.animals.isEmpty()) return snap.animals
        val isPastureWeather = snap.time.season != Season.WINTER &&
            snap.time.weather !in setOf(WeatherType.RAINY, WeatherType.THUNDERSTORM, WeatherType.BLIZZARD)
        val daytime = snap.time.minuteOfDay in 420f..1140f
        val holdingHay = snap.selectedItemDef?.id == "hay"

        return snap.animals.mapIndexed { idx, a ->
            val grazed = a.fedToday || (isPastureWeather && daytime)
            val pDx = snap.playerX - a.x
            val pDz = snap.playerZ - a.z
            val playerDist = sqrt(pDx * pDx + pDz * pDz)

            if (holdingHay && playerDist in 1.25f..6.8f) {
                // Eagerly follow the player holding Hay
                val spd = 1.45f * dtSec
                val nx = a.x + (pDx / playerDist) * minOf(spd, playerDist - 1.1f)
                val nz = a.z + (pDz / playerDist) * minOf(spd, playerDist - 1.1f)
                val resolved = ZoneWorldBuilder.resolveCollision(
                    ZoneId.HOMESTEAD, nx, nz, snap.worldNodes, snap.farmTiles, snap.fruitTrees,
                    radius = 0.35f, greenhouseRestored = snap.greenhouseRestored,
                )
                val yaw = Math.toDegrees(atan2(pDx.toDouble(), pDz.toDouble())).toFloat()
                return@mapIndexed a.copy(x = resolved.first, z = resolved.second, yawDeg = yaw, fedToday = grazed)
            } else if (playerDist <= 3.2f) {
                // Curiously pause grazing and face the player
                val lookYaw = Math.toDegrees(atan2(pDx.toDouble(), pDz.toDouble())).toFloat()
                return@mapIndexed a.copy(yawDeg = lookYaw, fedToday = grazed)
            }

            val anchorX = if (a.species.building == BuildingKind.COOP) COOP_X + 2.4f else BARN_X - 2.4f
            val anchorZ = -13.0f + (idx % 3) * 0.9f
            val t = snap.time.minuteOfDay * 0.08f + idx * 1.9f
            // Natural grazing pause cycles
            if (sin((t * 1.3f).toDouble()) > 0.35) {
                return@mapIndexed a.copy(fedToday = grazed)
            }
            val targetX = (anchorX + sin(t.toDouble()).toFloat() * 2.2f).coerceIn(-17.5f, 6.5f)
            val targetZ = (anchorZ + cos((t * 0.7f).toDouble()).toFloat() * 1.2f).coerceIn(-14.5f, -11.5f)
            val dx = targetX - a.x; val dz = targetZ - a.z
            val d = sqrt(dx * dx + dz * dz)
            if (d > 0.15f) {
                val spd = 0.78f * dtSec
                val nx = a.x + (dx / d) * minOf(spd, d)
                val nz = a.z + (dz / d) * minOf(spd, d)
                val resolved = ZoneWorldBuilder.resolveCollision(
                    ZoneId.HOMESTEAD, nx, nz, snap.worldNodes, snap.farmTiles, snap.fruitTrees,
                    radius = 0.35f, greenhouseRestored = snap.greenhouseRestored,
                )
                val yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                a.copy(x = resolved.first, z = resolved.second, yawDeg = yaw, fedToday = grazed)
            } else {
                a.copy(fedToday = grazed)
            }
        }
    }

    fun processOvernight(
        animals: List<FarmAnimalState>,
        siloHay: Int,
        nextSeason: Season,
        nextWeather: WeatherType,
    ): Triple<List<FarmAnimalState>, Int, String?> {
        var remainingHay = siloHay
        var producedCount = 0
        val outdoorSunny = nextSeason != Season.WINTER &&
            nextWeather !in setOf(WeatherType.RAINY, WeatherType.THUNDERSTORM, WeatherType.BLIZZARD)
        val nextList = animals.map { a ->
            var wasFed = a.fedToday
            if (!wasFed && remainingHay > 0) { remainingHay--; wasFed = true }
            val nextAge = a.ageDays + 1
            val mature = nextAge >= a.species.matureDays
            var prodReady = a.productReady
            var largeProd = a.largeProduct
            var daysSince = a.daysSinceProduce + 1

            if (wasFed && mature && !prodReady && daysSince >= a.species.produceIntervalDays) {
                val pigCanForage = a.species != AnimalSpecies.PIG || outdoorSunny
                if (pigCanForage) {
                    prodReady = true; producedCount++
                    largeProd = a.hearts >= 3 && Random.nextFloat() < (a.hearts * 0.14f)
                    daysSince = 0
                }
            }
            a.copy(
                ageDays = nextAge, daysSinceProduce = daysSince, fedToday = false,
                pettedToday = false, productReady = prodReady, largeProduct = largeProd,
            )
        }
        val note = if (producedCount > 0) "$producedCount animal product(s) ready!" else null
        return Triple(nextList, remainingHay, note)
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
