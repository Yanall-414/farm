package com.example.domain

data class TailorGarmentSpec(
    val itemId: String,
    val goldPrice: Int,
    val ingredients: Map<String, Int>,
    val tempSummary: String,
)

data class GeodeLootOutcome(
    val itemId: String,
    val qty: Int,
    val weight: Int,
)

object Step5Catalog {
    const val GREENHOUSE_RESTORE_GOLD = 35_000
    const val GEODE_CRACK_FEE = 25

    val houseUpgrades: List<HouseUpgradeSpec> = listOf(
        HouseUpgradeSpec(
            tier = 1,
            name = "Farmhouse Kitchen",
            goldCost = 5_000,
            woodQty = 40,
            hardwoodQty = 0,
            stoneBrickQty = 15,
            description = "Adds an indoor Hearth Kitchen unlocking full cooking & artisan pastries.",
        ),
        HouseUpgradeSpec(
            tier = 2,
            name = "Nursery & Loft",
            goldCost = 12_000,
            woodQty = 60,
            hardwoodQty = 20,
            stoneBrickQty = 25,
            description = "Doubles rested Deep Sleep stamina bonus & adds spacious family loft.",
        ),
        HouseUpgradeSpec(
            tier = 3,
            name = "Vintage Aging Cellar",
            goldCost = 25_000,
            woodQty = 50,
            hardwoodQty = 35,
            stoneBrickQty = 40,
            description = "Unlocks Cellar Casks to age Cheese & Wine up to 2.0x Iridium quality!",
        ),
    )

    val tailorSpecs: List<TailorGarmentSpec> = listOf(
        TailorGarmentSpec(
            itemId = "coat_wool",
            goldPrice = 1800,
            ingredients = mapOf("cloth" to 3, "wool" to 2),
            tempSummary = "+10°C cold insulation in Winter & Peaks",
        ),
        TailorGarmentSpec(
            itemId = "gloves_wool",
            goldPrice = 750,
            ingredients = mapOf("cloth" to 1, "wool" to 1),
            tempSummary = "+5°C cold insulation for hands",
        ),
        TailorGarmentSpec(
            itemId = "hat_sun",
            goldPrice = 650,
            ingredients = mapOf("crop_wheat" to 5, "wild_flower" to 2),
            tempSummary = "-6°C heat protection in Summer Heatwaves",
        ),
    )

    val artifactIds: Set<String> = setOf(
        "artifact_dwarf_scroll",
        "artifact_ancient_crown",
        "artifact_amber_fossil",
        "artifact_elvish_seal",
    )

    val geodeIds: Set<String> = setOf(
        "geode_regular",
        "geode_frozen",
        "geode_magma",
        "geode_omni",
    )

