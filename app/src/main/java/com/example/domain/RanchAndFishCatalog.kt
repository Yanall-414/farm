package com.example.domain

data class ArtisanProcessSpec(
    val outputItemId: String,
    val outputQty: Int,
    val inputQty: Int = 1,
    val durationHours: Float,
    val repeatable: Boolean = false,
)

object RanchAndFishCatalog {

    // 25 Distinct Fish Species across 4 Water Bodies, Seasons, Weather & Time of Day
    val fishSpecies: List<FishSpecies> = listOf(
        // RIVER (7)
        FishSpecies("fish_chub", "Valley Chub", WaterBody.RIVER, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), false, "Any", 0, 24, 0.25f, 45, 0xFF8CA88E, "Common valley river minnow (45G)."),
        FishSpecies("fish_sunfish", "Golden Sunfish", WaterBody.RIVER, setOf(Season.SPRING, Season.SUMMER), false, "6AM–7PM", 6, 19, 0.30f, 55, 0xFFE9AE38, "Sunny daytime river fish (55G)."),
        FishSpecies("fish_catfish", "Storm Catfish", WaterBody.RIVER, setOf(Season.SPRING, Season.AUTUMN), true, "Rainy", 6, 24, 0.65f, 240, 0xFF5D7285, "Only bites in Rain/Storms! Strong pull (240G)."),
        FishSpecies("fish_shad", "Silver Shad", WaterBody.RIVER, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN), true, "Rainy", 9, 24, 0.42f, 95, 0xFFB8C4D0, "Rain-loving silver river fish (95G)."),
        FishSpecies("fish_salmon", "Autumn Salmon", WaterBody.RIVER, setOf(Season.AUTUMN), false, "Any", 6, 22, 0.50f, 150, 0xFFF06458, "Vibrant Autumn spawning salmon (150G)."),
        FishSpecies("fish_pike", "Northern Pike", WaterBody.RIVER, setOf(Season.SUMMER, Season.WINTER), false, "Any", 0, 24, 0.55f, 140, 0xFF5CE08E, "Aggressive river predator (140G)."),
        FishSpecies("fish_tiger_trout", "Tiger Trout", WaterBody.RIVER, setOf(Season.AUTUMN, Season.WINTER), false, "6AM–8PM", 6, 20, 0.60f, 190, 0xFFFF8C2B, "Rare striped hybrid trout (190G)."),

        // MOUNTAIN LAKE (7)
        FishSpecies("fish_carp", "Alpine Carp", WaterBody.MOUNTAIN_LAKE, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN), false, "Any", 0, 24, 0.20f, 40, 0xFFD99B66, "Docile mountain lake carp (40G)."),
        FishSpecies("fish_largemouth", "Peaks Bass", WaterBody.MOUNTAIN_LAKE, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), false, "6AM–7PM", 6, 19, 0.45f, 130, 0xFF42A85E, "Prize daytime mountain bass (130G)."),
        FishSpecies("fish_bullhead", "Stone Bullhead", WaterBody.MOUNTAIN_LAKE, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), false, "Any", 0, 24, 0.35f, 90, 0xFF7D6B5E, "Bottom-dwelling lake fish (90G)."),
        FishSpecies("fish_walleye", "Midnight Walleye", WaterBody.MOUNTAIN_LAKE, setOf(Season.AUTUMN, Season.WINTER), true, "Night/Rain", 17, 24, 0.55f, 180, 0xFFE8BA68, "Nocturnal cold-water catch (180G)."),
        FishSpecies("fish_sturgeon", "Royal Sturgeon", WaterBody.MOUNTAIN_LAKE, setOf(Season.SUMMER, Season.WINTER), false, "6AM–7PM", 6, 19, 0.78f, 360, 0xFF42D7F5, "Massive armored lake fish (360G)."),
        FishSpecies("fish_lingcod", "Glacier Lingcod", WaterBody.MOUNTAIN_LAKE, setOf(Season.WINTER), false, "Any", 0, 24, 0.72f, 280, 0xFF81D4FA, "Icy winter fighter (280G)."),
        FishSpecies("fish_legend", "Legend of Peaks", WaterBody.MOUNTAIN_LAKE, setOf(Season.SPRING), true, "Spring Rain", 6, 22, 0.92f, 1500, 0xFFFFCA3A, "Mythic Sovereign Fish! Spring Rain only (1,500G)."),

        // OCEAN SHORE (7)
        FishSpecies("fish_anchovy", "Bay Anchovy", WaterBody.OCEAN_SHORE, setOf(Season.SPRING, Season.AUTUMN), false, "Any", 0, 24, 0.25f, 40, 0xFF9EB3C2, "Small coastal baitfish (40G)."),
        FishSpecies("fish_sardine", "Silver Sardine", WaterBody.OCEAN_SHORE, setOf(Season.SPRING, Season.AUTUMN, Season.WINTER), false, "Any", 6, 19, 0.28f, 55, 0xFFC5D5E0, "Shimmery coastal shoal fish (55G)."),
        FishSpecies("fish_red_mullet", "Crimson Mullet", WaterBody.OCEAN_SHORE, setOf(Season.SUMMER, Season.WINTER), false, "6AM–7PM", 6, 19, 0.48f, 120, 0xFFF06458, "Warm cove reef fish (120G)."),
        FishSpecies("fish_tuna", "Bluefin Tuna", WaterBody.OCEAN_SHORE, setOf(Season.SUMMER, Season.WINTER), false, "6AM–7PM", 6, 19, 0.65f, 220, 0xFF3898FF, "Swift deep-cove swimmer (220G)."),
        FishSpecies("fish_puffer", "Solar Pufferfish", WaterBody.OCEAN_SHORE, setOf(Season.SUMMER), false, "12PM–4PM", 12, 16, 0.74f, 320, 0xFFFFD84D, "Bites only during Summer midday heat (320G)."),
        FishSpecies("fish_super_cucumber", "Starlight Sea-Cuc", WaterBody.OCEAN_SHORE, setOf(Season.SUMMER, Season.AUTUMN), false, "6PM–2AM", 18, 24, 0.70f, 380, 0xFFB57BFF, "Glowing nocturnal ocean treasure (380G)."),
        FishSpecies("fish_crimson_king", "Crimson Tide King", WaterBody.OCEAN_SHORE, setOf(Season.SUMMER), false, "Summer", 6, 20, 0.90f, 1200, 0xFFFF453A, "Legendary Summer Ocean Monarch (1,200G)."),

        // CAVERN POOL (4)
        FishSpecies("fish_ghostfish", "Pale Ghostfish", WaterBody.CAVERN_POOL, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), false, "Cavern", 0, 24, 0.45f, 110, 0xFFE2ECF5, "Translucent cavern pool swimmer (110G)."),
        FishSpecies("fish_ice_pip", "Ice Pip", WaterBody.CAVERN_POOL, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), false, "F15+ Cavern", 0, 24, 0.76f, 520, 0xFF42D7F5, "Frozen abyss fish chilling the line (520G)."),
        FishSpecies("fish_lava_eel", "Volcanic Lava Eel", WaterBody.CAVERN_POOL, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), false, "F45+ Cavern", 0, 24, 0.85f, 750, 0xFFFF5722, "Thrives in molten volcanic cavern pools (750G)."),
        FishSpecies("fish_void_salmon", "Abyssal Void Salmon", WaterBody.CAVERN_POOL, setOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), false, "F30+ Cavern", 0, 24, 0.82f, 950, 0xFF9E62FF, "Arcane deep-cavern sovereign fish (950G)."),
    )

    val fishById: Map<String, FishSpecies> = fishSpecies.associateBy { it.id }

    private val fishItems: List<ItemDef> = fishSpecies.map { f ->
        ItemDef(
            id = f.id,
            name = f.name,
            description = "${f.description} (${f.waterBody.displayName})",
            category = ItemCategory.FISH,
            weightKg = 0.65f,
            basePrice = f.basePrice,
            vitalEffects = VitalEffects(hpDelta = 8f, staminaDelta = 15f, hungerDelta = 12f),
            meshId = "fish",
            accentHex = f.accentHex,
        )
    }

    val gearAndRanchItems: List<ItemDef> = listOf(
        // 3 Fishing Rods + Bait + Tackle + Ranch Tools + Hay
        ItemDef("rod_bamboo", "Bamboo Fishing Pole", "Entry fishing rod (500G). Cast near rivers, lakes, ocean, or cavern pools.", ItemCategory.TOOL, 1.4f, 500, 1, toolType = ToolType.FISHING_ROD, meshId = "tool_rod", audioCue = AudioCue.FISH_SPLASH, accentHex = 0xFFD9AE5F),
        ItemDef("rod_fiberglass", "Fiberglass Rod", "Upgraded rod (1,800G) using Fish Bait for 2x faster bites & rare catches.", ItemCategory.TOOL, 1.5f, 1800, 1, toolType = ToolType.FISHING_ROD, meshId = "tool_rod", audioCue = AudioCue.FISH_SPLASH, accentHex = 0xFF42D7F5),
        ItemDef("rod_iridium", "Iridium Master Rod", "Master rod (7,500G) combining Bait + Tackle for easier legendary catches.", ItemCategory.TOOL, 1.6f, 7500, 1, toolType = ToolType.FISHING_ROD, meshId = "tool_rod", audioCue = AudioCue.FISH_SPLASH, accentHex = 0xFFB57BFF),
        ItemDef("fish_bait", "Wriggling Bait", "Consumed automatically when casting Fiberglass or Iridium Rods.", ItemCategory.RESOURCE, 0.05f, 5, meshId = "sap", accentHex = 0xFFF06458),
        ItemDef("trap_bobber", "Trap Bobber Tackle", "Slows catch-progress loss with an Iridium Rod.", ItemCategory.GEAR, 0.25f, 500, 1, meshId = "seed_bag", accentHex = 0xFF5CE08E),
        ItemDef("milk_pail", "Steel Milk Pail", "Collects fresh Milk and Goat Milk from mature Barns.", ItemCategory.TOOL, 1.2f, 1000, 1, toolType = ToolType.MILK_PAIL, meshId = "canteen", accentHex = 0xFFD8DEE9),
        ItemDef("shears", "Rancher Shears", "Shears plush Wool from mature Sheep.", ItemCategory.TOOL, 0.9f, 1000, 1, toolType = ToolType.SHEARS, meshId = "tool_scythe", accentHex = 0xFFB5C4D0),
        ItemDef("hay", "Dry Pasture Hay", "Nutritious fodder for Silo troughs & winter Barn/Coop feeding.", ItemCategory.RESOURCE, 0.35f, 20, meshId = "crop_wheat", accentHex = 0xFFF2C94C),

        // Livestock Produce
        ItemDef("egg", "Farm Egg", "Fresh Coop egg (60G). Whip into Mayonnaise.", ItemCategory.ANIMAL_PRODUCT, 0.15f, 60, vitalEffects = VitalEffects(hungerDelta = 10f, staminaDelta = 8f), meshId = "egg", accentHex = 0xFFF6EFE2),
        ItemDef("large_egg", "Large Farm Egg", "Prized heart-bonded egg (100G). Makes Gold Mayo!", ItemCategory.ANIMAL_PRODUCT, 0.25f, 100, vitalEffects = VitalEffects(hungerDelta = 16f, staminaDelta = 12f), meshId = "egg", accentHex = 0xFFFFE0A3),
        ItemDef("duck_egg", "Duck Egg", "Rich turquoise Coop egg (110G).", ItemCategory.ANIMAL_PRODUCT, 0.20f, 110, vitalEffects = VitalEffects(hungerDelta = 14f, staminaDelta = 10f), meshId = "egg", accentHex = 0xFF7BE0AD),
        ItemDef("rabbit_wool", "Silky Rabbit Wool", "Soft luxury fiber (350G). Spin into Fine Cloth.", ItemCategory.ANIMAL_PRODUCT, 0.25f, 350, meshId = "cloth", accentHex = 0xFFEAE2EB),
        ItemDef("milk", "Fresh Cow Milk", "Creamy Barn milk (130G). Restores +20 Thirst & Hunger.", ItemCategory.ANIMAL_PRODUCT, 0.60f, 130, vitalEffects = VitalEffects(hungerDelta = 15f, thirstDelta = 20f, staminaDelta = 14f), meshId = "flask", accentHex = 0xFFF9F9F9),
        ItemDef("large_milk", "Large Cow Milk", "Rich cream-top milk (200G). Presses into Gold Cheese!", ItemCategory.ANIMAL_PRODUCT, 0.90f, 200, vitalEffects = VitalEffects(hungerDelta = 24f, thirstDelta = 30f, staminaDelta = 22f), meshId = "flask", accentHex = 0xFFFFF4D2),
        ItemDef("goat_milk", "Alpine Goat Milk", "Savory goat milk (230G).", ItemCategory.ANIMAL_PRODUCT, 0.55f, 230, vitalEffects = VitalEffects(hungerDelta = 20f, thirstDelta = 25f, staminaDelta = 18f), meshId = "flask", accentHex = 0xFFEBE4D8),
        ItemDef("large_goat_milk", "Large Goat Milk", "Aged creamery goat milk (350G).", ItemCategory.ANIMAL_PRODUCT, 0.85f, 350, vitalEffects = VitalEffects(hungerDelta = 30f, thirstDelta = 35f, staminaDelta = 26f), meshId = "flask", accentHex = 0xFFE9AE38),
        ItemDef("wool", "Fluffy Sheep Wool", "Warm sheared fleece (340G). Spin on a Loom.", ItemCategory.ANIMAL_PRODUCT, 0.45f, 340, meshId = "cloth", accentHex = 0xFFF8F4EA),
        ItemDef("truffle", "Black Forest Truffle", "Rare gourmet fungus rooted outdoors by Pigs (625G).", ItemCategory.ANIMAL_PRODUCT, 0.30f, 625, vitalEffects = VitalEffects(hungerDelta = 20f, staminaDelta = 18f), meshId = "edible_mushroom", accentHex = 0xFF4A3728),

        // Artisan Processed Goods
        ItemDef("mayonnaise", "Artisan Mayonnaise", "Whipped farm egg mayonnaise (200G).", ItemCategory.ANIMAL_PRODUCT, 0.30f, 200, vitalEffects = VitalEffects(hungerDelta = 25f, staminaDelta = 15f), meshId = "jar", accentHex = 0xFFFFEE99),
        ItemDef("gold_mayonnaise", "Gold Mayonnaise", "Velvety large-egg mayonnaise (300G).", ItemCategory.ANIMAL_PRODUCT, 0.35f, 300, vitalEffects = VitalEffects(hungerDelta = 35f, staminaDelta = 25f), meshId = "jar", accentHex = 0xFFFFD166),
        ItemDef("duck_mayonnaise", "Duck Mayonnaise", "Chef-grade duck egg mayonnaise (380G).", ItemCategory.ANIMAL_PRODUCT, 0.35f, 380, vitalEffects = VitalEffects(hungerDelta = 40f, staminaDelta = 28f), meshId = "jar", accentHex = 0xFFA3F7BF),
        ItemDef("cheese", "Farmhouse Cheese", "Aged cheddar wheel (250G). +40 Hunger, +35 Stamina.", ItemCategory.ANIMAL_PRODUCT, 0.45f, 250, vitalEffects = VitalEffects(hpDelta = 15f, staminaDelta = 35f, hungerDelta = 40f), meshId = "cheese", accentHex = 0xFFFFCA3A),
        ItemDef("gold_cheese", "Reserve Gold Cheese", "Creamery reserve cheddar (375G).", ItemCategory.ANIMAL_PRODUCT, 0.50f, 375, vitalEffects = VitalEffects(hpDelta = 25f, staminaDelta = 50f, hungerDelta = 55f), meshId = "cheese", accentHex = 0xFFE9AE38),
        ItemDef("goat_cheese", "Alpine Goat Cheese", "Tangy soft chèvre (420G).", ItemCategory.ANIMAL_PRODUCT, 0.45f, 420, vitalEffects = VitalEffects(hpDelta = 25f, staminaDelta = 45f, hungerDelta = 50f), meshId = "cheese", accentHex = 0xFFF4EFE6),
        ItemDef("gold_goat_cheese", "Aged Gold Goat Cheese", "Gourmet cave-aged chèvre (630G).", ItemCategory.ANIMAL_PRODUCT, 0.50f, 630, vitalEffects = VitalEffects(hpDelta = 40f, staminaDelta = 65f, hungerDelta = 70f), meshId = "cheese", accentHex = 0xFFFFD84D),
        ItemDef("cloth", "Woven Wool Cloth", "Tightly loomed rustic wool fabric (470G).", ItemCategory.ANIMAL_PRODUCT, 0.40f, 470, meshId = "cloth", accentHex = 0xFFE2E8F0),
        ItemDef("fine_cloth", "Fine Angora Cloth", "Lustrous rabbit-wool cloth (500G).", ItemCategory.ANIMAL_PRODUCT, 0.35f, 500, meshId = "cloth", accentHex = 0xFFF3E8FF),
        ItemDef("truffle_oil", "Pure Truffle Oil", "Ultra-lucrative aromatic delicacy (1,065G).", ItemCategory.ANIMAL_PRODUCT, 0.40f, 1065, vitalEffects = VitalEffects(staminaDelta = 35f, hungerDelta = 30f), meshId = "flask", accentHex = 0xFFE9AE38),
        ItemDef("cooking_oil", "Golden Corn Oil", "Pressed sweet-corn culinary oil (240G).", ItemCategory.ANIMAL_PRODUCT, 0.40f, 240, meshId = "flask", accentHex = 0xFFF7D44C),
        ItemDef("artisan_wine", "Valley Reserve Wine", "Oak-keg fermented vintage wine (520G).", ItemCategory.DRINK, 0.70f, 520, vitalEffects = VitalEffects(staminaDelta = 45f, thirstDelta = 25f), meshId = "flask", accentHex = 0xFF9E2A5C),
        ItemDef("starfruit_wine", "Starfruit Grand Vintage", "Legendary cellar-aged Starfruit Wine (2,550G!).", ItemCategory.DRINK, 0.75f, 2550, vitalEffects = VitalEffects(hpDelta = 50f, staminaDelta = 90f, thirstDelta = 40f), meshId = "flask", accentHex = 0xFFFFD84D),
        ItemDef("melon_wine", "Summer Melon Wine", "Sweet ruby-gold Watermelon Wine (1,050G).", ItemCategory.DRINK, 0.75f, 1050, vitalEffects = VitalEffects(staminaDelta = 60f, thirstDelta = 45f), meshId = "flask", accentHex = 0xFFFF5C7C),
        ItemDef("pale_ale", "Frontier Pale Ale", "Golden wheat ale brewed in an Oak Keg (200G).", ItemCategory.DRINK, 0.55f, 200, vitalEffects = VitalEffects(staminaDelta = 28f, thirstDelta = 25f), meshId = "flask", accentHex = 0xFFD9822B),
        ItemDef("artisan_preserves", "Homestead Preserves", "Pickled vegetables & sweet orchard jams (290G).", ItemCategory.FOOD, 0.45f, 290, vitalEffects = VitalEffects(hungerDelta = 35f, staminaDelta = 25f), meshId = "jar", accentHex = 0xFFE8483C),
        ItemDef("golden_pickles", "Prized Pumpkin Pickles", "High-grade jar preserves (690G).", ItemCategory.FOOD, 0.55f, 690, vitalEffects = VitalEffects(hungerDelta = 55f, staminaDelta = 40f), meshId = "jar", accentHex = 0xFFFF8C2B),

        // Hunting & Wild Drops
        ItemDef("raw_meat", "Raw Wild Meat", "Fresh venison or hare cut (50G). Grill over a Campfire.", ItemCategory.FOOD, 0.60f, 50, vitalEffects = VitalEffects(hungerDelta = 8f, causesSickness = true), meshId = "ration", accentHex = 0xFFC94A4A),
        ItemDef("grilled_steak", "Campfire Steak", "Charred savory steak (+50 Hunger, +25 HP, +15 Stamina, +4°C).", ItemCategory.FOOD, 0.50f, 140, vitalEffects = VitalEffects(hpDelta = 25f, staminaDelta = 15f, hungerDelta = 50f, tempDeltaC = 4f), meshId = "meal", accentHex = 0xFFA64B2A),
        ItemDef("animal_pelt", "Cured Animal Pelt", "Thick warm hide (80G) used for Fur Parkas & Snare upgrades.", ItemCategory.RESOURCE, 0.85f, 80, meshId = "armor", accentHex = 0xFF8C5A34),
        ItemDef("fur_parka", "Alpine Fur Parka", "Equip for -15% damage & strong cold insulation.", ItemCategory.GEAR, 3.0f, 1200, 1, armorTierGranted = 1, meshId = "armor", accentHex = 0xFF9C6B3F),

        // Placeable Automation & Craft Machines
        ItemDef("sprinkler_basic", "Basic Sprinkler", "Automatically waters 4 orthogonal farm tiles each morning.", ItemCategory.CAMPING, 2.0f, 200, 10, triggersGridMode = true, meshId = "sprinkler", accentHex = 0xFF42D7F5),
        ItemDef("sprinkler_quality", "Quality Sprinkler", "Automatically waters all 8 surrounding tiles (3x3) each morning.", ItemCategory.CAMPING, 2.5f, 650, 10, triggersGridMode = true, meshId = "sprinkler", accentHex = 0xFFE9AE38),
        ItemDef("sprinkler_iridium", "Iridium Sprinkler", "Waters 24 surrounding tiles (5x5) every morning!", ItemCategory.CAMPING, 3.0f, 2200, 10, triggersGridMode = true, meshId = "sprinkler", accentHex = 0xFFB57BFF),
        ItemDef("scarecrow", "Straw Scarecrow", "Protects crops within an 8-tile radius from overnight crows.", ItemCategory.CAMPING, 3.2f, 150, 5, triggersGridMode = true, meshId = "scarecrow", accentHex = 0xFFE8A44C),
        ItemDef("snare_trap", "Hunting Snare Trap", "Place in Misty Woods or Northern Peaks to trap hares overnight.", ItemCategory.CAMPING, 1.5f, 120, 5, triggersGridMode = true, meshId = "snare_trap", accentHex = 0xFF9C6B3F),
        ItemDef("charcoal_kiln", "Charcoal Kiln", "Converts 10 Wood into 1 Coal in 30 minutes.", ItemCategory.CAMPING, 5.0f, 250, 5, triggersGridMode = true, meshId = "charcoal_kiln", accentHex = 0xFF4A4E54),
        ItemDef("rain_collector", "Rain Collector", "Fills Spring Water Flasks automatically whenever it rains.", ItemCategory.CAMPING, 4.5f, 280, 5, triggersGridMode = true, meshId = "rain_collector", accentHex = 0xFF3898FF),
        ItemDef("keg", "Oak Keg", "Ferments Fruits into 3x Wine or Wheat into Pale Ale.", ItemCategory.CAMPING, 5.5f, 450, 8, triggersGridMode = true, meshId = "keg", accentHex = 0xFFD9822B),
        ItemDef("preserves_jar", "Preserves Jar", "Turns crops & berries into 2x + 50G Artisanal Preserves.", ItemCategory.CAMPING, 4.0f, 380, 8, triggersGridMode = true, meshId = "preserves_jar", accentHex = 0xFFE8483C),
        ItemDef("cheese_press", "Cheese Press", "Presses Cow & Goat Milk into Artisan Cheese (3h).", ItemCategory.CAMPING, 5.0f, 420, 5, triggersGridMode = true, meshId = "cheese_press", accentHex = 0xFFFFCA3A),
        ItemDef("mayo_machine", "Mayonnaise Machine", "Turns Eggs into Gourmet Mayonnaise (3h).", ItemCategory.CAMPING, 4.0f, 360, 5, triggersGridMode = true, meshId = "mayo_machine", accentHex = 0xFFFFEE99),
        ItemDef("loom", "Weaving Loom", "Spins Sheep or Rabbit Wool into Cloth (4h).", ItemCategory.CAMPING, 6.0f, 520, 5, triggersGridMode = true, meshId = "loom", accentHex = 0xFFF3E8FF),
        ItemDef("oil_maker", "Oil Maker", "Presses Truffles (1,065G) & Sweet Corn (240G) into Oil (6h).", ItemCategory.CAMPING, 6.0f, 640, 5, triggersGridMode = true, meshId = "oil_maker", accentHex = 0xFFE9AE38),
        ItemDef("crystalarium", "Crystalarium", "Duplicates any inserted Cavern Gem every 5 days!", ItemCategory.CAMPING, 7.0f, 3200, 3, triggersGridMode = true, meshId = "crystalarium", accentHex = 0xFFB57BFF),
    )

    val items: List<ItemDef> = fishItems + gearAndRanchItems

    val ranchShopIds: List<String> = listOf(
        "hay", "milk_pail", "shears", "rod_bamboo", "rod_fiberglass", "rod_iridium",
        "fish_bait", "trap_bobber", "snare_trap",
    )

    val recipes: List<CraftingRecipe> = listOf(
        CraftingRecipe("craft_grilled_steak", "grilled_steak", 1, mapOf("raw_meat" to 1, "wood" to 1), true, "Savory Campfire Steak (+50 Hunger, +25 HP, +15 Stamina)."),
        CraftingRecipe("craft_fur_parka", "fur_parka", 1, mapOf("animal_pelt" to 4, "cloth" to 1), false, "Warm wilderness coat (-15% damage, Alpine cold insulation)."),
        CraftingRecipe("craft_snare_trap", "snare_trap", 1, mapOf("wood" to 8, "iron_bar" to 1), false, "Place in Woods or Peaks to trap wild hares overnight."),
        CraftingRecipe("craft_sprinkler_basic", "sprinkler_basic", 1, mapOf("copper_bar" to 1, "iron_bar" to 1), false, "Waters 4 orthogonal tiles automatically every morning."),
        CraftingRecipe("craft_sprinkler_quality", "sprinkler_quality", 1, mapOf("iron_bar" to 1, "gold_bar" to 1, "refined_quartz" to 1), false, "Waters 8 surrounding tiles (3x3) every morning."),
        CraftingRecipe("craft_sprinkler_iridium", "sprinkler_iridium", 1, mapOf("gold_bar" to 1, "iridium_bar" to 1, "battery_pack" to 1), false, "Waters 24 surrounding tiles (5x5) every morning!"),
        CraftingRecipe("craft_scarecrow", "scarecrow", 1, mapOf("wood" to 20, "coal" to 1, "crop_wheat" to 5), false, "Shields crops within an 8-tile radius against crows."),
        CraftingRecipe("craft_charcoal_kiln", "charcoal_kiln", 1, mapOf("wood" to 20, "copper_bar" to 2), false, "Turns 10 Wood into 1 Coal in 30m."),
        CraftingRecipe("craft_rain_collector", "rain_collector", 1, mapOf("wood" to 16, "copper_bar" to 1), false, "Collects Spring Water Flasks during rainy days."),
        CraftingRecipe("craft_mayo_machine", "mayo_machine", 1, mapOf("wood" to 15, "stone" to 15, "copper_bar" to 1), false, "Turns Eggs into Gourmet Mayonnaise (3h)."),
        CraftingRecipe("craft_cheese_press", "cheese_press", 1, mapOf("wood" to 25, "stone" to 20, "copper_bar" to 1), false, "Presses Milk into Cheese & Goat Cheese (3h)."),
        CraftingRecipe("craft_preserves_jar", "preserves_jar", 1, mapOf("wood" to 25, "stone" to 20, "coal" to 4), false, "Produces 2x+50G Artisanal Preserves over 2 days."),
        CraftingRecipe("craft_keg", "keg", 1, mapOf("wood" to 20, "copper_bar" to 1, "iron_bar" to 1, "oak_resin" to 1), false, "Ferments 3x Fruit Wine or Pale Ale over 2–4 days."),
        CraftingRecipe("craft_loom", "loom", 1, mapOf("wood" to 30, "pine_tar" to 1, "animal_pelt" to 2), false, "Spins Sheep or Rabbit Wool into Cloth (4h)."),
        CraftingRecipe("craft_oil_maker", "oil_maker", 1, mapOf("hardwood" to 15, "gold_bar" to 1, "sap" to 10), false, "Presses Truffle Oil (1,065G) & Corn Oil (240G) (6h)."),
        CraftingRecipe("craft_crystalarium", "crystalarium", 1, mapOf("stone" to 40, "gold_bar" to 3, "iridium_bar" to 1, "battery_pack" to 1), false, "Duplicates any inserted Gem every 5 days!"),
    )

    private val gemIds = setOf("quartz", "refined_quartz", "aquamarine", "amethyst", "topaz", "emerald", "ruby", "diamond")

    fun resolveProcess(kind: MachineKind, inputId: String): ArtisanProcessSpec? = when (kind) {
        MachineKind.CHARCOAL_KILN -> if (inputId == "wood") ArtisanProcessSpec("coal", 1, inputQty = 10, durationHours = 0.5f) else null
        MachineKind.RAIN_COLLECTOR -> null // Auto-triggers on Rainy/Stormy morning!
        MachineKind.MAYO_MACHINE -> when (inputId) {
            "egg" -> ArtisanProcessSpec("mayonnaise", 1, 1, 3f)
            "large_egg" -> ArtisanProcessSpec("gold_mayonnaise", 1, 1, 3f)
            "duck_egg" -> ArtisanProcessSpec("duck_mayonnaise", 1, 1, 3f)
            else -> null
        }
        MachineKind.CHEESE_PRESS -> when (inputId) {
            "milk" -> ArtisanProcessSpec("cheese", 1, 1, 3f)
            "large_milk" -> ArtisanProcessSpec("gold_cheese", 1, 1, 3f)
            "goat_milk" -> ArtisanProcessSpec("goat_cheese", 1, 1, 3f)
            "large_goat_milk" -> ArtisanProcessSpec("gold_goat_cheese", 1, 1, 3f)
            else -> null
        }
        MachineKind.LOOM -> when (inputId) {
            "wool" -> ArtisanProcessSpec("cloth", 1, 1, 4f)
            "rabbit_wool" -> ArtisanProcessSpec("fine_cloth", 1, 1, 4f)
            else -> null
        }
        MachineKind.OIL_MAKER -> when (inputId) {
            "truffle" -> ArtisanProcessSpec("truffle_oil", 1, 1, 6f)
            "crop_corn" -> ArtisanProcessSpec("cooking_oil", 1, 1, 6f)
            else -> null
        }
        MachineKind.KEG -> when (inputId) {
            "crop_wheat" -> ArtisanProcessSpec("pale_ale", 1, 1, 48f)
            "crop_starfruit" -> ArtisanProcessSpec("starfruit_wine", 1, 1, 96f)
            "crop_watermelon" -> ArtisanProcessSpec("melon_wine", 1, 1, 96f)
            "fruit_cherry", "fruit_orange", "fruit_apple", "fruit_pomegranate",
            "crop_strawberry", "crop_blueberry", "crop_grape", "crop_cranberry", "wild_berry" ->
                ArtisanProcessSpec("artisan_wine", 1, 1, 96f)
            else -> null
        }
        MachineKind.PRESERVES_JAR -> when {
            inputId == "crop_pumpkin" -> ArtisanProcessSpec("golden_pickles", 1, 1, 48f)
            inputId.startsWith("crop_") || inputId.startsWith("fruit_") || inputId == "wild_berry" ->
                ArtisanProcessSpec("artisan_preserves", 1, 1, 48f)
            else -> null
        }
        MachineKind.CRYSTALARIUM -> if (inputId in gemIds) ArtisanProcessSpec(inputId, 1, 1, 120f, repeatable = true) else null
    }
}
