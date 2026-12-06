package com.example.simulation

import com.example.domain.ArtisanMachineJob
import com.example.domain.CropCatalog
import com.example.domain.CropQuality
import com.example.domain.FarmAnimalState
import com.example.domain.FarmTileState
import com.example.domain.FertilizerType
import com.example.domain.FruitTreeState
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.TimeState
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import kotlin.random.Random

data class OvernightFarmResult(
    val farmTiles: Map<String, FarmTileState>,
    val fruitTrees: List<FruitTreeState>,
    val worldNodes: List<WorldNode>,
    val machineJobs: List<ArtisanMachineJob> = emptyList(),
    val animals: List<FarmAnimalState> = emptyList(),
    val siloHay: Int = 0,
    val riverIceBroken: Boolean,
    val snowCoverAmount: Float,
    val extraBanner: String? = null,
)

class FarmSeasonManager {

    fun processOvernight(
        prevTime: TimeState,
        nextTime: TimeState,
        tiles: Map<String, FarmTileState>,
        trees: List<FruitTreeState>,
        nodes: List<WorldNode>,
        machineJobs: List<ArtisanMachineJob> = emptyList(),
        animals: List<FarmAnimalState> = emptyList(),
        siloHay: Int = 0,
        greenhouseRestored: Boolean = false,
    ): OvernightFarmResult {
        val isWinter = nextTime.season == Season.WINTER
        val isAutoWater = nextTime.weather.autoWaters
        val isHeatwave = nextTime.weather == WeatherType.HEATWAVE
        val snowCover = TimeManager.snowAmountFor(nextTime)

        val rng = Random(nextTime.year * 10000 + nextTime.season.ordinal * 100 + nextTime.day)

        val nextTiles = tiles.mapValues { (_, tile) ->
            val inGh = greenhouseRestored && HomesteadWorld.isGreenhouseCell(tile.gx, tile.gz)
            if (isWinter && !inGh) {
                tile.copy(
                    watered = false, frozen = tile.tilled, seedId = null,
                    growthDays = 0, readyToHarvest = false, isGiant = false,
                )
            } else {
                val sid = tile.seedId
                val species = CropCatalog.cropBySeed(sid)
                if (sid != null && species != null) {
                    if (!inGh && nextTime.season !in species.seasons) {
                        tile.copy(
                            frozen = false, watered = isAutoWater, seedId = null,
                            growthDays = 0, readyToHarvest = false, isGiant = false,
                        )
                    } else if (tile.watered && !tile.readyToHarvest) {
                        val gd = tile.growthDays + 1
                        tile.copy(
                            frozen = false, growthDays = gd,
                            watered = if (inGh) false else isAutoWater,
                            readyToHarvest = gd >= tile.maxGrowthDays,
                        )
                    } else {
                        tile.copy(frozen = false, watered = if (inGh) false else isAutoWater)
                    }
                } else {
                    tile.copy(
                        frozen = false,
                        watered = if (isHeatwave || inGh) false else isAutoWater && tile.tilled,
                    )
                }
            }
        }.toMutableMap()

        var extraBanner: String? = null
        if (!isWinter || greenhouseRestored) {
            val giantMerged = tryMergeGiantCrops(nextTiles, rng, allowOutdoor = !isWinter)
            if (giantMerged > 0) extraBanner = "A 3x3 plot merged into a Giant Crop!"
        }

        val nextTrees = trees.map { tree ->
            val species = CropCatalog.treeBySapling(tree.saplingId)
            val newAge = tree.ageDays + 1
            val inSeason = species != null && species.season == nextTime.season
            tree.copy(ageDays = newAge, fruitReady = newAge >= 28 && inSeason)
        }

        var workingNodes = nodes.map { n ->
            if (!n.isActive && nextTime.day >= n.respawnDay &&
                n.kind !in setOf(NodeKind.WILD_FLOWER, NodeKind.MEDICINAL_HERB, NodeKind.EDIBLE_MUSHROOM, NodeKind.TOXIC_MUSHROOM)
            ) {
                n.copy(hp = n.maxHp)
            } else if (n.kind in setOf(NodeKind.OAK_TREE, NodeKind.PINE_TREE) && n.scale < 0.9f) {
                val grownScale = (n.scale + 0.12f).coerceAtMost(1.0f)
                val grownHp = if (grownScale >= 0.9f) 4 else n.hp
                n.copy(scale = grownScale, hp = grownHp)
            } else n
        }.toMutableList()

        if (nextTime.weather == WeatherType.THUNDERSTORM) {
            val rodIdx = workingNodes.indexOfFirst { it.isActive && it.kind == NodeKind.LIGHTNING_ROD && !it.batteryReady }
            if (rodIdx >= 0) {
                workingNodes[rodIdx] = workingNodes[rodIdx].copy(batteryReady = true)
                extraBanner = extraBanner ?: "Lightning Rod captured storm bolt -> Battery Pack!"
            } else {
                val plantedKeys = nextTiles.entries.filter {
                    it.value.seedId != null && !it.value.isGiant && !HomesteadWorld.isGreenhouseCell(it.value.gx, it.value.gz)
                }.map { it.key }
                if (plantedKeys.isNotEmpty() && rng.nextFloat() < 0.35f) {
                    val struckKey = plantedKeys[rng.nextInt(plantedKeys.size)]
                    nextTiles[struckKey]?.let { struck ->
                        nextTiles[struckKey] = struck.copy(seedId = null, growthDays = 0, readyToHarvest = false)
                        extraBanner = extraBanner ?: "Lightning destroyed an unprotected crop!"
                    }
                }
            }
        }

        workingNodes = refreshSeasonalForaging(workingNodes, nextTime.season)
        val invMgr = InventoryManager()
        val (nextJobs, machineBanner) = MachineManager(invMgr).applySprinklersAndScarecrows(
            tiles = nextTiles, nodes = workingNodes, machineJobs = machineJobs,
            nextSeason = nextTime.season, nextWeather = nextTime.weather,
            nowTotalGameMinutes = nextTime.totalGameMinutes, rng = rng,
            greenhouseRestored = greenhouseRestored,
        )
        val (nextAnimals, nextHay, animalBanner) = LivestockManager(invMgr).processOvernight(
            animals = animals, siloHay = siloHay, nextSeason = nextTime.season, nextWeather = nextTime.weather,
        )
        val finalBanner = listOfNotNull(extraBanner, machineBanner, animalBanner).joinToString(" • ").ifBlank { null }

        return OvernightFarmResult(
            farmTiles = nextTiles, fruitTrees = nextTrees, worldNodes = workingNodes,
            machineJobs = nextJobs, animals = nextAnimals, siloHay = nextHay,
            riverIceBroken = false, snowCoverAmount = snowCover, extraBanner = finalBanner,
        )
    }

