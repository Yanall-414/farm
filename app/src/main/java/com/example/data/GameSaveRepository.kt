package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.FarmTileState
import com.example.domain.GameStateSnapshot
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.TimeState
import com.example.domain.VitalsState
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class GameSaveRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val inventoryManager = InventoryManager()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun primaryRef(uid: String) =
        db.collection("users").document(uid).collection("saves").document("primary")

    private fun inventoryChunkRef(uid: String) =
        primaryRef(uid).collection("chunks").document("inventory")

    private fun farmChunkRef(uid: String) =
        primaryRef(uid).collection("chunks").document("farm")

    suspend fun loadOrInitialize(userId: String): Result<GameStateSnapshot> {
        val path = "users/$userId/saves/primary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val primarySnap = primaryRef(uid).get().await()
            if (!primarySnap.exists()) {
                val fresh = createInitialSnapshot()
                saveFullBatch(uid, fresh, isInitialCreate = true).getOrThrow()
                return Result.success(fresh)
            }

            val primary = primarySnap.toObject(
                PrimarySaveDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: PrimarySaveDoc(userId = uid)

            val invSnap = inventoryChunkRef(uid).get().await()
            val farmSnap = farmChunkRef(uid).get().await()

            val invDoc = invSnap.toObject(
                InventoryChunkDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val farmDoc = farmSnap.toObject(
                FarmChunkDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val backpackTier = primary.backpackTier.toInt().coerceIn(0, 2)
            val targetSize = inventoryManager.maxSlotsForTier(backpackTier)
            val parsedSlots = parseSlots(invDoc?.slots, targetSize)
            val parsedLost = parseLostItems(invDoc?.lostAndFound)
            val parsedTiles = parseTiles(farmDoc?.tiles)
            val parsedNodes = parseNodes(farmDoc?.nodes)

            val snapshot = GameStateSnapshot(
                gold = primary.gold.toInt(),
                time = TimeState(
                    year = primary.year.toInt().coerceAtLeast(1),
                    season = Season.fromRaw(primary.season),
                    day = primary.day.toInt().coerceIn(1, 28),
                    minuteOfDay = primary.minuteOfDay.toFloat(),
                    weather = WeatherType.fromRaw(primary.weather),
                ),
                vitals = VitalsState(
                    hp = primary.hp.toFloat(),
                    maxHp = primary.maxHp.toFloat(),
                    stamina = primary.stamina.toFloat(),
                    maxStamina = primary.maxStamina.toFloat(),
                    hunger = primary.hunger.toFloat(),
                    thirst = primary.thirst.toFloat(),
                    bodyTempC = primary.bodyTempC.toFloat(),
                    sicknessRemainingMinutes = primary.sicknessMinutes.toFloat(),
                    deepSleepBuff = primary.deepSleepBuff,
                ),
                activeZone = ZoneId.fromRaw(primary.activeZone),
                playerX = primary.playerX.toFloat(),
                playerZ = primary.playerZ.toFloat(),
                backpackTier = backpackTier,
                activeHotbarIndex = primary.activeHotbarIndex.toInt().coerceIn(0, 9),
                slots = parsedSlots,
                farmTiles = parsedTiles,
                worldNodes = parsedNodes,
                lostAndFound = parsedLost,
                shippingBinGoldPending = primary.shippingBinGoldPending.toInt(),
                totalWeightKg = inventoryManager.totalWeightKg(parsedSlots),
                maxWeightKg = inventoryManager.maxWeightForTier(backpackTier),
                isLanternLit = primary.lanternLit,
            )
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveSnapshot(userId: String, snapshot: GameStateSnapshot): Result<Unit> {
        val path = "users/$userId/saves/primary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val exists = primaryRef(uid).get().await().exists()
            saveFullBatch(uid, snapshot, isInitialCreate = !exists)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTransaction(
        userId: String,
        txType: String,
        amountGold: Int,
        summary: String,
    ): Result<Unit> {
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid).collection("transactions").document()
            val payload = mapOf(
                "userId" to uid,
                "txType" to txType,
                "amountGold" to amountGold.toLong(),
                "summary" to summary.take(160).ifBlank { "Transaction" },
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun saveFullBatch(
        uid: String,
        snapshot: GameStateSnapshot,
        isInitialCreate: Boolean,
    ): Result<Unit> {
        val batch = db.batch()
        val pRef = primaryRef(uid)
        val iRef = inventoryChunkRef(uid)
        val fRef = farmChunkRef(uid)

        val primaryMutableFields = mutableMapOf<String, Any>(
            "gold" to snapshot.gold.coerceAtLeast(0).toLong(),
            "year" to snapshot.time.year.coerceAtLeast(1).toLong(),
            "season" to snapshot.time.season.name,
            "day" to snapshot.time.day.coerceIn(1, 28).toLong(),
            "minuteOfDay" to snapshot.time.minuteOfDay.toDouble(),
            "weather" to snapshot.time.weather.name,
            "activeZone" to snapshot.activeZone.name,
            "playerX" to snapshot.playerX.toDouble(),
            "playerZ" to snapshot.playerZ.toDouble(),
            "hp" to snapshot.vitals.hp.toDouble(),
            "maxHp" to snapshot.vitals.maxHp.toDouble(),
            "stamina" to snapshot.vitals.stamina.toDouble(),
            "maxStamina" to snapshot.vitals.maxStamina.toDouble(),
            "hunger" to snapshot.vitals.hunger.toDouble(),
            "thirst" to snapshot.vitals.thirst.toDouble(),
            "bodyTempC" to snapshot.vitals.bodyTempC.toDouble(),
            "sicknessMinutes" to snapshot.vitals.sicknessRemainingMinutes.toDouble(),
            "deepSleepBuff" to snapshot.vitals.deepSleepBuff,
            "backpackTier" to snapshot.backpackTier.toLong(),
            "maxWeightKg" to snapshot.maxWeightKg.toDouble(),
            "activeHotbarIndex" to snapshot.activeHotbarIndex.toLong(),
            "shippingBinGoldPending" to snapshot.shippingBinGoldPending.toLong(),
            "lanternLit" to snapshot.isLanternLit,
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        val slotMaps = snapshot.slots.take(50).map { slot ->
            mapOf(
                "slotIndex" to slot.slotIndex.toLong(),
                "itemId" to (slot.itemId ?: ""),
                "quantity" to slot.quantity.toLong(),
                "fillCharges" to slot.fillCharges.toLong(),
                "maxCharges" to slot.maxCharges.toLong(),
            )
        }
        val lostMaps = snapshot.lostAndFound.take(15).map { entry ->
            mapOf(
                "itemId" to entry.itemId,
                "quantity" to entry.quantity.toLong(),
                "recoveryCostGold" to entry.recoveryCostGold.toLong(),
            )
        }
        val tileMaps = snapshot.farmTiles.values.take(200).map { t ->
            mapOf(
                "gx" to t.gx.toLong(),
                "gz" to t.gz.toLong(),
                "tilled" to t.tilled,
                "watered" to t.watered,
                "seedId" to (t.seedId ?: ""),
                "growthDays" to t.growthDays.toLong(),
                "maxGrowthDays" to t.maxGrowthDays.toLong(),
                "readyToHarvest" to t.readyToHarvest,
            )
        }
        val nodeMaps = snapshot.worldNodes.take(64).map { n ->
            mapOf(
                "id" to n.id,
                "kind" to n.kind.name,
                "x" to n.x.toDouble(),
                "z" to n.z.toDouble(),
                "hp" to n.hp.toLong(),
                "maxHp" to n.maxHp.toLong(),
                "scale" to n.scale.toDouble(),
                "respawnDay" to n.respawnDay.toLong(),
            )
        }

        if (isInitialCreate) {
            primaryMutableFields["userId"] = uid
            primaryMutableFields["createdAt"] = FieldValue.serverTimestamp()
            batch.set(pRef, primaryMutableFields)

            batch.set(
                iRef,
                mapOf(
                    "userId" to uid,
                    "slots" to slotMaps,
                    "lostAndFound" to lostMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                fRef,
                mapOf(
                    "userId" to uid,
                    "tiles" to tileMaps,
                    "nodes" to nodeMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        } else {
            batch.update(pRef, primaryMutableFields)
            batch.update(
                iRef,
                mapOf(
                    "slots" to slotMaps,
                    "lostAndFound" to lostMaps,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                fRef,
                mapOf(
                    "tiles" to tileMaps,
                    "nodes" to nodeMaps,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        batch.commit().await()
        return Result.success(Unit)
    }

    fun createInitialSnapshot(): GameStateSnapshot {
        val slots = ItemDatabase.starterSlots(30)
        return GameStateSnapshot(
            gold = 500,
            time = TimeState(),
            vitals = VitalsState(),
            slots = slots,
            farmTiles = HomesteadWorld.defaultFarmTiles(),
            worldNodes = HomesteadWorld.defaultWorldNodes(),
            totalWeightKg = inventoryManager.totalWeightKg(slots),
            maxWeightKg = 100f,
        )
    }

    private fun parseSlots(raw: List<Map<String, Any>>?, targetSize: Int): List<InventorySlot> {
        if (raw.isNullOrEmpty()) return ItemDatabase.starterSlots(targetSize)
        val out = MutableList(targetSize) { InventorySlot(it) }
        for (m in raw) {
            val idx = (m["slotIndex"] as? Number)?.toInt() ?: continue
            if (idx !in 0 until targetSize) continue
            val itemIdRaw = m["itemId"] as? String
            val itemId = itemIdRaw?.takeIf { it.isNotBlank() }
            out[idx] = InventorySlot(
                slotIndex = idx,
                itemId = itemId,
                quantity = (m["quantity"] as? Number)?.toInt() ?: 0,
                fillCharges = (m["fillCharges"] as? Number)?.toInt() ?: 0,
                maxCharges = (m["maxCharges"] as? Number)?.toInt() ?: 0,
            )
        }
        return out
    }

    private fun parseLostItems(raw: List<Map<String, Any>>?): List<LostItemEntry> {
        if (raw.isNullOrEmpty()) return emptyList()
        return raw.mapNotNull { m ->
            val id = (m["itemId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            LostItemEntry(
                itemId = id,
                quantity = (m["quantity"] as? Number)?.toInt() ?: 1,
                recoveryCostGold = (m["recoveryCostGold"] as? Number)?.toInt() ?: 25,
            )
        }
    }

    private fun parseTiles(raw: List<Map<String, Any>>?): Map<String, FarmTileState> {
        if (raw.isNullOrEmpty()) return HomesteadWorld.defaultFarmTiles()
        val map = linkedMapOf<String, FarmTileState>()
        for (m in raw) {
            val gx = (m["gx"] as? Number)?.toInt() ?: continue
            val gz = (m["gz"] as? Number)?.toInt() ?: continue
            val tile = FarmTileState(
                gx = gx,
                gz = gz,
                tilled = m["tilled"] as? Boolean ?: false,
                watered = m["watered"] as? Boolean ?: false,
                seedId = (m["seedId"] as? String)?.takeIf { it.isNotBlank() },
                growthDays = (m["growthDays"] as? Number)?.toInt() ?: 0,
                maxGrowthDays = (m["maxGrowthDays"] as? Number)?.toInt() ?: 4,
                readyToHarvest = m["readyToHarvest"] as? Boolean ?: false,
            )
            map[tile.key] = tile
        }
        return map
    }

    private fun parseNodes(raw: List<Map<String, Any>>?): List<WorldNode> {
        if (raw.isNullOrEmpty()) return HomesteadWorld.defaultWorldNodes()
        return raw.mapNotNull { m ->
            val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val kindRaw = m["kind"] as? String
            val kind = NodeKind.entries.firstOrNull { it.name == kindRaw } ?: NodeKind.STONE_BOULDER
            WorldNode(
                id = id,
                kind = kind,
                x = (m["x"] as? Number)?.toFloat() ?: 0f,
                z = (m["z"] as? Number)?.toFloat() ?: 0f,
                hp = (m["hp"] as? Number)?.toInt() ?: 1,
                maxHp = (m["maxHp"] as? Number)?.toInt() ?: 1,
                scale = (m["scale"] as? Number)?.toFloat() ?: 1f,
                respawnDay = (m["respawnDay"] as? Number)?.toInt() ?: 0,
            )
        }
    }
}
