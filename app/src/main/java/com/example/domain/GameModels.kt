package com.example.domain

import kotlin.math.abs

enum class Season(val displayName: String) {
    SPRING("Spring"),
    SUMMER("Summer"),
    AUTUMN("Autumn"),
    WINTER("Winter");

    companion object {
        fun fromRaw(raw: String?): Season = entries.firstOrNull { it.name == raw } ?: SPRING
    }
}

enum class WeatherType(val displayName: String) {
    SUNNY("Sunny"),
    CLOUDY("Cloudy"),
    RAINY("Rainy"),
    WINDY("Windy");

    companion object {
        fun fromRaw(raw: String?): WeatherType = entries.firstOrNull { it.name == raw } ?: SUNNY
    }
}

enum class ZoneId(val displayName: String) {
    HOMESTEAD("The Homestead");

    companion object {
        fun fromRaw(raw: String?): ZoneId = entries.firstOrNull { it.name == raw } ?: HOMESTEAD
    }
}

enum class ItemCategory {
    TOOL, SEED, CROP, RESOURCE, FOOD, DRINK, GEAR, CAMPING
}

enum class ToolType {
    HOE, WATERING_CAN, AXE, PICKAXE, SCYTHE, CANTEEN, LANTERN
}

enum class ToolTier(
    val level: Int,
    val displayName: String,
    val staminaMultiplier: Float,
    val waterCapacity: Int,
) {
    PRIMITIVE(0, "Primitive", 1.00f, 20),
    COPPER(1, "Copper", 0.85f, 40),
    IRON(2, "Iron", 0.72f, 60),
    SILVER(3, "Silver", 0.61f, 80),
    GOLD(4, "Gold", 0.52f, 100),
    IRIDIUM(5, "Iridium", 0.44f, 999);

    companion object {
        fun fromLevel(level: Int): ToolTier = entries.firstOrNull { it.level == level } ?: PRIMITIVE
    }
}

enum class GraphicsQuality(val displayName: String, val shadowMapSize: Int, val bloomEnabled: Boolean, val particleScale: Float) {
    MEDIUM("Medium", 1024, false, 0.6f),
    HIGH("High", 1536, true, 1.0f),
    ULTRA("Ultra", 2048, true, 1.4f);

