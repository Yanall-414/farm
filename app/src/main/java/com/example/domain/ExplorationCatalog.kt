package com.example.domain

enum class CavernBiome(
    val displayName: String,
    val floorRange: IntRange,
    val fogR: Float,
    val fogG: Float,
    val fogB: Float,
    val floorR: Float,
    val floorG: Float,
    val floorB: Float,
) {
    COPPER_CLAY("Copper & Clay Depths", 1..15, 0.08f, 0.07f, 0.07f, 0.34f, 0.28f, 0.24f),
    IRON_ICE("Frozen Iron Caverns", 16..30, 0.05f, 0.11f, 0.16f, 0.28f, 0.38f, 0.48f),
    SILVER_CRYSTAL("Amethyst Silver Vaults", 31..45, 0.10f, 0.05f, 0.16f, 0.30f, 0.24f, 0.40f),
    GOLD_LAVA("Volcanic Iridium Abyss", 46..60, 0.18f, 0.06f, 0.04f, 0.32f, 0.18f, 0.15f);

    companion object {
        fun forFloor(floor: Int): CavernBiome = when {
            floor <= 15 -> COPPER_CLAY
            floor <= 30 -> IRON_ICE
            floor <= 45 -> SILVER_CRYSTAL
            else -> GOLD_LAVA
        }
    }
}

data class MonsterArchetype(
    val kind: MonsterKind,
    val name: String,
    val maxHp: Int,
    val attackDamage: Float,
    val moveSpeed: Float,
    val aggroRange: Float,
    val lootTable: List<Pair<String, Int>>,
    val scale: Float = 1.0f,
    val colorHex: Long = 0xFF5CE08E,
)

data class SmithyUpgradeCost(
    val targetTier: ToolTier,
    val goldCost: Int,
    val barItemId: String,
    val barQty: Int,
)

data class SmeltRecipe(
    val id: String,
    val oreItemId: String,
    val oreQty: Int,
    val coalQty: Int,
    val barItemId: String,
    val durationGameHours: Float,
)

object ExplorationCatalog {
    val monsters: Map<MonsterKind, MonsterArchetype> = mapOf(
        MonsterKind.GREEN_SLIME to MonsterArchetype(MonsterKind.GREEN_SLIME, "Green Slime", 24, 6f, 1.8f, 7.5f, listOf("sap" to 2, "copper_ore" to 1), 0.9f, 0xFF4CD964),
        MonsterKind.CAVE_BUG to MonsterArchetype(MonsterKind.CAVE_BUG, "Cave Beetle", 18, 5f, 2.5f, 8.0f, listOf("coal" to 1, "quartz" to 1), 0.75f, 0xFF6B8E23),
        MonsterKind.ICE_BAT to MonsterArchetype(MonsterKind.ICE_BAT, "Ice Bat", 38, 11f, 3.2f, 9.5f, listOf("iron_ore" to 2, "aquamarine" to 1), 0.85f, 0xFF42D7F5),
        MonsterKind.SKELETON to MonsterArchetype(MonsterKind.SKELETON, "Frost Skeleton", 55, 14f, 2.2f, 8.5f, listOf("iron_ore" to 2, "coal" to 2), 1.0f, 0xFFD8DEE9),
        MonsterKind.BLUE_SLIME to MonsterArchetype(MonsterKind.BLUE_SLIME, "Frost Slime", 45, 12f, 2.0f, 7.5f, listOf("iron_ore" to 1, "coal" to 1), 1.0f, 0xFF3898FF),
        MonsterKind.SHADOW_GHOST to MonsterArchetype(MonsterKind.SHADOW_GHOST, "Shadow Wraith", 72, 18f, 2.9f, 10.0f, listOf("silver_ore" to 2, "amethyst" to 1), 1.05f, 0xFFB57BFF),
        MonsterKind.FIRE_BAT to MonsterArchetype(MonsterKind.FIRE_BAT, "Magma Bat", 64, 17f, 3.5f, 10.0f, listOf("coal" to 2, "topaz" to 1), 0.9f, 0xFFF06458),
        MonsterKind.STONE_GOLEM to MonsterArchetype(MonsterKind.STONE_GOLEM, "Crystal Golem", 110, 22f, 1.5f, 7.0f, listOf("silver_ore" to 3, "stone" to 5), 1.35f, 0xFF9BA4AE),
        MonsterKind.MINI_DRAGON to MonsterArchetype(MonsterKind.MINI_DRAGON, "Ember Drake", 145, 28f, 3.1f, 11.0f, listOf("gold_ore" to 3, "ruby" to 1), 1.25f, 0xFFFF5722),
        MonsterKind.CAVE_MUMMY to MonsterArchetype(MonsterKind.CAVE_MUMMY, "Vault Mummy", 130, 25f, 2.1f, 9.0f, listOf("gold_ore" to 2, "emerald" to 1), 1.05f, 0xFFD9C08B),
        MonsterKind.GOLDEN_SLIME to MonsterArchetype(MonsterKind.GOLDEN_SLIME, "Gilded Slime", 120, 22f, 2.4f, 8.5f, listOf("gold_ore" to 2, "iridium_ore" to 1), 1.1f, 0xFFE9AE38),
    )