    val items: List<ItemDef> = listOf(
        // Tree Seeds & Field Snack
        ItemDef("acorn", "Oak Acorn", "Plant on Homestead or Woods to grow an Oak tree, or roast into snacks.", ItemCategory.SAPLING, 0.08f, 15, triggersGridMode = true, meshId = "fruit_tree_sapling", accentHex = 0xFF8C5A34),
        ItemDef("pinecone", "Alpine Pinecone", "Plant to sprout a wild Pine tree.", ItemCategory.SAPLING, 0.08f, 15, triggersGridMode = true, meshId = "fruit_tree_sapling", accentHex = 0xFF4A7844),
        ItemDef("field_snack", "Forester Field Snack", "Crunchy nut bar (+25 Hunger, +22 Stamina, +10 HP).", ItemCategory.FOOD, 0.25f, 75, vitalEffects = VitalEffects(hpDelta = 10f, staminaDelta = 22f, hungerDelta = 25f), meshId = "ration", accentHex = 0xFFC88D55),

        // Storage Chest
        ItemDef("chest", "Wooden Chest", "20-slot storage container placeable anywhere on the Homestead.", ItemCategory.CAMPING, 4.5f, 120, stackMax = 10, triggersGridMode = true, meshId = "chest", audioCue = AudioCue.CHEST_OPEN, accentHex = 0xFFC28342),

        // Tailor Seasonal Clothing
        ItemDef("coat_wool", "Wool Winter Coat", "Tailor-crafted (+10°C cold resistance while in wardrobe/bag).", ItemCategory.GEAR, 1.8f, 1800, stackMax = 1, meshId = "armor", accentHex = 0xFF9C4658),
        ItemDef("gloves_wool", "Insulated Wool Gloves", "Plush hand warmers (+5°C cold resistance).", ItemCategory.GEAR, 0.4f, 750, stackMax = 1, meshId = "cloth", accentHex = 0xFFD98E73),
        ItemDef("hat_sun", "Woven Sun Hat", "Breezy wide-brim hat (-6°C Summer heatwave cooling).", ItemCategory.GEAR, 0.3f, 650, stackMax = 1, meshId = "cloth", accentHex = 0xFFF2C94C),

        // Cellar Vintage Goods
        ItemDef("iridium_cheese", "Iridium Reserve Cheese", "Cellar-aged cheese (650 G). +80 Hunger, +70 Stamina, +45 HP.", ItemCategory.ANIMAL_PRODUCT, 0.5f, 650, vitalEffects = VitalEffects(hpDelta = 45f, staminaDelta = 70f, hungerDelta = 80f), meshId = "cheese", accentHex = 0xFFC48AFF),
        ItemDef("iridium_wine", "Iridium Grand Vintage", "Cellar-aged vintage wine (1,450 G!).", ItemCategory.DRINK, 0.75f, 1450, vitalEffects = VitalEffects(hpDelta = 40f, staminaDelta = 85f, thirstDelta = 45f), meshId = "flask", accentHex = 0xFFC48AFF),

        // Geodes (4)
        ItemDef("geode_regular", "Earth Geode", "Rough cavern nodule. Crack at Garrick's Smithy (25 G).", ItemCategory.GEODE, 1.0f, 50, meshId = "boulder", accentHex = 0xFF9BA4AE),
        ItemDef("geode_frozen", "Frozen Geode", "Ice-veined crystal shell. Crack at Garrick's Smithy (25 G).", ItemCategory.GEODE, 1.0f, 100, meshId = "cave_crystal", accentHex = 0xFF42D7F5),
        ItemDef("geode_magma", "Magma Geode", "Warm obsidian geode from deep floors. Crack at Smithy (25 G).", ItemCategory.GEODE, 1.1f, 150, meshId = "cave_crystal", accentHex = 0xFFFF5722),
        ItemDef("geode_omni", "Omni Geode", "Prismatic geode yielding rare ores, gems & ancient artifacts!", ItemCategory.GEODE, 1.2f, 220, meshId = "cave_crystal", accentHex = 0xFFE9AE38),

        // Museum Artifacts (4)
        ItemDef("artifact_dwarf_scroll", "Dwarf Scroll Relic", "Engraved copper tablet recovered from a Geode.", ItemCategory.ARTIFACT, 0.4f, 450, meshId = "crate", accentHex = 0xFFD97D45),
        ItemDef("artifact_ancient_crown", "Sunken Valley Crown", "Filigree antique crown prized by Curator Tessa.", ItemCategory.ARTIFACT, 0.6f, 1200, meshId = "ore", accentHex = 0xFFFFCA3A),
        ItemDef("artifact_amber_fossil", "Prehistoric Amber", "Fossilized golden resin encasing an ancient fern.", ItemCategory.ARTIFACT, 0.35f, 680, meshId = "sap", accentHex = 0xFFFF9F1C),
        ItemDef("artifact_elvish_seal", "Star-Jade Seal", "Carved jade medallion glowing faintly in moonlight.", ItemCategory.ARTIFACT, 0.4f, 920, meshId = "ore", accentHex = 0xFF5CE08E),
        // Stat Escalation Rare Consumables (Plan Step 1.5: Stamina -> 250, HP -> 200)
        ItemDef("fruit_of_life", "Fruit of Life", "Mythic golden orchard fruit permanently increasing Max Stamina +30 (up to 250).", ItemCategory.FOOD, 0.35f, 1200, stackMax = 5, vitalEffects = VitalEffects(hpDelta = 50f, staminaDelta = 100f, hungerDelta = 30f, maxStaminaDelta = 30f), meshId = "berry", audioCue = AudioCue.FESTIVAL, accentHex = 0xFFFFD84D),
        ItemDef("vitality_tonic", "Heartroot Tonic", "Alchemical elixir permanently boosting Max HP +25 (up to 200).", ItemCategory.DRINK, 0.4f, 950, stackMax = 5, vitalEffects = VitalEffects(hpDelta = 80f, curesSickness = true, maxHpDelta = 25f), meshId = "flask", audioCue = AudioCue.AUTO_SIP, accentHex = 0xFFFF5268),
    )

