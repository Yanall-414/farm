package com.example.domain

enum class BuildingKind(val displayName: String) {
    COOP("Coop"),
    BARN("Barn"),
    SILO("Hay Silo");

    companion object {
        fun fromRaw(raw: String?): BuildingKind = entries.firstOrNull { it.name == raw } ?: COOP
    }
}

enum class AnimalSpecies(
    val displayName: String,
    val building: BuildingKind,
    val buyPrice: Int,
    val matureDays: Int,
    val produceIntervalDays: Int,
    val produceId: String,
    val largeProduceId: String,
    val collectionTool: ToolType?,
    val scale: Float,
    val accentHex: Long,
) {
    CHICKEN("Chicken", BuildingKind.COOP, 800, 3, 1, "egg", "large_egg", null, 0.52f, 0xFFF4EDE0),
    DUCK("Duck", BuildingKind.COOP, 1200, 5, 2, "duck_egg", "duck_egg", null, 0.58f, 0xFF4BA862),
    RABBIT("Wool Rabbit", BuildingKind.COOP, 8000, 6, 4, "rabbit_wool", "rabbit_wool", null, 0.55f, 0xFFEAE2EB),
    COW("Dairy Cow", BuildingKind.BARN, 1500, 5, 1, "milk", "large_milk", ToolType.MILK_PAIL, 1.35f, 0xFFF2F0ED),
    GOAT("Alpine Goat", BuildingKind.BARN, 4000, 5, 2, "goat_milk", "large_goat_milk", ToolType.MILK_PAIL, 0.98f, 0xFFC7B8A5),
    SHEEP("Wool Sheep", BuildingKind.BARN, 8000, 4, 3, "wool", "wool", ToolType.SHEARS, 1.05f, 0xFFF8F4EA),
    PIG("Truffle Pig", BuildingKind.BARN, 16000, 10, 1, "truffle", "truffle", null, 0.92f, 0xFFF098A4);

    companion object {
        fun fromRaw(raw: String?): AnimalSpecies = entries.firstOrNull { it.name == raw } ?: CHICKEN
    }
}

data class FarmAnimalState(
    val id: String,
    val species: AnimalSpecies,
    val name: String,
    val ageDays: Int = 0,
    val daysSinceProduce: Int = 0,
    val hearts: Int = 1,
    val fedToday: Boolean = false,
    val pettedToday: Boolean = false,
    val productReady: Boolean = false,
    val largeProduct: Boolean = false,
    val x: Float = -10.0f,
    val z: Float = -15.5f,
    val yawDeg: Float = 0f,
) {
    val isMature: Boolean get() = ageDays >= species.matureDays
}

enum class WaterBody(val displayName: String) {
    RIVER("Valley River"),
    MOUNTAIN_LAKE("Alpine Lake"),
    OCEAN_SHORE("Willow Ocean Shore"),
    CAVERN_POOL("Cavern Underground Pool");

    companion object {
        fun fromRaw(raw: String?): WaterBody = entries.firstOrNull { it.name == raw } ?: RIVER
    }
}

data class FishSpecies(
    val id: String,
    val name: String,
    val waterBody: WaterBody,
    val seasons: Set<Season>,
    val requiresRain: Boolean = false,
    val timeWindow: String = "Any",
    val minHour24: Int = 0,
    val maxHour24: Int = 24,
    val difficulty: Float,
    val basePrice: Int,
    val accentHex: Long,
    val description: String,
)

enum class WildlifeKind(
    val displayName: String,
    val maxHp: Int,
    val isAggressive: Boolean,
    val moveSpeed: Float,
    val attackDamage: Float,
    val meatDrop: Int,
    val peltDrop: Int,
    val scale: Float,
    val accentHex: Long,
) {
    DEER("Wild Forest Deer", 45, false, 4.4f, 0f, 3, 2, 1.35f, 0xFFB87642),
    WILD_RABBIT("Wild Hare", 16, false, 5.2f, 0f, 1, 1, 0.55f, 0xFFA89984),
    WOLF("Timber Wolf", 70, true, 3.8f, 13f, 2, 2, 1.05f, 0xFF6B7280);

    companion object {
        fun fromRaw(raw: String?): WildlifeKind = entries.firstOrNull { it.name == raw } ?: DEER
    }
}