    val upgradeCosts: Map<ToolTier, SmithyUpgradeCost> = mapOf(
        ToolTier.COPPER to SmithyUpgradeCost(ToolTier.COPPER, 2000, "copper_bar", 5),
        ToolTier.IRON to SmithyUpgradeCost(ToolTier.IRON, 5000, "iron_bar", 5),
        ToolTier.SILVER to SmithyUpgradeCost(ToolTier.SILVER, 10000, "silver_bar", 5),
        ToolTier.GOLD to SmithyUpgradeCost(ToolTier.GOLD, 20000, "gold_bar", 5),
        ToolTier.IRIDIUM to SmithyUpgradeCost(ToolTier.IRIDIUM, 45000, "iridium_bar", 5),
    )

    val smeltRecipes: List<SmeltRecipe> = listOf(
        SmeltRecipe("smelt_quartz", "quartz", 1, 1, "refined_quartz", 1.0f),
        SmeltRecipe("smelt_copper", "copper_ore", 5, 1, "copper_bar", 2.0f),
        SmeltRecipe("smelt_iron", "iron_ore", 5, 1, "iron_bar", 3.0f),
        SmeltRecipe("smelt_silver", "silver_ore", 5, 1, "silver_bar", 4.0f),
        SmeltRecipe("smelt_gold", "gold_ore", 5, 1, "gold_bar", 5.0f),
        SmeltRecipe("smelt_iridium", "iridium_ore", 5, 2, "iridium_bar", 8.0f),
    )