    val recipes: List<CraftingRecipe> = listOf(
        CraftingRecipe("craft_chest", "chest", 1, mapOf("wood" to 50), false, "Placeable 20-slot Wooden Storage Chest.", category = CraftCategory.FARM_TECH),
        CraftingRecipe("craft_field_snack", "field_snack", 1, mapOf("acorn" to 1, "pinecone" to 1, "wild_berry" to 1), false, "Nutritious wild snack (+25 Hunger, +22 Stamina).", category = CraftCategory.SURVIVAL),
        CraftingRecipe("craft_vitality_tonic", "vitality_tonic", 1, mapOf("medicinal_herb" to 3, "maple_syrup" to 1, "emerald" to 1), false, "Permanently increases Max HP +25 (up to 200).", category = CraftCategory.COOKING),
    )

    fun crackGeode(geodeId: String, rngRoll: Float): Pair<String, Int> {
        val pool: List<GeodeLootOutcome> = when (geodeId) {
            "geode_frozen" -> listOf(
                GeodeLootOutcome("iron_ore", 3, 25),
                GeodeLootOutcome("coal", 3, 20),
                GeodeLootOutcome("aquamarine", 1, 22),
                GeodeLootOutcome("quartz", 2, 15),
                GeodeLootOutcome("artifact_elvish_seal", 1, 10),
                GeodeLootOutcome("artifact_amber_fossil", 1, 8),
            )
            "geode_magma" -> listOf(
                GeodeLootOutcome("gold_ore", 3, 25),
                GeodeLootOutcome("silver_ore", 3, 22),
                GeodeLootOutcome("ruby", 1, 18),
                GeodeLootOutcome("topaz", 1, 17),
                GeodeLootOutcome("artifact_dwarf_scroll", 1, 10),
                GeodeLootOutcome("artifact_ancient_crown", 1, 8),
            )
            "geode_omni" -> listOf(
                GeodeLootOutcome("iridium_ore", 2, 16),
                GeodeLootOutcome("gold_ore", 4, 20),
                GeodeLootOutcome("diamond", 1, 14),
                GeodeLootOutcome("emerald", 1, 16),
                GeodeLootOutcome("artifact_ancient_crown", 1, 12),
                GeodeLootOutcome("artifact_elvish_seal", 1, 11),
                GeodeLootOutcome("artifact_dwarf_scroll", 1, 11),
            )
            else -> listOf(
                GeodeLootOutcome("copper_ore", 3, 26),
                GeodeLootOutcome("stone", 6, 22),
                GeodeLootOutcome("coal", 2, 20),
                GeodeLootOutcome("quartz", 1, 14),
                GeodeLootOutcome("amethyst", 1, 10),
                GeodeLootOutcome("artifact_amber_fossil", 1, 8),
            )
        }
        val total = pool.sumOf { it.weight }
        var target = (rngRoll.coerceIn(0f, 0.9999f) * total).toInt()
        for (entry in pool) {
            if (target < entry.weight) return entry.itemId to entry.qty
            target -= entry.weight
        }
        return pool.first().let { it.itemId to it.qty }
    }
}
