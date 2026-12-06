package com.example.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AdaptiveAudioEngine
import com.example.data.GameSaveRepository
import com.example.domain.AudioCue
import com.example.domain.CraftingRecipe
import com.example.domain.FloatingIndicator
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.GameUiState
import com.example.domain.GraphicsQuality
import com.example.domain.HudModal
import com.example.domain.ItemCategory
import com.example.domain.ItemDatabase
import com.example.domain.LostItemEntry
import com.example.domain.NodeKind
import com.example.domain.TargetFpsMode
import com.example.engine.ImpactEvent
import com.example.simulation.ActionOutcome
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GameViewModel(
    private val repository: GameSaveRepository,
    private val currentUserId: String,
    private val audioEngine: AdaptiveAudioEngine,
    private val prefs: SharedPreferences,
) : ViewModel() {

    private val timeManager = TimeManager()
    private val vitalsManager = VitalsManager()
    private val inventoryManager = InventoryManager()
    private val processor = HomesteadActionProcessor(inventoryManager, vitalsManager, timeManager)

    private val _uiState = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _indicators = MutableStateFlow<List<FloatingIndicator>>(emptyList())
    val indicators: StateFlow<List<FloatingIndicator>> = _indicators.asStateFlow()

    @Volatile private var joyX = 0f
    @Volatile private var joyY = 0f
    @Volatile private var cameraYawDeg = 25f
    @Volatile private var isSprintHeld = false
    private var footstepAccum = 0f
    private var nextIndicatorId = 1L
    private var bannerClearTimer = 0f
    private var autoSaveTimer = 0f

    var onTriggerSwing: (() -> Unit)? = null
    var onImpactEvent: ((ImpactEvent) -> Unit)? = null
    var onFpsSettingChanged: ((TargetFpsMode) -> Unit)? = null

    private val stateLock = Any()

    init {
        audioEngine.updateSettings(_settings.value)
        loadFromCloud()
    }

    fun loadFromCloud() {
        _uiState.value = GameUiState.Loading
        viewModelScope.launch {
            val result = repository.loadOrInitialize(currentUserId)
            result.fold(
                onSuccess = { loaded ->
                    synchronized(stateLock) {
                        _uiState.value = GameUiState.Active(processor.recalculateDerived(loaded))
                    }
                },
                onFailure = { err ->
                    _uiState.value = GameUiState.Error(err.message ?: "Failed to load TerraVale cloud save")
                }
            )
        }
    }

    fun setJoystickInput(x: Float, y: Float) {
        joyX = x.coerceIn(-1f, 1f)
        joyY = y.coerceIn(-1f, 1f)
    }

    fun updateCameraYaw(yawDeg: Float) {
        cameraYawDeg = yawDeg
    }

    fun updateMeasuredFps(fps: Int) {
        updateActive { it.copy(currentFps = fps) }
    }

    fun selectHotbarSlot(index: Int) {
        updateActive { snap ->
            audioEngine.playCue(AudioCue.UI_TAP)
            processor.recalculateDerived(snap.copy(activeHotbarIndex = index.coerceIn(0, 9)))
        }
    }

    fun openModal(modal: HudModal) {
        updateActive { snap ->
            audioEngine.playCue(AudioCue.UI_TAP)
            snap.copy(activeModal = modal)
        }
    }

    fun toggleSprint() {
        updateActive { snap ->
            val next = !snap.isSprinting
            isSprintHeld = next
            snap.copy(isSprinting = next)
        }
    }

    fun onSimulationTick(dtSec: Float) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            var snap = active.snapshot

            if (_indicators.value.isNotEmpty()) {
                _indicators.value = _indicators.value
                    .map { it.copy(ageSec = it.ageSec + dtSec, worldY = it.worldY + dtSec * 0.85f) }
                    .filter { it.ageSec < 1.35f }
            }

            if (snap.statusBanner != null) {
                bannerClearTimer -= dtSec
                if (bannerClearTimer <= 0f) snap = snap.copy(statusBanner = null)
            }

            if (snap.isClockPaused) {
                _uiState.value = GameUiState.Active(snap)
                return
            }

            val mag = sqrt(joyX * joyX + joyY * joyY)
            var nextX = snap.playerX
            var nextZ = snap.playerZ
            var nextYaw = snap.playerYawDeg
            val moving = mag > 0.08f
            val actuallySprinting = moving && (isSprintHeld || snap.isSprinting) && snap.vitals.stamina > 1f

            if (moving) {
                val speed = 4.2f * snap.speedMultiplier
                val camRad = Math.toRadians(cameraYawDeg.toDouble())
                val worldMoveX = sin(camRad).toFloat() * (-joyY) + cos(camRad).toFloat() * joyX
                val worldMoveZ = cos(camRad).toFloat() * (-joyY) + (-sin(camRad).toFloat()) * joyX
                val mLen = sqrt(worldMoveX * worldMoveX + worldMoveZ * worldMoveZ).coerceAtLeast(0.001f)
                val dirX = worldMoveX / mLen
                val dirZ = worldMoveZ / mLen

                val resolved = HomesteadWorld.resolveCollision(
                    snap.playerX + dirX * speed * dtSec,
                    snap.playerZ + dirZ * speed * dtSec,
                    snap.worldNodes,
                )
                nextX = resolved.first
                nextZ = resolved.second
                nextYaw = Math.toDegrees(atan2(dirX.toDouble(), dirZ.toDouble())).toFloat()

                footstepAccum += dtSec * (if (actuallySprinting) 1.45f else 1.0f)
                if (footstepAccum >= 0.40f) {
                    footstepAccum = 0f
                    audioEngine.playCue(AudioCue.FOOTSTEP_GRASS)
                }
            }

            val (nextTime, shouldPassOut) = timeManager.advance(snap.time, dtSec, isPaused = false)
            val nearCampfire = snap.worldNodes.any {
                it.isActive && it.kind == NodeKind.CAMPFIRE && HomesteadWorld.distance(nextX, nextZ, it.x, it.z) <= 5.5f
            }
            var workingSlots = snap.slots
            val vitalResult = vitalsManager.tick(
                current = snap.vitals,
                time = nextTime,
                realDeltaSec = dtSec,
                isSprinting = actuallySprinting,
                isEncumbered = snap.isEncumbered,
                nearCampfire = nearCampfire,
                lanternLit = snap.isLanternLit,
                tryConsumeAutoSip = {
                    val canteenIdx = workingSlots.indexOfFirst { it.itemId == "water_canteen" && it.fillCharges > 0 }
                    if (canteenIdx >= 0) {
                        val cSlot = workingSlots[canteenIdx]
                        workingSlots = workingSlots.toMutableList().apply {
                            this[canteenIdx] = cSlot.copy(fillCharges = cSlot.fillCharges - 1)
                        }
                        true
                    } else false
                },
            )
            vitalResult.triggeredCues.forEach { audioEngine.playCue(it) }
            val tension = when {
                vitalResult.vitals.hp < 25f || vitalResult.vitals.hunger < 25f -> 0.85f
                vitalResult.vitals.thirst < 20f -> 0.55f
                else -> 0f
            }
            val riverDist = abs(nextX - HomesteadWorld.RIVER_CENTER_X)
            audioEngine.updateEnvironment(tension, (1f - riverDist / 16f).coerceIn(0f, 1f))

            snap = snap.copy(
                time = nextTime,
                vitals = vitalResult.vitals,
                playerX = nextX,
                playerZ = nextZ,
                playerYawDeg = nextYaw,
                isMoving = moving,
                isSprinting = actuallySprinting,
                slots = workingSlots,
                totalWeightKg = inventoryManager.totalWeightKg(workingSlots),
                statusBanner = vitalResult.statusMessage ?: snap.statusBanner,
            )
            if (vitalResult.statusMessage != null) bannerClearTimer = 3.2f

            if (vitalResult.collapseFromHp) {
                val (rescued, penalty) = processor.applyClinicRescue(snap)
                snap = rescued
                viewModelScope.launch { repository.recordTransaction(currentUserId, "CLINIC_FEE", -penalty, "Emergency Clinic Rescue") }
                syncCloudAsync(snap)
            } else if (shouldPassOut || vitalResult.collapseFromStamina) {
                snap = processor.applyForcedPassOut(snap, vitalResult.collapseFromStamina)
                syncCloudAsync(snap)
            }

            snap = processor.recalculateDerived(snap)
            _uiState.value = GameUiState.Active(snap)

            autoSaveTimer += dtSec
            if (autoSaveTimer >= 45f) {
                autoSaveTimer = 0f
                syncCloudAsync(snap)
            }
        }
    }

    fun performPrimaryAction() {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val outcome = processor.executePrimaryAction(active.snapshot) ?: return
            applyOutcome(outcome)
        }
    }

    fun confirmSleep() {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (nextSnap, payout) = processor.applySleep(active.snapshot)
            bannerClearTimer = 4.0f
            audioEngine.playCue(AudioCue.SLEEP_CHIME, withHaptic = true)
            _uiState.value = GameUiState.Active(nextSnap)
            syncCloudAsync(nextSnap)
            if (payout > 0) {
                viewModelScope.launch { repository.recordTransaction(currentUserId, "SELL", payout, "Shipping Bin payout") }
            }
        }
    }

    fun useInventorySlot(slotIndex: Int) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val outcome = processor.consumeSlot(active.snapshot, slotIndex, bannerOnSuccess = true) ?: return
            applyOutcome(outcome)
        }
    }

    fun swapSlots(fromIdx: Int, toIdx: Int) {
        updateActive { snap ->
            audioEngine.playCue(AudioCue.UI_TAP)
            processor.recalculateDerived(snap.copy(slots = inventoryManager.swapSlots(snap.slots, fromIdx, toIdx)))
        }
    }

    fun dropSlot(slotIndex: Int) {
        updateActive { snap ->
            val updated = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
            audioEngine.playCue(AudioCue.UI_TAP)
            processor.recalculateDerived(snap.copy(slots = updated))
        }
    }

    fun craftRecipe(recipe: CraftingRecipe) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val outcome = processor.applyCraft(active.snapshot, recipe) ?: return
            applyOutcome(outcome)
        }
    }

    fun buyMarketItem(itemId: String) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            var snap = active.snapshot
            val def = ItemDatabase.get(itemId) ?: return
            if (snap.gold < def.basePrice) return
            val (nextSlots, added) = inventoryManager.addItem(snap.slots, itemId, 1)
            if (!added) {
                snap = snap.copy(statusBanner = "Backpack full! Upgrade pack or clear a slot.")
                bannerClearTimer = 2.5f
                _uiState.value = GameUiState.Active(snap)
                return
            }
            snap = processor.recalculateDerived(
                snap.copy(gold = snap.gold - def.basePrice, slots = nextSlots, statusBanner = "Bought ${def.name} (-${def.basePrice} G)")
            )
            bannerClearTimer = 2.5f
            audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
            _uiState.value = GameUiState.Active(snap)
            viewModelScope.launch { repository.recordTransaction(currentUserId, "BUY", -def.basePrice, "Bought ${def.name}") }
        }
    }

    fun sellSlotItem(slotIndex: Int) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            var snap = active.snapshot
            val slot = snap.slots.getOrNull(slotIndex) ?: return
            val def = slot.itemId?.let { ItemDatabase.get(it) } ?: return
            if (def.basePrice <= 0 || def.category == ItemCategory.TOOL) return
            val updatedSlots = inventoryManager.removeAtSlot(snap.slots, slotIndex, 1)
            snap = processor.recalculateDerived(
                snap.copy(gold = snap.gold + def.basePrice, slots = updatedSlots, statusBanner = "Sold ${def.name} (+${def.basePrice} G)")
            )
            bannerClearTimer = 2.5f
            audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
            _uiState.value = GameUiState.Active(snap)
            viewModelScope.launch { repository.recordTransaction(currentUserId, "SELL", def.basePrice, "Sold ${def.name}") }
        }
    }

    fun upgradeBackpack() {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            var snap = active.snapshot
            val cost = inventoryManager.upgradeCostForNextTier(snap.backpackTier) ?: return
            if (snap.gold < cost) return
            val nextTier = snap.backpackTier + 1
            val nextSlots = inventoryManager.resizeSlots(snap.slots, inventoryManager.maxSlotsForTier(nextTier))
            val nextMaxWeight = inventoryManager.maxWeightForTier(nextTier)
            snap = processor.recalculateDerived(
                snap.copy(
                    gold = snap.gold - cost,
                    backpackTier = nextTier,
                    slots = nextSlots,
                    maxWeightKg = nextMaxWeight,
                    statusBanner = "Upgraded Pack to ${nextSlots.size} slots / ${nextMaxWeight.toInt()} kg!",
                )
            )
            bannerClearTimer = 3.2f
            audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
            _uiState.value = GameUiState.Active(snap)
            syncCloudAsync(snap)
            viewModelScope.launch { repository.recordTransaction(currentUserId, "UPGRADE", -cost, "Backpack Tier $nextTier") }
        }
    }

    fun recoverLostItem(entry: LostItemEntry) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            var snap = active.snapshot
            if (snap.gold < entry.recoveryCostGold) return
            val (nextSlots, added) = inventoryManager.addItem(snap.slots, entry.itemId, entry.quantity)
            if (!added) return
            snap = processor.recalculateDerived(
                snap.copy(gold = snap.gold - entry.recoveryCostGold, slots = nextSlots, lostAndFound = snap.lostAndFound - entry)
            )
            audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
            _uiState.value = GameUiState.Active(snap)
            viewModelScope.launch { repository.recordTransaction(currentUserId, "RESCUE_FEE", -entry.recoveryCostGold, "Recovered ${entry.itemId}") }
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        audioEngine.updateSettings(updated)
        onFpsSettingChanged?.invoke(updated.targetFpsMode)
        prefs.edit()
            .putString("graphics", updated.graphicsQuality.name)
            .putString("fps", updated.targetFpsMode.name)
            .putFloat("masterVol", updated.masterVolume)
            .putFloat("sfxVol", updated.sfxVolume)
            .putFloat("musicVol", updated.musicVolume)
            .putBoolean("haptics", updated.hapticsEnabled)
            .apply()
    }

    fun syncCloudNow() {
        val snap = synchronized(stateLock) { (_uiState.value as? GameUiState.Active)?.snapshot } ?: return
        syncCloudAsync(snap)
    }

    fun syncAndSignOut(onReadyToSignOut: () -> Unit) {
        val snap = synchronized(stateLock) { (_uiState.value as? GameUiState.Active)?.snapshot }
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (snap != null) {
                    repository.saveSnapshot(currentUserId, snap)
                }
            }
            onReadyToSignOut()
        }
    }

    private fun applyOutcome(outcome: ActionOutcome) {
        if (outcome.openModal != null) {
            openModal(outcome.openModal)
            return
        }
        if (outcome.triggerSwing) onTriggerSwing?.invoke()
        outcome.cues.forEach { (cue, haptic) -> audioEngine.playCue(cue, withHaptic = haptic) }
        outcome.spatialCue?.let { (cue, wx, wz) ->
            val s = outcome.snapshot
            audioEngine.playCue(cue, wx, wz, s.playerX, s.playerZ, s.playerYawDeg, spatial = true, withHaptic = true)
        }
        outcome.impact?.let { onImpactEvent?.invoke(it) }
        outcome.popups.forEach { p -> emitPopup(p.x, p.y, p.z, p.text, p.colorArgb) }
        if (outcome.bannerDurationSec > 0f) bannerClearTimer = outcome.bannerDurationSec

        var finalSnap = outcome.snapshot
        if (outcome.staminaCollapse) {
            finalSnap = processor.applyForcedPassOut(finalSnap, fromStamina = true)
            syncCloudAsync(finalSnap)
        } else if (outcome.triggerCloudSync) {
            syncCloudAsync(finalSnap)
        }
        _uiState.value = GameUiState.Active(finalSnap)
    }

    private fun syncCloudAsync(snapshot: GameStateSnapshot) {
        updateActive { it.copy(isSyncingCloud = true) }
        viewModelScope.launch {
            val res = repository.saveSnapshot(currentUserId, snapshot)
            updateActive {
                it.copy(
                    isSyncingCloud = false,
                    lastCloudSyncLabel = if (res.isSuccess) "Cloud Synced" else "Cached Offline",
                )
            }
        }
    }

    private fun updateActive(transform: (GameStateSnapshot) -> GameStateSnapshot) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            _uiState.value = GameUiState.Active(transform(active.snapshot))
        }
    }

    private fun emitPopup(x: Float, y: Float, z: Float, text: String, colorArgb: Long) {
        _indicators.value = (_indicators.value + FloatingIndicator(nextIndicatorId++, x, y, z, text, colorArgb)).takeLast(12)
    }

    private fun loadSettings(): GameSettings = GameSettings(
        graphicsQuality = GraphicsQuality.fromRaw(prefs.getString("graphics", null)),
        targetFpsMode = TargetFpsMode.fromRaw(prefs.getString("fps", null)),
        masterVolume = prefs.getFloat("masterVol", 0.85f),
        sfxVolume = prefs.getFloat("sfxVol", 0.90f),
        musicVolume = prefs.getFloat("musicVol", 0.55f),
        hapticsEnabled = prefs.getBoolean("haptics", true),
    )

    companion object {
        fun prefsFor(context: Context): SharedPreferences =
            context.applicationContext.getSharedPreferences("terravale_settings", Context.MODE_PRIVATE)
    }
}