    val items: List<ItemDef> = listOf(
        // 13 Resources, Processed Goods & Gems
        ItemDef("hardwood", "Hardwood", "Dense northern maple timber mined with Iron+ Axe.", ItemCategory.RESOURCE, 1.2f, 25, meshId = "wood", audioCue = AudioCue.AXE_WOOD, accentHex = 0xFF7B4423),
        ItemDef("wooden_plank", "Timber Plank", "Milled pine/oak plank used for carpentry.", ItemCategory.RESOURCE, 0.7f, 15, meshId = "wood", accentHex = 0xFFC88D55),
        ItemDef("hardwood_plank", "Hardwood Beam", "Reinforced seasoned hardwood lumber.", ItemCategory.RESOURCE, 1.0f, 60, meshId = "wood", accentHex = 0xFF8C4E27),
        ItemDef("stone_brick", "Cut Stone Brick", "Dressed quarry brick.", ItemCategory.RESOURCE, 1.3f, 10, meshId = "stone", accentHex = 0xFFB0B8C1),
        ItemDef("coal", "Cavern Coal", "Dense fuel ore for smelting bars.", ItemCategory.RESOURCE, 0.6f, 20, meshId = "ore", accentHex = 0xFF3A3D42),
        ItemDef("iron_ore", "Iron Ore", "Heavy gray metallic ore from floors 16–30.", ItemCategory.RESOURCE, 2.0f, 30, meshId = "ore", audioCue = AudioCue.PICK_ORE, accentHex = 0xFFB4BEC8),
        ItemDef("silver_ore", "Silver Ore", "Lustrous argentite vein from crystal floors 31–45.", ItemCategory.RESOURCE, 2.2f, 65, meshId = "ore", audioCue = AudioCue.PICK_ORE, accentHex = 0xFFE2ECF5),
        ItemDef("gold_ore", "Gold Ore", "Shimmering gold nuggets from volcanic depths 46+.", ItemCategory.RESOURCE, 2.4f, 120, meshId = "ore", audioCue = AudioCue.PICK_ORE, accentHex = 0xFFE9AE38),
        ItemDef("iridium_ore", "Iridium Ore", "Ultra-rare cosmic metal from deep floors 55–60.", ItemCategory.RESOURCE, 2.6f, 300, meshId = "ore", audioCue = AudioCue.PICK_ORE, accentHex = 0xFFB57BFF),

        ItemDef("copper_bar", "Copper Bar", "Smelted copper ingot for Copper tier upgrades.", ItemCategory.RESOURCE, 1.5f, 75, meshId = "ore", accentHex = 0xFFD97D45),
        ItemDef("iron_bar", "Iron Bar", "Tempered iron ingot for Iron tier upgrades.", ItemCategory.RESOURCE, 1.8f, 150, meshId = "ore", accentHex = 0xFFB8C4D0),
        ItemDef("silver_bar", "Silver Bar", "Refined silver ingot for Silver tools & rapier.", ItemCategory.RESOURCE, 2.0f, 320, meshId = "ore", accentHex = 0xFFEBF4FF),
        ItemDef("gold_bar", "Gold Bar", "Pure cast gold bar for Gold tier tools.", ItemCategory.RESOURCE, 2.2f, 600, meshId = "ore", accentHex = 0xFFFFCA3A),
        ItemDef("iridium_bar", "Iridium Bar", "Masterwork iridium ingot for ultimate upgrades.", ItemCategory.RESOURCE, 2.5f, 1500, meshId = "ore", accentHex = 0xFFC48AFF),

        ItemDef("quartz", "Earth Quartz", "Crystalline cave quartz.", ItemCategory.RESOURCE, 0.5f, 35, meshId = "ore", accentHex = 0xFFF2F6FA),
        ItemDef("refined_quartz", "Refined Quartz", "Clear smelted optical crystal.", ItemCategory.RESOURCE, 0.4f, 70, meshId = "ore", accentHex = 0xFFFFFFFF),
        ItemDef("aquamarine", "Aquamarine", "Glacial blue gemstone from Ice Caverns.", ItemCategory.RESOURCE, 0.35f, 140, meshId = "ore", accentHex = 0xFF42D7F5),
        ItemDef("amethyst", "Amethyst", "Violet crystal prized by Smiths.", ItemCategory.RESOURCE, 0.35f, 120, meshId = "ore", accentHex = 0xFFB57BFF),
        ItemDef("topaz", "Topaz", "Amber crystal radiating warm glints.", ItemCategory.RESOURCE, 0.35f, 120, meshId = "ore", accentHex = 0xFFFFB703),
        ItemDef("emerald", "Emerald", "Brilliant green gemstone from deep floors.", ItemCategory.RESOURCE, 0.4f, 300, meshId = "ore", accentHex = 0xFF5CE08E),
        ItemDef("ruby", "Ruby", "Crimson core gem forged in volcanic heat.", ItemCategory.RESOURCE, 0.4f, 300, meshId = "ore", accentHex = 0xFFF06458),
        ItemDef("diamond", "Diamond", "Rare flawless cavern diamond.", ItemCategory.RESOURCE, 0.45f, 850, meshId = "ore", accentHex = 0xFFB8F2FF),

        // Forestry & Tapping Outputs
        ItemDef("oak_resin", "Oak Resin", "Aromatic amber resin tapped from Oak trees.", ItemCategory.RESOURCE, 0.3f, 150, meshId = "sap", accentHex = 0xFFD9822B),
        ItemDef("pine_tar", "Pine Tar", "Thick evergreen pitch harvested from Pine trees.", ItemCategory.RESOURCE, 0.3f, 100, meshId = "sap", accentHex = 0xFF5D4107),
        ItemDef("maple_syrup", "Maple Syrup", "Sweet golden syrup tapped from Hardwood Maples.", ItemCategory.FOOD, 0.4f, 200, vitalEffects = VitalEffects(hungerDelta = 15f, staminaDelta = 22f), meshId = "flask", accentHex = 0xFFE9AE38),
        ItemDef("tapper", "Brass Tapper", "Attach to living Oak, Pine, or Maple trees for resin & syrup.", ItemCategory.CAMPING, 1.5f, 160, stackMax = 10, meshId = "tapper", accentHex = 0xFFD99840),
        ItemDef("furnace", "Stone Furnace", "Place in Homestead to smelt ore + coal into metal bars.", ItemCategory.CAMPING, 6.0f, 180, stackMax = 5, triggersGridMode = true, meshId = "furnace", accentHex = 0xFFF06458),

        // Survival Gear
        ItemDef("insulated_flask", "Insulated Flask", "10 sips of temperature-locked spring water (+40 Thirst).", ItemCategory.GEAR, 0.8f, 1500, stackMax = 1, toolType = ToolType.CANTEEN, vitalEffects = VitalEffects(thirstDelta = 40f), meshId = "flask", audioCue = AudioCue.AUTO_SIP, accentHex = 0xFF42D7F5, maxCharges = 10),
        ItemDef("medkit", "Field Medkit", "Emergency bandages (+60 HP & cures Sickness).", ItemCategory.FOOD, 0.5f, 250, vitalEffects = VitalEffects(hpDelta = 60f, curesSickness = true), meshId = "ration", accentHex = 0xFFF06458),

        // Weapons & Ammunition
        ItemDef("sword_rusty", "Rusty Wood Sword", "Balanced frontier blade (6–10 dmg).", ItemCategory.WEAPON, 1.4f, 120, stackMax = 1, toolType = ToolType.WEAPON, weaponMinDmg = 6, weaponMaxDmg = 10, weaponRange = 2.6f, meshId = "weapon_sword", audioCue = AudioCue.MONSTER_HIT, accentHex = 0xFF9E7B56),
        ItemDef("sword_iron", "Iron Broadsword", "Reliable forged steel blade (18–25 dmg).", ItemCategory.WEAPON, 2.0f, 1200, stackMax = 1, toolType = ToolType.WEAPON, weaponMinDmg = 18, weaponMaxDmg = 25, weaponRange = 2.8f, meshId = "weapon_sword", audioCue = AudioCue.MONSTER_HIT, accentHex = 0xFFB8C4D0),
        ItemDef("rapier_silver", "Silver Rapier", "Swift silver dueling blade (35–45 dmg).", ItemCategory.WEAPON, 1.6f, 4000, stackMax = 1, toolType = ToolType.WEAPON, weaponMinDmg = 35, weaponMaxDmg = 45, weaponRange = 3.1f, meshId = "weapon_sword", audioCue = AudioCue.MONSTER_HIT, accentHex = 0xFFEBF4FF),
        ItemDef("sword_sun", "Golden Sun Sword", "Sweeping AoE solar blade (60–75 dmg).", ItemCategory.WEAPON, 2.3f, 12000, stackMax = 1, toolType = ToolType.WEAPON, weaponMinDmg = 60, weaponMaxDmg = 75, weaponRange = 3.8f, meshId = "weapon_sword", audioCue = AudioCue.MONSTER_HIT, accentHex = 0xFFE9AE38),
        ItemDef("bow_hunter", "Hunter's Bow", "Ranged cavern & wilderness bow (fires Arrows up to 18m).", ItemCategory.WEAPON, 1.3f, 900, stackMax = 1, toolType = ToolType.BOW, weaponMinDmg = 22, weaponMaxDmg = 30, weaponRange = 18.0f, meshId = "weapon_bow", audioCue = AudioCue.MONSTER_HIT, accentHex = 0xFFB07840),
        ItemDef("arrow", "Iron-Tipped Arrow", "Ammunition for Hunter's Bow.", ItemCategory.RESOURCE, 0.05f, 15, meshId = "arrow", accentHex = 0xFFD8DEE9),

        // Armor (equippable from Bag/Smithy)
        ItemDef("armor_leather", "Leather Armor", "Equip for -15% incoming damage & +5°C Northern Peaks warmth.", ItemCategory.GEAR, 3.2f, 800, stackMax = 1, armorTierGranted = 1, meshId = "armor", accentHex = 0xFF8C5A34),
        ItemDef("armor_iron", "Iron Plate Armor", "Equip for -30% incoming damage & +3°C insulation.", ItemCategory.GEAR, 5.5f, 3000, stackMax = 1, armorTierGranted = 2, meshId = "armor", accentHex = 0xFFB5C4D0),
        ItemDef("armor_silver", "Silver Knight Mail", "Equip for -50% incoming damage & +4°C insulation.", ItemCategory.GEAR, 4.8f, 8500, stackMax = 1, armorTierGranted = 3, meshId = "armor", accentHex = 0xFFE2ECF5),
    )

