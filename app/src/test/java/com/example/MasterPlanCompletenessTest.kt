package com.example

import com.example.domain.AnimalSpecies
import com.example.domain.AudioCue
import com.example.domain.ContextualAction
import com.example.domain.FarmAnimalState
import com.example.domain.GameStateSnapshot
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.NpcCatalog
import com.example.domain.NpcSocialState
import com.example.domain.Season
import com.example.domain.Step5Catalog
import com.example.domain.TimeState
import com.example.domain.VitalsState
import com.example.domain.ZoneId
import com.example.ecs.CombatAndActionSystem
import com.example.ecs.EcsTickContext
import com.example.ecs.EcsWorld
import com.example.ecs.EventBus
import com.example.ecs.GameEvent
import com.example.ecs.SystemErrorBoundary
import com.example.ecs.diagnostics.EcsHealthMonitor
import com.example.simulation.CavernManager
import com.example.simulation.ChestAndHouseManager
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.FishingAndHuntManager
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.InventoryManager
import com.example.simulation.ShopCoordinator
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import com.example.simulation.progression.TownBundleEvaluator
import com.example.ui.map.MapLandmarkProvider
import com.example.ui.map.MapMarkerKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MasterPlanCompletenessTest {

    @Test
    fun `low stamina triggers yawn cue and slows tool swing speed by 40 percent`() {
        val vitalsMgr = VitalsManager()
        val initial = VitalsState(stamina = 16.0f, hunger = 90f, thirst = 90f)
        val tickRes = vitalsMgr.tick(
            current = initial,
            time = TimeState(season = Season.SPRING, day = 2, minuteOfDay = 600f),
            realDeltaSec = 1.0f,
            isSprinting = true,
            isEncumbered = false,
            nearCampfire = false,
            lanternLit = false,
            tryConsumeAutoSip = { false },
        )
        assertTrue(tickRes.vitals.isStaminaLow)
        assertEquals(0.60f, tickRes.vitals.toolSpeedMultiplier, 0.001f)
        assertTrue(AudioCue.LOW_STAMINA_BREATH in tickRes.triggeredCues)
        assertTrue(tickRes.statusMessage?.contains("Yawn") == true)

        val inv = InventoryManager()
        val cavern = CavernManager(inv)
        val fishing = FishingAndHuntManager(inv)
        val coord = CombatZoneCoordinator(inv, cavern, fishing)
        val processor = HomesteadActionProcessor(inv, vitalsMgr, TimeManager(), cavernManager = cavern)
        val world = EcsWorld()
        val bus = EventBus()
        val boundary = SystemErrorBoundary(bus)
        val combat = CombatAndActionSystem(processor, coord, cavern, fishing, bus, boundary)

        val swingEvents = mutableListOf<GameEvent.ToolSwingEvent>()
        bus.subscribe<GameEvent.ToolSwingEvent> { swingEvents += it }

        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "hoe_primitive", 1)
        }
        val lowSnap = GameStateSnapshot(
            activeZone = ZoneId.HOMESTEAD,
            activeHotbarIndex = 0, // Hoe
            slots = slots,
            vitals = tickRes.vitals,
        )
        val ctx = EcsTickContext(snapshot = lowSnap, world = world, eventBus = bus)

        bus.enqueue(GameEvent.AttackSwingRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
        bus.drainQueued(boundary)
        combat.update(ctx, 0.05f)
        bus.drainQueued(boundary)
        assertEquals(1, swingEvents.size)
        assertTrue(swingEvents[0].durationSec > 0.44f)

        // Cooldown at 0.60x tool speed is 0.34 / 0.60 = ~0.566s, so swinging again after 0.38s must still wait
        combat.update(ctx, 0.38f)
        bus.enqueue(GameEvent.AttackSwingRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
        bus.drainQueued(boundary)
        combat.update(ctx, 0.01f)
        bus.drainQueued(boundary)
        assertEquals(1, swingEvents.size)

        // Advancing another 0.22s (total ~0.61s) allows the second swing
        combat.update(ctx, 0.22f)
        bus.enqueue(GameEvent.AttackSwingRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
        bus.drainQueued(boundary)
        combat.update(ctx, 0.01f)
        bus.drainQueued(boundary)
        assertEquals(2, swingEvents.size)
    }

    @Test
    fun `milk pail and shears collect from nearby livestock on swing action`() {
        val inv = InventoryManager()
        val cavern = CavernManager(inv)
        val fishing = FishingAndHuntManager(inv)
        val coord = CombatZoneCoordinator(inv, cavern, fishing)
        val processor = HomesteadActionProcessor(inv, VitalsManager(), TimeManager(), cavernManager = cavern)
        val world = EcsWorld()
        val bus = EventBus()
        val boundary = SystemErrorBoundary(bus)
        val combat = CombatAndActionSystem(processor, coord, cavern, fishing, bus, boundary)

        val slots = MutableList(30) { InventorySlot(it) }.apply {
            this[0] = InventorySlot(0, "milk_pail", 1)
        }
        val cow = FarmAnimalState(
            id = "cow_1",
            species = AnimalSpecies.COW,
            name = "Bessie",
            ageDays = 8,
            productReady = true,
            x = -4.0f,
            z = -5.0f,
        )
        val baseSnap = GameStateSnapshot(
            activeZone = ZoneId.HOMESTEAD,
            playerX = -4.0f,
            playerZ = -6.0f,
            activeHotbarIndex = 0,
            slots = slots,
            barnTier = 1,
            animals = listOf(cow),
        )
        val derivedSnap = processor.recalculateDerived(baseSnap)
        assertEquals("INTERACT_ANIMAL", derivedSnap.contextualAction.targetKind)

        val ctx = EcsTickContext(snapshot = derivedSnap, world = world, eventBus = bus)
        bus.enqueue(GameEvent.AttackSwingRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
        bus.drainQueued(boundary)
        combat.update(ctx, 0.05f)
        bus.drainQueued(boundary)

        assertFalse(ctx.snapshot.animals.first().productReady)
        assertEquals(1, inv.countItem(ctx.snapshot.slots, "milk"))
    }

    @Test
    fun `town community bundle unlocks free greenhouse restoration in year 1`() {
        val inv = InventoryManager()
        val mgr = ChestAndHouseManager(inv)

        val incomplete = GameStateSnapshot(
            time = TimeState(year = 1, season = Season.AUTUMN, day = 10, minuteOfDay = 660f),
            activeZone = ZoneId.WILLOW_TOWN,
            gold = 500,
            houseTier = 1,
            museumArtifacts = setOf("artifact_sun_idol"),
        )
        assertFalse(TownBundleEvaluator.canRestoreGreenhouse(incomplete))
        assertNull(mgr.restoreGreenhouse(incomplete))

        val fiveFriends = NpcCatalog.villagers.take(5).associate {
            it.id to NpcSocialState(npcId = it.id, points = 1000) // 4 hearts each
        }
        val completeBundle = incomplete.copy(
            museumArtifacts = Step5Catalog.artifactIds,
            npcSocials = fiveFriends,
            houseTier = 1,
        )
        assertTrue(TownBundleEvaluator.evaluate(completeBundle).isComplete)
        assertTrue(TownBundleEvaluator.canRestoreGreenhouse(completeBundle))

        val res = mgr.restoreGreenhouse(completeBundle)
        assertNotNull(res)
        assertEquals(0, res!!.second)
        assertTrue(res.first.greenhouseRestored)
        assertEquals(500, res.first.gold)

        // Year 2 + 35,000 G path remains valid without Town Bundle
        val year2GoldPath = incomplete.copy(
            time = TimeState(year = 2, season = Season.SPRING, day = 1, minuteOfDay = 660f),
            gold = 40_000,
        )
        val goldRes = mgr.restoreGreenhouse(year2GoldPath)
        assertNotNull(goldRes)
        assertEquals(35_000, goldRes!!.second)
        assertEquals(5_000, goldRes.first.gold)
        assertTrue(goldRes.first.greenhouseRestored)
    }

    @Test
    fun `ecs health monitor reflects isolated system failures cleanly`() {
        val bus = EventBus()
        val boundary = SystemErrorBoundary(bus)
        assertTrue(EcsHealthMonitor.inspect(boundary).isHealthy)

        boundary.runSafely("TestSystem") { error("Boom") }
        val summary = EcsHealthMonitor.inspect(boundary)
        assertFalse(summary.isHealthy)
        assertEquals(1, summary.totalIsolatedFailures)
        assertEquals("TestSystem", summary.reports.single().systemName)
    }

    @Test
    fun `player starts with 200 gold and empty pack and can purchase starter tools`() {
        val inv = InventoryManager()
        val shop = ShopCoordinator(inv)
        var snap = GameStateSnapshot(slots = ItemDatabase.starterSlots())

        assertEquals(200, snap.gold)
        assertTrue(snap.slots.all { it.itemId == null })

        // Buy Hoe (40), Can (40), Axe (45), Pickaxe (45), Radish Seeds (20) = 190 G
        listOf("hoe_primitive", "watering_can_primitive", "axe_primitive", "pickaxe_primitive", "seed_radish").forEach { id ->
            val res = shop.buyItem(snap, id, 1) { it }!!
            assertTrue("Should afford $id", res.success)
            snap = res.snapshot
        }
        assertEquals(10, snap.gold)
        assertEquals(1, inv.countItem(snap.slots, "hoe_primitive"))
        assertEquals(20, snap.slots.first { it.itemId == "watering_can_primitive" }.fillCharges)
    }

    @Test
    fun `real zone map landmark provider exposes accurate landmarks across zones`() {
        val snap = GameStateSnapshot(activeZone = ZoneId.HOMESTEAD)
        val homeMarks = MapLandmarkProvider.landmarksFor(ZoneId.HOMESTEAD, snap)
        assertTrue(homeMarks.any { it.id == "lm_market" && it.kind == MapMarkerKind.SHOP })
        assertTrue(homeMarks.any { it.targetZone == ZoneId.WILLOW_TOWN && it.kind == MapMarkerKind.PORTAL })

        val townMarks = MapLandmarkProvider.landmarksFor(ZoneId.WILLOW_TOWN, snap)
        assertTrue(townMarks.any { it.id == "lm_arthur" && it.kind == MapMarkerKind.SHOP })
        assertTrue(townMarks.any { it.id == "lm_garrick" && it.kind == MapMarkerKind.SHOP })

        val peaksMarks = MapLandmarkProvider.landmarksFor(ZoneId.NORTHERN_PEAKS, snap)
        assertTrue(peaksMarks.any { it.id == "lm_springs" && it.kind == MapMarkerKind.WATER_SPOT })
    }
}
