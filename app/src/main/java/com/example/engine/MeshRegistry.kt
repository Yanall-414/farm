package com.example.engine

import com.example.domain.ZoneId

/**
 * Asset-swappable MeshProvider + lazy GPU mesh registry.
 * Future external .glb/.obj loaders plug into customProviders by meshId.
 */
fun interface MeshProvider {
    fun provide(meshId: String): MeshData?
}

class MeshRegistry(
    private val customProvider: MeshProvider = MeshProvider { null },
) {
    private val gpuMeshes = HashMap<String, GpuMesh>(64)

    fun getOrBuild(meshId: String): GpuMesh {
        gpuMeshes[meshId]?.let { return it }
        val data = customProvider.provide(meshId) ?: buildProcedural(meshId)
        return GpuMesh(data).also { gpuMeshes[meshId] = it }
    }

    private fun buildProcedural(meshId: String): MeshData = when (meshId) {
        "terrain_homestead" -> MeshBuilder.buildHomesteadTerrain()
        "terrain_town" -> CavernMeshBuilder.buildZoneTerrain(ZoneId.WILLOW_TOWN)
        "terrain_woods" -> CavernMeshBuilder.buildZoneTerrain(ZoneId.MISTY_WOODS)
        "terrain_peaks" -> CavernMeshBuilder.buildZoneTerrain(ZoneId.NORTHERN_PEAKS)
        "terrain_cavern" -> CavernMeshBuilder.buildZoneTerrain(ZoneId.CAVERN)
        "water_river" -> MeshBuilder.buildRiverWater()
        "farmhouse_body" -> MeshBuilder.buildFarmhouseBody()
        "farmhouse_roof" -> MeshBuilder.buildFarmhouseRoof()
        "farmhouse_trim" -> MeshBuilder.buildDoorAndWindows()
        "town_shop" -> CavernMeshBuilder.buildTownHallBuilding(9.0f, 6.0f, 4.6f)
        "town_large" -> CavernMeshBuilder.buildTownHallBuilding(10.8f, 6.5f, 5.4f)
        "garrick_anvil" -> CavernMeshBuilder.buildAnvilForge()
        "well" -> MeshBuilder.buildWell()
        "shipping_bin" -> MeshBuilder.buildShippingBin()
        "market_stall" -> MeshBuilder.buildMarketStall()
        "tree_trunk" -> MeshBuilder.buildTreeTrunk()
        "oak_canopy" -> MeshBuilder.buildOakCanopy()
        "pine_canopy" -> MeshBuilder.buildPineCanopy()
        "maple_canopy" -> CavernMeshBuilder.buildMapleCanopy()
        "tapper" -> CavernMeshBuilder.buildTapper()
        "furnace" -> CavernMeshBuilder.buildFurnace()
        "portal_gate" -> CavernMeshBuilder.buildPortalGate()
        "ruin_pillar" -> CavernMeshBuilder.buildRuinPillar()
        "cave_walls" -> CavernMeshBuilder.buildCaveWalls()
        "cave_crystal" -> CavernMeshBuilder.buildCaveCrystal()
        "cave_ladder" -> CavernMeshBuilder.buildCaveLadder()
        "boulder" -> MeshBuilder.buildBoulder()
        "tent" -> MeshBuilder.buildCampingTent()
        "campfire" -> MeshBuilder.buildCampfire()
        "farm_tile" -> MeshBuilder.buildFarmTile()
        "crop_sprout" -> MeshBuilder.buildCropStage(0.22f)
        "crop_mid" -> MeshBuilder.buildCropStage(0.38f)
        "crop_mature" -> MeshBuilder.buildCropStage(0.55f)
        "crop_trellis" -> CropMeshBuilder.buildTrellisCrop()
        "crop_tall" -> CropMeshBuilder.buildTallCrop()
        "crop_giant" -> CropMeshBuilder.buildGiantCrop()
        "fruit_tree_sapling" -> CropMeshBuilder.buildFruitTreeSapling()
        "fruit_tree_mature" -> CropMeshBuilder.buildFruitTreeMature()
        "lightning_rod" -> CropMeshBuilder.buildLightningRod()
        "forage_flower" -> CropMeshBuilder.buildForageFlower()
        "forage_mushroom" -> CropMeshBuilder.buildForageMushroom()
        "player_body" -> MeshBuilder.buildPlayerTorsoHead()
        "player_arm" -> MeshBuilder.buildPlayerLimb(0.14f, 0.56f)
        "player_leg" -> MeshBuilder.buildPlayerLimb(0.17f, 0.74f)
        "player_tool" -> MeshBuilder.buildToolInHand()
        "weapon_sword" -> CavernMeshBuilder.buildWeaponSword()
        "weapon_bow" -> CavernMeshBuilder.buildWeaponBow()
        "lock_on_ring" -> CavernMeshBuilder.buildLockOnRing()
        "monster_slime" -> CavernMeshBuilder.buildMonsterSlime()
        "monster_bat" -> CavernMeshBuilder.buildMonsterBat()
        "monster_humanoid" -> CavernMeshBuilder.buildMonsterHumanoid(false)
        "monster_golem" -> CavernMeshBuilder.buildMonsterHumanoid(true)
        "monster_dragon" -> CavernMeshBuilder.buildMonsterDragon()
        "coop_building" -> RanchMeshBuilder.buildCoopBuilding()
        "barn_building" -> RanchMeshBuilder.buildBarnBuilding()
        "silo_building" -> RanchMeshBuilder.buildSiloBuilding()
        "ranch_sign" -> RanchMeshBuilder.buildRanchSign()
        "fishing_spot" -> RanchMeshBuilder.buildFishingSpot()
        "animal_quadruped" -> RanchMeshBuilder.buildAnimalQuadruped()
        "animal_bird" -> RanchMeshBuilder.buildAnimalBird()
        "animal_rabbit" -> RanchMeshBuilder.buildAnimalRabbit()
        "wild_deer" -> RanchMeshBuilder.buildWildDeer()
        "wild_wolf" -> RanchMeshBuilder.buildWildWolf()
        "sprinkler" -> RanchMeshBuilder.buildSprinkler()
        "scarecrow" -> RanchMeshBuilder.buildScarecrow()
        "snare_trap" -> RanchMeshBuilder.buildSnareTrap()
        "machine_keg" -> RanchMeshBuilder.buildMachineBarrel(tall = true)
        "machine_jar" -> RanchMeshBuilder.buildMachineBarrel(tall = false)
        "machine_press" -> RanchMeshBuilder.buildMachineBox(isCrystalarium = false)
        "machine_crystalarium" -> RanchMeshBuilder.buildMachineBox(isCrystalarium = true)
        "fishing_rod" -> RanchMeshBuilder.buildFishingRod()
        "unit_quad" -> MeshBuilder.buildUnitQuad()
        else -> MeshBuilder.buildUnitCube()
    }

    fun releaseAll() {
        gpuMeshes.values.forEach { it.release() }
        gpuMeshes.clear()
    }
}
