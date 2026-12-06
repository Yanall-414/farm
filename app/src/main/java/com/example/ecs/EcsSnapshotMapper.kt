package com.example.ecs

import com.example.domain.BuildingKind
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld

/**
 * Projects GameStateSnapshot into pure ECS entities and components stored inside EcsWorld.
 * Keeps entity lifetimes tidy by clearing dynamic zone-scoped records on zone change.
 */
object EcsSnapshotMapper {

    fun syncWorldFromSnapshot(
        world: EcsWorld,
        snap: GameStateSnapshot,
        rainWetness: Float = 0f,
        lightningFlash: Float = 0f,
    ) {
        val zone = snap.activeZone
        val terrainY = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ, zone)

        world.ensureEntity(EcsWorld.PLAYER_ENTITY_ID, "player")
        world.setComponent(
            EcsWorld.PLAYER_ENTITY_ID,
            TransformComponent(snap.playerX, terrainY + snap.playerVerticalY, snap.playerZ, snap.playerYawDeg, 1f),
        )
        if (world.get<PhysicsJumpComponent>(EcsWorld.PLAYER_ENTITY_ID) == null) {
            world.setComponent(
                EcsWorld.PLAYER_ENTITY_ID,
                PhysicsJumpComponent(verticalY = snap.playerVerticalY, grounded = snap.isGrounded),
            )
        }
        if (world.get<AnimationStateComponent>(EcsWorld.PLAYER_ENTITY_ID) == null) {
            world.setComponent(EcsWorld.PLAYER_ENTITY_ID, AnimationStateComponent())
        }
        world.setComponent(
            EcsWorld.PLAYER_ENTITY_ID,
            HealthComponent(snap.vitals.hp, snap.vitals.maxHp, snap.armorTier, 0f),
        )
        world.setComponent(
            EcsWorld.PLAYER_ENTITY_ID,
            InventoryComponent(
                slots = snap.slots,
                activeHotbarIndex = snap.activeHotbarIndex,
                backpackTier = snap.backpackTier,
                totalWeightKg = snap.totalWeightKg,
                maxWeightKg = snap.maxWeightKg,
            ),
        )
        world.setComponent(
            EcsWorld.PLAYER_ENTITY_ID,
            SurvivalStatsComponent(
                stamina = snap.vitals.stamina,
                maxStamina = snap.vitals.maxStamina,
                hunger = snap.vitals.hunger,
                thirst = snap.vitals.thirst,
                bodyTempC = snap.vitals.bodyTempC,
                sicknessRemainingMinutes = snap.vitals.sicknessRemainingMinutes,
                deepSleepBuff = snap.vitals.deepSleepBuff,
                miningSpeedBuff = snap.vitals.miningSpeedBuff,
                isSprinting = snap.isSprinting,
            ),
        )

        val act = snap.contextualAction
        if (act.enabled && act.targetKind != "NONE") {
            world.setComponent(
                EcsWorld.PLAYER_ENTITY_ID,
                InteractableComponent(
                    label = act.label,
                    targetKind = act.targetKind,
                    targetId = act.targetId,
                    enabled = act.enabled,
                    secondaryLabel = act.secondaryLabel,
                ),
            )
        } else {
            world.removeComponent(EcsWorld.PLAYER_ENTITY_ID, InteractableComponent::class.java)
        }

        world.ensureEntity(EcsWorld.WEATHER_ENTITY_ID, "weather")
        val wet = if (rainWetness > 0f) rainWetness else if (
            snap.time.weather == WeatherType.RAINY || snap.time.weather == WeatherType.THUNDERSTORM
        ) 0.8f else 0f
        world.setComponent(
            EcsWorld.WEATHER_ENTITY_ID,
            WeatherComponent(
                season = snap.time.season,
                weather = snap.time.weather,
                zone = zone,
                minuteOfDay = snap.time.minuteOfDay,
                snowCoverAmount = snap.snowCoverAmount,
                rainWetness = wet,
                lightningFlash = lightningFlash,
            ),
        )

