package com.example.ecs

import com.example.audio.AdaptiveAudioEngine
import com.example.domain.AudioCue
import com.example.domain.BuildingKind
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import kotlin.math.abs

/**
 * Advances game clock, seasonal weather, wetness, and snow transitions, updating WeatherComponent.
 */
class WeatherSystem(
    private val timeManager: TimeManager,
) : EcsSystem {
    override val name: String = "WeatherSystem"
    private var lastWeather: WeatherType? = null
    private var lastSeason = Season.SPRING

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val (nextTime, shouldPassOut) = timeManager.advance(snap.time, dtSec, isPaused = false)
        ctx.shouldPassOutFromClock = shouldPassOut
        ctx.snapshot = snap.copy(time = nextTime)

        val isWet = nextTime.weather == WeatherType.RAINY || nextTime.weather == WeatherType.THUNDERSTORM
        val wetness = if (snap.activeZone != ZoneId.CAVERN && isWet) {
            if (nextTime.weather == WeatherType.THUNDERSTORM) 1.0f else 0.78f
        } else 0f

        ctx.world.ensureEntity(EcsWorld.WEATHER_ENTITY_ID, "weather")
        ctx.world.setComponent(
            EcsWorld.WEATHER_ENTITY_ID,
            WeatherComponent(
                season = nextTime.season,
                weather = nextTime.weather,
                zone = snap.activeZone,
                minuteOfDay = nextTime.minuteOfDay,
                snowCoverAmount = snap.snowCoverAmount,
                rainWetness = wetness,
                lightningFlash = 0f,
            ),
        )

        if (lastWeather != nextTime.weather || lastSeason != nextTime.season) {
            lastWeather = nextTime.weather
            lastSeason = nextTime.season
            ctx.eventBus.enqueue(
                GameEvent.WeatherChangedEvent(
                    season = nextTime.season,
                    weather = nextTime.weather,
                    rainWetness = wetness,
                    snowCoverAmount = snap.snowCoverAmount,
                    lightningFlash = 0f,
                )
            )
        }
    }
}

/**
 * Ticks player survival stats (HP, Stamina, Hunger, Thirst, Temperature),
 * updates HealthComponent + SurvivalStatsComponent, and emits alerts/cues.
 */
class SurvivalSystem(
    private val vitalsManager: VitalsManager,
) : EcsSystem {
    override val name: String = "SurvivalSystem"

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val nearCampfire = snap.nodesForActiveZone().any {
            it.isActive && it.kind == NodeKind.CAMPFIRE &&
                HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) <= 5.5f
        }
        var workingSlots = snap.slots
        val hasFlask = workingSlots.any { it.itemId == "insulated_flask" }
        val result = vitalsManager.tick(
            current = snap.vitals,
            time = snap.time,
            realDeltaSec = dtSec,
            isSprinting = snap.isSprinting,
            isEncumbered = snap.isEncumbered,
            nearCampfire = nearCampfire,
            lanternLit = snap.isLanternLit,
            zone = snap.activeZone,
            cavernFloor = snap.cavernFloor,
            armorTier = snap.armorTier,
            inHotSprings = snap.inHotSprings,
            hasInsulatedFlask = hasFlask,
            clothingColdBonusC = snap.clothingColdBonusC,
            clothingHeatCoolingC = snap.clothingHeatCoolingC,
            tryConsumeAutoSip = {
                val idx = workingSlots.indexOfFirst { it.itemId in setOf("water_canteen", "insulated_flask") && it.fillCharges > 0 }
                if (idx >= 0) {
                    val s = workingSlots[idx]
                    workingSlots = workingSlots.toMutableList().apply { this[idx] = s.copy(fillCharges = s.fillCharges - 1) }
                    true
                } else false
            },
        )

        result.triggeredCues.forEach { cue ->
            ctx.eventBus.enqueue(GameEvent.AudioCueEvent(cue))
        }
        result.statusMessage?.let { msg ->
            ctx.statusMessage = msg
            ctx.bannerDurationSec = maxOf(ctx.bannerDurationSec, 3.2f)
            ctx.eventBus.enqueue(
                GameEvent.VitalsAlertEvent(
                    message = msg,
                    isCritical = result.vitals.hp < 25f || result.collapseFromHp || result.collapseFromStamina,
                )
            )
        }

        ctx.collapseFromHp = result.collapseFromHp
        ctx.collapseFromStamina = ctx.collapseFromStamina || result.collapseFromStamina
        ctx.snapshot = snap.copy(
            vitals = result.vitals,
            slots = workingSlots,
            statusBanner = result.statusMessage ?: snap.statusBanner,
        )

        ctx.world.setComponent(EcsWorld.PLAYER_ENTITY_ID, HealthComponent(result.vitals.hp, result.vitals.maxHp, snap.armorTier, 0f))
        ctx.world.setComponent(
            EcsWorld.PLAYER_ENTITY_ID,
            SurvivalStatsComponent(
                stamina = result.vitals.stamina,
                maxStamina = result.vitals.maxStamina,
                hunger = result.vitals.hunger,
                thirst = result.vitals.thirst,
                bodyTempC = result.vitals.bodyTempC,
                sicknessRemainingMinutes = result.vitals.sicknessRemainingMinutes,
                deepSleepBuff = result.vitals.deepSleepBuff,
                miningSpeedBuff = result.vitals.miningSpeedBuff,
                isSprinting = snap.isSprinting,
            ),
        )
    }
}

