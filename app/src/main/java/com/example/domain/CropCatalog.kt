package com.example.domain

enum class CropQuality(val displayName: String, val priceMultiplier: Float, val badgeShort: String) {
    NORMAL("Normal", 1.00f, ""),
    SILVER("Silver", 1.25f, "★"),
    GOLD("Gold", 1.50f, "★★"),
    IRIDIUM("Iridium", 2.00f, "★★★");

    companion object {
        fun fromRaw(raw: String?): CropQuality = entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class FertilizerType(val itemId: String, val displayName: String) {
    NONE("", "None"),
    BASIC("fert_basic", "Basic Fertilizer"),
    QUALITY("fert_quality", "Quality Fertilizer"),
    SPEED_GRO("fert_speed_gro", "Speed-Gro");

    companion object {
        fun fromRaw(raw: String?): FertilizerType = entries.firstOrNull { it.name == raw } ?: NONE
        fun fromItemId(id: String?): FertilizerType = entries.firstOrNull { it.itemId == id } ?: NONE
    }
}

data class CropSpecies(
    val seedId: String,
    val cropId: String,
    val name: String,
    val seedName: String,
    val seasons: Set<Season>,
    val seedPrice: Int,
    val cropPrice: Int,
    val growthDays: Int,
    val regrowDays: Int = 0,
    val harvestQtyMin: Int = 1,
    val harvestQtyMax: Int = 1,
    val bonusChance: Float = 0f,
    val isTrellis: Boolean = false,
    val canBeGiant: Boolean = false,
    val scytheHarvested: Boolean = false,
    val cropWeightKg: Float = 0.35f,
    val matureHeightM: Float = 0.55f,
    val accentHex: Long = 0xFF5CE08E,
    val vitalEffects: VitalEffects? = null,
    val description: String = "",
)

data class FruitTreeSpecies(
    val saplingId: String,
    val fruitId: String,
    val name: String,
    val saplingName: String,
    val season: Season,
    val saplingPrice: Int,
    val fruitPrice: Int,
    val accentHex: Long,
    val vitalEffects: VitalEffects,
)

object CropCatalog {
    val crops: List<CropSpecies> = listOf(
        // SPRING (5)
        CropSpecies(
            seedId = "seed_radish", cropId = "crop_radish", name = "Crisp Radish", seedName = "Radish Seeds",
            seasons = setOf(Season.SPRING), seedPrice = 20, cropPrice = 60, growthDays = 4,
            matureHeightM = 0.36f, accentHex = 0xFFF06458,
            vitalEffects = VitalEffects(staminaDelta = 5f, hungerDelta = 8f, thirstDelta = 3f),
            description = "Spring crop (4d). +8 Hunger, +5 Stamina.",
        ),
        CropSpecies(
            seedId = "seed_potato", cropId = "crop_potato", name = "Golden Potato", seedName = "Potato Seeds",
            seasons = setOf(Season.SPRING), seedPrice = 50, cropPrice = 120, growthDays = 6, bonusChance = 0.25f,
            matureHeightM = 0.42f, accentHex = 0xFFE9AE38,
            vitalEffects = VitalEffects(staminaDelta = 6f, hungerDelta = 10f),
            description = "Spring tuber (6d). 25% chance for bonus potato.",
        ),
        CropSpecies(
            seedId = "seed_green_bean", cropId = "crop_green_bean", name = "Green Bean", seedName = "Bean Starter",
            seasons = setOf(Season.SPRING), seedPrice = 60, cropPrice = 80, growthDays = 10, regrowDays = 3,
            isTrellis = true, matureHeightM = 1.45f, accentHex = 0xFF5CE08E,
            vitalEffects = VitalEffects(staminaDelta = 6f, hungerDelta = 9f),
            description = "Spring Trellis crop (10d, regrows 3d). Blocks movement.",
        ),
        CropSpecies(
            seedId = "seed_cauliflower", cropId = "crop_cauliflower", name = "Cauliflower", seedName = "Cauliflower Seeds",
            seasons = setOf(Season.SPRING), seedPrice = 80, cropPrice = 260, growthDays = 12,
            canBeGiant = true, cropWeightKg = 0.9f, matureHeightM = 0.65f, accentHex = 0xFFF6EFE2,
            vitalEffects = VitalEffects(staminaDelta = 12f, hungerDelta = 18f),
            description = "Spring prized crop (12d). Watered 3x3 plots can merge into a Giant Crop!",
        ),
        CropSpecies(
            seedId = "seed_strawberry", cropId = "crop_strawberry", name = "Strawberry", seedName = "Strawberry Seeds",
            seasons = setOf(Season.SPRING), seedPrice = 100, cropPrice = 140, growthDays = 8, regrowDays = 4,
            matureHeightM = 0.40f, accentHex = 0xFFFF5268,
            vitalEffects = VitalEffects(hungerDelta = 15f, thirstDelta = 10f, staminaDelta = 8f),
            description = "Sweet Spring berry (8d, regrows 4d). +15 Hunger, +10 Thirst.",
        ),

        // SUMMER (7)
        CropSpecies(
            seedId = "seed_wheat", cropId = "crop_wheat", name = "Golden Wheat", seedName = "Wheat Seeds",
            seasons = setOf(Season.SUMMER, Season.AUTUMN), seedPrice = 15, cropPrice = 45, growthDays = 4,
            scytheHarvested = true, cropWeightKg = 0.25f, matureHeightM = 1.05f, accentHex = 0xFFF2C94C,
            vitalEffects = null,
            description = "Summer/Autumn grain (4d). Harvest with Scythe. Inedible raw; mill into Fresh Bread.",
        ),
        CropSpecies(
            seedId = "seed_hot_pepper", cropId = "crop_hot_pepper", name = "Hot Pepper", seedName = "Pepper Seeds",
            seasons = setOf(Season.SUMMER), seedPrice = 40, cropPrice = 65, growthDays = 5, regrowDays = 3,
            matureHeightM = 0.65f, accentHex = 0xFFFF453A,
            vitalEffects = VitalEffects(hungerDelta = 6f, tempDeltaC = 4.5f),
            description = "Summer pepper (5d, regrows 3d). +6 Hunger & warms body temp.",
        ),
        CropSpecies(
            seedId = "seed_tomato", cropId = "crop_tomato", name = "Vine Tomato", seedName = "Tomato Seeds",
            seasons = setOf(Season.SUMMER), seedPrice = 60, cropPrice = 85, growthDays = 11, regrowDays = 4,
            bonusChance = 0.25f, matureHeightM = 0.95f, accentHex = 0xFFE8483C,
            vitalEffects = VitalEffects(hungerDelta = 8f, thirstDelta = 8f),
            description = "Summer crop (11d, regrows 4d). Chance for extra tomato.",
        ),
        CropSpecies(
            seedId = "seed_blueberry", cropId = "crop_blueberry", name = "Blueberry", seedName = "Blueberry Seeds",
            seasons = setOf(Season.SUMMER), seedPrice = 80, cropPrice = 75, growthDays = 13, regrowDays = 4,
            harvestQtyMin = 3, harvestQtyMax = 3, matureHeightM = 0.72f, accentHex = 0xFF4F8DFF,
            vitalEffects = VitalEffects(hungerDelta = 10f, thirstDelta = 6f, staminaDelta = 5f),
            description = "Summer bush (13d, regrows 4d). Yields 3 berries per harvest!",
        ),
        CropSpecies(
            seedId = "seed_watermelon", cropId = "crop_watermelon", name = "Watermelon", seedName = "Melon Seeds",
            seasons = setOf(Season.SUMMER), seedPrice = 120, cropPrice = 350, growthDays = 12,
            canBeGiant = true, cropWeightKg = 1.6f, matureHeightM = 0.50f, accentHex = 0xFF42D674,
            vitalEffects = VitalEffects(hungerDelta = 20f, thirstDelta = 35f, tempDeltaC = -2.5f),
            description = "Summer giant (12d). +20 Hunger, +35 Thirst. Can form 3x3 Giant Watermelon!",
        ),
        CropSpecies(
            seedId = "seed_corn", cropId = "crop_corn", name = "Sweet Corn", seedName = "Corn Seeds",
            seasons = setOf(Season.SUMMER, Season.AUTUMN), seedPrice = 150, cropPrice = 110, growthDays = 14, regrowDays = 4,
            matureHeightM = 1.60f, accentHex = 0xFFF7D44C,
            vitalEffects = VitalEffects(hungerDelta = 12f, staminaDelta = 8f),
            description = "Tall stalk (14d, regrows 4d). Thrives across both Summer & Autumn!",
        ),
        CropSpecies(
            seedId = "seed_starfruit", cropId = "crop_starfruit", name = "Starfruit", seedName = "Starfruit Seeds",
            seasons = setOf(Season.SUMMER), seedPrice = 400, cropPrice = 850, growthDays = 13,
            cropWeightKg = 0.6f, matureHeightM = 0.85f, accentHex = 0xFFFFD84D,
            vitalEffects = VitalEffects(hungerDelta = 35f, staminaDelta = 40f),
            description = "Rare exotic Summer fruit (13d). +35 Hunger, +40 Stamina.",
        ),

        // AUTUMN (5)
        CropSpecies(
            seedId = "seed_eggplant", cropId = "crop_eggplant", name = "Eggplant", seedName = "Eggplant Seeds",
            seasons = setOf(Season.AUTUMN), seedPrice = 40, cropPrice = 75, growthDays = 5, regrowDays = 5,
            matureHeightM = 0.65f, accentHex = 0xFF9E62FF,
            vitalEffects = VitalEffects(hungerDelta = 10f, staminaDelta = 6f),
            description = "Autumn crop (5d, regrows 5d).",
        ),
        CropSpecies(
            seedId = "seed_yam", cropId = "crop_yam", name = "Autumn Yam", seedName = "Yam Seeds",
            seasons = setOf(Season.AUTUMN), seedPrice = 60, cropPrice = 180, growthDays = 10,
            matureHeightM = 0.45f, accentHex = 0xFFD97D45,
            vitalEffects = VitalEffects(hungerDelta = 18f, staminaDelta = 10f),
            description = "Hearty Autumn root (10d).",
        ),
        CropSpecies(
            seedId = "seed_pumpkin", cropId = "crop_pumpkin", name = "Pumpkin", seedName = "Pumpkin Seeds",
            seasons = setOf(Season.AUTUMN), seedPrice = 100, cropPrice = 320, growthDays = 13,
            canBeGiant = true, cropWeightKg = 1.8f, matureHeightM = 0.60f, accentHex = 0xFFFF8C2B,
            vitalEffects = VitalEffects(hungerDelta = 22f, staminaDelta = 12f),
            description = "Prized Autumn gourd (13d). Can merge into a 3x3 Giant Pumpkin!",
        ),
        CropSpecies(
            seedId = "seed_grape", cropId = "crop_grape", name = "Concord Grape", seedName = "Grape Starter",
            seasons = setOf(Season.AUTUMN), seedPrice = 60, cropPrice = 95, growthDays = 10, regrowDays = 3,
            isTrellis = true, matureHeightM = 1.50f, accentHex = 0xFFB57BFF,
            vitalEffects = VitalEffects(hungerDelta = 10f, thirstDelta = 12f),
            description = "Autumn Trellis vine (10d, regrows 3d). Blocks movement.",
        ),
        CropSpecies(
            seedId = "seed_cranberry", cropId = "crop_cranberry", name = "Cranberry", seedName = "Cranberry Seeds",
            seasons = setOf(Season.AUTUMN), seedPrice = 240, cropPrice = 130, growthDays = 7, regrowDays = 5,
            harvestQtyMin = 2, harvestQtyMax = 2, matureHeightM = 0.48f, accentHex = 0xFFE23D54,
            vitalEffects = VitalEffects(hungerDelta = 12f, thirstDelta = 6f),
            description = "Autumn bog berry (7d, regrows 5d). Yields 2 per harvest.",
        ),
    )

    val fruitTrees: List<FruitTreeSpecies> = listOf(
        FruitTreeSpecies(
            saplingId = "sapling_cherry", fruitId = "fruit_cherry", name = "Cherry", saplingName = "Cherry Sapling",
            season = Season.SPRING, saplingPrice = 3400, fruitPrice = 120, accentHex = 0xFFFF5C7C,
            vitalEffects = VitalEffects(hungerDelta = 14f, thirstDelta = 10f, staminaDelta = 10f),
        ),
        FruitTreeSpecies(
            saplingId = "sapling_orange", fruitId = "fruit_orange", name = "Orange", saplingName = "Orange Sapling",
            season = Season.SUMMER, saplingPrice = 4000, fruitPrice = 150, accentHex = 0xFFFFA52B,
            vitalEffects = VitalEffects(hungerDelta = 15f, thirstDelta = 18f, staminaDelta = 12f),
        ),
        FruitTreeSpecies(
            saplingId = "sapling_apple", fruitId = "fruit_apple", name = "Honey Apple", saplingName = "Apple Sapling",
            season = Season.AUTUMN, saplingPrice = 4000, fruitPrice = 150, accentHex = 0xFFE84C42,
            vitalEffects = VitalEffects(hungerDelta = 18f, thirstDelta = 12f, staminaDelta = 12f),
        ),
        FruitTreeSpecies(
            saplingId = "sapling_pomegranate", fruitId = "fruit_pomegranate", name = "Pomegranate", saplingName = "Pomegranate Sapling",
            season = Season.AUTUMN, saplingPrice = 6000, fruitPrice = 220, accentHex = 0xFFB8254A,
            vitalEffects = VitalEffects(hungerDelta = 20f, thirstDelta = 15f, staminaDelta = 18f),
        ),
    )

    private val bySeedId = crops.associateBy { it.seedId }
    private val byCropId = crops.associateBy { it.cropId }
    private val bySaplingId = fruitTrees.associateBy { it.saplingId }
    private val byFruitId = fruitTrees.associateBy { it.fruitId }

    fun cropBySeed(seedId: String?): CropSpecies? = seedId?.let { bySeedId[it] }
    fun cropByProduce(cropId: String?): CropSpecies? = cropId?.let { byCropId[it] }
    fun treeBySapling(saplingId: String?): FruitTreeSpecies? = saplingId?.let { bySaplingId[it] }
    fun treeByFruit(fruitId: String?): FruitTreeSpecies? = fruitId?.let { byFruitId[it] }
}