        syncNodesAndBuildings(world, snap, zone)
        syncFarmAndRanch(world, snap)
        syncActorsAndSocial(world, snap, zone)
    }

    private fun syncNodesAndBuildings(world: EcsWorld, snap: GameStateSnapshot, zone: ZoneId) {
        for (node in snap.nodesForActiveZone()) {
            if (!node.isActive) continue
            val ny = HomesteadWorld.terrainHeightAt(node.x, node.z, zone)
            world.ensureEntity(node.id, "node_${node.kind.name}")
            world.setComponent(node.id, TransformComponent(node.x, ny, node.z, 0f, node.scale))
            world.setComponent(
                node.id,
                RenderableComponent(
                    meshId = node.kind.name.lowercase(),
                    textureIndex = if (node.kind in setOf(NodeKind.STONE_BOULDER, NodeKind.COPPER_NODE, NodeKind.CAVE_ROCK, NodeKind.FURNACE)) 3 else 2,
                    emissive = if (node.kind == NodeKind.CAMPFIRE) 1.25f else 0f,
                    receiveSnow = zone != ZoneId.CAVERN,
                ),
            )
            when (node.kind) {
                NodeKind.COOP_BUILDING -> world.setComponent(node.id, BuildingComponent(BuildingKind.COOP, snap.coopTier))
                NodeKind.BARN_BUILDING -> world.setComponent(node.id, BuildingComponent(BuildingKind.BARN, snap.barnTier))
                NodeKind.SILO_BUILDING -> world.setComponent(node.id, BuildingComponent(BuildingKind.SILO, if (snap.siloBuilt) 1 else 0))
                NodeKind.FURNACE -> world.setComponent(
                    node.id,
                    BuildingComponent(BuildingKind.COOP, 1, snap.activeSmelters.count { it.nodeId == node.id }),
                )
                else -> Unit
            }
        }
    }

    private fun syncFarmAndRanch(world: EcsWorld, snap: GameStateSnapshot) {
        for ((key, tile) in snap.farmTiles) {
            val eid = "farm_$key"
            world.ensureEntity(eid, "crop_plot")
            val (wx, wz) = HomesteadWorld.gridCenterWorld(tile.gx, tile.gz)
            world.setComponent(eid, TransformComponent(wx, 0f, wz, 0f, 1f))
            world.setComponent(
                eid,
                CropPlotComponent(
                    gx = tile.gx, gz = tile.gz, tilled = tile.tilled, watered = tile.watered,
                    fertilizer = tile.fertilizer, seedId = tile.seedId,
                    growthDays = tile.growthDays, maxGrowthDays = tile.maxGrowthDays,
                    readyToHarvest = tile.readyToHarvest, frozen = tile.frozen,
                ),
            )
        }
        for (tree in snap.fruitTrees) {
            val eid = "ftree_${tree.id}"
            world.ensureEntity(eid, "fruit_tree")
            val (wx, wz) = HomesteadWorld.gridCenterWorld(tree.gx, tree.gz)
            world.setComponent(eid, TransformComponent(wx, 0f, wz, 0f, 1f))
            world.setComponent(eid, FruitTreeComponent(tree.saplingId, tree.gx, tree.gz, tree.ageDays, tree.fruitReady))
        }
        for (animal in snap.animals) {
            world.ensureEntity(animal.id, "livestock")
            world.setComponent(animal.id, TransformComponent(animal.x, 0f, animal.z, animal.yawDeg, 1f))
            world.setComponent(
                animal.id,
                LivestockAgentComponent(
                    animal.species, animal.name, animal.hearts,
                    animal.fedToday, animal.pettedToday, animal.productReady,
                ),
            )
        }
        for (job in snap.machineJobs) {
            val eid = "mach_${job.nodeId}"
            world.ensureEntity(eid, "machine")
            world.setComponent(
                eid,
                ArtisanMachineComponent(job.nodeId, job.machineKind, job.outputItemId, job.isReady(snap.time.totalGameMinutes)),
            )
        }
        for (smelt in snap.activeSmelters) {
            val eid = "smelt_${smelt.nodeId}"
            world.ensureEntity(eid, "smelter")
            world.setComponent(
                eid,
                SmelterComponent(smelt.nodeId, smelt.outputItemId, smelt.isReady(snap.time.totalGameMinutes)),
            )
        }
    }

    private fun syncActorsAndSocial(world: EcsWorld, snap: GameStateSnapshot, zone: ZoneId) {
        for (mon in snap.activeMonsters) {
            if (!mon.isAlive) continue
            world.ensureEntity(mon.id, "monster")
            val my = HomesteadWorld.terrainHeightAt(mon.x, mon.z, zone)
            world.setComponent(mon.id, TransformComponent(mon.x, my, mon.z, mon.yawDeg, 1f))
            world.setComponent(mon.id, MonsterAgentComponent(mon.kind, mon.hp, mon.maxHp, mon.hitFlashSec, mon.attackCooldownSec))
        }
        for (wild in snap.wildlife) {
            if (!wild.isAlive) continue
            world.ensureEntity(wild.id, "wildlife")
            val wy = HomesteadWorld.terrainHeightAt(wild.x, wild.z, wild.zone)
            world.setComponent(wild.id, TransformComponent(wild.x, wy, wild.z, wild.yawDeg, 1f))
            world.setComponent(wild.id, WildlifeAgentComponent(wild.kind, wild.zone, wild.hp, wild.maxHp, wild.hitFlashSec))
        }
        for (arr in snap.activeArrows) {
            val eid = "arrow_${arr.id}"
            world.ensureEntity(eid, "projectile")
            world.setComponent(eid, TransformComponent(arr.x, arr.y, arr.z, 0f, 1f))
            world.setComponent(eid, ProjectileComponent(arr.vx, arr.vz, arr.damage, arr.lifeSec))
        }
        for (pose in snap.npcPoses) {
            world.ensureEntity(pose.npcId, "npc")
            val ny = HomesteadWorld.terrainHeightAt(pose.x, pose.z, pose.zone)
            world.setComponent(pose.npcId, TransformComponent(pose.x, ny, pose.z, pose.yawDeg, 1f))
            val social = snap.npcSocials[pose.npcId]
            world.setComponent(
                pose.npcId,
                NpcSocialAgentComponent(
                    npcId = pose.npcId,
                    zone = pose.zone,
                    activity = pose.activity,
                    hearts = social?.hearts ?: 0,
                    talkedToday = social?.talkedToday == true,
                    giftedToday = social?.giftedToday == true,
                ),
            )
        }
        snap.festivalState?.let { fest ->
            world.ensureEntity("festival_active", "festival")
            world.setComponent(
                "festival_active",
                FestivalStateComponent(fest.kind, fest.eggHuntRunning, fest.eggHuntTimeLeftSec, fest.completedToday),
            )
        }
    }
}
