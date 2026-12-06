package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.CropQuality
import com.example.domain.FarmTileState
import com.example.domain.FertilizerType
import com.example.domain.FruitTreeState
import com.example.domain.GameStateSnapshot
import com.example.domain.InventorySlot
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.NodeKind
import com.example.domain.Season
import com.example.domain.TimeState
import com.example.domain.ToolType
import com.example.domain.VitalsState
import com.example.domain.WeatherType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.simulation.CavernManager
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.SocialManager
import com.example.simulation.TimeManager
import com.example.simulation.ZoneWorldBuilder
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
    private val cavernManager = CavernManager(inventoryManager)
    private val socialManager = SocialManager(inventoryManager)

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun primaryRef(uid: String) =
        db.collection("users").document(uid).collection("saves").document("primary")

    private fun inventoryChunkRef(uid: String) = primaryRef(uid).collection("chunks").document("inventory")
    private fun farmChunkRef(uid: String) = primaryRef(uid).collection("chunks").document("farm")
    private fun worldProgressChunkRef(uid: String) = primaryRef(uid).collection("chunks").document("world_progress")
    private fun livestockChunkRef(uid: String) = primaryRef(uid).collection("chunks").document("livestock")
    private fun socialChunkRef(uid: String) = primaryRef(uid).collection("chunks").document("social")

    suspend fun loadOrInitialize(userId: String): Result<GameStateSnapshot> {
        val path = "users/$userId/saves/primary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val primarySnap = primaryRef(uid).get().await()
            if (!primarySnap.exists()) {
                val fresh = socialManager.ensureInitialized(createInitialSnapshot())
                saveFullBatch(uid, fresh, primaryCreate = true, wpCreate = true, lsCreate = true, socCreate = true).getOrThrow()
                return Result.success(fresh)
            }

            val primary = primarySnap.toObject(PrimarySaveDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: PrimarySaveDoc(userId = uid)
            val invDoc = inventoryChunkRef(uid).get().await().toObject(InventoryChunkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val farmDoc = farmChunkRef(uid).get().await().toObject(FarmChunkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val wpDoc = worldProgressChunkRef(uid).get().await().toObject(WorldProgressChunkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val lsDoc = livestockChunkRef(uid).get().await().toObject(LivestockChunkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val socDoc = socialChunkRef(uid).get().await().toObject(SocialChunkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val backpackTier = primary.backpackTier.toInt().coerceIn(0, 2)
            val toolTiers = WorldProgressSerializer.parseToolTiers(wpDoc?.toolTiers)
            var parsedSlots = parseSlots(invDoc?.slots, inventoryManager.maxSlotsForTier(backpackTier))
            if (parsedSlots.none { it.itemId == "scythe_primitive" }) {
                parsedSlots = inventoryManager.addItem(parsedSlots, "scythe_primitive", 1).first
            }
            if (parsedSlots.none { it.itemId == "sword_rusty" || it.itemId == "sword_iron" || it.itemId == "rapier_silver" || it.itemId == "sword_sun" }) {
                parsedSlots = inventoryManager.addItem(parsedSlots, "sword_rusty", 1).first
            }
            val canCap = toolTiers[ToolType.WATERING_CAN]?.waterCapacity ?: 20
            parsedSlots = parsedSlots.map { s ->
                if (s.itemId == "watering_can_primitive") s.copy(maxCharges = canCap, fillCharges = s.fillCharges.coerceAtMost(canCap))
                else s
            }

            val timeState = TimeState(
                year = primary.year.toInt().coerceAtLeast(1),
                season = Season.fromRaw(primary.season),
                day = primary.day.toInt().coerceIn(1, 28),
                minuteOfDay = primary.minuteOfDay.toFloat(),
                weather = WeatherType.fromRaw(primary.weather),
            )

            val activeZone = ZoneId.fromRaw(primary.activeZone)
            val floor = primary.cavernFloor.toInt().coerceIn(0, 60)
            val cavernLayout = if (activeZone == ZoneId.CAVERN && floor > 0) {
                cavernManager.generateFloor(floor, timeState.totalAbsoluteDay)
            } else null

            val homeNodes = parseNodes(farmDoc?.nodes).let { loaded ->
                val required = listOf(NodeKind.PORTAL_GATE, NodeKind.MAILBOX, NodeKind.GREENHOUSE)
                val existingKinds = loaded.map { it.kind }.toSet()
                val missing = HomesteadWorld.defaultWorldNodes().filter { it.kind in required && it.kind !in existingKinds }
                loaded + missing
            }

            val baseSnapshot = GameStateSnapshot(
                gold = primary.gold.toInt(),
                festivalTokens = socDoc?.festivalTokens?.toInt()?.coerceAtLeast(0) ?: 0,
                time = timeState,
                vitals = VitalsState(
                    hp = primary.hp.toFloat(), maxHp = primary.maxHp.toFloat(),
                    stamina = primary.stamina.toFloat(), maxStamina = primary.maxStamina.toFloat(),
                    hunger = primary.hunger.toFloat(), thirst = primary.thirst.toFloat(),
                    bodyTempC = primary.bodyTempC.toFloat(),
                    sicknessRemainingMinutes = primary.sicknessMinutes.toFloat(),
                    deepSleepBuff = primary.deepSleepBuff, miningSpeedBuff = primary.miningSpeedBuff,
                ),
                activeZone = activeZone,
                cavernFloor = floor,
                unlockedElevatorFloor = wpDoc?.unlockedElevatorFloor?.toInt()?.coerceIn(0, 60) ?: 0,
                playerX = primary.playerX.toFloat(),
                playerZ = primary.playerZ.toFloat(),
                backpackTier = backpackTier,
                armorTier = wpDoc?.armorTier?.toInt()?.coerceIn(0, 3) ?: 0,
                houseTier = socDoc?.houseTier?.toInt()?.coerceIn(0, 3) ?: 0,
                greenhouseRestored = socDoc?.greenhouseRestored ?: false,
                ownedTailorGearIds = socDoc?.ownedTailorGearIds?.toSet().orEmpty(),
                museumArtifacts = socDoc?.museumArtifacts?.toSet().orEmpty(),
                festivalStrawberryUnlocked = socDoc?.festivalStrawberryUnlocked ?: false,
                npcSocials = SocialChunkSerializer.parseNpcSocials(socDoc?.npcSocials),
                mailbox = SocialChunkSerializer.parseMailbox(socDoc?.mailbox),
                festivalState = SocialChunkSerializer.parseFestivalState(socDoc?.festivalState),
                lastShippingSummary = SocialChunkSerializer.parseShippingSummary(socDoc?.lastShippingSummary),
                activeHotbarIndex = primary.activeHotbarIndex.toInt().coerceIn(0, 9),
                slots = parsedSlots,
                chests = SocialChunkSerializer.parseChests(invDoc?.chests),
                shippingBinItems = SocialChunkSerializer.parseShippingLines(invDoc?.shippingBinItems),
                farmTiles = parseTiles(farmDoc?.tiles),
                fruitTrees = parseFruitTrees(farmDoc?.fruitTrees),
                worldNodes = homeNodes,
                explorationNodes = WorldProgressSerializer.parseExplorationNodes(wpDoc?.zoneNodes),
                cavernNodes = cavernLayout?.nodes.orEmpty(),
                activeMonsters = cavernLayout?.monsters.orEmpty(),
                activeSmelters = WorldProgressSerializer.parseSmelters(wpDoc?.smelters),
                pendingToolUpgrade = WorldProgressSerializer.parsePendingUpgrade(wpDoc?.pendingUpgrade),
                lostAndFound = parseLostItems(invDoc?.lostAndFound),
                shippingBinGoldPending = primary.shippingBinGoldPending.toInt(),
                riverIceBroken = primary.riverIceBroken,
                snowCoverAmount = if (timeState.season == Season.WINTER && primary.snowCoverAmount <= 0.0) {
                    TimeManager.snowAmountFor(timeState)
                } else primary.snowCoverAmount.toFloat().coerceIn(0f, 1f),
                toolTiers = toolTiers,
                totalWeightKg = inventoryManager.totalWeightKg(parsedSlots),
                maxWeightKg = inventoryManager.maxWeightForTier(backpackTier),
                isLanternLit = primary.lanternLit,
                coopTier = lsDoc?.coopTier?.toInt()?.coerceIn(0, 3) ?: 0,
                barnTier = lsDoc?.barnTier?.toInt()?.coerceIn(0, 3) ?: 0,
                siloBuilt = lsDoc?.siloBuilt ?: false,
                siloHay = lsDoc?.siloHay?.toInt()?.coerceIn(0, 240) ?: 0,
                animals = LivestockChunkSerializer.parseAnimals(lsDoc?.animals),
                machineJobs = LivestockChunkSerializer.parseMachines(lsDoc?.machines),
            )
            Result.success(socialManager.ensureInitialized(baseSnapshot))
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
            val primaryExists = primaryRef(uid).get().await().exists()
            val wpExists = worldProgressChunkRef(uid).get().await().exists()
            val lsExists = livestockChunkRef(uid).get().await().exists()
            val socExists = socialChunkRef(uid).get().await().exists()
            saveFullBatch(uid, snapshot, primaryCreate = !primaryExists, wpCreate = !wpExists, lsCreate = !lsExists, socCreate = !socExists)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTransaction(userId: String, txType: String, amountGold: Int, summary: String): Result<Unit> {
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid).collection("transactions").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "txType" to txType,
                    "amountGold" to amountGold.toLong(),
                    "summary" to summary.take(160).ifBlank { "Transaction" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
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
        primaryCreate: Boolean,
        wpCreate: Boolean,
        lsCreate: Boolean,
        socCreate: Boolean,
    ): Result<Unit> {
        val batch = db.batch()
        val pRef = primaryRef(uid)
        val iRef = inventoryChunkRef(uid)
        val fRef = farmChunkRef(uid)
        val wpRef = worldProgressChunkRef(uid)
        val lsRef = livestockChunkRef(uid)
        val socRef = socialChunkRef(uid)

        val primaryFields = mutableMapOf<String, Any>(
            "gold" to snapshot.gold.coerceAtLeast(0).toLong(),
            "year" to snapshot.time.year.coerceAtLeast(1).toLong(),
            "season" to snapshot.time.season.name,
            "day" to snapshot.time.day.coerceIn(1, 28).toLong(),
            "minuteOfDay" to snapshot.time.minuteOfDay.toDouble(),
            "weather" to snapshot.time.weather.name,
            "activeZone" to snapshot.activeZone.name,
            "cavernFloor" to snapshot.cavernFloor.coerceIn(0, 60).toLong(),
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
            "miningSpeedBuff" to snapshot.vitals.miningSpeedBuff,
            "backpackTier" to snapshot.backpackTier.toLong(),
            "maxWeightKg" to snapshot.maxWeightKg.toDouble(),
            "activeHotbarIndex" to snapshot.activeHotbarIndex.toLong(),
            "shippingBinGoldPending" to snapshot.shippingBinGoldPending.toLong(),
            "lanternLit" to snapshot.isLanternLit,
            "riverIceBroken" to snapshot.riverIceBroken,
            "snowCoverAmount" to snapshot.snowCoverAmount.toDouble(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        val slotMaps = snapshot.slots.take(50).map { s ->
            mapOf("slotIndex" to s.slotIndex.toLong(), "itemId" to (s.itemId ?: ""), "quantity" to s.quantity.toLong(), "fillCharges" to s.fillCharges.toLong(), "maxCharges" to s.maxCharges.toLong(), "quality" to s.quality.name)
        }
        val lostMaps = snapshot.lostAndFound.take(15).map { e ->
            mapOf("itemId" to e.itemId, "quantity" to e.quantity.toLong(), "recoveryCostGold" to e.recoveryCostGold.toLong())
        }
        val chestMaps = SocialChunkSerializer.serializeChests(snapshot.chests)
        val shipLineMaps = SocialChunkSerializer.serializeShippingLines(snapshot.shippingBinItems)

        val tileMaps = snapshot.farmTiles.values.take(200).map { t ->
            mapOf("gx" to t.gx.toLong(), "gz" to t.gz.toLong(), "tilled" to t.tilled, "watered" to t.watered, "frozen" to t.frozen, "seedId" to (t.seedId ?: ""), "fertilizer" to t.fertilizer.name, "growthDays" to t.growthDays.toLong(), "maxGrowthDays" to t.maxGrowthDays.toLong(), "readyToHarvest" to t.readyToHarvest, "isGiant" to t.isGiant)
        }
        val nodeMaps = snapshot.worldNodes.take(64).map { WorldProgressSerializer.serializeNode(it) }
        val treeMaps = snapshot.fruitTrees.take(24).map { ft ->
            mapOf("id" to ft.id, "saplingId" to ft.saplingId, "gx" to ft.gx.toLong(), "gz" to ft.gz.toLong(), "ageDays" to ft.ageDays.toLong(), "fruitReady" to ft.fruitReady)
        }

        val wpFields = mutableMapOf<String, Any>(
            "unlockedElevatorFloor" to snapshot.unlockedElevatorFloor.coerceIn(0, 60).toLong(),
            "armorTier" to snapshot.armorTier.coerceIn(0, 3).toLong(),
            "toolTiers" to WorldProgressSerializer.serializeToolTiers(snapshot.toolTiers),
            "pendingUpgrade" to WorldProgressSerializer.serializePendingUpgrade(snapshot.pendingToolUpgrade),
            "smelters" to WorldProgressSerializer.serializeSmelters(snapshot.activeSmelters),
            "zoneNodes" to WorldProgressSerializer.serializeExplorationNodes(snapshot.explorationNodes),
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        if (primaryCreate) {
            primaryFields["userId"] = uid
            primaryFields["createdAt"] = FieldValue.serverTimestamp()
            batch.set(pRef, primaryFields)
            batch.set(iRef, mapOf("userId" to uid, "slots" to slotMaps, "lostAndFound" to lostMaps, "chests" to chestMaps, "shippingBinItems" to shipLineMaps, "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()))
            batch.set(fRef, mapOf("userId" to uid, "tiles" to tileMaps, "nodes" to nodeMaps, "fruitTrees" to treeMaps, "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()))
        } else {
            batch.update(pRef, primaryFields)
            batch.update(iRef, mapOf("slots" to slotMaps, "lostAndFound" to lostMaps, "chests" to chestMaps, "shippingBinItems" to shipLineMaps, "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(fRef, mapOf("tiles" to tileMaps, "nodes" to nodeMaps, "fruitTrees" to treeMaps, "updatedAt" to FieldValue.serverTimestamp()))
        }

        val lsFields = mutableMapOf<String, Any>(
            "coopTier" to snapshot.coopTier.coerceIn(0, 3).toLong(),
            "barnTier" to snapshot.barnTier.coerceIn(0, 3).toLong(),
            "siloBuilt" to snapshot.siloBuilt,
            "siloHay" to snapshot.siloHay.coerceIn(0, 240).toLong(),
            "animals" to LivestockChunkSerializer.serializeAnimals(snapshot.animals),
            "machines" to LivestockChunkSerializer.serializeMachines(snapshot.machineJobs),
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        if (wpCreate) {
            wpFields["userId"] = uid; wpFields["createdAt"] = FieldValue.serverTimestamp(); batch.set(wpRef, wpFields)
        } else {
            batch.update(wpRef, wpFields)
        }

        if (lsCreate) {
            lsFields["userId"] = uid; lsFields["createdAt"] = FieldValue.serverTimestamp(); batch.set(lsRef, lsFields)
        } else {
            batch.update(lsRef, lsFields)
        }

        val socFields = mutableMapOf<String, Any>(
            "houseTier" to snapshot.houseTier.coerceIn(0, 3).toLong(),
            "greenhouseRestored" to snapshot.greenhouseRestored,
            "festivalTokens" to snapshot.festivalTokens.coerceIn(0, 100000).toLong(),
            "festivalStrawberryUnlocked" to snapshot.festivalStrawberryUnlocked,
            "ownedTailorGearIds" to snapshot.ownedTailorGearIds.take(8),
            "museumArtifacts" to snapshot.museumArtifacts.take(16),
            "npcSocials" to SocialChunkSerializer.serializeNpcSocials(snapshot.npcSocials),
            "mailbox" to SocialChunkSerializer.serializeMailbox(snapshot.mailbox),
            "festivalState" to SocialChunkSerializer.serializeFestivalState(snapshot.festivalState),
            "lastShippingSummary" to SocialChunkSerializer.serializeShippingSummary(snapshot.lastShippingSummary),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (socCreate) {
            socFields["userId"] = uid; socFields["createdAt"] = FieldValue.serverTimestamp(); batch.set(socRef, socFields)
        } else {
            batch.update(socRef, socFields)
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
            explorationNodes = ZoneWorldBuilder.defaultExplorationNodes(),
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
            out[idx] = InventorySlot(
                slotIndex = idx,
                itemId = (m["itemId"] as? String)?.takeIf { it.isNotBlank() },
                quantity = (m["quantity"] as? Number)?.toInt() ?: 0,
                fillCharges = (m["fillCharges"] as? Number)?.toInt() ?: 0,
                maxCharges = (m["maxCharges"] as? Number)?.toInt() ?: 0,
                quality = CropQuality.fromRaw(m["quality"] as? String),
            )
        }
        return out
    }

    private fun parseLostItems(raw: List<Map<String, Any>>?): List<LostItemEntry> =
        raw?.mapNotNull { m ->
            val id = (m["itemId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            LostItemEntry(id, (m["quantity"] as? Number)?.toInt() ?: 1, (m["recoveryCostGold"] as? Number)?.toInt() ?: 25)
        }.orEmpty()

    private fun parseTiles(raw: List<Map<String, Any>>?): Map<String, FarmTileState> {
        if (raw.isNullOrEmpty()) return HomesteadWorld.defaultFarmTiles()
        val map = linkedMapOf<String, FarmTileState>()
        for (m in raw) {
            val gx = (m["gx"] as? Number)?.toInt() ?: continue
            val gz = (m["gz"] as? Number)?.toInt() ?: continue
            val tile = FarmTileState(
                gx = gx, gz = gz,
                tilled = m["tilled"] as? Boolean ?: false, watered = m["watered"] as? Boolean ?: false, frozen = m["frozen"] as? Boolean ?: false,
                seedId = (m["seedId"] as? String)?.takeIf { it.isNotBlank() },
                fertilizer = FertilizerType.fromRaw(m["fertilizer"] as? String),
                growthDays = (m["growthDays"] as? Number)?.toInt() ?: 0, maxGrowthDays = (m["maxGrowthDays"] as? Number)?.toInt() ?: 4,
                readyToHarvest = m["readyToHarvest"] as? Boolean ?: false, isGiant = m["isGiant"] as? Boolean ?: false,
            )
            map[tile.key] = tile
        }
        return map
    }

    private fun parseNodes(raw: List<Map<String, Any>>?): List<WorldNode> =
        if (raw.isNullOrEmpty()) HomesteadWorld.defaultWorldNodes()
        else raw.mapNotNull { WorldProgressSerializer.parseNode(it) }

    private fun parseFruitTrees(raw: List<Map<String, Any>>?): List<FruitTreeState> =
        raw?.mapNotNull { m ->
            val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val saplingId = (m["saplingId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            FruitTreeState(id, saplingId, (m["gx"] as? Number)?.toInt() ?: 0, (m["gz"] as? Number)?.toInt() ?: 0, (m["ageDays"] as? Number)?.toInt() ?: 0, m["fruitReady"] as? Boolean ?: false)
        }.orEmpty()
}
