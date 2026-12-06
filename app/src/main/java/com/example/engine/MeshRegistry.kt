package com.example.engine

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
    private val gpuMeshes = HashMap<String, GpuMesh>(32)

    fun getOrBuild(meshId: String): GpuMesh {
        gpuMeshes[meshId]?.let { return it }
        val data = customProvider.provide(meshId) ?: buildProcedural(meshId)
        return GpuMesh(data).also { gpuMeshes[meshId] = it }
    }

    private fun buildProcedural(meshId: String): MeshData = when (meshId) {
        "terrain_homestead" -> MeshBuilder.buildHomesteadTerrain()
        "water_river" -> MeshBuilder.buildRiverWater()
        "farmhouse_body" -> MeshBuilder.buildFarmhouseBody()
        "farmhouse_roof" -> MeshBuilder.buildFarmhouseRoof()
        "farmhouse_trim" -> MeshBuilder.buildDoorAndWindows()
        "well" -> MeshBuilder.buildWell()
        "shipping_bin" -> MeshBuilder.buildShippingBin()
        "market_stall" -> MeshBuilder.buildMarketStall()
        "tree_trunk" -> MeshBuilder.buildTreeTrunk()
        "oak_canopy" -> MeshBuilder.buildOakCanopy()
        "pine_canopy" -> MeshBuilder.buildPineCanopy()
        "boulder" -> MeshBuilder.buildBoulder()
        "tent" -> MeshBuilder.buildCampingTent()
        "campfire" -> MeshBuilder.buildCampfire()
        "farm_tile" -> MeshBuilder.buildFarmTile()
        "crop_sprout" -> MeshBuilder.buildCropStage(0.22f)
        "crop_mid" -> MeshBuilder.buildCropStage(0.38f)
        "crop_mature" -> MeshBuilder.buildCropStage(0.55f)
        "player_body" -> MeshBuilder.buildPlayerTorsoHead()
        "player_arm" -> MeshBuilder.buildPlayerLimb(0.14f, 0.56f)
        "player_leg" -> MeshBuilder.buildPlayerLimb(0.17f, 0.74f)
        "player_tool" -> MeshBuilder.buildToolInHand()
        "unit_quad" -> MeshBuilder.buildUnitQuad()
        else -> MeshBuilder.buildUnitCube()
    }

    fun releaseAll() {
        gpuMeshes.values.forEach { it.release() }
        gpuMeshes.clear()
    }
}
