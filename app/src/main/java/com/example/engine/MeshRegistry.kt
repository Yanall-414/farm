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
    private val gpuMeshes = HashMap<String, GpuMesh>(80)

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
        "water_ocean" -> EnvironmentDetailMeshes.buildSubdividedWaterPlane(60f, 10f, 20, 8)
        "water_stream" -> EnvironmentDetailMeshes.buildSubdividedWaterPlane(5.5f, 58f, 8, 22)
        "water_lake" -> EnvironmentDetailMeshes.buildSubdividedWaterPlane(10.5f, 10.5f, 12, 12)
        "farmhouse_body" -> MeshBuilder.buildFarmhouseBody()
        "farmhouse_roof" -> MeshBuilder.buildFarmhouseRoof()
        "farmhouse_trim" -> MeshBuilder.buildDoorAndWindows()
        "town_shop" -> DetailedWorldMeshes.buildTownShopDetailed(9.0f, 6.0f, 4.6f)
        "town_shop_windows" -> DetailedWorldMeshes.buildTownShopWindows(9.0f, 6.0f)
        "town_large" -> DetailedWorldMeshes.buildTownShopDetailed(10.8f, 6.5f, 5.4f)
        "town_large_windows" -> DetailedWorldMeshes.buildTownShopWindows(10.8f, 6.5f)
        "carpentry_shop" -> DetailedWorldMeshes.buildCarpentryShopDetailed()
        "tailor_shop" -> DetailedWorldMeshes.buildTailorShopDetailed()
        "greenhouse_frame" -> EnvironmentDetailMeshes.buildGreenhouseFrame()
        "greenhouse_glass" -> EnvironmentDetailMeshes.buildGreenhouseGlass()
        "chest" -> EnvironmentDetailMeshes.buildWoodenChest()
        "mailbox" -> EnvironmentDetailMeshes.buildMailbox()
        "festival_totem" -> EnvironmentDetailMeshes.buildFestivalTotem()
        "garrick_anvil" -> DetailedWorldMeshes.buildAnvilForgeDetailed()
        "garrick_forge_coals" -> DetailedWorldMeshes.buildForgeCoalsMesh()
        "well" -> MeshBuilder.buildWell()
        "shipping_bin" -> MeshBuilder.buildShippingBin()
        "market_stall" -> DetailedWorldMeshes.buildMarketStallDetailed()
        "tree_trunk" -> DetailedWorldMeshes.buildOrganicTreeTrunk()
        "oak_canopy" -> DetailedWorldMeshes.buildOrganicOakCanopy()
        "pine_canopy" -> DetailedWorldMeshes.buildOrganicPineCanopy()
        "maple_canopy" -> DetailedWorldMeshes.buildOrganicMapleCanopy()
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
        "fruit_tree_sapling" -> DetailedWorldMeshes.buildFruitTreeSapling()
        "fruit_tree_mature" -> DetailedWorldMeshes.buildFruitTreeMature()
        "lightning_rod" -> CropMeshBuilder.buildLightningRod()
        "forage_flower" -> CropMeshBuilder.buildForageFlower()
        "forage_mushroom" -> CropMeshBuilder.buildForageMushroom()
        "player_body" -> ToolAndCharacterMeshes.buildPlayerTorsoHead()
        "player_arm" -> ToolAndCharacterMeshes.buildPlayerLimb(0.14f, 0.56f)
        "player_leg" -> ToolAndCharacterMeshes.buildPlayerLimb(0.17f, 0.74f)
        "tool_hoe" -> ToolAndCharacterMeshes.buildToolHoe()
        "tool_can" -> ToolAndCharacterMeshes.buildToolWateringCan()
        "tool_axe" -> ToolAndCharacterMeshes.buildToolAxe()
        "tool_pickaxe" -> ToolAndCharacterMeshes.buildToolPickaxe()
        "tool_scythe" -> ToolAndCharacterMeshes.buildToolScythe()
        "lantern" -> ToolAndCharacterMeshes.buildToolLantern()
        "player_tool" -> ToolAndCharacterMeshes.buildToolHoe()
        "npc_body" -> ToolAndCharacterMeshes.buildNpcVillagerBody()
        "npc_head" -> ToolAndCharacterMeshes.buildNpcVillagerHead()
        "weapon_sword" -> ToolAndCharacterMeshes.buildWeaponSword()
        "weapon_bow" -> ToolAndCharacterMeshes.buildWeaponBow()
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
        "animal_cow" -> SculptedEntityMeshes.buildCow()
        "animal_goat" -> SculptedEntityMeshes.buildGoat()
        "animal_sheep" -> SculptedEntityMeshes.buildSheep()
        "animal_pig" -> SculptedEntityMeshes.buildPig()
        "animal_chicken" -> SculptedEntityMeshes.buildChicken()
        "animal_duck" -> SculptedEntityMeshes.buildDuck()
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
        "fishing_rod" -> ToolAndCharacterMeshes.buildFishingRod()
        "unit_quad" -> MeshBuilder.buildUnitQuad()
        else -> MeshBuilder.buildUnitCube()
    }

    fun releaseAll() {
        gpuMeshes.values.forEach { it.release() }
        gpuMeshes.clear()
    }
}
