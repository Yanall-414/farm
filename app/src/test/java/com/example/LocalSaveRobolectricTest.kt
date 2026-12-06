package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalSaveRepository
import com.example.domain.ChestContainer
import com.example.domain.CropQuality
import com.example.domain.FarmTileState
import com.example.domain.InventorySlot
import com.example.domain.Season
import com.example.domain.ToolTier
import com.example.domain.ToolType
import com.example.domain.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalSaveRobolectricTest {

    private fun repo(): LocalSaveRepository {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return LocalSaveRepository(context)
    }

    @After
    fun cleanUp() {
        repo().deleteSave()
    }

    @Test
    fun `guest local save repository auto initializes saves reloads and deletes`() = runBlocking {
        val repository = repo()
        repository.deleteSave()
        assertNull(repository.peekSummary())

        val initial = repository.loadOrInitialize().getOrThrow()
        assertTrue(initial.isGuestMode)
        assertEquals(200, initial.gold)
        assertTrue(initial.slots.all { it.itemId == null })
        assertNotNull(repository.peekSummary())

        val modifiedSlots = initial.slots.toMutableList().apply {
            this[15] = InventorySlot(15, "diamond", 3, quality = CropQuality.GOLD)
        }
        val modified = initial.copy(
            gold = 4250,
            festivalTokens = 180,
            time = initial.time.copy(year = 2, season = Season.WINTER, day = 14),
            vitals = initial.vitals.copy(maxHp = 150f, hp = 140f, maxStamina = 190f, stamina = 165f),
            activeZone = ZoneId.MISTY_WOODS,
            houseTier = 2,
            greenhouseRestored = true,
            riverIceBroken = true,
            museumArtifacts = setOf("art_amber", "art_crown"),
            toolTiers = initial.toolTiers + (ToolType.PICKAXE to ToolTier.IRON),
            slots = modifiedSlots,
            farmTiles = initial.farmTiles + ("2_2" to FarmTileState(gx = 2, gz = 2, tilled = true, watered = true, seedId = "seed_strawberry", growthDays = 3, maxGrowthDays = 8)),
            chests = mapOf("chest_1" to ChestContainer("chest_1", "Vault", MutableList(20) { InventorySlot(it) }.apply { this[0] = InventorySlot(0, "wood", 40) })),
        )

        repository.saveSnapshot(modified).getOrThrow()

        val summary = repository.peekSummary()
        assertNotNull(summary)
        assertEquals(2, summary!!.year)
        assertEquals(Season.WINTER, summary.season)
        assertEquals(14, summary.day)
        assertEquals(4250, summary.gold)

        val reloaded = repository.loadOrInitialize().getOrThrow()
        assertTrue(reloaded.isGuestMode)
        assertEquals(4250, reloaded.gold)
        assertEquals(180, reloaded.festivalTokens)
        assertEquals(Season.WINTER, reloaded.time.season)
        assertEquals(14, reloaded.time.day)
        assertEquals(150f, reloaded.vitals.maxHp, 0.01f)
        assertEquals(190f, reloaded.vitals.maxStamina, 0.01f)
        assertEquals(ZoneId.MISTY_WOODS, reloaded.activeZone)
        assertEquals(2, reloaded.houseTier)
        assertTrue(reloaded.greenhouseRestored)
        assertTrue(reloaded.riverIceBroken)
        assertEquals(ToolTier.IRON, reloaded.toolTiers[ToolType.PICKAXE])
        assertTrue("art_crown" in reloaded.museumArtifacts)
        assertEquals("diamond", reloaded.slots[15].itemId)
        assertEquals(3, reloaded.slots[15].quantity)
        assertEquals("seed_strawberry", reloaded.farmTiles["2_2"]?.seedId)
        assertEquals(40, reloaded.chests["chest_1"]?.slots?.get(0)?.quantity)

        assertTrue(repository.deleteSave())
        assertNull(repository.peekSummary())
    }

    @Test
    fun `settings prefs helper persists granular graphics presets and effect toggles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = com.example.viewmodel.SettingsPrefsHelper.prefsFor(context)
        prefs.edit().clear().commit()

        val saved = com.example.domain.GraphicsQuality.ULTRA
            .applyPreset(com.example.domain.GameSettings())
            .copy(
                targetFpsMode = com.example.domain.TargetFpsMode.FPS_60,
                rainShaderEnabled = false,
                grassDensity = com.example.domain.GrassDensity.STANDARD,
                ssaoAndBloomEnabled = true,
                cameraSensitivity = 1.85f,
            )
        com.example.viewmodel.SettingsPrefsHelper.save(prefs, saved)

        val reloaded = com.example.viewmodel.SettingsPrefsHelper.load(prefs)
        assertEquals(com.example.domain.GraphicsQuality.ULTRA, reloaded.graphicsQuality)
        assertEquals(com.example.domain.TargetFpsMode.FPS_60, reloaded.targetFpsMode)
        assertEquals(false, reloaded.rainShaderEnabled)
        assertEquals(true, reloaded.waterReflectionsEnabled)
        assertEquals(true, reloaded.dynamicCloudsEnabled)
        assertEquals(true, reloaded.volumetricRaysEnabled)
        assertEquals(com.example.domain.GrassDensity.STANDARD, reloaded.grassDensity)
        assertEquals(true, reloaded.ssaoAndBloomEnabled)
        assertEquals(1.85f, reloaded.cameraSensitivity, 0.001f)
    }
}
