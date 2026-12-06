package com.example.domain

object NpcCatalog {
    val villagers: List<NpcDefinition> = listOf(
        NpcDefinition(
            id = "npc_arthur", name = "Arthur", title = "General Store Owner", role = NpcRole.SHOPKEEPER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("veg_soup", "crop_cauliflower", "gold_cheese", "artisan_wine"),
            likedItemIds = setOf("crop_potato", "fresh_bread", "wild_berry", "egg", "milk"),
            dislikedItemIds = setOf("toxic_mushroom", "puddle_water", "coal", "sap"),
            dailyLines = listOf(
                "Fresh seasonal seeds arrive every dawn—just remember I close Wednesdays to tally stock!",
                "Reach six hearts with our town folk and I'll happily extend a neighbor's discount.",
                "Good soil and steady rain turn humble seeds into valley legends.",
            ),
            milestone2Title = "Seed Ledger Tips", milestone2GiftItemId = "fert_quality",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -13.0f, 6.4f, 180f, "Opening Store"),
                ScheduleStop(1050f, ZoneId.WILLOW_TOWN, 4.5f, -5.2f, 220f, "Evening Promenade"),
                ScheduleStop(1230f, ZoneId.WILLOW_TOWN, -11.5f, 7.2f, 0f, "Closing Up"),
            ),
        ),
        NpcDefinition(
            id = "npc_garrick", name = "Garrick", title = "Master Blacksmith", role = NpcRole.BLACKSMITH,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("gold_bar", "iridium_bar", "ruby", "diamond", "pumpkin_pie"),
            likedItemIds = setOf("copper_bar", "iron_bar", "amethyst", "topaz", "pale_ale"),
            dislikedItemIds = setOf("wild_flower", "toxic_mushroom", "puddle_water"),
            dailyLines = listOf(
                "Found any strange geodes in the Northern Cavern? Bring 'em with 25 G and I'll crack them open!",
                "Forge shuts at 4:00 PM sharp—upgrades take two full mornings in the coals.",
                "Iridium ore sings when it hits an anvil. Few blades survive deeper floors without it.",
            ),
            milestone2Title = "Miner's Spark", milestone2GiftItemId = "copper_bar",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, 11.4f, 6.2f, 180f, "Working Forge"),
                ScheduleStop(990f, ZoneId.WILLOW_TOWN, 11.5f, -5.8f, 160f, "Tavern Pint"),
                ScheduleStop(1260f, ZoneId.WILLOW_TOWN, 12.2f, 6.5f, 0f, "Banking Coals"),
            ),
        ),
        NpcDefinition(
            id = "npc_maya", name = "Maya", title = "Valley Carpenter", role = NpcRole.CARPENTER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("hardwood_plank", "grilled_steak", "fruit_apple", "diamond"),
            likedItemIds = setOf("hardwood", "wooden_plank", "wood", "cheese", "herbal_tea"),
            dislikedItemIds = setOf("toxic_mushroom", "puddle_water", "raw_meat"),
            dailyLines = listOf(
                "Give me timber, cut brick, and gold, and I'll build your Kitchen, Cellar, or Barns!",
                "Have you seen the shattered glasshouse on your meadow? Year 2 brings my full Greenhouse restoration.",
                "Always dry your hardwood beams before framing winter roofs.",
            ),
            milestone2Title = "Framing Bundle", milestone2GiftItemId = "wooden_plank",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -2.5f, 11.6f, 180f, "Drafting Blueprints"),
                ScheduleStop(1050f, ZoneId.WILLOW_TOWN, 1.5f, 1.5f, 160f, "Square Stroll"),
                ScheduleStop(1230f, ZoneId.WILLOW_TOWN, -2.5f, 12.0f, 0f, "Resting"),
            ),
        ),
        NpcDefinition(
            id = "npc_lynda", name = "Lynda", title = "Master Tailor", role = NpcRole.TAILOR,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("fine_cloth", "cloth", "aquamarine", "crop_strawberry"),
            likedItemIds = setOf("wool", "rabbit_wool", "wild_flower", "herbal_tea"),
            dislikedItemIds = setOf("coal", "stone", "toxic_mushroom", "raw_meat"),
            dailyLines = listOf(
                "A proper Wool Winter Coat adds +10°C insulation—never climb Northern Peaks without one!",
                "Bring woven cloth and wool to my shop and I'll stitch thermal coats, gloves, or summer hats.",
                "Every thread carries the season's color.",
            ),
            milestone2Title = "Tailor's Bolt", milestone2GiftItemId = "cloth",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -14.8f, 2.0f, 90f, "Sewing Counter"),
                ScheduleStop(1040f, ZoneId.WILLOW_TOWN, -5.0f, -1.5f, 45f, "Town Square"),
                ScheduleStop(1230f, ZoneId.WILLOW_TOWN, -14.8f, 2.0f, 90f, "Tidying Looms"),
            ),
        ),
        NpcDefinition(
            id = "npc_clara", name = "Dr. Clara", title = "Clinic Healer", role = NpcRole.HEALER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("herbal_tea", "medkit", "medicinal_herb", "truffle_oil"),
            likedItemIds = setOf("watermelon_juice", "fruit_orange", "goat_milk", "edible_mushroom"),
            dislikedItemIds = setOf("toxic_mushroom", "puddle_water", "pale_ale"),
            dailyLines = listOf(
                "Please carry clean spring water! Stagnant puddles cause stubborn waterborne sickness.",
                "Hot Springs in Northern Peaks soothe both hypothermia and bruised ribs.",
                "If you pass out in the Cavern, my clinic team brings you back—safe, though light in coin.",
            ),
            milestone2Title = "Clinic Tincture", milestone2GiftItemId = "medkit",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -13.5f, -6.2f, 0f, "Tending Clinic"),
                ScheduleStop(980f, ZoneId.WILLOW_TOWN, -4.5f, 3.0f, 120f, "Botanical Walk"),
                ScheduleStop(1200f, ZoneId.WILLOW_TOWN, -13.5f, -6.5f, 0f, "Night Duty"),
            ),
        ),
        NpcDefinition(
            id = "npc_rowan", name = "Rowan", title = "Tavern Keeper", role = NpcRole.CHEF,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("starfruit_wine", "melon_wine", "pumpkin_pie", "truffle"),
            likedItemIds = setOf("fresh_bread", "cheese", "crop_tomato", "fish_salmon"),
            dislikedItemIds = setOf("toxic_mushroom", "sap", "puddle_water"),
            dailyLines = listOf(
                "Starlight Tavern warms every chilly evening with spiced broth and fresh bread.",
                "Maya's first house expansion installs a full Homestead Kitchen right by your hearth.",
                "The Beach Luau cauldron only sings when every villager shares their finest harvest!",
            ),
            milestone2Title = "Tavern Recipe", milestone2GiftItemId = "fresh_bread",
            schedule = listOf(
                ScheduleStop(420f, ZoneId.WILLOW_TOWN, 8.2f, -5.8f, 270f, "Morning Market"),
                ScheduleStop(660f, ZoneId.WILLOW_TOWN, 13.0f, -6.2f, 180f, "Tavern Kitchen"),
                ScheduleStop(1290f, ZoneId.WILLOW_TOWN, 13.0f, -6.2f, 180f, "Last Call"),
            ),
        ),
        NpcDefinition(
            id = "npc_evelyn", name = "Evelyn", title = "Town Botanist", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("wild_flower", "fruit_cherry", "crop_strawberry", "diamond"),
            likedItemIds = setOf("crop_radish", "crop_tomato", "medicinal_herb", "oak_resin"),
            dislikedItemIds = setOf("raw_meat", "toxic_mushroom", "fish_chub"),
            dailyLines = listOf(
                "Plant fruit saplings on clean ground—they need 28 days, zero watering, and bloom forever.",
                "Nothing smells quite like Sunleaf herbs after spring rain.",
            ),
            milestone2Title = "Pressed Blossoms", milestone2GiftItemId = "seed_strawberry",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -6.2f, 4.5f, 90f, "Square Planters"),
                ScheduleStop(780f, ZoneId.MISTY_WOODS, -3.5f, 3.0f, 30f, "Botany Survey"),
                ScheduleStop(1110f, ZoneId.WILLOW_TOWN, -4.0f, -2.5f, 180f, "Evening Bench"),
            ),
        ),
        NpcDefinition(
            id = "npc_tobias", name = "Tobias", title = "Harbor Angler", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("fish_legend", "fish_crimson_king", "fish_sturgeon", "pale_ale"),
            likedItemIds = setOf("fish_tuna", "fish_salmon", "fish_bait", "grilled_steak"),
            dislikedItemIds = setOf("wild_flower", "toxic_mushroom"),
            dailyLines = listOf(
                "Ocean tide surges south of the square—cast midday in Summer for Solar Pufferfish!",
                "Fiberglass Rods let you attach Wriggling Bait so bites happen twice as fast.",
            ),
            milestone2Title = "Angler's Tackle", milestone2GiftItemId = "fish_bait",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, 2.5f, -16.8f, 180f, "Ocean Pier"),
                ScheduleStop(900f, ZoneId.WILLOW_TOWN, 10.5f, -5.5f, 45f, "Tavern Porch"),
                ScheduleStop(1170f, ZoneId.WILLOW_TOWN, -1.8f, -16.8f, 180f, "Night Tide"),
            ),
        ),
        NpcDefinition(
            id = "npc_mira", name = "Mira", title = "Artisan Baker", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("maple_syrup", "pumpkin_pie", "golden_pickles", "crop_wheat"),
            likedItemIds = setOf("egg", "milk", "fruit_apple", "fresh_bread"),
            dislikedItemIds = setOf("toxic_mushroom", "coal", "raw_meat"),
            dailyLines = listOf(
                "Golden Wheat needs a Scythe at harvest—keep one sharpened in your hotbar.",
                "Pumpkins and Wheat turn into hearty Pumpkin Pie that speeds up mining swings!",
            ),
            milestone2Title = "Bakery Loaf", milestone2GiftItemId = "pumpkin_pie",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, 9.2f, -6.4f, 0f, "Baking Loaves"),
                ScheduleStop(840f, ZoneId.WILLOW_TOWN, -2.2f, 2.2f, 180f, "Square Stroll"),
                ScheduleStop(1180f, ZoneId.WILLOW_TOWN, 10.2f, -6.0f, 90f, "Tavern Hearth"),
            ),
        ),
        NpcDefinition(
            id = "npc_silas", name = "Silas", title = "Forest Ranger", role = NpcRole.VILLAGER,
            homeZone = ZoneId.MISTY_WOODS,
            lovedItemIds = setOf("grilled_steak", "herbal_tea", "maple_syrup", "animal_pelt"),
            likedItemIds = setOf("trail_ration", "edible_mushroom", "pine_tar", "arrow"),
            dislikedItemIds = setOf("toxic_mushroom", "puddle_water"),
            dailyLines = listOf(
                "Misty Woods shelters wild deer and rabbits—watch for wolves after dusk.",
                "Attach Brass Tappers to Oak, Pine, and Maple trees rather than felling every trunk.",
            ),
            milestone2Title = "Ranger Rations", milestone2GiftItemId = "trail_ration",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.MISTY_WOODS, 2.5f, 6.2f, 200f, "Ruins Patrol"),
                ScheduleStop(840f, ZoneId.MISTY_WOODS, 11.0f, 5.0f, 90f, "River Watch"),
                ScheduleStop(1140f, ZoneId.WILLOW_TOWN, 11.8f, -5.0f, 270f, "Tavern Supper"),
            ),
        ),
        NpcDefinition(
            id = "npc_pippa", name = "Pippa", title = "Pasture Keeper", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("mayonnaise", "cheese", "wool", "crop_corn"),
            likedItemIds = setOf("hay", "egg", "milk", "crop_radish"),
            dislikedItemIds = setOf("raw_meat", "toxic_mushroom"),
            dailyLines = listOf(
                "Build a Silo before winter—filling troughs keeps your Chickens and Cows thriving in snow.",
                "Petting your livestock daily raises their hearts and unlocks Large Eggs and Milk.",
            ),
            milestone2Title = "Pasture Fodder", milestone2GiftItemId = "hay",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -18.0f, -2.5f, 90f, "Meadow Gate"),
                ScheduleStop(750f, ZoneId.WILLOW_TOWN, -3.5f, -3.5f, 0f, "Market Square"),
                ScheduleStop(1120f, ZoneId.WILLOW_TOWN, -9.5f, 5.5f, 180f, "Storefront"),
            ),
        ),
        NpcDefinition(
            id = "npc_bram", name = "Bram", title = "Quarry Stonecutter", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("emerald", "gold_ore", "stone_brick", "grilled_steak"),
            likedItemIds = setOf("stone", "iron_ore", "copper_ore", "pale_ale"),
            dislikedItemIds = setOf("wild_flower", "sap"),
            dailyLines = listOf(
                "Every 5 cavern floors unlocks another Elevator landing—ride straight back to the action.",
                "Stone Bricks cut from quarry boulders reinforce Maya's Cellar vaults.",
            ),
            milestone2Title = "Dressed Bricks", milestone2GiftItemId = "stone_brick",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, 14.5f, 6.2f, 220f, "Smithy Yard"),
                ScheduleStop(900f, ZoneId.WILLOW_TOWN, 6.0f, 1.0f, 270f, "Plaza Walk"),
                ScheduleStop(1160f, ZoneId.WILLOW_TOWN, 13.8f, -5.0f, 180f, "Tavern"),
            ),
        ),
        NpcDefinition(
            id = "npc_tessa", name = "Tessa", title = "Curator & Archivist", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("artifact_dwarf_scroll", "artifact_ancient_crown", "artifact_amber_fossil", "diamond"),
            likedItemIds = setOf("quartz", "refined_quartz", "amethyst", "wild_flower"),
            dislikedItemIds = setOf("raw_meat", "toxic_mushroom", "puddle_water"),
            dailyLines = listOf(
                "Crack Geodes at Garrick's Smithy—any Ancient Artifacts discovered auto-catalog in our Archive!",
                "Misty Woods ruins hint at valley settlers long before our town bell was hung.",
            ),
            milestone2Title = "Geode Sample", milestone2GiftItemId = "geode_regular",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -8.5f, -5.8f, 45f, "Clinic Library"),
                ScheduleStop(810f, ZoneId.WILLOW_TOWN, 0.5f, 4.8f, 180f, "Town Fountain"),
                ScheduleStop(1140f, ZoneId.WILLOW_TOWN, -11.0f, -6.2f, 0f, "Evening Study"),
            ),
        ),
        NpcDefinition(
            id = "npc_corin", name = "Corin", title = "Apiary & Orchardist", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("fruit_pomegranate", "fruit_cherry", "crop_starfruit", "maple_syrup"),
            likedItemIds = setOf("fruit_orange", "fruit_apple", "wild_berry", "sap"),
            dislikedItemIds = setOf("coal", "toxic_mushroom"),
            dailyLines = listOf(
                "Tuck fruit into an Oak Keg for four days—Starfruit Grand Vintage sells for 2,550 G!",
                "Age reserve cheeses and vintages inside Maya's Farmhouse Cellar for double value.",
            ),
            milestone2Title = "Orchard Syrup", milestone2GiftItemId = "maple_syrup",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -17.0f, 11.5f, 135f, "Orchard Edge"),
                ScheduleStop(840f, ZoneId.WILLOW_TOWN, -6.0f, 0.5f, 90f, "Square"),
                ScheduleStop(1160f, ZoneId.WILLOW_TOWN, 9.5f, -6.2f, 180f, "Tavern"),
            ),
        ),
        NpcDefinition(
            id = "npc_nadia", name = "Nadia", title = "Alpine Mountaineer", role = NpcRole.VILLAGER,
            homeZone = ZoneId.NORTHERN_PEAKS,
            lovedItemIds = setOf("coat_wool", "gloves_wool", "herbal_tea", "iridium_ore"),
            likedItemIds = setOf("roasted_roots", "trail_ration", "silver_ore", "aquamarine"),
            dislikedItemIds = setOf("watermelon_juice", "puddle_water"),
            dailyLines = listOf(
                "Hot Springs warm chilled bones fast—and look east up the ridge for the icy Mountain Lake!",
                "Wear Leather Armor plus Lynda's Wool Coat if you camp above the timberline.",
            ),
            milestone2Title = "Summit Tea", milestone2GiftItemId = "herbal_tea",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.NORTHERN_PEAKS, -4.5f, 1.5f, 330f, "Base Campfire"),
                ScheduleStop(810f, ZoneId.NORTHERN_PEAKS, 5.8f, 9.5f, 90f, "Mountain Lake"),
                ScheduleStop(1140f, ZoneId.NORTHERN_PEAKS, -5.5f, 4.2f, 300f, "Hot Springs Edge"),
            ),
        ),
        NpcDefinition(
            id = "npc_orin", name = "Orin", title = "Clockmaker & Tinkerer", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("battery_pack", "crystalarium", "refined_quartz", "gold_bar"),
            likedItemIds = setOf("copper_bar", "iron_bar", "quartz", "sprinkler_basic"),
            dislikedItemIds = setOf("sap", "toxic_mushroom"),
            dailyLines = listOf(
                "Lightning Rods save crops in Summer storms AND charge 500 G Battery Packs!",
                "Pair Quality Sprinklers with Iridium ones to automate a whole meadow.",
            ),
            milestone2Title = "Storm Cell", milestone2GiftItemId = "battery_pack",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, 5.5f, 7.2f, 180f, "Clockwork Bench"),
                ScheduleStop(870f, ZoneId.WILLOW_TOWN, 1.0f, -1.5f, 0f, "Sundial Check"),
                ScheduleStop(1170f, ZoneId.WILLOW_TOWN, 7.5f, 6.2f, 270f, "Lantern Walk"),
            ),
        ),
        NpcDefinition(
            id = "npc_wren", name = "Wren", title = "Herbal Apothecary", role = NpcRole.VILLAGER,
            homeZone = ZoneId.MISTY_WOODS,
            lovedItemIds = setOf("medicinal_herb", "edible_mushroom", "artisan_preserves", "amethyst"),
            likedItemIds = setOf("wild_flower", "wild_berry", "herbal_tea", "crop_eggplant"),
            dislikedItemIds = setOf("toxic_mushroom", "raw_meat"),
            dailyLines = listOf(
                "Know your mushrooms: golden Chanterelles nourish, while red Toadstools poison!",
                "Preserves Jars double the value of woodland berries overnight.",
            ),
            milestone2Title = "Woodland Herb", milestone2GiftItemId = "medicinal_herb",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.MISTY_WOODS, -5.5f, 5.5f, 90f, "Temple Glade"),
                ScheduleStop(880f, ZoneId.MISTY_WOODS, 3.0f, 6.5f, 270f, "Herb Gathering"),
                ScheduleStop(1160f, ZoneId.WILLOW_TOWN, -9.5f, -5.8f, 180f, "Clinic Visit"),
            ),
        ),
        NpcDefinition(
            id = "npc_jasper", name = "Jasper", title = "Cavern Scout", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("sword_sun", "rapier_silver", "ruby", "pumpkin_pie"),
            likedItemIds = setOf("arrow", "bow_hunter", "medkit", "cheese"),
            dislikedItemIds = setOf("puddle_water", "toxic_mushroom"),
            dailyLines = listOf(
                "Tap Lock-On before firing Hunter's Bow in crystal vaults—Bats swoop quick.",
                "Volcanic Abyss past floor 45 holds pure Gold and Iridium seams.",
            ),
            milestone2Title = "Scout Quiver", milestone2GiftItemId = "arrow",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, 7.5f, 5.5f, 270f, "Smithy Gate"),
                ScheduleStop(840f, ZoneId.NORTHERN_PEAKS, 4.0f, 13.5f, 45f, "Cavern Watch"),
                ScheduleStop(1140f, ZoneId.WILLOW_TOWN, 12.0f, -4.5f, 180f, "Tavern"),
            ),
        ),
        NpcDefinition(
            id = "npc_fiona", name = "Fiona", title = "Seaside Painter", role = NpcRole.VILLAGER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("crop_watermelon", "watermelon_juice", "aquamarine", "crop_cranberry"),
            likedItemIds = setOf("wild_flower", "fruit_orange", "crop_blueberry", "fine_cloth"),
            dislikedItemIds = setOf("coal", "raw_meat"),
            dailyLines = listOf(
                "Sunrise paints the southern cove peach and turquoise—best inspiration in Willow Town.",
                "Cool Watermelon Juice drops your core heat during brutal Summer heatwaves.",
            ),
            milestone2Title = "Coastal Melon", milestone2GiftItemId = "watermelon_juice",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, -4.5f, -15.5f, 180f, "Ocean Easel"),
                ScheduleStop(880f, ZoneId.WILLOW_TOWN, -3.5f, -1.0f, 45f, "Square Sketch"),
                ScheduleStop(1180f, ZoneId.WILLOW_TOWN, 8.8f, -6.0f, 180f, "Tavern Tea"),
            ),
        ),
        NpcDefinition(
            id = "npc_barnaby", name = "Old Barnaby", title = "Valley Elder", role = NpcRole.ELDER,
            homeZone = ZoneId.WILLOW_TOWN,
            lovedItemIds = setOf("crop_pumpkin", "truffle_oil", "artisan_wine", "starfruit_wine"),
            likedItemIds = setOf("crop_yam", "crop_potato", "fish_catfish", "cheese"),
            dislikedItemIds = setOf("toxic_mushroom", "puddle_water"),
            dailyLines = listOf(
                "Mark your calendar: Spring 13 Egg Hunt, Summer 11 Beach Luau, Autumn 16 Fair, Winter 25 Star Feast!",
                "Forty winters ago, I watched three 3x3 Cauliflowers fuse into one colossal prize crop.",
            ),
            milestone2Title = "Elder's Almanac", milestone2GiftItemId = "fert_speed_gro",
            schedule = listOf(
                ScheduleStop(360f, ZoneId.WILLOW_TOWN, 3.2f, 2.5f, 200f, "Morning Bench"),
                ScheduleStop(920f, ZoneId.WILLOW_TOWN, -1.5f, -2.5f, 0f, "Town Center"),
                ScheduleStop(1200f, ZoneId.WILLOW_TOWN, 4.0f, 1.5f, 180f, "Stargazing"),
            ),
        ),
    )

    val byId: Map<String, NpcDefinition> = villagers.associateBy { it.id }

    fun resolvePose(npc: NpcDefinition, minuteOfDay: Float): NpcRuntimePose {
        val m = minuteOfDay % 1440f
        val stop = npc.schedule.lastOrNull { m >= it.startMinute } ?: npc.schedule.first()
        return NpcRuntimePose(npc.id, stop.zone, stop.x, stop.z, stop.yawDeg, stop.activity)
    }
}
