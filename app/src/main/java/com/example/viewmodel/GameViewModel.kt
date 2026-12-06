package com.example.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AdaptiveAudioEngine
import com.example.data.GameSaveRepository
import com.example.domain.AnimalSpecies
import com.example.domain.AudioCue
import com.example.domain.BuildingKind
import com.example.domain.CraftingRecipe
import com.example.domain.FloatingIndicator
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.GameUiState
import com.example.domain.HudModal
import com.example.domain.LostItemEntry
import com.example.domain.NodeKind
import com.example.domain.TargetFpsMode
import com.example.domain.ToolType
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
import com.example.simulation.ActionOutcome
import com.example.simulation.CavernManager
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.HomesteadActionProcessor
import com.example.simulation.HomesteadWorld
import com.example.simulation.InventoryManager
import com.example.simulation.ShopCoordinator
import com.example.simulation.TimeManager
import com.example.simulation.VitalsManager
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(
    private val repository: GameSaveRepository,
    private val currentUserId: String,
    private val audioEngine: AdaptiveAudioEngine,
    private val prefs: SharedPreferences,
) : ViewModel() {

    private val timeManager = TimeManager()
    private val vitalsManager = VitalsManager()
    private val inventoryManager = InventoryManager()
    private val cavernManager = CavernManager(inventoryManager)
    private val coordinator = CombatZoneCoordinator(inventoryManager, cavernManager)
    private val shopCoordinator = ShopCoordinator(inventoryManager)
    private val processor = HomesteadActionProcessor(inventoryManager, vitalsManager, timeManager, cavernManager = cavernManager)
    private val ranchDelegate = RanchViewModelDelegate(inventoryManager, processor)
    private val tickCoordinator = SimulationTickCoordinator(timeManager, vitalsManager, inventoryManager, coordinator, processor, ranchDelegate, audioEngine)

    private val _uiState = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(SettingsPrefsHelper.load(prefs))
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _indicators = MutableStateFlow<List<FloatingIndicator>>(emptyList())
    val indicators: StateFlow<List<FloatingIndicator>> = _indicators.asStateFlow()

    @Volatile private var joyX = 0f
    @Volatile private var joyY = 0f
    @Volatile private var cameraYawDeg = 25f
    @Volatile private var isSprintHeld = false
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
            repository.loadOrInitialize(currentUserId).fold(
                onSuccess = { loaded ->
                    synchronized(stateLock) { _uiState.value = GameUiState.Active(processor.recalculateDerived(loaded)) }
                },
                onFailure = { err -> _uiState.value = GameUiState.Error(err.message ?: "Failed to load TerraVale cloud save") }
            )
        }
    }

    fun setJoystickInput(x: Float, y: Float) {
        joyX = x.coerceIn(-1f, 1f); joyY = y.coerceIn(-1f, 1f)
    }

    fun updateCameraYaw(yawDeg: Float) { cameraYawDeg = yawDeg }

    fun updateMeasuredFps(fps: Int) { updateActive { it.copy(currentFps = fps) } }

    fun selectHotbarSlot(index: Int) {
        updateActive { snap ->
            audioEngine.playCue(AudioCue.UI_TAP)
            processor.recalculateDerived(snap.copy(activeHotbarIndex = index.coerceIn(0, 9)))
        }
    }

    fun openModal(modal: HudModal) {
        updateActive { snap ->
            audioEngine.playCue(AudioCue.UI_TAP)
            val base = if (modal == HudModal.NONE) ranchDelegate.cancelFishing(snap) else snap
            base.copy(activeModal = modal)
        }
    }

    fun toggleSprint() {
        updateActive { snap ->
            val next = !snap.isSprinting
            isSprintHeld = next
            snap.copy(isSprinting = next)
        }
    }

    fun toggleLockOn() {
        updateActive { snap ->
            audioEngine.playCue(AudioCue.UI_TAP)
            processor.recalculateDerived(coordinator.toggleLockOn(snap))
        }
    }

    fun travelToZone(zone: ZoneId) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val next = processor.recalculateDerived(coordinator.enterZone(active.snapshot, zone))
            bannerClearTimer = 2.8f
            audioEngine.playCue(AudioCue.UI_TAP, withHaptic = true)
            _uiState.value = GameUiState.Active(next)
            syncCloudAsync(next)
        }
    }

    fun enterCavernFloor(floor: Int) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val next = processor.recalculateDerived(coordinator.enterZone(active.snapshot, ZoneId.CAVERN, floor))
            bannerClearTimer = 2.8f
            audioEngine.playCue(AudioCue.FOOTSTEP_STONE, withHaptic = true)
            _uiState.value = GameUiState.Active(next)
            syncCloudAsync(next)
        }
    }

    fun startToolUpgrade(tool: ToolType) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (next, cost) = coordinator.startToolUpgrade(active.snapshot, tool) ?: return
            val updated = processor.recalculateDerived(next)
            bannerClearTimer = 3.2f
            audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
            _uiState.value = GameUiState.Active(updated)
            syncCloudAsync(updated)
            viewModelScope.launch { repository.recordTransaction(currentUserId, "UPGRADE", -cost, "Upgrade ${tool.name}") }
        }
    }

    fun startSmelt(recipeId: String) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val next = coordinator.startSmelt(active.snapshot, recipeId) ?: return
            bannerClearTimer = 2.6f
            audioEngine.playCue(AudioCue.CAMPFIRE_LIGHT, withHaptic = true)
            _uiState.value = GameUiState.Active(processor.recalculateDerived(next))
        }
    }

    fun collectSmelt(nodeId: String) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (next, itemName) = coordinator.collectSmelter(active.snapshot, nodeId) ?: return
            bannerClearTimer = 2.4f
            if (itemName.isNotEmpty()) audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
            _uiState.value = GameUiState.Active(processor.recalculateDerived(next))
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

            val tick = tickCoordinator.step(snap, dtSec, joyX, joyY, cameraYawDeg, isSprintHeld)
            tick.popups.forEach { emitPopup(it.x, it.y, it.z, it.text, it.colorArgb) }
            if (tick.newBannerDurationSec > 0f) bannerClearTimer = tick.newBannerDurationSec
            tick.clinicRescuePenalty?.let { penalty ->
                viewModelScope.launch { repository.recordTransaction(currentUserId, "CLINIC_FEE", -penalty, "Emergency Clinic Rescue") }
            }
            if (tick.triggerCloudSync) syncCloudAsync(tick.snapshot)
            _uiState.value = GameUiState.Active(tick.snapshot)

            autoSaveTimer += dtSec
            if (autoSaveTimer >= 45f) {
                autoSaveTimer = 0f
                syncCloudAsync(tick.snapshot)
            }
        }
    }

    fun performPrimaryAction() {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val act = active.snapshot.contextualAction
            if (act.targetKind == "COLLECT_SMELT") {
                val (next, name) = coordinator.collectSmelter(active.snapshot, act.targetId) ?: return
                bannerClearTimer = 2.4f
                if (name.isNotEmpty()) audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
                _uiState.value = GameUiState.Active(processor.recalculateDerived(next))
                return
            }
            val outcome = processor.executePrimaryAction(active.snapshot) ?: return
            applyOutcome(outcome)
        }
    }

    fun confirmSleep() {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (nextSnap, payout) = processor.applySleep(active.snapshot, coordinator)
            bannerClearTimer = 4.0f
            audioEngine.playCue(AudioCue.SLEEP_CHIME, withHaptic = true)
            _uiState.value = GameUiState.Active(nextSnap)
            syncCloudAsync(nextSnap)
            if (payout > 0) viewModelScope.launch { repository.recordTransaction(currentUserId, "SELL", payout, "Shipping Bin payout") }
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

    fun buyMarketItem(itemId: String) = applyShopResult { snap -> shopCoordinator.buyItem(snap, itemId, processor::recalculateDerived) }

    fun sellSlotItem(slotIndex: Int) = applyShopResult { snap -> shopCoordinator.sellSlotItem(snap, slotIndex, processor::recalculateDerived) }

    fun upgradeBackpack() = applyShopResult(syncCloud = true) { snap -> shopCoordinator.upgradeBackpack(snap, processor::recalculateDerived) }

    fun recoverLostItem(entry: LostItemEntry) = applyShopResult { snap -> shopCoordinator.recoverLostItem(snap, entry, processor::recalculateDerived) }

    private fun applyShopResult(syncCloud: Boolean = false, block: (GameStateSnapshot) -> ShopCoordinator.ShopResult?) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val res = block(active.snapshot) ?: return
            bannerClearTimer = 2.6f
            _uiState.value = GameUiState.Active(res.snapshot)
            if (res.success) {
                audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
                if (syncCloud) syncCloudAsync(res.snapshot)
                res.ledgerType?.let { type ->
                    viewModelScope.launch { repository.recordTransaction(currentUserId, type, res.ledgerDelta, res.ledgerNote) }
                }
            }
        }
    }

    fun tickFishing(dtSec: Float) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (nextSnap, finishOutcome) = ranchDelegate.tickFishing(active.snapshot, dtSec)
            if (finishOutcome != null) applyOutcome(finishOutcome)
            else _uiState.value = GameUiState.Active(nextSnap)
        }
    }

    fun setFishingReeling(held: Boolean) = updateActive { ranchDelegate.setReeling(it, held) }

    fun buildOrUpgradeRanch(kind: BuildingKind) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (next, cost, cue) = ranchDelegate.buildOrUpgrade(active.snapshot, kind) ?: return
            bannerClearTimer = 3.0f; audioEngine.playCue(cue, withHaptic = true)
            _uiState.value = GameUiState.Active(next); syncCloudAsync(next)
            viewModelScope.launch { repository.recordTransaction(currentUserId, "UPGRADE", -cost, "Build ${kind.displayName}") }
        }
    }

    fun buyAnimal(species: AnimalSpecies) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (next, cost) = ranchDelegate.buyAnimal(active.snapshot, species) ?: return
            bannerClearTimer = 3.0f; audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
            _uiState.value = GameUiState.Active(next); syncCloudAsync(next)
            viewModelScope.launch { repository.recordTransaction(currentUserId, "BUY", -cost, "Buy ${species.displayName}") }
        }
    }

    fun depositHayToSilo() = updateActive { snap ->
        val res = ranchDelegate.livestockManager.depositHayToSilo(snap) ?: return@updateActive snap
        bannerClearTimer = 2.5f; audioEngine.playCue(AudioCue.UI_TAP); processor.recalculateDerived(res)
    }

    fun feedAllAnimals() = updateActive { snap ->
        bannerClearTimer = 2.5f; audioEngine.playCue(AudioCue.UI_TAP)
        processor.recalculateDerived(ranchDelegate.livestockManager.feedAllAnimals(snap))
    }

    fun interactAnimal(animalId: String) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val outcome = ranchDelegate.livestockManager.interactWithAnimal(active.snapshot, animalId) ?: return
            applyOutcome(outcome.copy(snapshot = processor.recalculateDerived(outcome.snapshot)))
        }
    }

    fun startMachineJob(nodeId: String, inputItemId: String) = updateActive { snap ->
        val next = ranchDelegate.startMachineJob(snap, nodeId, inputItemId) ?: return@updateActive snap
        bannerClearTimer = 2.5f; audioEngine.playCue(AudioCue.UI_TAP, withHaptic = true); next
    }

    fun collectMachineJob(nodeId: String) = updateActive { snap ->
        val (next, name) = ranchDelegate.collectMachineJob(snap, nodeId) ?: return@updateActive snap
        bannerClearTimer = 2.5f
        if (name.isNotEmpty()) audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
        next
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        audioEngine.updateSettings(updated)
        onFpsSettingChanged?.invoke(updated.targetFpsMode)
        SettingsPrefsHelper.save(prefs, updated)
    }

    fun syncCloudNow() {
        val snap = synchronized(stateLock) { (_uiState.value as? GameUiState.Active)?.snapshot } ?: return
        syncCloudAsync(snap)
    }

    fun syncAndSignOut(onReadyToSignOut: () -> Unit) {
        val snap = synchronized(stateLock) { (_uiState.value as? GameUiState.Active)?.snapshot }
        viewModelScope.launch {
            withContext(NonCancellable) { if (snap != null) repository.saveSnapshot(currentUserId, snap) }
            onReadyToSignOut()
        }
    }

    private fun applyOutcome(outcome: ActionOutcome) {
        if (outcome.openModal != null) {
            audioEngine.playCue(AudioCue.UI_TAP)
            _uiState.value = GameUiState.Active(outcome.snapshot.copy(activeModal = outcome.openModal))
            return
        }
        if (outcome.openPortalTarget != null) {
            travelToZone(ZoneId.fromRaw(outcome.openPortalTarget))
            return
        }
        if (outcome.descendFloor != null) {
            enterCavernFloor(outcome.descendFloor)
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
            finalSnap = processor.applyForcedPassOut(finalSnap, fromStamina = true, coordinator = coordinator)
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
                it.copy(isSyncingCloud = false, lastCloudSyncLabel = if (res.isSuccess) "Cloud Synced" else "Cached Offline")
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

    companion object {
        fun prefsFor(context: Context): SharedPreferences = SettingsPrefsHelper.prefsFor(context)
    }
}
