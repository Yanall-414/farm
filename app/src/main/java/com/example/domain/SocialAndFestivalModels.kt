package com.example.domain

enum class CraftCategory(val displayName: String) {
    ALL("All"),
    SURVIVAL("Survival"),
    FARM_TECH("Farm Tech"),
    ARTISAN("Artisan"),
    COOKING("Cooking"),
}

enum class NpcRole(val displayName: String, val accentHex: Long) {
    SHOPKEEPER("Merchant", 0xFF3E9C66),
    BLACKSMITH("Blacksmith", 0xFF8C97A4),
    CARPENTER("Carpenter", 0xFFD28F4A),
    TAILOR("Tailor", 0xFFE67FB3),
    HEALER("Clinic Healer", 0xFFE85A5A),
    CHEF("Tavern Keeper", 0xFFE9AE38),
    VILLAGER("Townsfolk", 0xFF6BA6D6),
    ELDER("Elder", 0xFFB59CF2),
}

data class ScheduleStop(
    val startMinute: Float,
    val zone: ZoneId,
    val x: Float,
    val z: Float,
    val yawDeg: Float = 0f,
    val activity: String = "",
)

data class NpcDefinition(
    val id: String,
    val name: String,
    val title: String,
    val role: NpcRole,
    val homeZone: ZoneId,
    val lovedItemIds: Set<String>,
    val likedItemIds: Set<String>,
    val dislikedItemIds: Set<String>,
    val dailyLines: List<String>,
    val milestone2Title: String,
    val milestone2GiftItemId: String,
    val schedule: List<ScheduleStop>,
)

data class NpcSocialState(
    val npcId: String,
    val points: Int = 0, // 0..2500 (250 per heart -> 10 hearts)
    val giftsThisWeek: Int = 0,
    val talkedToday: Boolean = false,
    val giftedToday: Boolean = false,
    val mailClaimedTier: Int = 0, // 0, 2, 4, 6, 8, 10
) {
    val hearts: Int get() = (points / 250).coerceIn(0, 10)
    val hasDiscountPerk: Boolean get() = hearts >= 6
}

data class NpcRuntimePose(
    val npcId: String,
    val zone: ZoneId,
    val x: Float,
    val z: Float,
    val yawDeg: Float,
    val activity: String,
)

data class MailMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val title: String,
    val body: String,
    val attachedItemId: String? = null,
    val attachedQty: Int = 0,
    val attachedGold: Int = 0,
    val unlocksDiscount: Boolean = false,
    val read: Boolean = false,
    val claimed: Boolean = false,
    val receivedAbsDay: Int = 1,
)

data class ChestContainer(
    val nodeId: String,
    val label: String = "Wooden Chest",
    val slots: List<InventorySlot> = List(20) { InventorySlot(slotIndex = it) },
)

data class HouseUpgradeSpec(
    val tier: Int, // 1=Kitchen, 2=Nursery, 3=Cellar
    val name: String,
    val goldCost: Int,
    val woodQty: Int,
    val hardwoodQty: Int,
    val stoneBrickQty: Int,
    val description: String,
)

data class ShippingLineItem(
    val itemId: String,
    val name: String,
    val quantity: Int,
    val quality: CropQuality = CropQuality.NORMAL,
    val unitPrice: Int,
) {
    val subtotalGold: Int get() = quantity * unitPrice
}

data class ShippingSummary(
    val dayNumber: Int,
    val season: Season,
    val year: Int,
    val items: List<ShippingLineItem>,
    val totalGold: Int,
)

enum class FestivalKind(
    val season: Season,
    val day: Int,
    val title: String,
    val summary: String,
) {
    FLOWER_EGG(Season.SPRING, 13, "Flower & Egg Festival", "Gather hidden painted eggs across Willow Town in 45s & buy Strawberry Seeds!"),
    BEACH_LUAU(Season.SUMMER, 11, "Beach Luau", "Add a prized ingredient to the communal soup cauldron for valley-wide friendship!"),
    HARVEST_FAIR(Season.AUTUMN, 16, "Autumn Harvest Fair", "Display up to 9 top items for the Governor's Prize & earn Festival Tokens!"),
    WINTER_STAR(Season.WINTER, 25, "Feast of the Winter Star", "Share a heartfelt gift with your Secret Villager to celebrate Winter!"),
}

data class EggHuntNode(
    val id: String,
    val x: Float,
    val z: Float,
    val collected: Boolean = false,
)

data class FestivalActiveState(
    val kind: FestivalKind,
    val completedToday: Boolean = false,
    val eggHuntRunning: Boolean = false,
    val eggHuntTimeLeftSec: Float = 0f,
    val eggsCollected: Int = 0,
    val eggTargets: List<EggHuntNode> = emptyList(),
    val luauSubmittedItemId: String? = null,
    val luauVerdict: String = "",
    val fairEntries: List<ShippingLineItem> = emptyList(),
    val fairJudgedScore: Int = 0,
    val winterSecretNpcId: String = "npc_clara",
    val winterGiftSent: Boolean = false,
)

data class ProjectedIndicator(
    val id: Long,
    val screenX: Float, // normalized 0..1
    val screenY: Float, // normalized 0..1
    val text: String,
    val colorArgb: Long,
    val alpha: Float,
)

data class MonsterEntity(
    val id: String,
    val kind: MonsterKind,
    val x: Float,
    val z: Float,
    val yawDeg: Float = 0f,
    val hp: Int,
    val maxHp: Int,
    val attackCooldownSec: Float = 0f,
    val hitFlashSec: Float = 0f,
) {
    val isAlive: Boolean get() = hp > 0
}

data class ProjectileArrow(
    val id: Long,
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vz: Float,
    val damage: Int,
    val lifeSec: Float = 1.6f,
)

data class ToolUpgradeJob(
    val toolType: ToolType,
    val targetTier: ToolTier,
    val completeAbsDay: Int,
)

data class ActiveSmelter(
    val nodeId: String,
    val recipeId: String,
    val outputItemId: String,
    val startTotalGameMinutes: Float,
    val durationGameMinutes: Float,
) {
    fun isReady(nowTotalGameMinutes: Float): Boolean =
        nowTotalGameMinutes >= startTotalGameMinutes + durationGameMinutes
}

data class LostItemEntry(val itemId: String, val quantity: Int, val recoveryCostGold: Int)

data class ClinicIncidentReport(
    val title: String, val summary: String, val goldLost: Int, val recoveredNote: String,
)
