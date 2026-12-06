package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import androidx.annotation.Keep

@Keep
@IgnoreExtraProperties
data class PrimarySaveDoc(
    val userId: String = "",
    val gold: Long = 500L,
    val year: Long = 1L,
    val season: String = "SPRING",
    val day: Long = 1L,
    val minuteOfDay: Double = 360.0,
    val weather: String = "SUNNY",
    val activeZone: String = "HOMESTEAD",
    val cavernFloor: Long = 0L,
    val playerX: Double = -4.0,
    val playerZ: Double = -6.0,
    val hp: Double = 100.0,
    val maxHp: Double = 100.0,
    val stamina: Double = 100.0,
    val maxStamina: Double = 100.0,
    val hunger: Double = 100.0,
    val thirst: Double = 100.0,
    val bodyTempC: Double = 24.5,
    val sicknessMinutes: Double = 0.0,
    val deepSleepBuff: Boolean = false,
    val miningSpeedBuff: Boolean = false,
    val backpackTier: Long = 0L,
    val maxWeightKg: Double = 100.0,
    val activeHotbarIndex: Long = 0L,
    val shippingBinGoldPending: Long = 0L,
    val lanternLit: Boolean = false,
    val riverIceBroken: Boolean = false,
    val snowCoverAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InventoryChunkDoc(
    val userId: String = "",
    val slots: List<Map<String, Any>> = emptyList(),
    val lostAndFound: List<Map<String, Any>> = emptyList(),
    val chests: List<Map<String, Any>> = emptyList(),
    val shippingBinItems: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FarmChunkDoc(
    val userId: String = "",
    val tiles: List<Map<String, Any>> = emptyList(),
    val nodes: List<Map<String, Any>> = emptyList(),
    val fruitTrees: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorldProgressChunkDoc(
    val userId: String = "",
    val unlockedElevatorFloor: Long = 0L,
    val armorTier: Long = 0L,
    val toolTiers: Map<String, Long> = emptyMap(),
    val pendingUpgrade: Map<String, Any> = emptyMap(),
    val smelters: List<Map<String, Any>> = emptyList(),
    val zoneNodes: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LivestockChunkDoc(
    val userId: String = "",
    val coopTier: Long = 0L,
    val barnTier: Long = 0L,
    val siloBuilt: Boolean = false,
    val siloHay: Long = 0L,
    val animals: List<Map<String, Any>> = emptyList(),
    val machines: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SocialChunkDoc(
    val userId: String = "",
    val houseTier: Long = 0L,
    val greenhouseRestored: Boolean = false,
    val festivalTokens: Long = 0L,
    val festivalStrawberryUnlocked: Boolean = false,
    val ownedTailorGearIds: List<String> = emptyList(),
    val museumArtifacts: List<String> = emptyList(),
    val npcSocials: Map<String, Map<String, Any>> = emptyMap(),
    val mailbox: List<Map<String, Any>> = emptyList(),
    val festivalState: Map<String, Any> = emptyMap(),
    val lastShippingSummary: Map<String, Any> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