data class WildCreatureEntity(
    val id: String,
    val zone: ZoneId,
    val kind: WildlifeKind,
    val x: Float,
    val z: Float,
    val yawDeg: Float = 0f,
    val hp: Int,
    val maxHp: Int,
    val attackCooldownSec: Float = 0f,
    val hitFlashSec: Float = 0f,
) {
    val isAlive: Boolean get() = hp > 0
}

enum class MachineKind(
    val itemId: String,
    val nodeKind: NodeKind,
    val displayName: String,
    val summary: String,
) {
    CHARCOAL_KILN("charcoal_kiln", NodeKind.CHARCOAL_KILN, "Charcoal Kiln", "Converts 10 Timber Wood into 1 Coal (30m)."),
    RAIN_COLLECTOR("rain_collector", NodeKind.RAIN_COLLECTOR, "Rain Collector", "Fills Spring Water Flask automatically during Rain or Storms."),
    KEG("keg", NodeKind.KEG, "Oak Keg", "Ferments Fruits into 3x Wine (4d) or Wheat into Pale Ale 200G (2d)."),
    PRESERVES_JAR("preserves_jar", NodeKind.PRESERVES_JAR, "Preserves Jar", "Pickles & Jams crops into 2x + 50G Artisanal Preserves (2d)."),
    CHEESE_PRESS("cheese_press", NodeKind.CHEESE_PRESS, "Cheese Press", "Presses Milk & Goat Milk into Artisan Cheese (3h)."),
    MAYO_MACHINE("mayo_machine", NodeKind.MAYO_MACHINE, "Mayonnaise Machine", "Whips Eggs & Duck Eggs into Gourmet Mayonnaise (3h)."),
    LOOM("loom", NodeKind.LOOM, "Weaving Loom", "Spins Sheep or Rabbit Wool into Cloth & Fine Cloth (4h)."),
    OIL_MAKER("oil_maker", NodeKind.OIL_MAKER, "Oil Maker", "Extracts Truffle Oil (1,065G) or Corn Cooking Oil (240G) (6h)."),
    CRYSTALARIUM("crystalarium", NodeKind.CRYSTALARIUM, "Crystalarium", "Duplicates any inserted Cavern Gem every 5 days!");

    companion object {
        fun fromRaw(raw: String?): MachineKind? = entries.firstOrNull { it.name == raw }
        fun fromNodeKind(kind: NodeKind): MachineKind? = entries.firstOrNull { it.nodeKind == kind }
        fun fromItemId(id: String?): MachineKind? = entries.firstOrNull { it.itemId == id }
    }
}

data class ArtisanMachineJob(
    val nodeId: String,
    val machineKind: MachineKind,
    val inputItemId: String,
    val outputItemId: String,
    val outputQty: Int,
    val startTotalGameMinutes: Float,
    val durationGameMinutes: Float,
    val repeatable: Boolean = false,
) {
    fun isReady(nowTotalGameMinutes: Float): Boolean =
        nowTotalGameMinutes >= startTotalGameMinutes + durationGameMinutes

    fun progress(nowTotalGameMinutes: Float): Float =
        if (durationGameMinutes <= 0f) 1f
        else ((nowTotalGameMinutes - startTotalGameMinutes) / durationGameMinutes).coerceIn(0f, 1f)
}

data class FishingMiniGameState(
    val waterBody: WaterBody,
    val targetFish: FishSpecies,
    val rodItemId: String,
    val hasBait: Boolean,
    val hasTackle: Boolean,
    val fishPos: Float = 0.45f,
    val fishTarget: Float = 0.65f,
    val fishTimerSec: Float = 0.8f,
    val barPos: Float = 0.45f,
    val barVel: Float = 0f,
    val barHeight: Float = 0.28f,
    val progress: Float = 0.30f,
    val isReeling: Boolean = false,
)