    private fun tryMergeGiantCrops(tiles: MutableMap<String, FarmTileState>, rng: Random, allowOutdoor: Boolean): Int {
        var merges = 0
        for (cx in -10..3) {
            for (cz in -1..4) {
                val inGh = HomesteadWorld.isGreenhouseCell(cx, cz)
                if (!allowOutdoor && !inGh) continue
                val center = tiles["${cx}_$cz"] ?: continue
                val sid = center.seedId ?: continue
                val species = CropCatalog.cropBySeed(sid) ?: continue
                if (!species.canBeGiant || !center.readyToHarvest || center.isGiant) continue

                val coords = (-1..1).flatMap { dx -> (-1..1).map { dz -> (cx + dx) to (cz + dz) } }
                val allReady = coords.all { (x, z) ->
                    val t = tiles["${x}_$z"]
                    t != null && t.seedId == sid && t.readyToHarvest && !t.isGiant
                }
                if (allReady && rng.nextFloat() < 0.25f) {
                    for ((x, z) in coords) {
                        val k = "${x}_$z"
                        val t = tiles[k] ?: continue
                        tiles[k] = if (x == cx && z == cz) t.copy(isGiant = true, readyToHarvest = true)
                        else t.copy(seedId = null, growthDays = 0, readyToHarvest = false, isGiant = false)
                    }
                    merges++
                }
            }
        }
        return merges
    }

    private fun refreshSeasonalForaging(nodes: List<WorldNode>, season: Season): MutableList<WorldNode> {
        val seasonalKinds = setOf(NodeKind.WILD_FLOWER, NodeKind.MEDICINAL_HERB, NodeKind.EDIBLE_MUSHROOM, NodeKind.TOXIC_MUSHROOM)
        val filtered = nodes.filterNot { it.kind in seasonalKinds }.toMutableList()
        when (season) {
            Season.SPRING -> {
                filtered += WorldNode("forage_fl_1", NodeKind.WILD_FLOWER, -13.0f, -2.0f, 1, 1)
                filtered += WorldNode("forage_fl_2", NodeKind.WILD_FLOWER, 10.0f, 7.5f, 1, 1)
                filtered += WorldNode("forage_hb_1", NodeKind.MEDICINAL_HERB, -8.5f, 11.0f, 1, 1)
                filtered += WorldNode("forage_hb_2", NodeKind.MEDICINAL_HERB, 6.2f, 14.5f, 1, 1)
            }
            Season.AUTUMN -> {
                filtered += WorldNode("forage_em_1", NodeKind.EDIBLE_MUSHROOM, -15.5f, -3.5f, 1, 1)
                filtered += WorldNode("forage_em_2", NodeKind.EDIBLE_MUSHROOM, -6.5f, 13.5f, 1, 1)
                filtered += WorldNode("forage_tm_1", NodeKind.TOXIC_MUSHROOM, 9.5f, 10.5f, 1, 1)
                filtered += WorldNode("forage_tm_2", NodeKind.TOXIC_MUSHROOM, -18.0f, 8.5f, 1, 1)
            }
            else -> {}
        }
        return filtered
    }

    fun rollCropQuality(fertilizer: FertilizerType, rng: Random = Random.Default): CropQuality {
        val r = rng.nextFloat()
        return when (fertilizer) {
            FertilizerType.QUALITY -> when {
                r < 0.08f -> CropQuality.IRIDIUM
                r < 0.43f -> CropQuality.GOLD
                r < 0.72f -> CropQuality.SILVER
                else -> CropQuality.NORMAL
            }
            FertilizerType.BASIC -> when {
                r < 0.03f -> CropQuality.IRIDIUM
                r < 0.18f -> CropQuality.GOLD
                r < 0.48f -> CropQuality.SILVER
                else -> CropQuality.NORMAL
            }
            else -> when {
                r < 0.01f -> CropQuality.IRIDIUM
                r < 0.07f -> CropQuality.GOLD
                r < 0.22f -> CropQuality.SILVER
                else -> CropQuality.NORMAL
            }
        }
    }
}
