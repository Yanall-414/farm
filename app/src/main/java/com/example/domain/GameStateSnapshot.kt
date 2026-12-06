package com.example.domain

import kotlin.math.abs

data class GameStateSnapshot(
    val gold: Int = ItemDatabase.STARTING_GOLD,
    val festivalTokens: Int = 0,
    val time: TimeState = TimeState(),
    val vitals: VitalsState = VitalsState(),
    val activeZone: ZoneId = ZoneId.HOMESTEAD,
    val cavernFloor: Int = 0,
    val unlockedElevatorFloor: Int = 0,
    val playerX: Float = -4.0f,
    val playerZ: Float = -6.0f,
    val playerVerticalY: Float = 0f,
    val isGrounded: Boolean = true,
    val playerYawDeg: Float = 0f,
    val isMoving: Boolean = false,
    val isSprinting: Boolean = false,
    val backpackTier: Int = 0,
    val armorTier: Int = 0,
    val houseTier: Int = 0, // 0=Starter, 1=Kitchen, 2=Nursery, 3=Cellar
    val greenhouseRestored: Boolean = false,
    val ownedTailorGearIds: Set<String> = emptySet(),
    val activeHotbarIndex: Int = 0,
    val slots: List<InventorySlot> = emptyList(),
    val chests: Map<String, ChestContainer> = emptyMap(),
    val activeChestNodeId: String? = null,
    val farmTiles: Map<String, FarmTileState> = emptyMap(),
    val fruitTrees: List<FruitTreeState> = emptyList(),
    val worldNodes: List<WorldNode> = emptyList(),
    val explorationNodes: Map<ZoneId, List<WorldNode>> = emptyMap(),
    val cavernNodes: List<WorldNode> = emptyList(),
    val activeMonsters: List<MonsterEntity> = emptyList(),
    val activeArrows: List<ProjectileArrow> = emptyList(),
    val activeSmelters: List<ActiveSmelter> = emptyList(),
    val pendingToolUpgrade: ToolUpgradeJob? = null,
    val activeSmelterNodeId: String? = null,
    val coopTier: Int = 0,
    val barnTier: Int = 0,
    val siloBuilt: Boolean = false,
    val siloHay: Int = 0,
    val animals: List<FarmAnimalState> = emptyList(),
    val wildlife: List<WildCreatureEntity> = emptyList(),
    val machineJobs: List<ArtisanMachineJob> = emptyList(),
    val activeMachineNodeId: String? = null,
    val fishingGame: FishingMiniGameState? = null,
    val lostAndFound: List<LostItemEntry> = emptyList(),
    val museumArtifacts: Set<String> = emptySet(),
    val shippingBinGoldPending: Int = 0,
    val shippingBinItems: List<ShippingLineItem> = emptyList(),
    val lastShippingSummary: ShippingSummary? = null,
    val npcSocials: Map<String, NpcSocialState> = emptyMap(),
    val npcPoses: List<NpcRuntimePose> = emptyList(),
    val activeNpcId: String? = null,
    val activeNpcLine: String = "",
    val mailbox: List<MailMessage> = emptyList(),
    val festivalState: FestivalActiveState? = null,
    val festivalStrawberryUnlocked: Boolean = false,
    val riverIceBroken: Boolean = false,
    val snowCoverAmount: Float = 0f,
    val inHotSprings: Boolean = false,
    val toolTiers: Map<ToolType, ToolTier> = mapOf(
        ToolType.HOE to ToolTier.PRIMITIVE,
        ToolType.WATERING_CAN to ToolTier.PRIMITIVE,
        ToolType.AXE to ToolTier.PRIMITIVE,
        ToolType.PICKAXE to ToolTier.PRIMITIVE,
        ToolType.SCYTHE to ToolTier.PRIMITIVE,
    ),
    val totalWeightKg: Float = 0f,
    val maxWeightKg: Float = 100f,
    val cameraMode: CameraMode = CameraMode.ORBIT,
    val lockOnTargetId: String? = null,
    val isLanternLit: Boolean = false,
    val activeModal: HudModal = HudModal.NONE,
    val contextualAction: ContextualAction = ContextualAction("Interact", false, "NONE"),
    val statusBanner: String? = null,
    val clinicReport: ClinicIncidentReport? = null,
    val currentFps: Int = 60,
    val isGuestMode: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val lastCloudSyncLabel: String = "Synced",
) {
    val isEncumbered: Boolean get() = totalWeightKg > maxWeightKg
    val speedMultiplier: Float
        get() {
            var mult = if (isEncumbered) 0.70f else 1.0f
            if (isSprinting && vitals.stamina > 1f) mult *= 1.48f
            return mult
        }
    val selectedSlot: InventorySlot? get() = slots.getOrNull(activeHotbarIndex)
    val selectedItemDef: ItemDef? get() = selectedSlot?.itemId?.let { ItemDatabase.get(it) }
    val unreadMailCount: Int get() = mailbox.count { !it.read || (it.attachedItemId != null && !it.claimed) || (it.attachedGold > 0 && !it.claimed) }
    val hasGeneralShopDiscount: Boolean get() = npcSocials["npc_arthur"]?.hasDiscountPerk == true || mailbox.any { it.unlocksDiscount && it.claimed }
    val houseKitchenUnlocked: Boolean get() = houseTier >= 1
    val houseNurseryUnlocked: Boolean get() = houseTier >= 2
    val houseCellarUnlocked: Boolean get() = houseTier >= 3
    val clothingColdBonusC: Float
        get() {
            var c = 0f
            if ("coat_wool" in ownedTailorGearIds) c += 10f
            if ("gloves_wool" in ownedTailorGearIds) c += 5f
            return c
        }
    val clothingHeatCoolingC: Float
        get() = if ("hat_sun" in ownedTailorGearIds) 6f else 0f
    val armorReductionFraction: Float
        get() = when (armorTier) {
            1 -> 0.15f
            2 -> 0.30f
            3 -> 0.50f
            else -> 0f
        }
    val isClockPaused: Boolean
        get() = activeModal in setOf(
            HudModal.BAG, HudModal.CRAFT, HudModal.MARKET, HudModal.SETTINGS,
            HudModal.CLINIC_REPORT, HudModal.SMITHY, HudModal.CAVERN_ELEVATOR,
            HudModal.WORLD_MAP, HudModal.SMELTER, HudModal.FISHING,
            HudModal.LIVESTOCK, HudModal.ARTISAN_MACHINE,
            HudModal.NPC_DIALOGUE, HudModal.SOCIAL_DIRECTORY, HudModal.MAILBOX,
            HudModal.CARPENTRY, HudModal.TAILOR, HudModal.FESTIVAL,
            HudModal.CHEST, HudModal.SHIPPING_SUMMARY,
        )

    fun nodesForActiveZone(): List<WorldNode> = when (activeZone) {
        ZoneId.HOMESTEAD -> worldNodes
        ZoneId.CAVERN -> cavernNodes
        else -> explorationNodes[activeZone].orEmpty()
    }

    fun withActiveZoneNodes(updated: List<WorldNode>): GameStateSnapshot = when (activeZone) {
        ZoneId.HOMESTEAD -> copy(worldNodes = updated)
        ZoneId.CAVERN -> copy(cavernNodes = updated)
        else -> copy(explorationNodes = explorationNodes + (activeZone to updated))
    }

    fun distanceTo(x: Float, z: Float): Float {
        val dx = abs(playerX - x)
        val dz = abs(playerZ - z)
        return kotlin.math.sqrt(dx * dx + dz * dz)
    }
}

sealed interface GameUiState {
    data object Loading : GameUiState
    data class Active(val snapshot: GameStateSnapshot) : GameUiState
    data class Error(val message: String) : GameUiState
}
