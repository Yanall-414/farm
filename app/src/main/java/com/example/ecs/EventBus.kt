package com.example.ecs

import com.example.domain.AudioCue
import com.example.domain.BuildingKind
import com.example.domain.Season
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Typed domain and engine events dispatched across decoupled ECS systems.
 */
sealed interface GameEvent {
    val timestampNs: Long get() = System.nanoTime()

    data class PlayerMovedEvent(
        val x: Float,
        val y: Float,
        val z: Float,
        val yawDeg: Float,
        val isSprinting: Boolean,
        val zone: ZoneId,
    ) : GameEvent

    data class JumpRequestedEvent(
        val entityId: String = EcsWorld.PLAYER_ENTITY_ID,
    ) : GameEvent

    data class JumpLandedEvent(
        val entityId: String = EcsWorld.PLAYER_ENTITY_ID,
        val x: Float,
        val y: Float,
        val z: Float,
        val zone: ZoneId,
    ) : GameEvent

    data class AttackSwingRequestedEvent(
        val entityId: String = EcsWorld.PLAYER_ENTITY_ID,
    ) : GameEvent

    data class InteractRequestedEvent(
        val entityId: String = EcsWorld.PLAYER_ENTITY_ID,
    ) : GameEvent

    data class SecondaryActionRequestedEvent(
        val entityId: String = EcsWorld.PLAYER_ENTITY_ID,
    ) : GameEvent

    data class DayRolledOverEvent(
        val prevAbsDay: Int,
        val nextAbsDay: Int,
        val season: Season,
        val weather: WeatherType,
    ) : GameEvent

    data class WeatherChangedEvent(
        val season: Season,
        val weather: WeatherType,
        val rainWetness: Float,
        val snowCoverAmount: Float,
        val lightningFlash: Float,
    ) : GameEvent

    data class VitalsAlertEvent(
        val message: String,
        val isCritical: Boolean,
    ) : GameEvent

    data class AudioCueEvent(
        val cue: AudioCue,
        val worldX: Float = 0f,
        val worldZ: Float = 0f,
        val listenerX: Float = 0f,
        val listenerZ: Float = 0f,
        val listenerYawDeg: Float = 0f,
        val spatial: Boolean = false,
        val withHaptic: Boolean = false,
    ) : GameEvent

    data class BuildingUpdatedEvent(
        val buildingId: String,
        val kind: BuildingKind,
        val tier: Int,
        val activeJobs: Int,
    ) : GameEvent

    data class ImpactFxEvent(
        val x: Float,
        val y: Float,
        val z: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        val count: Int = 14,
        val shake: Float = 0.14f,
    ) : GameEvent

    data class ToolSwingEvent(
        val entityId: String = EcsWorld.PLAYER_ENTITY_ID,
        val isSword: Boolean = false,
        val durationSec: Float = 0.28f,
    ) : GameEvent

    data class PopupMessageEvent(
        val x: Float,
        val y: Float,
        val z: Float,
        val text: String,
        val colorArgb: Long,
    ) : GameEvent

    data class SystemErrorEvent(
        val systemName: String,
        val message: String,
        val errorCount: Int,
    ) : GameEvent
}

/**
 * Thread-safe Publish/Subscribe EventBus connecting simulation, audio, rendering, and UI.
 * Supports immediate synchronous dispatch and queued frame-boundary draining inside SystemErrorBoundary.
 */
class EventBus {
    private val listeners = ConcurrentHashMap<Class<out GameEvent>, CopyOnWriteArrayList<(GameEvent) -> Unit>>()
    private val queuedEvents = ConcurrentLinkedQueue<GameEvent>()

    fun <T : GameEvent> subscribe(
        eventClass: Class<T>,
        handler: (T) -> Unit,
    ): () -> Unit {
        val list = listeners.getOrPut(eventClass) { CopyOnWriteArrayList() }
        val wrapper: (GameEvent) -> Unit = { ev ->
            @Suppress("UNCHECKED_CAST")
            handler(ev as T)
        }
        list.add(wrapper)
        return { list.remove(wrapper) }
    }

    inline fun <reified T : GameEvent> subscribe(noinline handler: (T) -> Unit): () -> Unit =
        subscribe(T::class.java, handler)

    fun publish(event: GameEvent, errorBoundary: SystemErrorBoundary? = null) {
        val list = listeners[event::class.java] ?: return
        for (handler in list) {
            if (errorBoundary != null) {
                errorBoundary.runSafely("EventBus:${event::class.java.simpleName}") {
                    handler(event)
                }
            } else {
                handler(event)
            }
        }
    }

    fun enqueue(event: GameEvent) {
        queuedEvents.add(event)
    }

    fun drainQueued(errorBoundary: SystemErrorBoundary? = null) {
        while (true) {
            val ev = queuedEvents.poll() ?: break
            publish(ev, errorBoundary)
        }
    }

    fun clear() {
        listeners.clear()
        queuedEvents.clear()
    }
}