/**
 * Synchronizes building & machine entities and publishes BuildingUpdatedEvent on structural changes.
 */
class BuildingSystem : EcsSystem {
    override val name: String = "BuildingSystem"
    private var lastSignature = ""

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val activeJobs = snap.activeSmelters.size + snap.machineJobs.size
        val signature = "${snap.coopTier}:${snap.barnTier}:${snap.siloBuilt}:${snap.houseTier}:${snap.greenhouseRestored}:$activeJobs"
        if (signature != lastSignature) {
            lastSignature = signature
            ctx.world.ensureEntity("building_coop", "building")
            ctx.world.setComponent("building_coop", BuildingComponent(BuildingKind.COOP, snap.coopTier, activeJobs))
            ctx.world.ensureEntity("building_barn", "building")
            ctx.world.setComponent("building_barn", BuildingComponent(BuildingKind.BARN, snap.barnTier, activeJobs))
            ctx.eventBus.enqueue(GameEvent.BuildingUpdatedEvent("building_coop", BuildingKind.COOP, snap.coopTier, activeJobs))
        }
    }
}

/**
 * Decoupled AudioSystem subscribing to EventBus cues and updating adaptive ambient tension.
 */
class AudioSystem(
    private val audioEngine: AdaptiveAudioEngine,
    private val eventBus: EventBus,
    private val errorBoundary: SystemErrorBoundary,
) : EcsSystem {
    override val name: String = "AudioSystem"
    private val unsubscribers = mutableListOf<() -> Unit>()

    init {
        unsubscribers += eventBus.subscribe<GameEvent.AudioCueEvent> { ev ->
            errorBoundary.runSafely(name) {
                audioEngine.playCue(
                    cue = ev.cue,
                    emitterX = ev.worldX,
                    emitterZ = ev.worldZ,
                    listenerX = ev.listenerX,
                    listenerZ = ev.listenerZ,
                    listenerYawDeg = ev.listenerYawDeg,
                    spatial = ev.spatial,
                    withHaptic = ev.withHaptic,
                )
            }
        }
    }

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val nearestMonsterDist = snap.activeMonsters
            .filter { it.isAlive }
            .minOfOrNull { HomesteadWorld.distance(snap.playerX, snap.playerZ, it.x, it.z) } ?: 99f
        val tension = when {
            snap.vitals.hp < 25f || snap.vitals.hunger < 25f -> 0.85f
            nearestMonsterDist < 6.0f -> 0.72f
            snap.vitals.thirst < 20f -> 0.55f
            else -> 0f
        }
        val riverProx = if (snap.activeZone == ZoneId.HOMESTEAD) {
            (1f - abs(snap.playerX - HomesteadWorld.RIVER_CENTER_X) / 16f).coerceIn(0f, 1f)
        } else 0f
        audioEngine.updateEnvironment(tension, riverProx, snap.activeZone)
    }

    fun release() {
        unsubscribers.forEach { it() }
        unsubscribers.clear()
    }
}

/**
 * RenderSystem bridge synchronizing EcsWorld render entities from authoritative simulation state.
 */
class RenderSystem : EcsSystem {
    override val name: String = "RenderSystem"

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val weather = ctx.world.get<WeatherComponent>(EcsWorld.WEATHER_ENTITY_ID)
        ctx.world.syncFromSnapshot(
            snap = ctx.snapshot,
            rainWetness = weather?.rainWetness ?: 0f,
            lightningFlash = weather?.lightningFlash ?: 0f,
        )
    }
}
