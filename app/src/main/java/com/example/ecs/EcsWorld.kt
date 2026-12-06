package com.example.ecs

import com.example.domain.GameStateSnapshot
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight Data-Oriented Entity-Component registry.
 * Keeps typed component stores separated by component class for cache-friendly system iteration
 * and delegates snapshot projection to EcsSnapshotMapper.
 */
class EcsWorld {
    companion object {
        const val PLAYER_ENTITY_ID = "player"
        const val WEATHER_ENTITY_ID = "world_weather"
    }

    private val entities = ConcurrentHashMap<String, EcsEntity>()
    private val stores = ConcurrentHashMap<Class<out EcsComponent>, ConcurrentHashMap<String, EcsComponent>>()

    fun ensureEntity(id: String, archetype: String): EcsEntity =
        entities.getOrPut(id) { EcsEntity(id, archetype) }

    fun removeEntity(id: String) {
        entities.remove(id)
        stores.values.forEach { it.remove(id) }
    }

    fun <T : EcsComponent> setComponent(entityId: String, component: T) {
        val map = stores.getOrPut(component::class.java) { ConcurrentHashMap() }
        map[entityId] = component
    }

    fun <T : EcsComponent> removeComponent(entityId: String, type: Class<T>) {
        stores[type]?.remove(entityId)
    }

    fun <T : EcsComponent> getComponent(entityId: String, type: Class<T>): T? {
        @Suppress("UNCHECKED_CAST")
        return stores[type]?.get(entityId) as? T
    }

    inline fun <reified T : EcsComponent> get(entityId: String): T? =
        getComponent(entityId, T::class.java)

    inline fun <reified T : EcsComponent> entries(): List<Pair<String, T>> {
        val map = storeFor(T::class.java) ?: return emptyList()
        return map.entries.mapNotNull { (id, comp) ->
            (comp as? T)?.let { id to it }
        }
    }

    fun <T : EcsComponent> storeFor(type: Class<T>): Map<String, EcsComponent>? = stores[type]

    fun clear() {
        entities.clear()
        stores.clear()
    }

    fun entityCount(): Int = entities.size

    fun syncFromSnapshot(snap: GameStateSnapshot, rainWetness: Float = 0f, lightningFlash: Float = 0f) {
        EcsSnapshotMapper.syncWorldFromSnapshot(this, snap, rainWetness, lightningFlash)
    }
}
