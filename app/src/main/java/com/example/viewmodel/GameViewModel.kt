package com.example.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AdaptiveAudioEngine
import com.example.data.GameSaveRepository
import com.example.data.LocalSaveRepository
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
import com.example.domain.ProjectedIndicator
import com.example.domain.TargetFpsMode
import com.example.domain.ToolType
import com.example.domain.ZoneId
import com.example.ecs.GameEvent
import com.example.engine.ImpactEvent
import com.example.simulation.ActionOutcome
import com.example.simulation.CavernManager
import com.example.simulation.CombatZoneCoordinator
import com.example.simulation.HomesteadActionProcessor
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
    private val repository: GameSaveRepository?,
    private val localRepository: LocalSaveRepository,
    private val currentUserId: String,
    private val isGuestMode: Boolean,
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
    private val socialDelegate = SocialViewModelDelegate(processor, audioEngine)
    private val actionsDelegate = GameActionsDelegate(
        inventoryManager, coordinator, shopCoordinator, processor, ranchDelegate, socialDelegate, audioEngine,
    )
    private val tickCoordinator = SimulationTickCoordinator(
        timeManager, vitalsManager, inventoryManager, coordinator, processor, ranchDelegate, audioEngine, cavernManager,
    )

    private val _uiState = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(SettingsPrefsHelper.load(prefs))
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _fpsFlow = MutableStateFlow(60)
    val fpsFlow: StateFlow<Int> = _fpsFlow.asStateFlow()

    private val _projectedIndicators = MutableStateFlow<List<ProjectedIndicator>>(emptyList())
    val projectedIndicators: StateFlow<List<ProjectedIndicator>> = _projectedIndicators.asStateFlow()

    private val _indicators = MutableStateFlow<List<FloatingIndicator>>(emptyList())

    @Volatile private var joyX = 0f
    @Volatile private var joyY = 0f
    @Volatile private var cameraYawDeg = 25f
    @Volatile private var isSprintHeld = false
    private var nextIndicatorId = 1L
    private var bannerClearTimer = 0f
    private var autoSaveTimer = 0f

    var onTriggerSwing: ((isSword: Boolean, durationSec: Float) -> Unit)? = null
    var onImpactEvent: ((ImpactEvent) -> Unit)? = null
    var onFpsSettingChanged: ((TargetFpsMode) -> Unit)? = null
    var onSyncFloatingIndicators: ((List<FloatingIndicator>) -> Unit)? = null

    private val stateLock = Any()

    init {
        audioEngine.updateSettings(_settings.value)
        tickCoordinator.eventBus.subscribe<GameEvent.PopupMessageEvent> { ev ->
            emitPopup(ev.x, ev.y, ev.z, ev.text, ev.colorArgb)
        }
        loadFromCloud()
    }

    fun loadFromCloud() {
        _uiState.value = GameUiState.Loading
        viewModelScope.launch {
            val result = if (isGuestMode || repository == null) localRepository.loadOrInitialize()
            else repository.loadOrInitialize(currentUserId)
            result.fold(
                onSuccess = { loaded ->
                    val derived = processor.recalculateDerived(loaded).copy(
                        isGuestMode = isGuestMode,
                        lastCloudSyncLabel = if (isGuestMode) "Device Saved" else "Cloud Synced",
                    )
                    synchronized(stateLock) {
                        _uiState.value = GameUiState.Active(derived)
                        tickCoordinator.runner.world.syncFromSnapshot(derived)
                    }
                },
                onFailure = { err ->
                    _uiState.value = GameUiState.Error(
                        err.message ?: if (isGuestMode) "Failed to load local TerraVale save" else "Failed to load TerraVale cloud save"
                    )
                }
            )
        }
    }

    fun setJoystickInput(x: Float, y: Float) {
        joyX = x.coerceIn(-1f, 1f)
        joyY = y.coerceIn(-1f, 1f)
    }

    fun updateCameraYaw(yawDeg: Float) { cameraYawDeg = yawDeg }
    fun updateMeasuredFps(fps: Int) { _fpsFlow.value = fps }
    fun updateProjectedIndicators(list: List<ProjectedIndicator>) { _projectedIndicators.value = list }

    fun performJump() = tickCoordinator.requestJump()
    fun performAttackSwing() = tickCoordinator.requestAttackSwing()
    fun performPrimaryAction() = tickCoordinator.requestPrimaryInteract()
    fun performSecondaryAction() = tickCoordinator.requestSecondaryInteract()

    fun selectHotbarSlot(index: Int) = updateActive { snap ->
        audioEngine.playCue(AudioCue.UI_TAP)
        processor.recalculateDerived(snap.copy(activeHotbarIndex = index.coerceIn(0, 9)))
    }

    fun openModal(modal: HudModal) {
        var shouldSave = false
        var latestSnap: GameStateSnapshot? = null
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            audioEngine.playCue(AudioCue.UI_TAP)
            val base = if (modal == HudModal.NONE) ranchDelegate.cancelFishing(active.snapshot) else active.snapshot
            val updated = base.copy(activeModal = modal)
            _uiState.value = GameUiState.Active(updated)
            if (isGuestMode && modal == HudModal.NONE) {
                shouldSave = true; latestSnap = updated
            }
        }
        if (shouldSave && latestSnap != null) syncCloudAsync(latestSnap!!)
    }

    fun toggleSprint() = updateActive { snap ->
        val next = !snap.isSprinting
        isSprintHeld = next
        snap.copy(isSprinting = next)
    }

    fun toggleLockOn() = updateActive { snap ->
        audioEngine.playCue(AudioCue.UI_TAP)
        processor.recalculateDerived(coordinator.toggleLockOn(snap))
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

    fun onSimulationTick(dtSec: Float) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            var snap = active.snapshot

            if (_indicators.value.isNotEmpty()) {
                val updated = _indicators.value
                    .map { it.copy(ageSec = it.ageSec + dtSec, worldY = it.worldY + dtSec * 0.72f) }
                    .filter { it.ageSec < 1.85f }
                _indicators.value = updated
                onSyncFloatingIndicators?.invoke(updated)
            }
            if (snap.statusBanner != null) {
                bannerClearTimer -= dtSec
                if (bannerClearTimer <= 0f) snap = snap.copy(statusBanner = null)
            }
            if (snap.isClockPaused) {
                tickCoordinator.eventBus.drainQueued(tickCoordinator.errorBoundary)
                _uiState.value = GameUiState.Active(snap)
                return
            }

            val tick = tickCoordinator.step(snap, dtSec, joyX, joyY, cameraYawDeg, isSprintHeld)
            tick.popups.forEach { emitPopup(it.x, it.y, it.z, it.text, it.colorArgb) }
            tick.impacts.forEach { onImpactEvent?.invoke(it) }
            val swingDur = 0.28f / tick.snapshot.vitals.toolSpeedMultiplier.coerceIn(0.4f, 1.0f)
            tick.swings.forEach { isSword -> onTriggerSwing?.invoke(isSword, swingDur) }
            if (tick.newBannerDurationSec > 0f) bannerClearTimer = tick.newBannerDurationSec
            tick.clinicRescuePenalty?.let { penalty ->
                recordCloudLedger("CLINIC_FEE", -penalty, "Emergency Clinic Rescue")
            }

            if (tick.openPortalZone != null) {
                _uiState.value = GameUiState.Active(tick.snapshot)
                travelToZone(tick.openPortalZone)
                return
            }
            if (tick.descendFloor != null) {
                _uiState.value = GameUiState.Active(tick.snapshot)
                enterCavernFloor(tick.descendFloor)
                return
            }
            val finalSnap = if (tick.openModal != null) {
                audioEngine.playCue(AudioCue.UI_TAP)
                tick.snapshot.copy(activeModal = tick.openModal)
            } else tick.snapshot

            if (tick.triggerCloudSync) syncCloudAsync(finalSnap)
            _uiState.value = GameUiState.Active(finalSnap)

            autoSaveTimer += dtSec
            val intervalSec = if (isGuestMode) 15f else 45f
            if (autoSaveTimer >= intervalSec) {
                autoSaveTimer = 0f
                syncCloudAsync(finalSnap)
            }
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
            if (payout > 0) recordCloudLedger("SELL", payout, "Shipping Bin payout")
        }
    }

    fun useInventorySlot(slotIndex: Int) = withOutcome { processor.consumeSlot(it, slotIndex, bannerOnSuccess = true) }
    fun swapSlots(fromIdx: Int, toIdx: Int) = updateActive { actionsDelegate.swapSlots(it, fromIdx, toIdx) }
    fun splitSlot(slotIndex: Int) = updateActive { actionsDelegate.splitSlot(it, slotIndex) }
    fun dropSlot(slotIndex: Int) = updateActive { actionsDelegate.dropSlot(it, slotIndex) }
    fun craftRecipe(recipe: CraftingRecipe) = withOutcome { actionsDelegate.craftRecipe(it, recipe) }
    fun startToolUpgrade(tool: ToolType) = applyViewAction { actionsDelegate.startToolUpgrade(it, tool) }
    fun startSmelt(recipeId: String) = applyViewAction { actionsDelegate.startSmelt(it, recipeId) }
    fun collectSmelt(nodeId: String) = applyViewAction { actionsDelegate.collectSmelt(it, nodeId) }

    fun buyMarketItem(itemId: String, qty: Int = 1) = applyShopResult { actionsDelegate.buyMarketItem(it, itemId, qty) }
    fun sellSlotItem(slotIndex: Int, qty: Int = 1) = applyShopResult { actionsDelegate.sellSlotItem(it, slotIndex, qty) }
    fun upgradeBackpack() = applyShopResult(syncCloud = true) { actionsDelegate.upgradeBackpack(it) }
    fun recoverLostItem(entry: LostItemEntry) = applyShopResult { actionsDelegate.recoverLostItem(it, entry) }

    fun tickFishing(dtSec: Float) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (nextSnap, finishOutcome) = ranchDelegate.tickFishing(active.snapshot, dtSec)
            if (finishOutcome != null) applyOutcome(finishOutcome)
            else _uiState.value = GameUiState.Active(nextSnap)
        }
    }

    fun setFishingReeling(held: Boolean) = updateActive { ranchDelegate.setReeling(it, held) }
    fun buildOrUpgradeRanch(kind: BuildingKind) = applyViewAction { actionsDelegate.buildOrUpgradeRanch(it, kind) }
    fun buyAnimal(species: AnimalSpecies) = applyViewAction { actionsDelegate.buyAnimal(it, species) }
    fun depositHayToSilo() = applyViewAction { actionsDelegate.depositHayToSilo(it) }
    fun feedAllAnimals() = applyViewAction { actionsDelegate.feedAllAnimals(it) }
    fun interactAnimal(animalId: String) = withOutcome { actionsDelegate.interactAnimal(it, animalId) }
    fun startMachineJob(nodeId: String, inputItemId: String) = applyViewAction { actionsDelegate.startMachineJob(it, nodeId, inputItemId) }
    fun collectMachineJob(nodeId: String) = applyViewAction { actionsDelegate.collectMachineJob(it, nodeId) }

    fun talkToNpc(npcId: String) = withOutcome { actionsDelegate.talkToNpc(it, npcId) }
    fun giftNpc(npcId: String, slotIndex: Int) = withOutcome { actionsDelegate.giftNpc(it, npcId, slotIndex) }
    fun readMail(mailId: String) = updateActive { actionsDelegate.readMail(it, mailId) }
    fun claimMail(mailId: String) = withOutcome { actionsDelegate.claimMail(it, mailId) }
    fun transferBagToChest(bagIndex: Int, qty: Int = -1) = updateActive { actionsDelegate.transferBagToChest(it, bagIndex, qty) ?: it }
    fun transferChestToBag(chestIndex: Int, qty: Int = -1) = updateActive { actionsDelegate.transferChestToBag(it, chestIndex, qty) ?: it }
    fun renameChest(label: String) = updateActive { actionsDelegate.renameChest(it, label) }
    fun upgradeHouseTier(nextTier: Int) = applyTx { actionsDelegate.upgradeHouseTier(it, nextTier) }
    fun restoreGreenhouse() = applyTx { actionsDelegate.restoreGreenhouse(it) }
    fun ageInCellar(slotIndex: Int) = withOutcome { actionsDelegate.ageInCellar(it, slotIndex) }
    fun acquireTailorGarment(itemId: String, useMaterials: Boolean) = applyTx { actionsDelegate.acquireTailorGarment(it, itemId, useMaterials) }

    fun crackGeode(slotIndex: Int) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val (outcome, fee) = actionsDelegate.crackGeode(active.snapshot, slotIndex) ?: return
            applyOutcome(outcome)
            if (fee > 0) recordCloudLedger("GEODE_CRACK", -fee, "Crack Geode")
        }
    }

    fun startEggHunt() = withOutcome { actionsDelegate.startEggHunt(it) }
    fun submitLuauSoup(slotIndex: Int) = withOutcome { actionsDelegate.submitLuauSoup(it, slotIndex) }
    fun addFairEntry(slotIndex: Int) = withOutcome { actionsDelegate.addFairEntry(it, slotIndex) }
    fun returnFairEntries() = updateActive { actionsDelegate.returnFairEntries(it) }
    fun judgeFair() = withOutcome { actionsDelegate.judgeFair(it) }
    fun sendWinterStarGift(slotIndex: Int) = withOutcome { actionsDelegate.sendWinterStarGift(it, slotIndex) }
    fun redeemFestivalPrize(itemId: String, qty: Int, tokenCost: Int) = withOutcome { actionsDelegate.redeemFestivalPrize(it, itemId, qty, tokenCost) }

    private inline fun applyViewAction(block: (GameStateSnapshot) -> GameActionsDelegate.ViewActionResult?) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val res = block(active.snapshot) ?: return
            if (res.bannerSec > 0f) bannerClearTimer = res.bannerSec
            _uiState.value = GameUiState.Active(res.snapshot)
            if (res.syncCloud || isGuestMode) syncCloudAsync(res.snapshot)
            res.ledgerType?.let { recordCloudLedger(it, res.ledgerDelta, res.ledgerNote) }
        }
    }

    private inline fun applyShopResult(syncCloud: Boolean = false, block: (GameStateSnapshot) -> ShopCoordinator.ShopResult?) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val res = block(active.snapshot) ?: return
            bannerClearTimer = 2.6f
            _uiState.value = GameUiState.Active(res.snapshot)
            if (res.success) {
                audioEngine.playCue(AudioCue.COIN_TRADE, withHaptic = true)
                if (syncCloud || isGuestMode) syncCloudAsync(res.snapshot)
                res.ledgerType?.let { recordCloudLedger(it, res.ledgerDelta, res.ledgerNote) }
            }
        }
    }

    private inline fun withOutcome(block: (GameStateSnapshot) -> ActionOutcome?) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val outcome = block(active.snapshot) ?: return
            applyOutcome(outcome)
        }
    }

    private inline fun applyTx(block: (GameStateSnapshot) -> SocialViewModelDelegate.TxResult?) {
        synchronized(stateLock) {
            val active = _uiState.value as? GameUiState.Active ?: return
            val tx = block(active.snapshot) ?: return
            bannerClearTimer = tx.bannerSec
            _uiState.value = GameUiState.Active(tx.snapshot)
            if (tx.syncCloud || isGuestMode) syncCloudAsync(tx.snapshot)
            tx.ledgerType?.let { recordCloudLedger(it, tx.ledgerDelta, tx.ledgerNote) }
        }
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

    fun syncAndExit(onReadyToExit: () -> Unit) {
        val snap = synchronized(stateLock) { (_uiState.value as? GameUiState.Active)?.snapshot }
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (snap != null) {
                    if (isGuestMode || repository == null) localRepository.saveSnapshot(snap)
                    else repository.saveSnapshot(currentUserId, snap)
                }
            }
            onReadyToExit()
        }
    }

    override fun onCleared() {
        tickCoordinator.release()
        super.onCleared()
    }

    private fun recordCloudLedger(txType: String, amountGold: Int, summary: String) {
        if (isGuestMode || repository == null) return
        viewModelScope.launch { repository.recordTransaction(currentUserId, txType, amountGold, summary) }
    }

    private fun applyOutcome(outcome: ActionOutcome) {
        if (outcome.openModal != null) {
            audioEngine.playCue(AudioCue.UI_TAP)
            _uiState.value = GameUiState.Active(outcome.snapshot.copy(activeModal = outcome.openModal))
            return
        }
        if (outcome.openPortalTarget != null) { travelToZone(ZoneId.fromRaw(outcome.openPortalTarget)); return }
        if (outcome.descendFloor != null) { enterCavernFloor(outcome.descendFloor); return }
        if (outcome.triggerSwing) {
            val isSword = outcome.snapshot.selectedItemDef?.toolType == ToolType.WEAPON
            val swingDur = 0.28f / outcome.snapshot.vitals.toolSpeedMultiplier.coerceIn(0.4f, 1.0f)
            onTriggerSwing?.invoke(isSword, swingDur)
        }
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
        } else if (outcome.triggerCloudSync || isGuestMode) {
            syncCloudAsync(finalSnap)
        }
        _uiState.value = GameUiState.Active(finalSnap)
    }

    private fun syncCloudAsync(snapshot: GameStateSnapshot) {
        updateActive { it.copy(isSyncingCloud = true) }
        viewModelScope.launch {
            val res = if (isGuestMode || repository == null) localRepository.saveSnapshot(snapshot)
            else repository.saveSnapshot(currentUserId, snapshot)
            updateActive {
                it.copy(
                    isSyncingCloud = false,
                    lastCloudSyncLabel = when {
                        isGuestMode -> if (res.isSuccess) "Device Saved" else "Save Error"
                        res.isSuccess -> "Cloud Synced"
                        else -> "Cached Offline"
                    },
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
        val next = (_indicators.value + FloatingIndicator(nextIndicatorId++, x, y, z, text, colorArgb)).takeLast(12)
        _indicators.value = next
        onSyncFloatingIndicators?.invoke(next)
    }

    companion object {
        fun prefsFor(context: Context): SharedPreferences = SettingsPrefsHelper.prefsFor(context)
    }
}
