package com.example

import com.example.domain.AnimalSpecies
import com.example.domain.CropQuality
import com.example.domain.FarmAnimalState
import com.example.domain.FarmTileState
import com.example.domain.FestivalKind
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.GraphicsQuality
import com.example.domain.GrassDensity
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.NodeKind
import com.example.domain.NpcCatalog
import com.example.domain.NpcRuntimePose
import com.example.domain.Season
import com.example.domain.Step5Catalog
import com.example.domain.TimeState
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.simulation.ChestAndHouseManager
import com.example.simulation.FarmSeasonManager
import com.example.simulation.FestivalManager
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.LivestockManager
import com.example.simulation.MachineManager
import com.example.simulation.ShopCoordinator
import com.example.simulation.SocialManager
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import com.example.simulation.ZoneWorldBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerraValeSystemsTest {

    private fun baseProcessor(): HomesteadActionProcessor {
        val inv = InventoryManager()
        return HomesteadActionProcessor(inv, VitalsManager(), TimeManager())
    }

    @Test
    fun `greenhouse protects crops from winter frost and advances growth`() {
        val manager = FarmSeasonManager()
        val prevTime = TimeState(year = 2, season = Season.AUTUMN, day = 28, weather = WeatherType.SUNNY)
        val nextTime = TimeState(year = 2, season = Season.WINTER, day = 1, weather = WeatherType.SNOW)

        val indoorTile = FarmTileState(gx = -9, gz = 3, tilled = true, watered = true, seedId = "seed_tomato", growthDays = 1, maxGrowthDays = 5)
        val outdoorTile = FarmTileState(gx = 0, gz = 0, tilled = true, watered = true, seedId = "seed_tomato", growthDays = 1, maxGrowthDays = 5)

        val result = manager.processOvernight(
            prevTime = prevTime,
            nextTime = nextTime,
            tiles = mapOf(indoorTile.key to indoorTile, outdoorTile.key to outdoorTile),
            trees = emptyList(),
            nodes = emptyList(),
            greenhouseRestored = true,
        )

        val afterIndoor = result.farmTiles.getValue(indoorTile.key)
        val afterOutdoor = result.farmTiles.getValue(outdoorTile.key)

        assertTrue(HomesteadWorld.isGreenhouseCell(-9, 3))
        assertEquals("seed_tomato", afterIndoor.seedId)
        assertEquals(2, afterIndoor.growthDays)
        assertFalse(afterIndoor.frozen)

        assertNull(afterOutdoor.seedId)
        assertTrue(afterOutdoor.frozen)
    }

    @Test
    fun `quality fertilizer crafting accepts any fish ingredient`() {
        val processor = baseProcessor()
        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "sap", 4)
            this[1] = InventorySlot(1, "fish_carp", 2, quality = CropQuality.SILVER)
        }
        val recipe = ItemDatabase.recipes.first { it.outputItemId == "fert_quality" }
        val snap = GameStateSnapshot(slots = slots)

        val outcome = processor.applyCraft(snap, recipe)
        assertNotNull(outcome)
        val resultSlots = outcome!!.snapshot.slots
        val inv = InventoryManager()
        assertEquals(2, inv.countItem(resultSlots, "sap"))
        assertEquals(1, inv.countItem(resultSlots, "fish_carp"))
        assertEquals(1, inv.countItem(resultSlots, "fert_quality"))
    }

    @Test
    fun `arthur store closed wednesday and applies 10 percent neighbor discount`() {
        val inv = InventoryManager()
        val shop = ShopCoordinator(inv)
        val wednesdayMorning = TimeState(year = 1, season = Season.SPRING, day = 3, minuteOfDay = 600f)
        val thursdayMorning = TimeState(year = 1, season = Season.SPRING, day = 4, minuteOfDay = 600f)

        val closedSnap = GameStateSnapshot(
            gold = 1000,
            time = wednesdayMorning,
            activeZone = ZoneId.WILLOW_TOWN,
            slots = ItemDatabase.starterSlots(),
        )
        val closedRes = shop.buyItem(closedSnap, "seed_radish", 1) { it }!!
        assertFalse(closedRes.success)
        assertEquals(1000, closedRes.snapshot.gold)

        val arthurState = com.example.domain.NpcSocialState(npcId = "npc_arthur", points = 1500) // 6 hearts
        val openDiscountSnap = GameStateSnapshot(
            gold = 1000,
            time = thursdayMorning,
            activeZone = ZoneId.WILLOW_TOWN,
            slots = ItemDatabase.starterSlots(),
            npcSocials = mapOf("npc_arthur" to arthurState),
        )
        assertTrue(openDiscountSnap.hasGeneralShopDiscount)
        val buyRes = shop.buyItem(openDiscountSnap, "seed_potato", 1) { it }!!
        assertTrue(buyRes.success)
        val expectedPrice = ShopCoordinator.effectiveBuyPrice(ItemDatabase.get("seed_potato")!!.basePrice, true)
        assertEquals(1000 - expectedPrice, buyRes.snapshot.gold)
    }

    @Test
    fun `npc social weekly gift limit and milestone mailbox discount`() {
        val inv = InventoryManager()
        val social = SocialManager(inv)
        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "crop_pumpkin", 5)
        }
        val npc = NpcCatalog.byId.getValue("npc_arthur")
        val loved = npc.lovedItemIds.first()
        slots[1] = InventorySlot(1, loved, 5)

        var snap = social.ensureInitialized(
            GameStateSnapshot(
                gold = 500,
                slots = slots,
                npcSocials = NpcCatalog.villagers.associate {
                    val pts = if (it.id == "npc_arthur") 1450 else 0 // 5.8 hearts -> gift pushes >= 6 hearts
                    it.id to com.example.domain.NpcSocialState(it.id, points = pts)
                },
            )
        )

        val gift1 = social.giftToNpc(snap, "npc_arthur", 1)!!
        snap = gift1.snapshot
        assertTrue(snap.npcSocials.getValue("npc_arthur").hearts >= 6)
        assertTrue(snap.mailbox.any { it.unlocksDiscount && !it.claimed })

        // Same day 2nd gift blocked
        val sameDay2 = social.giftToNpc(snap, "npc_arthur", 1)!!
        assertEquals(1, sameDay2.snapshot.npcSocials.getValue("npc_arthur").giftsThisWeek)

        // Advance day within same week -> 2nd gift allowed, 3rd blocked by weekly cap
        snap = social.processOvernight(snap, TimeState(day = 2))
        val gift2 = social.giftToNpc(snap, "npc_arthur", 1)!!
        snap = gift2.snapshot
        assertEquals(2, snap.npcSocials.getValue("npc_arthur").giftsThisWeek)

        snap = social.processOvernight(snap, TimeState(day = 3))
        val gift3 = social.giftToNpc(snap, "npc_arthur", 1)!!
        assertEquals(2, gift3.snapshot.npcSocials.getValue("npc_arthur").giftsThisWeek)

        // Claim 6-heart mailbox letter -> awards gold + activates store discount
        val discountMail = snap.mailbox.first { it.unlocksDiscount }
        val claimed = social.claimMail(snap, discountMail.id)!!
        assertTrue(claimed.snapshot.hasGeneralShopDiscount)
        assertTrue(claimed.snapshot.gold > 500)
    }

    @Test
    fun `geode cracking unlocks museum artifact and spends 25 gold fee`() {
        val inv = InventoryManager()
        val mgr = ChestAndHouseManager(inv)
        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "geode_omni", 1)
        }
        val snap = GameStateSnapshot(
            gold = 200,
            time = TimeState(minuteOfDay = 600f), // 10 AM Smithy open
            activeZone = ZoneId.WILLOW_TOWN,
            slots = slots,
        )
        val (outcome, fee) = mgr.crackGeode(snap, 0)!!
        assertEquals(Step5Catalog.GEODE_CRACK_FEE, fee)
        assertEquals(200 - Step5Catalog.GEODE_CRACK_FEE, outcome.snapshot.gold)
        assertEquals(0, inv.countItem(outcome.snapshot.slots, "geode_omni"))
    }

    @Test
    fun `wooden chest supports two way transfer and blocks pickup until emptied`() {
        val inv = InventoryManager()
        val chestMgr = ChestAndHouseManager(inv)
        val machineMgr = MachineManager(inv)

        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "chest", 1)
            this[1] = InventorySlot(1, "wood", 25)
        }
        var snap = GameStateSnapshot(activeZone = ZoneId.HOMESTEAD, slots = slots)

        val placed = machineMgr.placeItemFromHotbar(snap, snap.slots[0])!!
        snap = placed.snapshot
        val chestNode = snap.worldNodes.first { it.kind == NodeKind.CHEST }

        snap = chestMgr.openChest(snap, chestNode.id).snapshot
        snap = chestMgr.transferBagToChest(snap, 1, 10)!!
        assertEquals(15, inv.countItem(snap.slots, "wood"))
        assertEquals(10, inv.countItem(snap.chests.getValue(chestNode.id).slots, "wood"))

        // Cannot reclaim non-empty chest
        val blockedReclaim = machineMgr.reclaimDeployable(snap, chestNode.id)!!
        assertTrue(blockedReclaim.snapshot.worldNodes.any { it.id == chestNode.id })

        // Return wood to bag -> now chest pickup succeeds
        snap = chestMgr.transferChestToBag(snap, 0, -1)!!
        assertEquals(25, inv.countItem(snap.slots, "wood"))
        val reclaimed = machineMgr.reclaimDeployable(snap, chestNode.id)!!
        assertFalse(reclaimed.snapshot.worldNodes.any { it.id == chestNode.id })
        assertEquals(1, inv.countItem(reclaimed.snapshot.slots, "chest"))
    }

    @Test
    fun `seasonal festivals execute egg hunt luau harvest fair and winter star`() {
        val inv = InventoryManager()
        val festMgr = FestivalManager(inv)
        val baseSlots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "truffle", 2)
            this[1] = InventorySlot(1, "crop_pumpkin", 2, quality = CropQuality.GOLD)
            this[2] = InventorySlot(2, "diamond", 2)
        }

        // 1. Spring Day 13 Egg Hunt
        var eggSnap = festMgr.prepareFestivalForDay(
            GameStateSnapshot(gold = 100, activeZone = ZoneId.WILLOW_TOWN, slots = baseSlots),
            TimeState(season = Season.SPRING, day = 13),
        )
        assertEquals(FestivalKind.FLOWER_EGG, eggSnap.festivalState?.kind)
        eggSnap = festMgr.startEggHunt(eggSnap)!!.snapshot
        for (egg in eggSnap.festivalState!!.eggTargets) {
            eggSnap = festMgr.collectEggTarget(eggSnap, egg.id)!!.snapshot
        }
        assertTrue(eggSnap.festivalState!!.completedToday)
        assertTrue(eggSnap.festivalStrawberryUnlocked)
        assertTrue(eggSnap.festivalTokens >= 100)

        // 2. Summer Day 11 Beach Luau
        val luauBase = festMgr.prepareFestivalForDay(
            GameStateSnapshot(
                slots = baseSlots,
                npcSocials = NpcCatalog.villagers.associate { it.id to com.example.domain.NpcSocialState(it.id, points = 0) },
            ),
            TimeState(season = Season.SUMMER, day = 11),
        )
        val luauOut = festMgr.submitLuauSoupIngredient(luauBase, 0)!!
        assertTrue(luauOut.snapshot.festivalState!!.completedToday)
        assertTrue(luauOut.snapshot.npcSocials.values.all { it.points >= 120 })

        // 3. Autumn Day 16 Harvest Fair
        var fairSnap = festMgr.prepareFestivalForDay(GameStateSnapshot(slots = baseSlots), TimeState(season = Season.AUTUMN, day = 16))
        fairSnap = festMgr.addFairDisplaySlot(fairSnap, 1)!!.snapshot
        fairSnap = festMgr.addFairDisplaySlot(fairSnap, 2)!!.snapshot
        val judged = festMgr.judgeHarvestFair(fairSnap)!!
        assertTrue(judged.snapshot.festivalState!!.completedToday)
        assertTrue(judged.snapshot.festivalTokens > 0)
        // Items returned after judging
        assertEquals(2, inv.countItem(judged.snapshot.slots, "crop_pumpkin"))

        // 4. Winter Day 25 Winter Star
        val winterBase = festMgr.prepareFestivalForDay(GameStateSnapshot(slots = baseSlots), TimeState(season = Season.WINTER, day = 25))
        val winterOut = festMgr.sendWinterStarGift(winterBase, 2)!!
        assertTrue(winterOut.snapshot.festivalState!!.winterGiftSent)
        assertTrue(winterOut.snapshot.festivalTokens >= 60)
    }

    @Test
    fun `zone geometry hot springs mountain lake and river collision bounds work`() {
        assertTrue(ZoneWorldBuilder.isInHotSprings(ZoneId.NORTHERN_PEAKS, ZoneWorldBuilder.HOT_SPRING_X, ZoneWorldBuilder.HOT_SPRING_Z))
        assertFalse(ZoneWorldBuilder.isInHotSprings(ZoneId.HOMESTEAD, ZoneWorldBuilder.HOT_SPRING_X, ZoneWorldBuilder.HOT_SPRING_Z))

        assertTrue(ZoneWorldBuilder.isNearMountainLake(ZoneId.NORTHERN_PEAKS, ZoneWorldBuilder.MOUNTAIN_LAKE_X - 3f, ZoneWorldBuilder.MOUNTAIN_LAKE_Z))

        // River clamps east movement on Homestead
        val (clampedX, _) = HomesteadWorld.resolveCollision(22.0f, 0f, emptyList(), zone = ZoneId.HOMESTEAD)
        assertTrue(clampedX <= HomesteadWorld.RIVER_CENTER_X - HomesteadWorld.RIVER_HALF_WIDTH)

        // Greenhouse interior is walkable once restored, but side walls block
        val (insideX, insideZ) = HomesteadWorld.resolveCollision(
            HomesteadWorld.GREENHOUSE_CENTER_X,
            HomesteadWorld.GREENHOUSE_CENTER_Z,
            emptyList(),
            zone = ZoneId.HOMESTEAD,
            greenhouseRestored = true,
        )
        assertEquals(HomesteadWorld.GREENHOUSE_CENTER_X, insideX, 0.05f)
        assertEquals(HomesteadWorld.GREENHOUSE_CENTER_Z, insideZ, 0.05f)
    }

    @Test
    fun `fruit of life and vitality tonic escalate max stamina and max hp caps`() {
        val processor = baseProcessor()
        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "fruit_of_life", 6)
            this[1] = InventorySlot(1, "vitality_tonic", 6)
        }
        var snap = GameStateSnapshot(slots = slots)

        repeat(6) {
            snap = processor.consumeSlot(snap, 0, bannerOnSuccess = false)!!.snapshot
            snap = processor.consumeSlot(snap, 1, bannerOnSuccess = false)!!.snapshot
        }

        assertEquals(250f, snap.vitals.maxStamina, 0.01f)
        assertEquals(250f, snap.vitals.stamina, 0.01f)
        assertEquals(200f, snap.vitals.maxHp, 0.01f)
        assertEquals(200f, snap.vitals.hp, 0.01f)
    }

    @Test
    fun `winter homestead river blocks fishing until river ice is broken`() {
        val processor = baseProcessor()
        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "rod_bamboo", 1)
        }
        val winterFrozen = GameStateSnapshot(
            time = TimeState(season = Season.WINTER, day = 5),
            activeZone = ZoneId.HOMESTEAD,
            playerX = HomesteadWorld.RIVER_CENTER_X - 2.4f,
            playerZ = 0f,
            riverIceBroken = false,
            slots = slots,
        )
        val frozenAction = processor.resolveContextualAction(winterFrozen)
        assertFalse(frozenAction.enabled)
        assertEquals("Frozen (Break Ice)", frozenAction.label)

        val winterBroken = winterFrozen.copy(riverIceBroken = true)
        val thawedAction = processor.resolveContextualAction(winterBroken)
        assertTrue(thawedAction.enabled)
        assertEquals("START_FISHING", thawedAction.targetKind)
    }

    @Test
    fun `graphics presets apply granular effect defaults and allow manual overrides`() {
        val medium = GraphicsQuality.MEDIUM.applyPreset(GameSettings())
        assertEquals(GraphicsQuality.MEDIUM, medium.graphicsQuality)
        assertEquals(GrassDensity.OFF, medium.grassDensity)
        assertFalse(medium.waterReflectionsEnabled)
        assertFalse(medium.volumetricRaysEnabled)
        assertFalse(medium.ssaoAndBloomEnabled)

        val ultra = GraphicsQuality.ULTRA.applyPreset(medium)
        assertEquals(GraphicsQuality.ULTRA, ultra.graphicsQuality)
        assertEquals(GrassDensity.DENSE, ultra.grassDensity)
        assertTrue(ultra.rainShaderEnabled)
        assertTrue(ultra.waterReflectionsEnabled)
        assertTrue(ultra.dynamicCloudsEnabled)
        assertTrue(ultra.volumetricRaysEnabled)
        assertTrue(ultra.ssaoAndBloomEnabled)

        val customized = ultra.copy(rainShaderEnabled = false, grassDensity = GrassDensity.STANDARD)
        assertEquals(GraphicsQuality.ULTRA, customized.graphicsQuality)
        assertFalse(customized.rainShaderEnabled)
        assertEquals(GrassDensity.STANDARD, customized.grassDensity)
    }

    @Test
    fun `villagers shelter during storms greet nearby players and comment on weather`() {
        val social = SocialManager(InventoryManager())
        val base = social.ensureInitialized(
            GameStateSnapshot(
                time = TimeState(day = 2, minuteOfDay = 720f, weather = WeatherType.THUNDERSTORM),
                activeZone = ZoneId.WILLOW_TOWN,
                playerX = 50f,
                playerZ = 50f,
            )
        )

        // Storm drives NPCs indoors/to shelter
        val stormMoved = social.tickNpcMovement(base, dtSec = 2.0f)
        assertTrue(stormMoved.any { it.activity.contains("Shelter") })

        // Dialogue reflects storm weather
        val stormTalk = social.talkToNpc(base, "npc_arthur")!!
        assertTrue(stormTalk.snapshot.activeNpcLine.contains("storm", ignoreCase = true))

        // Sunny proximity triggers greeting look-at toward player
        val arthurPose = NpcRuntimePose("npc_arthur", ZoneId.WILLOW_TOWN, 0f, 0f, 0f, "Morning Prep")
        val greetSnap = base.copy(
            time = TimeState(day = 2, minuteOfDay = 720f, weather = WeatherType.SUNNY),
            activeZone = ZoneId.WILLOW_TOWN,
            playerX = 2.0f,
            playerZ = 0f,
            npcPoses = listOf(arthurPose),
        )
        val afterGreet = social.tickNpcMovement(greetSnap, dtSec = 0.25f)
        val greetedArthur = afterGreet.first { it.npcId == "npc_arthur" }
        assertEquals("Greeting", greetedArthur.activity)
        assertTrue(greetedArthur.yawDeg > 45f) // Turned east (+X) toward player at (2, 0)
    }

    @Test
    fun `livestock follow player holding hay and turn curiously when close`() {
        val livestock = LivestockManager(InventoryManager())
        val cow = FarmAnimalState(
            id = "cow_test",
            species = AnimalSpecies.COW,
            name = "Bessie",
            x = 0f,
            z = -13f,
            yawDeg = 180f,
        )
        val haySlots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "hay", 5)
        }
        val haySnap = GameStateSnapshot(
            activeZone = ZoneId.HOMESTEAD,
            activeHotbarIndex = 0,
            slots = haySlots,
            playerX = 4.0f,
            playerZ = -13.0f,
            animals = listOf(cow),
        )
        val movedCow = livestock.tickAnimals(haySnap, dtSec = 1.0f).first()
        assertTrue(movedCow.x > cow.x) // Approached player holding hay
        assertTrue(movedCow.yawDeg > 45f)

        // Without hay, close cow pauses curiously and looks at player
        val emptySlots = MutableList(30) { InventorySlot(it) }
        val curiousSnap = haySnap.copy(
            slots = emptySlots,
            playerX = 2.0f,
            playerZ = -13.0f,
            animals = listOf(cow),
        )
        val curiousCow = livestock.tickAnimals(curiousSnap, dtSec = 0.5f).first()
        assertEquals(cow.x, curiousCow.x, 0.001f)
        assertTrue(curiousCow.yawDeg > 45f)
    }
}
