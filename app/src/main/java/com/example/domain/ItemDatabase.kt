package com.example.domain

object ItemDatabase {
    private val items: List<ItemDef> = listOf(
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
            description = "Chops oak and pine trees for timber and sap.",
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
            description = "Breaks stone boulders and copper veins.",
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

        // Camping & Survival Deployables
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

        // Starter Seeds & Crops
        ItemDef(
            id = "seed_radish",
            name = "Radish Seeds",
            description = "Spring crop. Matures in 4 watered days.",
            category = ItemCategory.SEED,
            weightKg = 0.05f,
            basePrice = 20,
            triggersGridMode = true,
            meshId = "seed_bag",
            accentHex = 0xFFF06458,
            seedCropId = "crop_radish",
            growthDays = 4,
        ),
        ItemDef(
            id = "crop_radish",
            name = "Crisp Radish",
            description = "Fresh spring root (+8 Hunger, +5 Stamina, +3 Thirst).",
            category = ItemCategory.CROP,
            weightKg = 0.35f,
            basePrice = 60,
            vitalEffects = VitalEffects(staminaDelta = 5f, hungerDelta = 8f, thirstDelta = 3f),
            meshId = "crop_radish",
            accentHex = 0xFFF06458,
        ),
        ItemDef(
            id = "seed_potato",
            name = "Potato Seeds",
            description = "Hardy spring tuber. Matures in 6 watered days.",
            category = ItemCategory.SEED,
            weightKg = 0.08f,
            basePrice = 50,
            triggersGridMode = true,
            meshId = "seed_bag",
            accentHex = 0xFFD2A46D,
            seedCropId = "crop_potato",
            growthDays = 6,
        ),
        ItemDef(
            id = "crop_potato",
            name = "Golden Potato",
            description = "Hearty tuber (+10 Hunger, +6 Stamina).",
            category = ItemCategory.CROP,
            weightKg = 0.45f,
            basePrice = 120,
            vitalEffects = VitalEffects(staminaDelta = 6f, hungerDelta = 10f),
            meshId = "crop_potato",
            accentHex = 0xFFE9AE38,
        ),

        // Resources
        ItemDef(
            id = "wood",
            name = "Timber Wood",
            description = "Felled oak and pine lumber for crafting and campfires.",
            category = ItemCategory.RESOURCE,
            weightKg = 0.8f,
            basePrice = 5,
            meshId = "wood",
            audioCue = AudioCue.AXE_WOOD,
            accentHex = 0xFF9C6B3F,
        ),
        ItemDef(
            id = "stone",
            name = "Field Stone",
            description = "Heavy quarried stone for tools and shelters.",
            category = ItemCategory.RESOURCE,
            weightKg = 1.4f,
            basePrice = 3,
            meshId = "stone",
            audioCue = AudioCue.PICK_ORE,
            accentHex = 0xFF9BA4AE,
        ),
        ItemDef(
            id = "sap",
            name = "Tree Sap",
            description = "Resinous sap used for bindings and waterproofing.",
            category = ItemCategory.RESOURCE,
            weightKg = 0.15f,
            basePrice = 2,
            meshId = "sap",
            accentHex = 0xFFE9AE38,
        ),
        ItemDef(
            id = "copper_ore",
            name = "Copper Ore",
            description = "Raw mineral vein extracted from dense boulders.",
            category = ItemCategory.RESOURCE,
            weightKg = 1.8f,
            basePrice = 15,
            meshId = "ore",
            audioCue = AudioCue.PICK_ORE,
            accentHex = 0xFFD97D45,
        ),

        // Food & Drinks
        ItemDef(
            id = "wild_berry",
            name = "Wild Meadow Berry",
            description = "Sweet foraged berries (+12 Hunger, +8 Thirst, +8 Stamina).",
            category = ItemCategory.FOOD,
            weightKg = 0.15f,
            basePrice = 18,
            vitalEffects = VitalEffects(staminaDelta = 8f, hungerDelta = 12f, thirstDelta = 8f),
            meshId = "berry",
            accentHex = 0xFFB57BFF,
        ),
        ItemDef(
            id = "roasted_roots",
            name = "Roasted Roots",
            description = "Warm campfire meal (+30 Hunger, +20 Stamina, +15 HP, +3°C).",
            category = ItemCategory.FOOD,
            weightKg = 0.35f,
            basePrice = 65,
            vitalEffects = VitalEffects(hpDelta = 15f, staminaDelta = 20f, hungerDelta = 30f, tempDeltaC = 3f),
            meshId = "meal",
            accentHex = 0xFFE88A3E,
        ),
        ItemDef(
            id = "trail_ration",
            name = "Trail Ration",
            description = "Packed frontier meal (+40 Hunger, +25 Stamina).",
            category = ItemCategory.FOOD,
            weightKg = 0.40f,
            basePrice = 85,
            vitalEffects = VitalEffects(staminaDelta = 25f, hungerDelta = 40f),
            meshId = "ration",
            accentHex = 0xFFE9AE38,
        ),
        ItemDef(
            id = "clean_water_flask",
            name = "Spring Water Flask",
            description = "Pure chilled water (+35 Thirst, -2°C cooling).",
            category = ItemCategory.DRINK,
            weightKg = 0.50f,
            basePrice = 20,
            vitalEffects = VitalEffects(thirstDelta = 35f, tempDeltaC = -2f),
            meshId = "flask",
            audioCue = AudioCue.AUTO_SIP,
            accentHex = 0xFF42D7F5,
        ),
        ItemDef(
            id = "puddle_water",
            name = "Stagnant Water",
            description = "Murky puddle water (+20 Thirst, risk of Waterborne Sickness!).",
            category = ItemCategory.DRINK,
            weightKg = 0.50f,
            basePrice = 0,
            vitalEffects = VitalEffects(thirstDelta = 20f, causesSickness = true),
            meshId = "flask",
            audioCue = AudioCue.WATER_SPLASH,
            accentHex = 0xFF7B8E62,
        ),
    )

