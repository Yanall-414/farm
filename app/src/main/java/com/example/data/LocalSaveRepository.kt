package com.example.data

import android.content.Context
import com.example.domain.GameStateSnapshot
import com.example.domain.ItemDatabase
import com.example.domain.Season
import com.example.domain.TimeState
import com.example.domain.VitalsState
import com.example.domain.ZoneId
import com.example.simulation.CavernManager
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.SocialManager
import com.example.simulation.ZoneWorldBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class LocalSaveSummary(
    val year: Int,
    val season: Season,
    val day: Int,
    val gold: Int,
    val activeZone: ZoneId,
    val updatedAtMillis: Long,
)

class LocalSaveRepository(
    private val saveDir: File,
) {
    constructor(context: Context) : this(context.applicationContext.filesDir)

    private val inventoryManager = InventoryManager()
    private val cavernManager = CavernManager(inventoryManager)
    private val socialManager = SocialManager(inventoryManager)
    private val fileLock = Any()

    private val saveFile: File get() = File(saveDir, SAVE_FILE_NAME)
    private val tempFile: File get() = File(saveDir, "$SAVE_FILE_NAME.tmp")

    suspend fun loadOrInitialize(): Result<GameStateSnapshot> = withContext(Dispatchers.IO) {
        try {
            val loaded = synchronized(fileLock) {
                if (!saveFile.exists() || saveFile.length() <= 0L) {
                    val fresh = socialManager.ensureInitialized(createInitialGuestSnapshot())
                    writeAtomicLocked(fresh)
                    fresh
                } else {
                    val raw = saveFile.readText(Charsets.UTF_8)
                    val json = JSONObject(raw)
                    var decoded = LocalSaveJsonCodec.decode(json, inventoryManager)
                    if (decoded.activeZone == ZoneId.CAVERN && decoded.cavernFloor > 0) {
                        val layout = cavernManager.generateFloor(decoded.cavernFloor, decoded.time.totalAbsoluteDay)
                        decoded = decoded.copy(
                            cavernNodes = layout.nodes,
                            activeMonsters = layout.monsters,
                        )
                    }
                    socialManager.ensureInitialized(decoded)
                }
            }
            Result.success(loaded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveSnapshot(snapshot: GameStateSnapshot): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            synchronized(fileLock) {
                writeAtomicLocked(snapshot)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun peekSummary(): LocalSaveSummary? = synchronized(fileLock) {
        if (!saveFile.exists() || saveFile.length() <= 0L) return@synchronized null
        return@synchronized try {
            val json = JSONObject(saveFile.readText(Charsets.UTF_8))
            LocalSaveSummary(
                year = json.optInt("year", 1).coerceAtLeast(1),
                season = Season.fromRaw(json.optString("season", "SPRING")),
                day = json.optInt("day", 1).coerceIn(1, 28),
                gold = json.optInt("gold", ItemDatabase.STARTING_GOLD).coerceAtLeast(0),
                activeZone = ZoneId.fromRaw(json.optString("activeZone", "HOMESTEAD")),
                updatedAtMillis = json.optLong("updatedAtMillis", saveFile.lastModified()),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun deleteSave(): Boolean = synchronized(fileLock) {
        if (tempFile.exists()) tempFile.delete()
        if (saveFile.exists()) saveFile.delete() else true
    }

    private fun writeAtomicLocked(snapshot: GameStateSnapshot) {
        if (!saveDir.exists()) saveDir.mkdirs()
        val payload = LocalSaveJsonCodec.encode(snapshot, System.currentTimeMillis()).toString()
        tempFile.writeText(payload, Charsets.UTF_8)
        if (!tempFile.renameTo(saveFile)) {
            saveFile.writeText(payload, Charsets.UTF_8)
            tempFile.delete()
        }
    }

    fun createInitialGuestSnapshot(): GameStateSnapshot {
        val slots = ItemDatabase.starterSlots(30)
        return GameStateSnapshot(
            gold = ItemDatabase.STARTING_GOLD,
            time = TimeState(),
            vitals = VitalsState(),
            slots = slots,
            farmTiles = HomesteadWorld.defaultFarmTiles(),
            worldNodes = HomesteadWorld.defaultWorldNodes(),
            explorationNodes = ZoneWorldBuilder.defaultExplorationNodes(),
            totalWeightKg = inventoryManager.totalWeightKg(slots),
            maxWeightKg = 100f,
            isGuestMode = true,
            lastCloudSyncLabel = "Device Saved",
        )
    }

    companion object {
        const val SAVE_FILE_NAME = "terravale_guest_save.json"
    }
}
