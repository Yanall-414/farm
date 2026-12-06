package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.CavernBiome
import com.example.domain.ExplorationCatalog
import com.example.domain.GameStateSnapshot
import com.example.domain.MonsterEntity
import com.example.domain.MonsterKind
import com.example.domain.NodeKind
import com.example.domain.ProjectileArrow
import com.example.domain.ToolType
import com.example.domain.WorldNode
import com.example.domain.ZoneId
import com.example.engine.ImpactEvent
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class CavernFloorLayout(
    val floor: Int,
    val nodes: List<WorldNode>,
    val monsters: List<MonsterEntity>,
)

class CavernManager(
    private val inventoryManager: InventoryManager,
) {
    private var nextArrowId = 1L

    fun generateFloor(floor: Int, absDay: Int): CavernFloorLayout {
        val f = floor.coerceIn(1, 60)
        val rng = Random(f * 1009 + absDay * 37)
        val nodes = mutableListOf<WorldNode>()

        // Exit ladder back to Northern Peaks
        nodes += WorldNode("cave_exit_$f", NodeKind.PORTAL_GATE, 0f, -13.5f, 999, 999, portalTarget = "NORTHERN_PEAKS")
        if (f == 1 || f % 5 == 0) {
            nodes += WorldNode("cave_pool_$f", NodeKind.FISHING_SPOT, 8.5f, -7.5f, 999, 999, 1.0f, portalTarget = "CAVERN_POOL")
        }

        val rockCount = 14 + rng.nextInt(5)
        for (i in 0 until rockCount) {
            val rx = (rng.nextFloat() - 0.5f) * 24f
            val rz = -7f + rng.nextFloat() * 19f
            val oreVariant = rollOreForFloor(f, rng)
            val hp = when (oreVariant) {
                "iridium_ore" -> 7
                "gold_ore", "diamond", "emerald", "ruby" -> 5
                "silver_ore", "amethyst", "topaz" -> 4
                "iron_ore", "aquamarine" -> 3
                else -> 2
            }
            nodes += WorldNode(
                id = "crock_${f}_$i",
                kind = NodeKind.CAVE_ROCK,
                x = rx,
                z = rz,
                hp = hp,
                maxHp = hp,
                scale = 0.85f + rng.nextFloat() * 0.45f,
                oreVariant = oreVariant,
            )
        }

        val monsterCount = (3 + f / 18).coerceAtMost(6)
        val monsters = (0 until monsterCount).map { i ->
            val kind = rollMonsterForFloor(f, rng)
            val arch = ExplorationCatalog.monsters[kind]!!
            MonsterEntity(
                id = "mon_${f}_$i",
                kind = kind,
                x = (rng.nextFloat() - 0.5f) * 20f,
                z = -3f + rng.nextFloat() * 14f,
                yawDeg = rng.nextFloat() * 360f,
                hp = arch.maxHp,
                maxHp = arch.maxHp,
            )
        }
        return CavernFloorLayout(f, nodes, monsters)
    }

    private fun rollOreForFloor(floor: Int, rng: Random): String {
        val r = rng.nextFloat()
        return when (CavernBiome.forFloor(floor)) {
            CavernBiome.COPPER_CLAY -> when {
                r < 0.30f -> "copper_ore"
                r < 0.46f -> "coal"
                r < 0.58f -> "quartz"
                else -> "stone"
            }
            CavernBiome.IRON_ICE -> when {
                r < 0.32f -> "iron_ore"
                r < 0.52f -> "coal"
                r < 0.62f -> "aquamarine"
                else -> "stone"
            }
            CavernBiome.SILVER_CRYSTAL -> when {
                r < 0.32f -> "silver_ore"
                r < 0.44f -> "amethyst"
                r < 0.56f -> "topaz"
                r < 0.70f -> "coal"
                else -> "stone"
            }
            CavernBiome.GOLD_LAVA -> when {
                floor >= 55 && r < 0.18f -> "iridium_ore"
                r < 0.36f -> "gold_ore"
                r < 0.46f -> "ruby"
                r < 0.56f -> "emerald"
                r < 0.64f -> "diamond"
                else -> "stone"
            }
        }
    }

    private fun rollMonsterForFloor(floor: Int, rng: Random): MonsterKind {
        val pool = when (CavernBiome.forFloor(floor)) {
            CavernBiome.COPPER_CLAY -> listOf(MonsterKind.GREEN_SLIME, MonsterKind.CAVE_BUG)
            CavernBiome.IRON_ICE -> listOf(MonsterKind.ICE_BAT, MonsterKind.SKELETON, MonsterKind.BLUE_SLIME)
            CavernBiome.SILVER_CRYSTAL -> listOf(MonsterKind.SHADOW_GHOST, MonsterKind.FIRE_BAT, MonsterKind.STONE_GOLEM)
            CavernBiome.GOLD_LAVA -> listOf(MonsterKind.MINI_DRAGON, MonsterKind.CAVE_MUMMY, MonsterKind.GOLDEN_SLIME)
        }
        return pool[rng.nextInt(pool.size)]
    }

    fun cycleLockOn(snap: GameStateSnapshot): GameStateSnapshot {
        val alive = snap.activeMonsters.filter { it.isAlive }
        if (alive.isEmpty()) return snap.copy(lockOnTargetId = null, statusBanner = "No hostile targets nearby")
        val sorted = alive.sortedBy { snap.distanceTo(it.x, it.z) }
        val next = if (snap.lockOnTargetId == null) {
            sorted.firstOrNull()
        } else {
            val idx = sorted.indexOfFirst { it.id == snap.lockOnTargetId }
            if (idx < 0) sorted.firstOrNull() else sorted.getOrNull(idx + 1)
        }
        val label = next?.let { ExplorationCatalog.monsters[it.kind]?.name ?: it.kind.name }
        return snap.copy(
            lockOnTargetId = next?.id,
            statusBanner = if (label != null) "Locked onto $label" else "Lock-On Cleared",
        )
    }

    fun executeWeaponAttack(snap: GameStateSnapshot, recalculate: (GameStateSnapshot) -> GameStateSnapshot): ActionOutcome? {
        val def = snap.selectedItemDef ?: return null
        if (def.toolType == ToolType.BOW) {
            val arrowCount = inventoryManager.countItem(snap.slots, "arrow")
            if (arrowCount <= 0) {
                return ActionOutcome(snap.copy(statusBanner = "Out of Arrows! Craft or buy at Garrick's Smithy."), bannerDurationSec = 2.4f)
            }
            val (nextSlots, _) = inventoryManager.removeItem(snap.slots, "arrow", 1)
            val lockMon = snap.activeMonsters.firstOrNull { it.isAlive && it.id == snap.lockOnTargetId }
            val nearestWild = if (lockMon == null && snap.wildlife.any { it.isAlive }) {
                snap.wildlife.filter { it.isAlive && snap.distanceTo(it.x, it.z) <= 14f }.minByOrNull { snap.distanceTo(it.x, it.z) }
            } else null
            val aimYawRad = when {
                lockMon != null -> atan2((lockMon.x - snap.playerX).toDouble(), (lockMon.z - snap.playerZ).toDouble())
                nearestWild != null -> atan2((nearestWild.x - snap.playerX).toDouble(), (nearestWild.z - snap.playerZ).toDouble())
                else -> Math.toRadians(snap.playerYawDeg.toDouble())
            }
            val spd = 16.5f
            val dmg = Random.nextInt(def.weaponMinDmg, def.weaponMaxDmg + 1)
            val arrow = ProjectileArrow(
                id = nextArrowId++,
                x = snap.playerX + sin(aimYawRad).toFloat() * 0.6f,
                y = ZoneWorldBuilder.terrainHeightAt(snap.activeZone, snap.playerX, snap.playerZ) + 1.15f,
                z = snap.playerZ + cos(aimYawRad).toFloat() * 0.6f,
                vx = sin(aimYawRad).toFloat() * spd,
                vz = cos(aimYawRad).toFloat() * spd,
                damage = dmg,
            )
            return ActionOutcome(
                snapshot = recalculate(snap.copy(slots = nextSlots, activeArrows = snap.activeArrows + arrow)),
                cues = listOf(AudioCue.UI_TAP to true),
                triggerSwing = true,
            )
        }

        if (def.toolType != ToolType.WEAPON) return null
        val hitRange = def.weaponRange
        val lockMon = snap.activeMonsters.firstOrNull { it.isAlive && it.id == snap.lockOnTargetId }
        val targets = snap.activeMonsters.filter { m ->
            m.isAlive && snap.distanceTo(m.x, m.z) <= hitRange &&
                (def.id == "sword_sun" || lockMon == null || m.id == lockMon.id || snap.distanceTo(m.x, m.z) <= 2.2f)
        }
        if (targets.isEmpty()) {
            return ActionOutcome(snap, cues = listOf(AudioCue.HOE_TILL to false), triggerSwing = true)
        }

        var workingSlots = snap.slots
        var workingNodes = snap.cavernNodes
        val popups = mutableListOf<WorldPopupEffect>()
        val targetIds = targets.map { it.id }.toSet()
        var firstHit: MonsterEntity? = null

        val updatedMonsters = snap.activeMonsters.map { m ->
            if (m.id !in targetIds) m
            else {
                firstHit = firstHit ?: m
                val dmg = Random.nextInt(def.weaponMinDmg, def.weaponMaxDmg + 1)
                val newHp = (m.hp - dmg).coerceAtLeast(0)
                popups += WorldPopupEffect(m.x, 1.4f, m.z, "-$dmg", 0xFFF06458)
                if (newHp == 0) {
                    val arch = ExplorationCatalog.monsters[m.kind]
                    arch?.lootTable?.forEach { (itemId, qty) ->
                        val res = inventoryManager.addItem(workingSlots, itemId, qty)
                        if (res.second) {
                            workingSlots = res.first
                            popups += WorldPopupEffect(m.x, 1.85f, m.z, "+$qty ${itemId.replace('_', ' ')}", 0xFFE9AE38)
                        }
                    }
                    if (snap.cavernFloor < 60 && workingNodes.none { it.kind == NodeKind.CAVE_LADDER } && Random.nextFloat() < 0.45f) {
                        workingNodes = workingNodes + WorldNode("ladder_${snap.cavernFloor}", NodeKind.CAVE_LADDER, m.x, m.z, 999, 999)
                        popups += WorldPopupEffect(m.x, 2.2f, m.z, "Ladder Revealed!", 0xFF5CE08E)
                    }
                }
                m.copy(hp = newHp, hitFlashSec = 0.22f)
            }
        }
        val clearLock = updatedMonsters.none { it.id == snap.lockOnTargetId && it.isAlive }
        val fx = firstHit?.x ?: snap.playerX
        val fz = firstHit?.z ?: snap.playerZ
        return ActionOutcome(
            snapshot = recalculate(
                snap.copy(
                    slots = workingSlots,
                    cavernNodes = workingNodes,
                    activeMonsters = updatedMonsters,
                    lockOnTargetId = if (clearLock) null else snap.lockOnTargetId,
                )
            ),
            spatialCue = Triple(AudioCue.MONSTER_HIT, fx, fz),
            impact = ImpactEvent(fx, 0.9f, fz, 0.96f, 0.35f, 0.35f, 16, 0.18f),
            popups = popups,
            triggerSwing = true,
        )
    }

    data class CombatTickResult(
        val monsters: List<MonsterEntity>,
        val arrows: List<ProjectileArrow>,
        val cavernNodes: List<WorldNode>,
        val slots: List<com.example.domain.InventorySlot>,
        val playerDamageTaken: Float,
        val popups: List<WorldPopupEffect>,
        val hitCue: Triple<AudioCue, Float, Float>?,
        val wildlife: List<com.example.domain.WildCreatureEntity> = emptyList(),
    )

    fun tickCombatAndProjectiles(snap: GameStateSnapshot, dtSec: Float): CombatTickResult {
        if (snap.activeZone != ZoneId.CAVERN) {
            return CombatTickResult(snap.activeMonsters, emptyList(), snap.cavernNodes, snap.slots, 0f, emptyList(), null, snap.wildlife)
        }
        var workingSlots = snap.slots
        var workingNodes = snap.cavernNodes
        val popups = mutableListOf<WorldPopupEffect>()
        var hitCue: Triple<AudioCue, Float, Float>? = null

        val survivingMonsters = snap.activeMonsters.map { m ->
            if (!m.isAlive) m else {
                val nextFlash = (m.hitFlashSec - dtSec).coerceAtLeast(0f)
                val nextCd = (m.attackCooldownSec - dtSec).coerceAtLeast(0f)
                m.copy(hitFlashSec = nextFlash, attackCooldownSec = nextCd)
            }
        }.toMutableList()

        // Arrow projectile updates
        val remainingArrows = mutableListOf<ProjectileArrow>()
        for (arr in snap.activeArrows) {
            val nx = arr.x + arr.vx * dtSec
            val nz = arr.z + arr.vz * dtSec
            val nl = arr.lifeSec - dtSec
            if (nl <= 0f || nx !in -15.5f..15.5f || nz !in -15.5f..15.5f) continue

            val hitIdx = survivingMonsters.indexOfFirst { m ->
                m.isAlive && hypot(m.x - nx, m.z - nz) <= 0.85f
            }
            if (hitIdx >= 0) {
                val m = survivingMonsters[hitIdx]
                val newHp = (m.hp - arr.damage).coerceAtLeast(0)
                popups += WorldPopupEffect(m.x, 1.4f, m.z, "-${arr.damage}", 0xFFF06458)
                hitCue = Triple(AudioCue.MONSTER_HIT, m.x, m.z)
                if (newHp == 0) {
                    ExplorationCatalog.monsters[m.kind]?.lootTable?.forEach { (id, qty) ->
                        val res = inventoryManager.addItem(workingSlots, id, qty)
                        if (res.second) workingSlots = res.first
                    }
                    if (snap.cavernFloor < 60 && workingNodes.none { it.kind == NodeKind.CAVE_LADDER } && Random.nextFloat() < 0.45f) {
                        workingNodes = workingNodes + WorldNode("ladder_${snap.cavernFloor}", NodeKind.CAVE_LADDER, m.x, m.z, 999, 999)
                    }
                }
                survivingMonsters[hitIdx] = m.copy(hp = newHp, hitFlashSec = 0.22f)
            } else {
                remainingArrows += arr.copy(x = nx, z = nz, lifeSec = nl)
            }
        }

        // Monster chase & melee attack
        var dmgTaken = 0f
        for (i in survivingMonsters.indices) {
            val m = survivingMonsters[i]
            if (!m.isAlive) continue
            val arch = ExplorationCatalog.monsters[m.kind] ?: continue
            val dx = snap.playerX - m.x
            val dz = snap.playerZ - m.z
            val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            if (dist <= arch.aggroRange) {
                val yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                if (dist > 1.35f) {
                    val mx = (m.x + (dx / dist) * arch.moveSpeed * dtSec).coerceIn(-14.5f, 14.5f)
                    val mz = (m.z + (dz / dist) * arch.moveSpeed * dtSec).coerceIn(-14.5f, 14.5f)
                    survivingMonsters[i] = m.copy(x = mx, z = mz, yawDeg = yaw)
                } else if (m.attackCooldownSec <= 0f) {
                    val mitigated = arch.attackDamage * (1f - snap.armorReductionFraction)
                    dmgTaken += mitigated
                    popups += WorldPopupEffect(snap.playerX, 1.9f, snap.playerZ, "-${mitigated.toInt()} HP", 0xFFFF453A)
                    hitCue = Triple(AudioCue.MONSTER_HIT, m.x, m.z)
                    survivingMonsters[i] = m.copy(yawDeg = yaw, attackCooldownSec = 1.45f)
                }
            }
        }

        return CombatTickResult(survivingMonsters, remainingArrows, workingNodes, workingSlots, dmgTaken, popups, hitCue)
    }

    private fun hypot(dx: Float, dz: Float): Float = sqrt(dx * dx + dz * dz)
}
