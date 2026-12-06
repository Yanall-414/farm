package com.example

import com.example.domain.GameStateSnapshot
import com.example.domain.ZoneId
import com.example.ecs.AnimationStateComponent
import com.example.ecs.EcsTickContext
import com.example.ecs.EcsWorld
import com.example.ecs.EventBus
import com.example.ecs.GameEvent
import com.example.ecs.MovementAndJumpSystem
import com.example.ecs.PhysicsJumpComponent
import com.example.ecs.SystemErrorBoundary
import com.example.ecs.TransformComponent
import com.example.engine.HybridCameraRig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EcsArchitectureTest {

    @Test
    fun `error boundary isolates failing systems and records health report`() {
        val bus = EventBus()
        val boundary = SystemErrorBoundary(bus)
        val receivedErrors = mutableListOf<GameEvent.SystemErrorEvent>()
        bus.subscribe<GameEvent.SystemErrorEvent> { receivedErrors += it }

        val ok = boundary.runSafely("CrashingFeatureSystem") {
            throw IllegalStateException("Simulated NullPointer/State failure")
        }
        assertFalse(ok)
        assertEquals(1, boundary.totalErrorCount())
        val reports = boundary.healthReports()
        assertEquals(1, reports.size)
        assertEquals("CrashingFeatureSystem", reports[0].systemName)
        assertEquals("Simulated NullPointer/State failure", reports[0].lastErrorMessage)

        bus.drainQueued(boundary)
        assertEquals(1, receivedErrors.size)
    }

    @Test
    fun `event bus isolates failing subscriber so healthy subscribers still receive events`() {
        val bus = EventBus()
        val boundary = SystemErrorBoundary(bus)
        var healthyCalled = false

        bus.subscribe<GameEvent.JumpRequestedEvent> {
            throw RuntimeException("Bad listener")
        }
        bus.subscribe<GameEvent.JumpRequestedEvent> {
            healthyCalled = true
        }

        bus.enqueue(GameEvent.JumpRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
        bus.drainQueued(boundary)

        assertTrue(healthyCalled)
        assertEquals(1, boundary.totalErrorCount())
    }

    @Test
    fun `movement and jump system applies jump velocity gravity and emits landing event`() {
        val world = EcsWorld()
        val bus = EventBus()
        val boundary = SystemErrorBoundary(bus)
        val movement = MovementAndJumpSystem(world, bus, boundary)
        var landedCount = 0
        bus.subscribe<GameEvent.JumpLandedEvent> { landedCount++ }

        var snap = GameStateSnapshot(activeZone = ZoneId.HOMESTEAD, playerX = -4f, playerZ = -6f)
        val ctx = EcsTickContext(snapshot = snap, world = world, eventBus = bus)

        // Request jump
        bus.enqueue(GameEvent.JumpRequestedEvent(EcsWorld.PLAYER_ENTITY_ID))
        bus.drainQueued(boundary)
        movement.update(ctx, 0.05f)
        bus.drainQueued(boundary)

        assertFalse(ctx.snapshot.isGrounded)
        assertTrue(ctx.snapshot.playerVerticalY > 0.1f)
        val phys = world.get<PhysicsJumpComponent>(EcsWorld.PLAYER_ENTITY_ID)
        assertNotNull(phys)
        assertFalse(phys!!.grounded)

        // Step forward until gravity returns player to ground (~0.7s total)
        repeat(24) {
            movement.update(ctx, 0.04f)
            bus.drainQueued(boundary)
        }

        assertTrue(ctx.snapshot.isGrounded)
        assertEquals(0f, ctx.snapshot.playerVerticalY, 0.001f)
        assertEquals(1, landedCount)
        assertNotNull(world.get<AnimationStateComponent>(EcsWorld.PLAYER_ENTITY_ID))
        assertNotNull(world.get<TransformComponent>(EcsWorld.PLAYER_ENTITY_ID))
    }

    @Test
    fun `hybrid camera rig applies inertial orbit decay and pinch zoom bounds`() {
        val rig = HybridCameraRig()
        val startYaw = rig.yawDeg
        rig.addOrbitDrag(45f, 6f)
        assertEquals(6f, rig.pitchOffsetDeg, 0.01f)
        rig.update(0.05f, 0f, 0f, 0f, com.example.domain.CameraMode.ORBIT, 1f)
        // Inertia advances yaw beyond the immediate 45deg drag
        assertTrue(rig.yawDeg > startYaw + 45f)

        rig.adjustZoomMultiplier(5f)
        assertEquals(0.68f, rig.zoomFactor, 0.001f)
        rig.adjustZoomMultiplier(0.1f)
        assertEquals(1.55f, rig.zoomFactor, 0.001f)
    }

    @Test
    fun `camera mode remains free 360 orbit even when farming tools are equipped`() {
        val processor = com.example.simulation.HomesteadActionProcessor(
            inventoryManager = com.example.simulation.InventoryManager(),
            vitalsManager = com.example.simulation.VitalsManager(),
            timeManager = com.example.simulation.TimeManager(),
        )
        val slotsWithHoe = MutableList(30) { com.example.domain.InventorySlot(it) }.apply {
            this[0] = com.example.domain.InventorySlot(0, "hoe_primitive", 1)
        }
        val snapWithHoe = GameStateSnapshot(
            activeZone = ZoneId.HOMESTEAD,
            slots = slotsWithHoe,
            activeHotbarIndex = 0, // hoe_primitive (triggersGridMode = true)
        )
        assertEquals(true, snapWithHoe.selectedItemDef?.triggersGridMode)
        val derived = processor.recalculateDerived(snapWithHoe)
        assertEquals(com.example.domain.CameraMode.ORBIT, derived.cameraMode)

        val rig = HybridCameraRig()
        rig.addOrbitDrag(380f, 5f)
        assertEquals(45f, rig.yawDeg, 0.01f)
        rig.addOrbitDrag(-90f, -10f)
        assertEquals(315f, rig.yawDeg, 0.01f)
    }

    @Test
    fun `camera supports full vertical and diagonal rotation without terrain clipping`() {
        val rig = HybridCameraRig()
        // Diagonal up-right drag: yaw decreases & pitch decreases (looks upward)
        rig.addOrbitDrag(-30f, -45f)
        rig.update(0.05f, 0f, 0f, 0f, com.example.domain.CameraMode.ORBIT, 1f) { _, _ -> 0f }
        assertTrue(rig.pitchOffsetDeg < -45f)
        assertTrue(rig.camPos[1] >= 0.35f) // stays above ground
        assertTrue(rig.lookTarget[1] > rig.camPos[1]) // camera tilts upward to look at sky/canopy

        // Diagonal down-left drag: yaw increases & pitch increases (overhead view)
        rig.addOrbitDrag(45f, 110f)
        rig.update(0.05f, 0f, 0f, 0f, com.example.domain.CameraMode.ORBIT, 1f) { _, _ -> 0f }
        assertEquals(HybridCameraRig.MAX_PITCH_OFFSET_DEG, rig.pitchOffsetDeg, 0.01f)
        assertTrue(rig.camPos[1] > 5.5f)
    }
}
