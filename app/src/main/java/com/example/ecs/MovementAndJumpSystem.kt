package com.example.ecs

import com.example.domain.AudioCue
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Resolves camera-relative joystick movement, world collisions, jump impulse/gravity physics,
 * and idle/walk/jump animation blending inside PhysicsJumpComponent and AnimationStateComponent.
 */
class MovementAndJumpSystem(
    private val world: EcsWorld,
    private val eventBus: EventBus,
    private val errorBoundary: SystemErrorBoundary,
) : EcsSystem {
    override val name: String = "MovementAndJumpSystem"

    private var footstepAccum = 0f
    private var physics = PhysicsJumpComponent()
    private var anim = AnimationStateComponent()

    private val unsubscribers = mutableListOf<() -> Unit>()

    init {
        unsubscribers += eventBus.subscribe<GameEvent.JumpRequestedEvent> { ev ->
            errorBoundary.runSafely(name) {
                if (ev.entityId == EcsWorld.PLAYER_ENTITY_ID && physics.grounded && physics.jumpCooldownSec <= 0f) {
                    physics = physics.copy(
                        vy = 6.2f,
                        grounded = false,
                        jumpCooldownSec = 0.25f,
                    )
                    anim = anim.copy(jumpAirBlend = 1f)
                    eventBus.enqueue(GameEvent.AudioCueEvent(AudioCue.UI_TAP, withHaptic = true))
                }
            }
        }
        unsubscribers += eventBus.subscribe<GameEvent.ToolSwingEvent> { ev ->
            errorBoundary.runSafely(name) {
                if (ev.entityId == EcsWorld.PLAYER_ENTITY_ID) {
                    anim = anim.copy(
                        swingTimerSec = ev.durationSec.coerceIn(0.20f, 0.70f),
                        swingKind = if (ev.isSword) SwingKind.SWORD else SwingKind.TOOL,
                    )
                }
            }
        }
    }

    override fun update(ctx: EcsTickContext, dtSec: Float) {
        val snap = ctx.snapshot
        val mag = sqrt(ctx.joyX * ctx.joyX + ctx.joyY * ctx.joyY)
        val moving = mag > 0.08f
        val actuallySprinting = moving && (ctx.isSprintHeld || snap.isSprinting) && snap.vitals.stamina > 1f

        var nextX = snap.playerX
        var nextZ = snap.playerZ
        var nextYaw = snap.playerYawDeg

        if (moving) {
            val speed = 4.2f * snap.speedMultiplier * (if (actuallySprinting) 1.25f else 1f)
            val camRad = Math.toRadians(ctx.cameraYawDeg.toDouble())
            val worldMoveX = sin(camRad).toFloat() * (-ctx.joyY) + cos(camRad).toFloat() * ctx.joyX
            val worldMoveZ = cos(camRad).toFloat() * (-ctx.joyY) + (-sin(camRad).toFloat()) * ctx.joyX
            val mLen = sqrt(worldMoveX * worldMoveX + worldMoveZ * worldMoveZ).coerceAtLeast(0.001f)
            val dirX = worldMoveX / mLen
            val dirZ = worldMoveZ / mLen
            val resolved = HomesteadWorld.resolveCollision(
                targetX = snap.playerX + dirX * speed * dtSec,
                targetZ = snap.playerZ + dirZ * speed * dtSec,
                nodes = snap.nodesForActiveZone(),
                farmTiles = snap.farmTiles,
                fruitTrees = snap.fruitTrees,
                zone = snap.activeZone,
                greenhouseRestored = snap.greenhouseRestored,
            )
            nextX = resolved.first
            nextZ = resolved.second
            nextYaw = Math.toDegrees(atan2(dirX.toDouble(), dirZ.toDouble())).toFloat()

            if (physics.grounded) {
                footstepAccum += dtSec * (if (actuallySprinting) 1.45f else 1.0f)
                if (footstepAccum >= 0.40f) {
                    footstepAccum = 0f
                    val cue = if (snap.activeZone == ZoneId.WILLOW_TOWN || snap.activeZone == ZoneId.CAVERN) {
                        AudioCue.FOOTSTEP_STONE
                    } else {
                        AudioCue.FOOTSTEP_GRASS
                    }
                    eventBus.enqueue(GameEvent.AudioCueEvent(cue))
                }
            }
        }

        // Jump physics step
        val cooldown = (physics.jumpCooldownSec - dtSec).coerceAtLeast(0f)
        var vy = physics.vy
        var vertY = physics.verticalY
        var grounded = physics.grounded
        val groundY = HomesteadWorld.terrainHeightAt(nextX, nextZ, snap.activeZone)

        if (!grounded || vy > 0f) {
            vy -= 18.5f * dtSec
            vertY += vy * dtSec
            if (vertY <= 0f) {
                vertY = 0f
                vy = 0f
                if (!grounded) {
                    grounded = true
                    val landCue = if (snap.activeZone == ZoneId.WILLOW_TOWN || snap.activeZone == ZoneId.CAVERN) {
                        AudioCue.FOOTSTEP_STONE
                    } else {
                        AudioCue.FOOTSTEP_GRASS
                    }
                    eventBus.enqueue(GameEvent.AudioCueEvent(landCue, withHaptic = false))
                    eventBus.enqueue(
                        GameEvent.JumpLandedEvent(EcsWorld.PLAYER_ENTITY_ID, nextX, groundY, nextZ, snap.activeZone)
                    )
                    ctx.pendingImpacts += com.example.engine.ImpactEvent(
                        x = nextX, y = groundY + 0.08f, z = nextZ,
                        r = 0.72f, g = 0.66f, b = 0.52f, count = 8, shake = 0.05f,
                    )
                }
            }
        }
        physics = PhysicsJumpComponent(vy = vy, verticalY = vertY, grounded = grounded, jumpCooldownSec = cooldown)

        // Animation state step
        val nextSwingTimer = (anim.swingTimerSec - dtSec).coerceAtLeast(0f)
        val nextSwingKind = if (nextSwingTimer > 0f) anim.swingKind else SwingKind.NONE
        val targetAir = if (grounded) 0f else 1f
        anim = anim.copy(
            walkPhase = anim.walkPhase + if (moving) dtSec * (if (actuallySprinting) 11f else 7.5f) else 0f,
            breathPhase = anim.breathPhase + dtSec * 2.1f,
            swingTimerSec = nextSwingTimer,
            swingKind = nextSwingKind,
            jumpAirBlend = anim.jumpAirBlend + (targetAir - anim.jumpAirBlend) * (dtSec * 12f).coerceAtMost(1f),
        )

        world.ensureEntity(EcsWorld.PLAYER_ENTITY_ID, "player")
        world.setComponent(EcsWorld.PLAYER_ENTITY_ID, TransformComponent(nextX, groundY + vertY, nextZ, nextYaw, 1f))
        world.setComponent(EcsWorld.PLAYER_ENTITY_ID, physics)
        world.setComponent(EcsWorld.PLAYER_ENTITY_ID, anim)

        ctx.snapshot = snap.copy(
            playerX = nextX,
            playerZ = nextZ,
            playerYawDeg = nextYaw,
            playerVerticalY = vertY,
            isGrounded = grounded,
            isMoving = moving,
            isSprinting = actuallySprinting,
        )
        if (moving) {
            eventBus.enqueue(GameEvent.PlayerMovedEvent(nextX, groundY + vertY, nextZ, nextYaw, actuallySprinting, snap.activeZone))
        }
    }

    fun resetPhysics() {
        physics = PhysicsJumpComponent()
    }

    fun release() {
        unsubscribers.forEach { it() }
        unsubscribers.clear()
    }
}