    private val byId: Map<String, ItemDef> = items.associateBy { it.id }

    fun get(id: String): ItemDef? = byId[id]

    fun all(): List<ItemDef> = items

    fun marketItems(): List<ItemDef> = listOfNotNull(
        get("seed_radish"),
        get("seed_potato"),
        get("trail_ration"),
        get("clean_water_flask"),
        get("water_canteen"),
        get("oil_lantern"),
        get("campfire_kit"),
        get("camping_tent"),
    )

    val recipes: List<CraftingRecipe> = listOf(
        CraftingRecipe(
            id = "craft_campfire",
            outputItemId = "campfire_kit",
            outputQty = 1,
            ingredients = mapOf("wood" to 8, "stone" to 4),
            requiresCampfire = false,
            description = "Warmth (+14°C), night light, and outdoor cooking.",
        ),
        CraftingRecipe(
            id = "craft_tent",
            outputItemId = "camping_tent",
            outputQty = 1,
            ingredients = mapOf("wood" to 14, "stone" to 6, "sap" to 2),
            requiresCampfire = false,
            description = "Portable 2.4m shelter to sleep & cloud-save anywhere.",
        ),
        CraftingRecipe(
            id = "craft_roasted_roots",
            outputItemId = "roasted_roots",
            outputQty = 1,
            ingredients = mapOf("crop_radish" to 1, "wood" to 1),
            requiresCampfire = true,
            description = "Campfire meal restoring +30 Hunger, +20 Stamina, +15 HP.",
        ),
        CraftingRecipe(
            id = "craft_trail_ration",
            outputItemId = "trail_ration",
            outputQty = 1,
            ingredients = mapOf("wild_berry" to 2, "crop_potato" to 1),
            requiresCampfire = false,
            description = "Compact ration restoring +40 Hunger and +25 Stamina.",
        ),
    )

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
        base[9] = InventorySlot(9, "camping_tent", 1)
        return base
    }
}
