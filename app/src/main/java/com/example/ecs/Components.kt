package com.example.ecs

import com.example.domain.AnimalSpecies
import com.example.domain.BuildingKind
import com.example.domain.FertilizerType
import com.example.domain.FestivalKind
import com.example.domain.InventorySlot
import com.example.domain.MachineKind
import com.example.domain.MonsterKind
import com.example.domain.Season
import com.example.domain.WeatherType
import com.example.domain.WildlifeKind
import com.example.domain.ZoneId

/**
 * Pure data Components in the Data-Oriented ECS architecture.
 * Components store only raw simulation/render state and contain zero system behavior.
 */
sealed interface EcsComponent

enum class SwingKind { NONE, SWORD, TOOL }

data class TransformComponent(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val yawDeg: Float = 0f,
    val scale: Float = 1f,
) : EcsComponent

data class PhysicsJumpComponent(
    val vy: Float = 0f,
    val verticalY: Float = 0f,
    val grounded: Boolean = true,
    val jumpCooldownSec: Float = 0f,
) : EcsComponent

data class AnimationStateComponent(
    val walkPhase: Float = 0f,
    val breathPhase: Float = 0f,
    val swingTimerSec: Float = 0f,
    val swingKind: SwingKind = SwingKind.NONE,
    val jumpAirBlend: Float = 0f,
) : EcsComponent

data class RenderableComponent(
    val meshId: String,
    val textureIndex: Int = 0,
    val colorR: Float = 1f,
    val colorG: Float = 1f,
    val colorB: Float = 1f,
    val alpha: Float = 1f,
    val roughness: Float = 0.72f,
    val metallic: Float = 0f,
    val emissive: Float = 0f,
    val castShadow: Boolean = true,
    val receiveSnow: Boolean = true,
) : EcsComponent

data class HealthComponent(
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val armorTier: Int = 0,
    val hitFlashSec: Float = 0f,
) : EcsComponent

data class InventoryComponent(
    val slots: List<InventorySlot> = emptyList(),
    val activeHotbarIndex: Int = 0,
    val backpackTier: Int = 0,
    val totalWeightKg: Float = 0f,
    val maxWeightKg: Float = 100f,
) : EcsComponent

data class SurvivalStatsComponent(
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val hunger: Float = 100f,
    val thirst: Float = 100f,
    val bodyTempC: Float = 24f,
    val sicknessRemainingMinutes: Float = 0f,
    val deepSleepBuff: Boolean = false,
    val miningSpeedBuff: Boolean = false,
    val isSprinting: Boolean = false,
) : EcsComponent

data class InteractableComponent(
    val label: String,
    val targetKind: String,
    val targetId: String,
    val enabled: Boolean,
    val radiusMeters: Float = 2.4f,
    val secondaryLabel: String? = null,
) : EcsComponent

data class WeatherComponent(
    val season: Season = Season.SPRING,
    val weather: WeatherType = WeatherType.SUNNY,
    val zone: ZoneId = ZoneId.HOMESTEAD,
    val minuteOfDay: Float = 360f,
    val snowCoverAmount: Float = 0f,
    val rainWetness: Float = 0f,
    val lightningFlash: Float = 0f,
) : EcsComponent

data class BuildingComponent(
    val kind: BuildingKind,
    val tier: Int,
    val activeJobsCount: Int = 0,
) : EcsComponent

data class CropPlotComponent(
    val gx: Int,
    val gz: Int,
    val tilled: Boolean,
    val watered: Boolean,
    val fertilizer: FertilizerType,
    val seedId: String?,
    val growthDays: Int,
    val maxGrowthDays: Int,
    val readyToHarvest: Boolean,
    val frozen: Boolean,
) : EcsComponent

data class FruitTreeComponent(
    val saplingId: String,
    val gx: Int,
    val gz: Int,
    val growthDays: Int,
    val fruitReady: Boolean,
) : EcsComponent

data class LivestockAgentComponent(
    val species: AnimalSpecies,
    val name: String,
    val heartPoints: Int,
    val fedToday: Boolean,
    val pettedToday: Boolean,
    val productReady: Boolean,
) : EcsComponent

data class ArtisanMachineComponent(
    val nodeId: String,
    val kind: MachineKind,
    val outputItemId: String,
    val ready: Boolean,
) : EcsComponent

data class SmelterComponent(
    val nodeId: String,
    val outputItemId: String,
    val ready: Boolean,
) : EcsComponent

data class MonsterAgentComponent(
    val kind: MonsterKind,
    val hp: Int,
    val maxHp: Int,
    val hitFlashSec: Float,
    val attackCooldownSec: Float,
) : EcsComponent

data class WildlifeAgentComponent(
    val kind: WildlifeKind,
    val zone: ZoneId,
    val hp: Int,
    val maxHp: Int,
    val hitFlashSec: Float,
) : EcsComponent

data class ProjectileComponent(
    val vx: Float,
    val vz: Float,
    val damage: Int,
    val lifeSec: Float,
) : EcsComponent

data class NpcSocialAgentComponent(
    val npcId: String,
    val zone: ZoneId,
    val activity: String,
    val hearts: Int,
    val talkedToday: Boolean,
    val giftedToday: Boolean,
) : EcsComponent

data class FestivalStateComponent(
    val kind: FestivalKind,
    val eggHuntRunning: Boolean,
    val eggRemainingSec: Float,
    val completedToday: Boolean,
) : EcsComponent

data class EcsEntity(
    val id: String,
    val archetype: String,
)
