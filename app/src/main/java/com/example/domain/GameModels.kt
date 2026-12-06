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

enum class WeatherType(val displayName: String, val autoWaters: Boolean = false) {
    SUNNY("Sunny"),
    CLOUDY("Cloudy"),
    RAINY("Rainy", autoWaters = true),
    WINDY("Windy"),
    THUNDERSTORM("Storm", autoWaters = true),
    HEATWAVE("Heatwave"),
    SNOW("Snow"),
    BLIZZARD("Blizzard"),
    FREEZING_CLEAR("Freezing");

    companion object {
        fun fromRaw(raw: String?): WeatherType = entries.firstOrNull { it.name == raw } ?: SUNNY
    }
}

enum class ZoneId(val displayName: String, val ambientTempOffsetC: Float) {
    HOMESTEAD("The Homestead", 0f),
    WILLOW_TOWN("Willow Town", 0.5f),
    MISTY_WOODS("Misty Woods", -2.5f),
    NORTHERN_PEAKS("Northern Peaks", -11.5f),
    CAVERN("Deep Cavern", -4.0f);

    companion object {
        fun fromRaw(raw: String?): ZoneId = entries.firstOrNull { it.name == raw } ?: HOMESTEAD
    }
}

enum class ItemCategory {
    TOOL, SEED, SAPLING, FERTILIZER, CROP, RESOURCE, FOOD, DRINK, GEAR, CAMPING, WEAPON, FISH, ANIMAL_PRODUCT,
    GEODE, ARTIFACT,
}

enum class ToolType {
    HOE, WATERING_CAN, AXE, PICKAXE, SCYTHE, CANTEEN, LANTERN, WEAPON, BOW, FISHING_ROD, MILK_PAIL, SHEARS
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

    fun nextTier(): ToolTier? = entries.firstOrNull { it.level == level + 1 }

    fun aoeOffsets(tool: ToolType, yawDeg: Float): List<Pair<Int, Int>> {
        if (tool == ToolType.SCYTHE) {
            val r = when (this) {
                PRIMITIVE -> 0
                COPPER, IRON -> 1
                SILVER, GOLD -> 2
                IRIDIUM -> 3
            }
            return (-r..r).flatMap { dx -> (-r..r).map { dz -> dx to dz } }
        }
        val rad = Math.toRadians(yawDeg.toDouble())
        val fx = kotlin.math.sin(rad)
        val fz = kotlin.math.cos(rad)
        val stepX = if (abs(fx) >= abs(fz)) (if (fx >= 0) 1 else -1) else 0
        val stepZ = if (abs(fz) > abs(fx)) (if (fz >= 0) 1 else -1) else 0
        val sideX = -stepZ
        val sideZ = stepX
        return when (this) {
            PRIMITIVE -> listOf(0 to 0)
            COPPER -> (0..2).map { i -> stepX * i to stepZ * i }
            IRON -> (0..4).map { i -> stepX * i to stepZ * i }
            SILVER -> (-1..1).flatMap { s -> (0..2).map { f -> stepX * f + sideX * s to stepZ * f + sideZ * s } }
            GOLD -> (-1..1).flatMap { s -> (0..5).map { f -> stepX * f + sideX * s to stepZ * f + sideZ * s } }
            IRIDIUM -> (-2..3).flatMap { s -> (0..5).map { f -> stepX * f + sideX * s to stepZ * f + sideZ * s } }
        }
    }

    companion object {
        fun fromLevel(level: Int): ToolTier = entries.firstOrNull { it.level == level } ?: PRIMITIVE
        fun fromRaw(raw: String?): ToolTier = entries.firstOrNull { it.name == raw } ?: PRIMITIVE
    }
}

enum class GrassDensity(val displayName: String, val multiplier: Float) {
    OFF("Off", 0f),
    STANDARD("Standard", 0.65f),
    DENSE("Dense", 1.0f);