    val smithyShopIds: List<String> = listOf(
        "sword_rusty", "sword_iron", "rapier_silver", "sword_sun", "bow_hunter", "arrow",
        "armor_leather", "armor_iron", "armor_silver",
        "insulated_flask", "oil_lantern", "medkit", "tapper", "furnace",
    )

    val recipes: List<CraftingRecipe> = listOf(
        CraftingRecipe("craft_tapper", "tapper", 1, mapOf("wood" to 10, "copper_ore" to 2), false, "Attach to Oak, Pine, or Hardwood Maple for Resin/Tar/Syrup."),
        CraftingRecipe("craft_furnace", "furnace", 1, mapOf("stone" to 20, "copper_ore" to 10), false, "Smelts Raw Ores + Coal into Metal Bars."),
        CraftingRecipe("craft_planks", "wooden_plank", 2, mapOf("wood" to 2), false, "Mill raw timber into construction planks (15 G each)."),
        CraftingRecipe("craft_hardwood_plank", "hardwood_plank", 1, mapOf("hardwood" to 2), false, "Reinforced northern hardwood beam (60 G)."),
        CraftingRecipe("craft_bricks", "stone_brick", 2, mapOf("stone" to 2), false, "Cut field stone into bricks (10 G each)."),
        CraftingRecipe("craft_arrows", "arrow", 10, mapOf("wood" to 2, "iron_ore" to 1), false, "10 sharp cavern arrows for Hunter's Bow."),
        CraftingRecipe("craft_medkit", "medkit", 1, mapOf("medicinal_herb" to 2, "sap" to 2), false, "Restores +60 HP and cures Sickness."),
    )
}
