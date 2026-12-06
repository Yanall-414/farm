package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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
    val backpackTier: Long = 0L,
    val maxWeightKg: Double = 100.0,
    val activeHotbarIndex: Long = 0L,
    val shippingBinGoldPending: Long = 0L,
    val lanternLit: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InventoryChunkDoc(
    val userId: String = "",
    val slots: List<Map<String, Any>> = emptyList(),
    val lostAndFound: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FarmChunkDoc(
    val userId: String = "",
    val tiles: List<Map<String, Any>> = emptyList(),
    val nodes: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
