package com.example.domain

object ItemDatabase {
    const val ANY_FISH_INGREDIENT_KEY = "any_fish"

    private val baseItems: List<ItemDef> = listOf(
        // Core Tools
        ItemDef(
            id = "hoe_primitive",
            name = "Wooden Hoe",
            description = "Tills soil into 1.2m farm ridges in Grid Mode.",
            category = ItemCategory.TOOL,
            weightKg = 1.8f,
            basePrice = 0,
            stackMax = 1,
            toolType = ToolType.HOE,
            triggersGridMode = true,
            meshId = "tool_hoe",
            audioCue = AudioCue.HOE_TILL,
            accentHex = 0xFFD2A46D,
        ),
        ItemDef(
            id = "watering_can_primitive",
            name = "Copper-Rim Can",
            description = "Waters tilled plots (20 charges). Refill at Well or River.",
            category = ItemCategory.TOOL,
            weightKg = 2.2f,
            basePrice = 0,
            stackMax = 1,
            toolType = ToolType.WATERING_CAN,
            triggersGridMode = true,
            meshId = "tool_can",
            audioCue = AudioCue.WATER_SPLASH,
            accentHex = 0xFF42D7F5,
            maxCharges = 20,
        ),
        ItemDef(
            id = "axe_primitive",
            name = "Frontier Axe",
            description = "Chops oak and pine trees for timber, sap, and tree seeds.",
            category = ItemCategory.TOOL,
            weightKg = 2.1f,
            basePrice = 0,
            stackMax = 1,
            toolType = ToolType.AXE,
            meshId = "tool_axe",
            audioCue = AudioCue.AXE_WOOD,
            accentHex = 0xFFE88A3E,
        ),
        ItemDef(
            id = "pickaxe_primitive",
            name = "Iron Pickaxe",
            description = "Breaks stone, copper veins, geodes, and frozen winter river ice.",
            category = ItemCategory.TOOL,
            weightKg = 2.4f,
            basePrice = 0,
            stackMax = 1,
            toolType = ToolType.PICKAXE,
            meshId = "tool_pickaxe",
            audioCue = AudioCue.PICK_ORE,
            accentHex = 0xFFB5C4D0,
        ),
        ItemDef(
            id = "scythe_primitive",
            name = "Steel-Edge Scythe",
            description = "Required to cleanly harvest mature Wheat and cut tall grass.",
            category = ItemCategory.TOOL,
            weightKg = 1.7f,
            basePrice = 0,
            stackMax = 1,
            toolType = ToolType.SCYTHE,
            triggersGridMode = true,
            meshId = "tool_scythe",
            audioCue = AudioCue.HOE_TILL,
            accentHex = 0xFFD5E1E8,
        ),
        ItemDef(
            id = "water_canteen",
            name = "Water Canteen",
            description = "Holds 4 clean sips. Auto-sips below 20% hydration.",
            category = ItemCategory.GEAR,
            weightKg = 0.6f,
            basePrice = 120,
            stackMax = 1,
            toolType = ToolType.CANTEEN,
            vitalEffects = VitalEffects(thirstDelta = 35f, tempDeltaC = -1.2f),
            meshId = "canteen",
            audioCue = AudioCue.AUTO_SIP,
            accentHex = 0xFF42D7F5,
            maxCharges = 4,
        ),
        ItemDef(
            id = "oil_lantern",
            name = "Oil Lantern",
            description = "Warm belt-mounted dynamic point light (+3°C warmth).",
            category = ItemCategory.GEAR,
            weightKg = 0.9f,
            basePrice = 600,
            stackMax = 1,
            toolType = ToolType.LANTERN,
            meshId = "lantern",
            audioCue = AudioCue.CAMPFIRE_LIGHT,
            accentHex = 0xFFE9AE38,
        ),

        // Fertilizers
        ItemDef(
            id = "fert_basic",
            name = "Basic Fertilizer",
            description = "Enriches tilled soil (+15% Silver/Gold crop quality chance).",
            category = ItemCategory.FERTILIZER,
            weightKg = 0.25f,
            basePrice = 50,
            triggersGridMode = true,
            meshId = "seed_bag",
            accentHex = 0xFF8C6239,
        ),
        ItemDef(
            id = "fert_quality",
            name = "Quality Fertilizer",
            description = "Fish & sap humus blend (+35% Gold crop quality chance).",
            category = ItemCategory.FERTILIZER,
            weightKg = 0.25f,
            basePrice = 150,
            triggersGridMode = true,
            meshId = "seed_bag",
            accentHex = 0xFFE9AE38,
        ),
        ItemDef(
            id = "fert_speed_gro",
            name = "Speed-Gro",
            description = "Mineral stimulant cutting crop growth time by 15% (min 1d).",
            category = ItemCategory.FERTILIZER,
            weightKg = 0.25f,
            basePrice = 100,
            triggersGridMode = true,
            meshId = "seed_bag",
            accentHex = 0xFF42D7F5,
        ),

        // Deployables & Farm Tech
        ItemDef(
            id = "camping_tent",
            name = "Camping Tent",
            description = "Portable 2.4m shelter. Pitch in the wild to sleep and save.",
            category = ItemCategory.CAMPING,
            weightKg = 4.5f,
            basePrice = 250,
            stackMax = 3,
            triggersGridMode = true,
            meshId = "tent",
            audioCue = AudioCue.TENT_PITCH,
            accentHex = 0xFF5CE08E,
        ),
        ItemDef(
            id = "campfire_kit",
            name = "Campfire Kit",
            description = "Places a warm campfire (+14°C nearby) for cooking & night light.",
            category = ItemCategory.CAMPING,
            weightKg = 3.0f,
            basePrice = 60,
            stackMax = 5,
            triggersGridMode = true,
            meshId = "campfire",
            audioCue = AudioCue.CAMPFIRE_LIGHT,
            accentHex = 0xFFF06458,
        ),
        ItemDef(
            id = "lightning_rod",
            name = "Lightning Rod",
            description = "Protects crops in Summer Thunderstorms & generates Battery Packs.",
            category = ItemCategory.CAMPING,
            weightKg = 3.5f,
            basePrice = 320,
            stackMax = 5,
            triggersGridMode = true,
            meshId = "lightning_rod",
            audioCue = AudioCue.PICK_ORE,
            accentHex = 0xFF42D7F5,
        ),
        ItemDef(
            id = "battery_pack",
            name = "Battery Pack",
            description = "Storm-charged energy cell harvested from a Lightning Rod.",
            category = ItemCategory.RESOURCE,
            weightKg = 0.8f,
            basePrice = 500,
            meshId = "battery_pack",
            accentHex = 0xFF42D7F5,
        ),

        // Resources
        ItemDef("wood", "Timber Wood", "Felled oak and pine lumber for crafting and campfires.", ItemCategory.RESOURCE, 0.8f, 5, meshId = "wood", audioCue = AudioCue.AXE_WOOD, accentHex = 0xFF9C6B3F),
        ItemDef("stone", "Field Stone", "Heavy quarried stone for tools and shelters.", ItemCategory.RESOURCE, 1.4f, 3, meshId = "stone", audioCue = AudioCue.PICK_ORE, accentHex = 0xFF9BA4AE),
        ItemDef("sap", "Tree Sap", "Resinous sap used for bindings and Basic Fertilizer.", ItemCategory.RESOURCE, 0.15f, 2, meshId = "sap", accentHex = 0xFFE9AE38),
        ItemDef("copper_ore", "Copper Ore", "Raw mineral vein extracted from dense boulders.", ItemCategory.RESOURCE, 1.8f, 15, meshId = "ore", audioCue = AudioCue.PICK_ORE, accentHex = 0xFFD97D45),

        // Wild Foraging & Starter Survival Foods
        ItemDef("wild_berry", "Wild Meadow Berry", "Foraged berries (+12 Hunger, +8 Thirst, +8 Stamina).", ItemCategory.FOOD, 0.15f, 18, vitalEffects = VitalEffects(staminaDelta = 8f, hungerDelta = 12f, thirstDelta = 8f), meshId = "berry", accentHex = 0xFFB57BFF),
        ItemDef("wild_flower", "Meadow Blossom", "Spring wildflower (+6 Stamina, +5 Hunger).", ItemCategory.FOOD, 0.10f, 25, vitalEffects = VitalEffects(staminaDelta = 6f, hungerDelta = 5f), meshId = "wild_flower", accentHex = 0xFFFF8EC7),
        ItemDef("medicinal_herb", "Sunleaf Herb", "Healing spring herb (+15 HP & cures Waterborne Sickness).", ItemCategory.FOOD, 0.12f, 40, vitalEffects = VitalEffects(hpDelta = 15f, curesSickness = true), meshId = "medicinal_herb", accentHex = 0xFF5CE08E),
        ItemDef("edible_mushroom", "Woodland Chanterelle", "Autumn culinary mushroom (+18 Hunger, +12 Stamina).", ItemCategory.FOOD, 0.20f, 55, vitalEffects = VitalEffects(hungerDelta = 18f, staminaDelta = 12f), meshId = "edible_mushroom", accentHex = 0xFFE8A44C),
        ItemDef("toxic_mushroom", "Red Cap Toadstool", "Toxic Autumn fungus! Causes -25 HP & Sickness if eaten.", ItemCategory.FOOD, 0.20f, 20, vitalEffects = VitalEffects(hpDelta = -25f, causesSickness = true), meshId = "toxic_mushroom", accentHex = 0xFFFF453A),

        // Cooked Meals & Drinks
        ItemDef("roasted_roots", "Roasted Roots", "Warm campfire meal (+30 Hunger, +20 Stamina, +15 HP, +3°C).", ItemCategory.FOOD, 0.35f, 65, vitalEffects = VitalEffects(hpDelta = 15f, staminaDelta = 20f, hungerDelta = 30f, tempDeltaC = 3f), meshId = "meal", accentHex = 0xFFE88A3E),
        ItemDef("trail_ration", "Trail Ration", "Packed frontier meal (+40 Hunger, +25 Stamina).", ItemCategory.FOOD, 0.40f, 85, vitalEffects = VitalEffects(staminaDelta = 25f, hungerDelta = 40f), meshId = "ration", accentHex = 0xFFE9AE38),
        ItemDef("veg_soup", "Vegetable Soup", "Nourishing broth (+45 Hunger, +30 HP, +25 Stamina, +4°C).", ItemCategory.FOOD, 0.45f, 220, vitalEffects = VitalEffects(hpDelta = 30f, staminaDelta = 25f, hungerDelta = 45f, tempDeltaC = 4f), meshId = "meal", accentHex = 0xFF7BE07B),
        ItemDef("fresh_bread", "Fresh Bread", "Freshly baked wheat loaf (+35 Hunger, +20 Stamina).", ItemCategory.FOOD, 0.30f, 130, vitalEffects = VitalEffects(staminaDelta = 20f, hungerDelta = 35f), meshId = "meal", accentHex = 0xFFE8BA68),
        ItemDef("watermelon_juice", "Watermelon Juice", "Chilled melon drink (+60 Thirst, +30 Stamina, -6°C cooling).", ItemCategory.DRINK, 0.40f, 420, vitalEffects = VitalEffects(staminaDelta = 30f, thirstDelta = 60f, tempDeltaC = -6f), meshId = "flask", audioCue = AudioCue.AUTO_SIP, accentHex = 0xFFFF5C7C),
        ItemDef("pumpkin_pie", "Pumpkin Pie", "Rich pie (+80 Hunger, +50 HP, +50 Stamina, +15% mining speed!).", ItemCategory.FOOD, 0.50f, 650, vitalEffects = VitalEffects(hpDelta = 50f, staminaDelta = 50f, hungerDelta = 80f, grantsMiningBuff = true), meshId = "meal", accentHex = 0xFFFF8C2B),
        ItemDef("herbal_tea", "Warm Herbal Tea", "Winter tea (+30 Thirst, +10°C warmth, cures sickness).", ItemCategory.DRINK, 0.30f, 90, vitalEffects = VitalEffects(thirstDelta = 30f, tempDeltaC = 10f, curesSickness = true), meshId = "flask", audioCue = AudioCue.AUTO_SIP, accentHex = 0xFF5CE08E),
        ItemDef("clean_water_flask", "Spring Water Flask", "Pure chilled water (+35 Thirst, -2°C cooling).", ItemCategory.DRINK, 0.50f, 20, vitalEffects = VitalEffects(thirstDelta = 35f, tempDeltaC = -2f), meshId = "flask", audioCue = AudioCue.AUTO_SIP, accentHex = 0xFF42D7F5),
        ItemDef("puddle_water", "Stagnant Water", "Murky puddle water (+20 Thirst, risk of Waterborne Sickness!).", ItemCategory.DRINK, 0.50f, 0, vitalEffects = VitalEffects(thirstDelta = 20f, causesSickness = true), meshId = "flask", audioCue = AudioCue.WATER_SPLASH, accentHex = 0xFF7B8E62),
    )

