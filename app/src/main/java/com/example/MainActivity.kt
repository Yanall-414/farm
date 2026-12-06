package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.AdaptiveAudioEngine
import com.example.auth.AuthHelper
import com.example.auth.AuthScreen
import com.example.data.GameSaveRepository
import com.example.data.LocalSaveRepository
import com.example.domain.GameUiState
import com.example.domain.HudModal
import com.example.engine.TerraValeGLView
import com.example.engine.TerraValeRenderer
import com.example.ui.GameDialogs
import com.example.ui.GameHud
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.TerraValeTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.SettingsPrefsHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent {
            TerraValeTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val prefs = remember(context) { GameViewModel.prefsFor(context) }
    val localRepo = remember(context) { LocalSaveRepository(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var inGameSession by rememberSaveable { mutableStateOf(false) }
    var titleRefreshTick by remember { mutableIntStateOf(0) }
    var resetEpoch by rememberSaveable { mutableIntStateOf(0) }
    var titleSettings by remember { mutableStateOf(SettingsPrefsHelper.load(prefs)) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (!inGameSession) {
        val localSummary = remember(titleRefreshTick, inGameSession, resetEpoch) { localRepo.peekSummary() }
        AuthScreen(
            signedInUserEmail = user?.email ?: user?.displayName,
            localSaveSummary = localSummary,
            settings = titleSettings,
            onUpdateSettings = { transform ->
                val updated = transform(titleSettings)
                titleSettings = updated
                SettingsPrefsHelper.save(prefs, updated)
            },
            onDeleteLocalSave = {
                localRepo.deleteSave()
                resetEpoch++
                titleRefreshTick++
            },
            onPlayClick = { inGameSession = true },
            onAuthStateChanged = {
                currentUser = Firebase.auth.currentUser
                titleRefreshTick++
            },
        )
    } else {
        val sessionKey = user?.uid ?: "guest_local"
        val isGuest = user == null
        key(sessionKey, resetEpoch) {
            TerraValeGameScreen(
                currentUserId = sessionKey,
                isGuestMode = isGuest,
                resetEpoch = resetEpoch,
                onExitToTitle = {
                    titleSettings = SettingsPrefsHelper.load(prefs)
                    titleRefreshTick++
                    inGameSession = false
                },
            )
        }
    }
}

@Composable
private fun TerraValeGameScreen(
    currentUserId: String,
    isGuestMode: Boolean,
    resetEpoch: Int,
    onExitToTitle: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val audioEngine = remember(currentUserId, isGuestMode, resetEpoch) { AdaptiveAudioEngine(context) }
    DisposableEffect(audioEngine) {
        audioEngine.startAmbientMusic()
        onDispose { audioEngine.release() }
    }

    val viewModel: GameViewModel = viewModel(
        key = "${currentUserId}_${isGuestMode}_$resetEpoch",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val cloudRepo = if (isGuestMode) null else {
                    val dbId = app.getString(R.string.firestore_database_id)
                    GameSaveRepository(FirebaseFirestore.getInstance(dbId))
                }
                GameViewModel(
                    repository = cloudRepo,
                    localRepository = LocalSaveRepository(app),
                    currentUserId = currentUserId,
                    isGuestMode = isGuestMode,
                    audioEngine = audioEngine,
                    prefs = GameViewModel.prefsFor(app),
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val renderer = remember(viewModel) {
        TerraValeRenderer(
            onFrameTick = { dt -> viewModel.onSimulationTick(dt) },
            onFpsMeasured = { fps -> viewModel.updateMeasuredFps(fps) },
            onProjectedIndicators = { projected -> viewModel.updateProjectedIndicators(projected) },
        )
    }
    val glView = remember(context, renderer) { TerraValeGLView(context, renderer) }

    LaunchedEffect(viewModel, renderer, glView) {
        viewModel.onTriggerSwing = { isSword, dur -> renderer.triggerToolSwing(isSword, dur) }
        viewModel.onImpactEvent = { ev -> renderer.queueImpact(ev) }
        viewModel.onFpsSettingChanged = { mode -> glView.applyTargetFpsMode(mode) }
        viewModel.onSyncFloatingIndicators = { list -> renderer.floatingIndicators = list }
        glView.applyTargetFpsMode(settings.targetFpsMode)
    }

    DisposableEffect(lifecycleOwner, glView, audioEngine) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glView.onResume()
                    audioEngine.resumeAudio()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    audioEngine.pauseAudio()
                    viewModel.syncCloudNow()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = ForestDeep) {
        when (val state = uiState) {
            is GameUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = HarvestGold)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (isGuestMode) "Loading Device Homestead…" else "Loading TerraVale Homestead…",
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentLight,
                        )
                    }
                }
            }

            is GameUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.loadFromCloud() }) {
                            Text(if (isGuestMode) "Retry Local Load" else "Retry Cloud Sync")
                        }
                        OutlinedButton(onClick = onExitToTitle) {
                            Text("Return to Title")
                        }
                    }
                }
            }

            is GameUiState.Active -> {
                val snapshot = state.snapshot
                renderer.snapshot = snapshot
                renderer.settings = settings

                BackHandler(enabled = snapshot.activeModal != HudModal.NONE) {
                    viewModel.openModal(HudModal.NONE)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { glView },
                        modifier = Modifier.fillMaxSize(),
                    )

                    GameHud(
                        snapshot = snapshot,
                        cameraSensitivity = settings.cameraSensitivity,
                        fpsFlow = viewModel.fpsFlow,
                        projectedIndicatorsFlow = viewModel.projectedIndicators,
                        onJoystickChange = { x, y -> viewModel.setJoystickInput(x, y) },
                        onCameraOrbit = { deltaYaw, deltaPitch ->
                            renderer.cameraRig.addOrbitDrag(deltaYaw, deltaPitch)
                            viewModel.updateCameraYaw(renderer.cameraRig.yawDeg)
                        },
                        onPinchZoom = { scaleFactor -> renderer.cameraRig.adjustZoomMultiplier(scaleFactor) },
                        onJump = { viewModel.performJump() },
                        onAttackSwing = { viewModel.performAttackSwing() },
                        onSelectHotbar = { idx -> viewModel.selectHotbarSlot(idx) },
                        onPrimaryAction = { viewModel.performPrimaryAction() },
                        onSecondaryAction = { viewModel.performSecondaryAction() },
                        onToggleSprint = { viewModel.toggleSprint() },
                        onToggleLockOn = { viewModel.toggleLockOn() },
                        onOpenModal = { modal -> viewModel.openModal(modal) },
                    )

                    GameDialogs(
                        snapshot = snapshot,
                        settings = settings,
                        fpsFlow = viewModel.fpsFlow,
                        onDismiss = { viewModel.openModal(HudModal.NONE) },
                        onSwapSlots = { a, b -> viewModel.swapSlots(a, b) },
                        onSplitSlot = { idx -> viewModel.splitSlot(idx) },
                        onUseSlot = { idx -> viewModel.useInventorySlot(idx) },
                        onDropSlot = { idx -> viewModel.dropSlot(idx) },
                        onAgeInCellar = { idx -> viewModel.ageInCellar(idx) },
                        onCraft = { recipe -> viewModel.craftRecipe(recipe) },
                        onBuyItem = { id, qty -> viewModel.buyMarketItem(id, qty) },
                        onSellSlot = { idx, qty -> viewModel.sellSlotItem(idx, qty) },
                        onUpgradePack = { viewModel.upgradeBackpack() },
                        onRecoverLost = { entry -> viewModel.recoverLostItem(entry) },
                        onConfirmSleep = { viewModel.confirmSleep() },
                        onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                        onSyncCloud = { viewModel.syncCloudNow() },
                        onExitToTitle = {
                            viewModel.syncAndExit {
                                onExitToTitle()
                            }
                        },
                        onSignOut = {
                            viewModel.syncAndExit {
                                AuthHelper.signOut(credentialManager, scope) {
                                    onExitToTitle()
                                }
                            }
                        },
                        onTravelZone = { zone -> viewModel.travelToZone(zone) },
                        onEnterCavernFloor = { floor -> viewModel.enterCavernFloor(floor) },
                        onStartToolUpgrade = { tool -> viewModel.startToolUpgrade(tool) },
                        onStartSmelt = { recipeId -> viewModel.startSmelt(recipeId) },
                        onCollectSmelt = { nodeId -> viewModel.collectSmelt(nodeId) },
                        onTickFishing = { dt -> viewModel.tickFishing(dt) },
                        onSetFishingReeling = { held -> viewModel.setFishingReeling(held) },
                        onBuildOrUpgradeRanch = { kind -> viewModel.buildOrUpgradeRanch(kind) },
                        onBuyAnimal = { sp -> viewModel.buyAnimal(sp) },
                        onDepositHay = { viewModel.depositHayToSilo() },
                        onFeedAllAnimals = { viewModel.feedAllAnimals() },
                        onInteractAnimal = { id -> viewModel.interactAnimal(id) },
                        onStartMachine = { nid, iid -> viewModel.startMachineJob(nid, iid) },
                        onCollectMachine = { nid -> viewModel.collectMachineJob(nid) },
                        onTalkNpc = { id -> viewModel.talkToNpc(id) },
                        onGiftNpc = { id, slotIdx -> viewModel.giftNpc(id, slotIdx) },
                        onReadMail = { id -> viewModel.readMail(id) },
                        onClaimMail = { id -> viewModel.claimMail(id) },
                        onTransferBagToChest = { bi, q -> viewModel.transferBagToChest(bi, q) },
                        onTransferChestToBag = { ci, q -> viewModel.transferChestToBag(ci, q) },
                        onRenameChest = { label -> viewModel.renameChest(label) },
                        onUpgradeHouse = { tier -> viewModel.upgradeHouseTier(tier) },
                        onRestoreGreenhouse = { viewModel.restoreGreenhouse() },
                        onAcquireTailorGear = { id, mat -> viewModel.acquireTailorGarment(id, mat) },
                        onCrackGeode = { idx -> viewModel.crackGeode(idx) },
                        onStartEggHunt = { viewModel.startEggHunt() },
                        onSubmitLuauSoup = { idx -> viewModel.submitLuauSoup(idx) },
                        onAddFairEntry = { idx -> viewModel.addFairEntry(idx) },
                        onReturnFairEntries = { viewModel.returnFairEntries() },
                        onJudgeFair = { viewModel.judgeFair() },
                        onSendWinterStarGift = { idx -> viewModel.sendWinterStarGift(idx) },
                        onRedeemFestivalPrize = { id, qty, cost -> viewModel.redeemFestivalPrize(id, qty, cost) },
                    )
                }
            }
        }
    }
}