    companion object {
        fun fromRaw(raw: String?): GraphicsQuality = entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

enum class TargetFpsMode(val displayName: String, val targetHz: Float) {
    FPS_30("30 FPS", 30f),
    FPS_60("60 FPS", 60f),
    HIGH_REFRESH("90–120+ FPS", 120f),
    UNLIMITED("Unlimited", 0f);

    companion object {
        fun fromRaw(raw: String?): TargetFpsMode = entries.firstOrNull { it.name == raw } ?: UNLIMITED
    }
}

enum class AudioCue {
    AXE_WOOD,
    PICK_ORE,
    HOE_TILL,
    WATER_SPLASH,
    AUTO_SIP,
    STOMACH_GROWL,
    LOW_STAMINA_BREATH,
    FOOTSTEP_GRASS,
    FOOTSTEP_STONE,
    COIN_TRADE,
    UI_TAP,
    MONSTER_HIT,
    FISH_SPLASH,
    TENT_PITCH,
    CAMPFIRE_LIGHT,
    SLEEP_CHIME,
    MUSIC_FARM,
    MUSIC_CAVE,
    MUSIC_TENSION,
}

enum class CameraMode {
    ORBIT,
    GRID_MODE,
}

enum class HudModal {
    NONE,
    BAG,
    CRAFT,
    MARKET,
    SETTINGS,
    SLEEP_PROMPT,
    CLINIC_REPORT,
}

enum class NodeKind {
    OAK_TREE,
    PINE_TREE,
    STONE_BOULDER,
    COPPER_NODE,
    WILD_BERRY_BUSH,
    CAMPFIRE,
    TENT,
}

data class VitalEffects(
    val hpDelta: Float = 0f,
    val staminaDelta: Float = 0f,
    val hungerDelta: Float = 0f,
    val thirstDelta: Float = 0f,
    val tempDeltaC: Float = 0f,
    val causesSickness: Boolean = false,
)

data class ItemDef(
    val id: String,
    val name: String,
    val description: String,
    val category: ItemCategory,
    val weightKg: Float,
    val basePrice: Int,
    val stackMax: Int = 99,
    val vitalEffects: VitalEffects? = null,
    val toolType: ToolType? = null,
    val triggersGridMode: Boolean = false,
    val meshId: String = "crate",
    val audioCue: AudioCue = AudioCue.UI_TAP,
    val accentHex: Long = 0xFFE9AE38,
    val seedCropId: String? = null,
    val growthDays: Int = 0,
    val maxCharges: Int = 0,
)

data class InventorySlot(
    val slotIndex: Int,
    val itemId: String? = null,
    val quantity: Int = 0,
    val fillCharges: Int = 0,
    val maxCharges: Int = 0,
)

data class VitalsState(
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val hunger: Float = 100f,
    val thirst: Float = 100f,
    val bodyTempC: Float = 24.5f,
    val ambientTempC: Float = 22.0f,
    val sicknessRemainingMinutes: Float = 0f,
    val deepSleepBuff: Boolean = false,
) {
    val isSatiated: Boolean get() = hunger > 80f
    val isHungerLow: Boolean get() = hunger < 25f
    val isStaminaLow: Boolean get() = stamina <= 15f
    val isDehydrated: Boolean get() = thirst <= 0f
    val isThirstLow: Boolean get() = thirst < 25f
    val isSicknessActive: Boolean get() = sicknessRemainingMinutes > 0f
    val isFreezing: Boolean get() = bodyTempC < 15f
    val isOverheating: Boolean get() = bodyTempC > 40f
    val toolSpeedMultiplier: Float get() = if (isStaminaLow) 0.60f else 1.0f
    val passiveStaminaRegenPerInGameHour: Float
        get() {
            if (isHungerLow) return 0f
            var rate = 3.0f
            if (isSatiated) rate *= 1.10f
            if (isSicknessActive) rate *= 0.50f
            return rate
        }
}

data class TimeState(
    val year: Int = 1,
    val season: Season = Season.SPRING,
    val day: Int = 1,
    val minuteOfDay: Float = 360f, // 06:00 AM
    val weather: WeatherType = WeatherType.SUNNY,
) {
    val normalizedDayClock: Float get() = ((minuteOfDay % 1440f) / 1440f).coerceIn(0f, 1f)

    fun formattedClock(): String {
        val totalMin = (minuteOfDay.toInt() % 1440 + 1440) % 1440
        val hour24 = totalMin / 60
        val minute = totalMin % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return "%02d:%02d %s".format(hour12, minute, amPm)
    }

    fun daylightFactor(): Float {
        // 06:00 (360) sunrise, 12:30 (750) peak, 19:30 (1170) sunset, 21:00..05:00 night
        val m = minuteOfDay % 1440f
        return when {
            m < 300f -> 0.08f
            m < 450f -> 0.08f + ((m - 300f) / 150f) * 0.92f
            m < 1080f -> 1.0f
            m < 1230f -> 1.0f - ((m - 1080f) / 150f) * 0.92f
            else -> 0.08f
        }.coerceIn(0.08f, 1.0f)
    }
}

data class FarmTileState(
    val gx: Int,
    val gz: Int,
    val tilled: Boolean = false,
    val watered: Boolean = false,
    val seedId: String? = null,
    val growthDays: Int = 0,
    val maxGrowthDays: Int = 4,
    val readyToHarvest: Boolean = false,
) {
    val key: String get() = "${gx}_$gz"
    val growthProgress: Float
        get() = if (seedId == null || maxGrowthDays <= 0) 0f
        else (growthDays.toFloat() / maxGrowthDays.toFloat()).coerceIn(0f, 1f)
}

data class WorldNode(
    val id: String,
    val kind: NodeKind,
    val x: Float,
    val z: Float,
    val hp: Int,
    val maxHp: Int,
    val scale: Float = 1f,
    val respawnDay: Int = 0,
) {
    val isActive: Boolean get() = hp > 0
}

data class LostItemEntry(
    val itemId: String,
    val quantity: Int,
    val recoveryCostGold: Int,
)

data class CraftingRecipe(
    val id: String,
    val outputItemId: String,
    val outputQty: Int,
    val ingredients: Map<String, Int>,
    val requiresCampfire: Boolean = false,
    val description: String,
)

data class FloatingIndicator(
    val id: Long,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val text: String,
    val colorArgb: Long,
    val ageSec: Float = 0f,
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFpsMode: TargetFpsMode = TargetFpsMode.UNLIMITED,
    val masterVolume: Float = 0.85f,
    val sfxVolume: Float = 0.90f,
    val musicVolume: Float = 0.55f,
    val hapticsEnabled: Boolean = true,
)

data class ContextualAction(
    val label: String,
    val enabled: Boolean,
    val targetKind: String,
    val targetId: String = "",
)

data class ClinicIncidentReport(
    val title: String,
    val summary: String,
    val goldLost: Int,
    val recoveredNote: String,
)

data class GameStateSnapshot(
    val gold: Int = 500,
    val time: TimeState = TimeState(),
    val vitals: VitalsState = VitalsState(),
    val activeZone: ZoneId = ZoneId.HOMESTEAD,
    val playerX: Float = -4.0f,
    val playerZ: Float = -6.0f,
    val playerYawDeg: Float = 0f,
    val isMoving: Boolean = false,
    val isSprinting: Boolean = false,
    val backpackTier: Int = 0, // 0=30 slots/100kg, 1=40/150kg, 2=50/250kg
    val activeHotbarIndex: Int = 0,
    val slots: List<InventorySlot> = emptyList(),
    val farmTiles: Map<String, FarmTileState> = emptyMap(),
    val worldNodes: List<WorldNode> = emptyList(),
    val lostAndFound: List<LostItemEntry> = emptyList(),
    val shippingBinGoldPending: Int = 0,
    val toolTiers: Map<ToolType, ToolTier> = mapOf(
        ToolType.HOE to ToolTier.PRIMITIVE,
        ToolType.WATERING_CAN to ToolTier.PRIMITIVE,
        ToolType.AXE to ToolTier.PRIMITIVE,
        ToolType.PICKAXE to ToolTier.PRIMITIVE,
        ToolType.SCYTHE to ToolTier.PRIMITIVE,
    ),
    val totalWeightKg: Float = 0f,
    val maxWeightKg: Float = 100f,
    val cameraMode: CameraMode = CameraMode.ORBIT,
    val lockOnTargetId: String? = null,
    val isLanternLit: Boolean = false,
    val activeModal: HudModal = HudModal.NONE,
    val contextualAction: ContextualAction = ContextualAction("Interact", false, "NONE"),
    val statusBanner: String? = null,
    val clinicReport: ClinicIncidentReport? = null,
    val currentFps: Int = 60,
    val isSyncingCloud: Boolean = false,
    val lastCloudSyncLabel: String = "Synced",
) {
    val isEncumbered: Boolean get() = totalWeightKg > maxWeightKg
    val speedMultiplier: Float
        get() {
            var mult = if (isEncumbered) 0.70f else 1.0f
            if (isSprinting && vitals.stamina > 1f) mult *= 1.48f
            return mult
        }
    val selectedSlot: InventorySlot? get() = slots.getOrNull(activeHotbarIndex)
    val selectedItemDef: ItemDef? get() = selectedSlot?.itemId?.let { ItemDatabase.get(it) }
    val isClockPaused: Boolean
        get() = activeModal == HudModal.BAG ||
            activeModal == HudModal.CRAFT ||
            activeModal == HudModal.MARKET ||
            activeModal == HudModal.SETTINGS ||
            activeModal == HudModal.CLINIC_REPORT

    fun distanceTo(x: Float, z: Float): Float {
        val dx = abs(playerX - x)
        val dz = abs(playerZ - z)
        return kotlin.math.sqrt(dx * dx + dz * dz)
    }
}

sealed interface GameUiState {
    data object Loading : GameUiState
    data class Active(val snapshot: GameStateSnapshot) : GameUiState
    data class Error(val message: String) : GameUiState
}