    private val cropGeneratedItems: List<ItemDef> = CropCatalog.crops.flatMap { crop ->
        listOf(
            ItemDef(
                id = crop.seedId,
                name = crop.seedName,
                description = crop.description,
                category = ItemCategory.SEED,
                weightKg = 0.06f,
                basePrice = crop.seedPrice,
                triggersGridMode = true,
                meshId = "seed_bag",
                accentHex = crop.accentHex,
                seedCropId = crop.cropId,
                growthDays = crop.growthDays,
            ),
            ItemDef(
                id = crop.cropId,
                name = crop.name,
                description = crop.description,
                category = ItemCategory.CROP,
                weightKg = crop.cropWeightKg,
                basePrice = crop.cropPrice,
                vitalEffects = crop.vitalEffects,
                meshId = crop.cropId,
                accentHex = crop.accentHex,
            ),
        )
    }

    private val treeGeneratedItems: List<ItemDef> = CropCatalog.fruitTrees.flatMap { tree ->
        listOf(
            ItemDef(
                id = tree.saplingId,
                name = tree.saplingName,
                description = "Grows in 28 days (no water needed). Bears ${tree.name} daily in ${tree.season.displayName}.",
                category = ItemCategory.SAPLING,
                weightKg = 1.2f,
                basePrice = tree.saplingPrice,
                triggersGridMode = true,
                meshId = "fruit_tree_sapling",
                accentHex = tree.accentHex,
            ),
            ItemDef(
                id = tree.fruitId,
                name = tree.name,
                description = "Orchard fruit harvested in ${tree.season.displayName}.",
                category = ItemCategory.CROP,
                weightKg = 0.30f,
                basePrice = tree.fruitPrice,
                vitalEffects = tree.vitalEffects,
                meshId = "fruit_tree_mature",
                accentHex = tree.accentHex,
            ),
        )
    }