    companion object {
        fun fromRaw(raw: String?): GrassDensity = entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class GraphicsQuality(val displayName: String, val shadowMapSize: Int, val bloomEnabled: Boolean, val particleScale: Float) {
    MEDIUM("Medium", 1024, false, 0.65f),
    HIGH("High", 1536, true, 1.0f),
    ULTRA("Ultra", 2048, true, 1.45f);

    fun applyPreset(current: GameSettings): GameSettings = when (this) {
        MEDIUM -> current.copy(
            graphicsQuality = this,
            rainShaderEnabled = true,
            waterReflectionsEnabled = false,
            dynamicCloudsEnabled = true,
            volumetricRaysEnabled = false,
            grassDensity = GrassDensity.OFF,
            ssaoAndBloomEnabled = false,
        )
        HIGH -> current.copy(
            graphicsQuality = this,
            rainShaderEnabled = true,
            waterReflectionsEnabled = true,
            dynamicCloudsEnabled = true,
            volumetricRaysEnabled = true,
            grassDensity = GrassDensity.STANDARD,
            ssaoAndBloomEnabled = true,
        )
        ULTRA -> current.copy(
            graphicsQuality = this,
            rainShaderEnabled = true,
            waterReflectionsEnabled = true,
            dynamicCloudsEnabled = true,
            volumetricRaysEnabled = true,
            grassDensity = GrassDensity.DENSE,
            ssaoAndBloomEnabled = true,
        )
    }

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
    AXE_WOOD, PICK_ORE, HOE_TILL, WATER_SPLASH, AUTO_SIP, STOMACH_GROWL,
    LOW_STAMINA_BREATH, FOOTSTEP_GRASS, FOOTSTEP_STONE, COIN_TRADE, UI_TAP,
    MONSTER_HIT, FISH_SPLASH, TENT_PITCH, CAMPFIRE_LIGHT, SLEEP_CHIME,
    GIFT, GEODE_CRACK, FESTIVAL, CHEST_OPEN, DOOR_BUILD,
    MUSIC_FARM, MUSIC_TOWN, MUSIC_WOODS, MUSIC_PEAKS, MUSIC_CAVE, MUSIC_TENSION,
}

enum class CameraMode {
    ORBIT, GRID_MODE,
}

enum class HudModal {
    NONE, BAG, CRAFT, MARKET, SETTINGS, SLEEP_PROMPT, CLINIC_REPORT,
    WORLD_MAP, SMITHY, CAVERN_ELEVATOR, SMELTER, FISHING, LIVESTOCK, ARTISAN_MACHINE,
    NPC_DIALOGUE, SOCIAL_DIRECTORY, MAILBOX, CARPENTRY, TAILOR, FESTIVAL, CHEST, SHIPPING_SUMMARY,
}

enum class NodeKind {
    OAK_TREE, PINE_TREE, HARDWOOD_MAPLE,
    STONE_BOULDER, COPPER_NODE, CAVE_ROCK, CAVE_LADDER,
    WILD_BERRY_BUSH, CAMPFIRE, TENT, LIGHTNING_ROD, FURNACE,
    WILD_FLOWER, MEDICINAL_HERB, EDIBLE_MUSHROOM, TOXIC_MUSHROOM,
    RUIN_PILLAR, PORTAL_GATE, GARRICK_ANVIL,
    COOP_BUILDING, BARN_BUILDING, SILO_BUILDING, RANCH_SIGN, FISHING_SPOT,
    CHARCOAL_KILN, RAIN_COLLECTOR, KEG, PRESERVES_JAR, CHEESE_PRESS, MAYO_MACHINE,
    LOOM, OIL_MAKER, CRYSTALARIUM, SPRINKLER_BASIC, SPRINKLER_QUALITY, SPRINKLER_IRIDIUM,
    SCARECROW, SNARE_TRAP,
    CHEST, MAILBOX, GREENHOUSE, CARPENTRY_BENCH, TAILOR_COUNTER, FESTIVAL_TOTEM,
}

enum class MonsterKind {
    GREEN_SLIME, CAVE_BUG, ICE_BAT, SKELETON, BLUE_SLIME,
    SHADOW_GHOST, FIRE_BAT, STONE_GOLEM, MINI_DRAGON, CAVE_MUMMY, GOLDEN_SLIME,
}

data class VitalEffects(
    val hpDelta: Float = 0f,
    val staminaDelta: Float = 0f,
    val hungerDelta: Float = 0f,
    val thirstDelta: Float = 0f,
    val tempDeltaC: Float = 0f,
    val causesSickness: Boolean = false,
    val curesSickness: Boolean = false,
    val grantsMiningBuff: Boolean = false,
    val maxHpDelta: Float = 0f,
    val maxStaminaDelta: Float = 0f,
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
    val weaponMinDmg: Int = 0,
    val weaponMaxDmg: Int = 0,
    val weaponRange: Float = 2.4f,
    val armorTierGranted: Int = 0,
)

data class InventorySlot(
    val slotIndex: Int,
    val itemId: String? = null,
    val quantity: Int = 0,
    val fillCharges: Int = 0,
    val maxCharges: Int = 0,
    val quality: CropQuality = CropQuality.NORMAL,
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
    val miningSpeedBuff: Boolean = false,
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
    val minuteOfDay: Float = 360f,
    val weather: WeatherType = WeatherType.SUNNY,
) {
    val normalizedDayClock: Float get() = ((minuteOfDay % 1440f) / 1440f).coerceIn(0f, 1f)
    val totalAbsoluteDay: Int get() = (year - 1) * 112 + season.ordinal * 28 + day
    val totalGameMinutes: Float get() = totalAbsoluteDay * 1440f + minuteOfDay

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
    val gx: Int, val gz: Int,
    val tilled: Boolean = false, val watered: Boolean = false, val frozen: Boolean = false,
    val seedId: String? = null, val fertilizer: FertilizerType = FertilizerType.NONE,
    val growthDays: Int = 0, val maxGrowthDays: Int = 4,
    val readyToHarvest: Boolean = false, val isGiant: Boolean = false,
) {
    val key: String get() = "${gx}_$gz"
    val growthProgress: Float
        get() = if (seedId == null || maxGrowthDays <= 0) 0f
        else (growthDays.toFloat() / maxGrowthDays.toFloat()).coerceIn(0f, 1f)
}

data class FruitTreeState(
    val id: String, val saplingId: String, val gx: Int, val gz: Int,
    val ageDays: Int = 0, val fruitReady: Boolean = false,
) {
    val isMature: Boolean get() = ageDays >= 28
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
    val batteryReady: Boolean = false,
    val hasTapper: Boolean = false,
    val tapperReadyAbsDay: Int = 0,
    val oreVariant: String = "",
    val portalTarget: String = "",
) {
    val isActive: Boolean get() = hp > 0
}

data class CraftingRecipe(
    val id: String,
    val outputItemId: String,
    val outputQty: Int,
    val ingredients: Map<String, Int>,
    val requiresCampfire: Boolean = false,
    val description: String,
    val requiresKitchen: Boolean = false,
    val category: CraftCategory = CraftCategory.SURVIVAL,
)

data class FloatingIndicator(
    val id: Long,
    val worldX: Float, val worldY: Float, val worldZ: Float,
    val text: String, val colorArgb: Long, val ageSec: Float = 0f,
)

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFpsMode: TargetFpsMode = TargetFpsMode.UNLIMITED,
    val masterVolume: Float = 0.85f,
    val sfxVolume: Float = 0.90f,
    val musicVolume: Float = 0.55f,
    val hapticsEnabled: Boolean = true,
    val rainShaderEnabled: Boolean = true,
    val waterReflectionsEnabled: Boolean = true,
    val dynamicCloudsEnabled: Boolean = true,
    val volumetricRaysEnabled: Boolean = true,
    val grassDensity: GrassDensity = GrassDensity.STANDARD,
    val ssaoAndBloomEnabled: Boolean = true,
)

data class ContextualAction(
    val label: String,
    val enabled: Boolean,
    val targetKind: String,
    val targetId: String = "",
    val secondaryLabel: String? = null,
    val secondaryTargetKind: String = "",
    val secondaryTargetId: String = "",
)

data class GameStateSnapshot(
    val gold: Int = 500,
    val festivalTokens: Int = 0,
    val time: TimeState = TimeState(),
    val vitals: VitalsState = VitalsState(),
    val activeZone: ZoneId = ZoneId.HOMESTEAD,
    val cavernFloor: Int = 0,
    val unlockedElevatorFloor: Int = 0,
    val playerX: Float = -4.0f,
    val playerZ: Float = -6.0f,
    val playerYawDeg: Float = 0f,
    val isMoving: Boolean = false,
    val isSprinting: Boolean = false,
    val backpackTier: Int = 0,
    val armorTier: Int = 0,
    val houseTier: Int = 0, // 0=Starter, 1=Kitchen, 2=Nursery, 3=Cellar
    val greenhouseRestored: Boolean = false,
    val ownedTailorGearIds: Set<String> = emptySet(),
    val activeHotbarIndex: Int = 0,
    val slots: List<InventorySlot> = emptyList(),
    val chests: Map<String, ChestContainer> = emptyMap(),
    val activeChestNodeId: String? = null,
    val farmTiles: Map<String, FarmTileState> = emptyMap(),
    val fruitTrees: List<FruitTreeState> = emptyList(),
    val worldNodes: List<WorldNode> = emptyList(),
    val explorationNodes: Map<ZoneId, List<WorldNode>> = emptyMap(),
    val cavernNodes: List<WorldNode> = emptyList(),
    val activeMonsters: List<MonsterEntity> = emptyList(),
    val activeArrows: List<ProjectileArrow> = emptyList(),
    val activeSmelters: List<ActiveSmelter> = emptyList(),
    val pendingToolUpgrade: ToolUpgradeJob? = null,
    val activeSmelterNodeId: String? = null,
    val coopTier: Int = 0,
    val barnTier: Int = 0,
    val siloBuilt: Boolean = false,
    val siloHay: Int = 0,
    val animals: List<FarmAnimalState> = emptyList(),
    val wildlife: List<WildCreatureEntity> = emptyList(),
    val machineJobs: List<ArtisanMachineJob> = emptyList(),
    val activeMachineNodeId: String? = null,
    val fishingGame: FishingMiniGameState? = null,
    val lostAndFound: List<LostItemEntry> = emptyList(),
    val museumArtifacts: Set<String> = emptySet(),
    val shippingBinGoldPending: Int = 0,
    val shippingBinItems: List<ShippingLineItem> = emptyList(),
    val lastShippingSummary: ShippingSummary? = null,
    val npcSocials: Map<String, NpcSocialState> = emptyMap(),
    val npcPoses: List<NpcRuntimePose> = emptyList(),
    val activeNpcId: String? = null,
    val activeNpcLine: String = "",
    val mailbox: List<MailMessage> = emptyList(),
    val festivalState: FestivalActiveState? = null,
    val festivalStrawberryUnlocked: Boolean = false,
    val riverIceBroken: Boolean = false,
    val snowCoverAmount: Float = 0f,
    val inHotSprings: Boolean = false,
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
    val isGuestMode: Boolean = false,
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
    val unreadMailCount: Int get() = mailbox.count { !it.read || (it.attachedItemId != null && !it.claimed) || (it.attachedGold > 0 && !it.claimed) }
    val hasGeneralShopDiscount: Boolean get() = npcSocials["npc_arthur"]?.hasDiscountPerk == true || mailbox.any { it.unlocksDiscount && it.claimed }
    val houseKitchenUnlocked: Boolean get() = houseTier >= 1
    val houseNurseryUnlocked: Boolean get() = houseTier >= 2
    val houseCellarUnlocked: Boolean get() = houseTier >= 3
    val clothingColdBonusC: Float
        get() {
            var c = 0f
            if ("coat_wool" in ownedTailorGearIds) c += 10f
            if ("gloves_wool" in ownedTailorGearIds) c += 5f
            return c
        }
    val clothingHeatCoolingC: Float
        get() = if ("hat_sun" in ownedTailorGearIds) 6f else 0f
    val armorReductionFraction: Float
        get() = when (armorTier) {
            1 -> 0.15f
            2 -> 0.30f
            3 -> 0.50f
            else -> 0f
        }
    val isClockPaused: Boolean
        get() = activeModal in setOf(
            HudModal.BAG, HudModal.CRAFT, HudModal.MARKET, HudModal.SETTINGS,
            HudModal.CLINIC_REPORT, HudModal.SMITHY, HudModal.CAVERN_ELEVATOR,
            HudModal.WORLD_MAP, HudModal.SMELTER, HudModal.FISHING,
            HudModal.LIVESTOCK, HudModal.ARTISAN_MACHINE,
            HudModal.NPC_DIALOGUE, HudModal.SOCIAL_DIRECTORY, HudModal.MAILBOX,
            HudModal.CARPENTRY, HudModal.TAILOR, HudModal.FESTIVAL,
            HudModal.CHEST, HudModal.SHIPPING_SUMMARY,
        )

    fun nodesForActiveZone(): List<WorldNode> = when (activeZone) {
        ZoneId.HOMESTEAD -> worldNodes
        ZoneId.CAVERN -> cavernNodes
        else -> explorationNodes[activeZone].orEmpty()
    }

    fun withActiveZoneNodes(updated: List<WorldNode>): GameStateSnapshot = when (activeZone) {
        ZoneId.HOMESTEAD -> copy(worldNodes = updated)
        ZoneId.CAVERN -> copy(cavernNodes = updated)
        else -> copy(explorationNodes = explorationNodes + (activeZone to updated))
    }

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