    private val items: List<ItemDef> =
        baseItems + cropGeneratedItems + treeGeneratedItems +
            ExplorationCatalog.items + RanchAndFishCatalog.items + Step5Catalog.items
    private val byId: Map<String, ItemDef> = items.associateBy { it.id }

    fun get(id: String): ItemDef? = byId[id]
    fun all(): List<ItemDef> = items
    fun ranchShopItems(): List<ItemDef> = RanchAndFishCatalog.ranchShopIds.mapNotNull { get(it) }

    fun marketItems(seasonFilter: Season? = null, festivalStrawberryUnlocked: Boolean = false): List<ItemDef> {
        val seeds = CropCatalog.crops
            .filter { crop ->
                (seasonFilter == null || seasonFilter in crop.seasons) &&
                    (crop.seedId != "seed_strawberry" || festivalStrawberryUnlocked)
            }
            .mapNotNull { get(it.seedId) }
        val saplings = CropCatalog.fruitTrees
            .filter { seasonFilter == null || seasonFilter == it.season }
            .mapNotNull { get(it.saplingId) }
        val supplies = listOfNotNull(
            get("fert_basic"), get("fert_quality"), get("fert_speed_gro"),
            get("trail_ration"), get("clean_water_flask"), get("water_canteen"),
            get("oil_lantern"), get("campfire_kit"), get("camping_tent"),
            get("chest"), get("medkit"), get("rod_bamboo"), get("fish_bait"), get("hay"),
        )
        return seeds + saplings + supplies
    }

    private fun categorize(r: CraftingRecipe): CraftingRecipe = when {
        r.outputItemId in setOf("roasted_roots", "veg_soup", "fresh_bread", "watermelon_juice", "pumpkin_pie", "herbal_tea", "grilled_steak", "trail_ration", "field_snack") ->
            r.copy(category = CraftCategory.COOKING)
        r.outputItemId in setOf("mayo_machine", "cheese_press", "preserves_jar", "keg", "loom", "oil_maker", "crystalarium") ->
            r.copy(category = CraftCategory.ARTISAN)
        r.outputItemId in setOf("sprinkler_basic", "sprinkler_quality", "sprinkler_iridium", "scarecrow", "lightning_rod", "charcoal_kiln", "rain_collector", "tapper", "furnace", "fert_basic", "fert_quality", "chest") ->
            r.copy(category = CraftCategory.FARM_TECH)
        else -> r.copy(category = CraftCategory.SURVIVAL)
    }

    val recipes: List<CraftingRecipe> = (listOf(
        CraftingRecipe("craft_campfire", "campfire_kit", 1, mapOf("wood" to 8, "stone" to 4), false, "Warmth (+14°C), night light, and outdoor cooking."),
        CraftingRecipe("craft_tent", "camping_tent", 1, mapOf("wood" to 14, "stone" to 6, "sap" to 2), false, "Portable 2.4m shelter to sleep & cloud-save anywhere."),
        CraftingRecipe("craft_fert_basic", "fert_basic", 1, mapOf("sap" to 2), false, "+15% Silver/Gold crop quality bonus."),
        CraftingRecipe("craft_fert_quality", "fert_quality", 1, mapOf("sap" to 2, ANY_FISH_INGREDIENT_KEY to 1), false, "+35% Gold crop quality bonus (uses 2 Sap + any Fish)."),
        CraftingRecipe("craft_lightning_rod", "lightning_rod", 1, mapOf("copper_ore" to 2, "stone" to 3), false, "Intercepts summer lightning to produce 500 G Battery Packs."),
        CraftingRecipe("craft_trail_ration", "trail_ration", 1, mapOf("wild_berry" to 2, "crop_potato" to 1), false, "Compact ration restoring +40 Hunger and +25 Stamina."),
        CraftingRecipe("craft_roasted_roots", "roasted_roots", 1, mapOf("crop_radish" to 1, "wood" to 1), true, "Campfire meal (+30 Hunger, +20 Stamina, +15 HP)."),
        CraftingRecipe("craft_veg_soup", "veg_soup", 1, mapOf("crop_potato" to 1, "crop_tomato" to 1), true, "Hot soup (+45 Hunger, +30 HP, +25 Stamina, +4°C).", requiresKitchen = true),
        CraftingRecipe("craft_fresh_bread", "fresh_bread", 1, mapOf("crop_wheat" to 2), true, "Baked from Golden Wheat (+35 Hunger, +20 Stamina).", requiresKitchen = true),
        CraftingRecipe("craft_watermelon_juice", "watermelon_juice", 1, mapOf("crop_watermelon" to 1), false, "Chilled juice (+60 Thirst, +30 Stamina, -6°C cooling).", requiresKitchen = true),
        CraftingRecipe("craft_pumpkin_pie", "pumpkin_pie", 1, mapOf("crop_pumpkin" to 1, "crop_wheat" to 1), true, "+80 Hunger, +50 HP/Stamina & +15% Mining speed buff!", requiresKitchen = true),
        CraftingRecipe("craft_herbal_tea", "herbal_tea", 1, mapOf("medicinal_herb" to 1, "wild_flower" to 1), true, "+30 Thirst, +10°C Winter warmth & cures sickness."),
    ) + ExplorationCatalog.recipes + RanchAndFishCatalog.recipes + Step5Catalog.recipes).map(::categorize)

    fun starterSlots(totalSlots: Int = 30): List<InventorySlot> {
        val base = MutableList(totalSlots) { InventorySlot(slotIndex = it) }
        base[0] = InventorySlot(0, "hoe_primitive", 1)
        base[1] = InventorySlot(1, "watering_can_primitive", 1, fillCharges = 20, maxCharges = 20)
        base[2] = InventorySlot(2, "axe_primitive", 1)
        base[3] = InventorySlot(3, "pickaxe_primitive", 1)
        base[4] = InventorySlot(4, "water_canteen", 1, fillCharges = 4, maxCharges = 4)
        base[5] = InventorySlot(5, "seed_radish", 6)
        base[6] = InventorySlot(6, "seed_potato", 3)
        base[7] = InventorySlot(7, "trail_ration", 2)
        base[8] = InventorySlot(8, "campfire_kit", 1)
        base[9] = InventorySlot(9, "sword_rusty", 1)
        base[10] = InventorySlot(10, "scythe_primitive", 1)
        base[11] = InventorySlot(11, "camping_tent", 1)
        return base
    }
}
