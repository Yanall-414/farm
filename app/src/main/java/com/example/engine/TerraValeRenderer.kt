package com.example.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.domain.CameraMode
import com.example.domain.CavernBiome
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.TargetFpsMode
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class ImpactEvent(
    val x: Float, val y: Float, val z: Float,
    val r: Float, val g: Float, val b: Float,
    val count: Int = 14,
    val shake: Float = 0.14f,
)

class TerraValeRenderer(
    private val onFrameTick: (dtSec: Float) -> Unit,
    private val onFpsMeasured: (fps: Int) -> Unit,
) : GLSurfaceView.Renderer {

    private val shaders = ShaderPipeline()
    private val textures = ProceduralTextures()
    private val meshes = MeshRegistry()
    private val sceneDrawer = WorldSceneDrawer(shaders, textures, meshes)
    val cameraRig = HybridCameraRig()
    private val particles = ParticleSystem()

    @Volatile var snapshot: GameStateSnapshot = GameStateSnapshot()
    @Volatile var settings: GameSettings = GameSettings()

    private val pendingImpacts = ConcurrentLinkedQueue<ImpactEvent>()
    @Volatile private var toolSwingTimer = 0f

    private var lastNanoTime = 0L
    private var fpsAccumTime = 0f
    private var fpsFrameCount = 0
    private var elapsedSec = 0f
    private var walkCyclePhase = 0f

    private var viewportW = 1
    private var viewportH = 1

    private val projM = FloatArray(16)
    private val viewM = FloatArray(16)
    private val viewProjM = FloatArray(16)

    private val sunDir = FloatArray(3)
    private val sunColor = FloatArray(3)
    private val ambientColor = FloatArray(3)
    private val skyColor = FloatArray(3)
    private val fogColor = FloatArray(3)
    private val pLight0PosRad = FloatArray(4)
    private val pLight0Col = FloatArray(3)
    private val pLight1PosRad = FloatArray(4)
    private val pLight1Col = FloatArray(3)

    fun triggerToolSwing() {
        toolSwingTimer = 0.28f
    }

    fun queueImpact(event: ImpactEvent) {
        pendingImpacts.add(event)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        textures.init()
        shaders.init(settings.graphicsQuality.shadowMapSize)
        lastNanoTime = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        shaders.resizeHdrTarget(viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projM, 0, 48f, aspect, 0.15f, 280f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = if (lastNanoTime == 0L) 0.016f else (now - lastNanoTime) / 1_000_000_000f
        lastNanoTime = now
        val dt = rawDt.coerceIn(0.0005f, 0.1f)
        elapsedSec += dt

        val targetHz = settings.targetFpsMode.targetHz
        if (settings.targetFpsMode == TargetFpsMode.FPS_30 || settings.targetFpsMode == TargetFpsMode.FPS_60) {
            val minFrameNs = (1_000_000_000.0 / targetHz).toLong()
            val frameWorkNs = System.nanoTime() - now
            val sleepMs = (minFrameNs - frameWorkNs) / 1_000_000L
            if (sleepMs in 1..30) {
                try { Thread.sleep(sleepMs) } catch (_: InterruptedException) {}
            }
        }

        fpsAccumTime += rawDt
        fpsFrameCount++
        if (fpsAccumTime >= 0.5f) {
            val measured = (fpsFrameCount / fpsAccumTime).toInt().coerceAtLeast(1)
            onFpsMeasured(measured)
            fpsAccumTime = 0f
            fpsFrameCount = 0
        }

        onFrameTick(dt)
        val snap = snapshot
        val curSettings = settings
        val zone = snap.activeZone
        shaders.ensureShadowSize(curSettings.graphicsQuality.shadowMapSize)

        while (true) {
            val ev = pendingImpacts.poll() ?: break
            particles.emitBurst(ev.x, ev.y, ev.z, ev.r, ev.g, ev.b, (ev.count * curSettings.graphicsQuality.particleScale).toInt().coerceAtLeast(4))
            cameraRig.triggerMicroShake(ev.shake)
        }
        if (toolSwingTimer > 0f) toolSwingTimer = (toolSwingTimer - dt).coerceAtLeast(0f)
        walkCyclePhase = if (snap.isMoving) {
            walkCyclePhase + dt * (if (snap.isSprinting) 11.5f else 7.8f)
        } else {
            walkCyclePhase * 0.85f
        }

        val playerY = HomesteadWorld.terrainHeightAt(snap.playerX, snap.playerZ, zone)
        val campfires = snap.nodesForActiveZone()
            .filter { it.isActive && it.kind in setOf(NodeKind.CAMPFIRE, NodeKind.FURNACE, NodeKind.GARRICK_ANVIL) }
            .map { Triple(it.x, HomesteadWorld.terrainHeightAt(it.x, it.z, zone), it.z) }
        particles.update(
            dt = dt,
            campfirePositions = campfires,
            particleScale = curSettings.graphicsQuality.particleScale,
            weather = snap.time.weather,
            playerX = snap.playerX,
            playerY = playerY,
            playerZ = snap.playerZ,
            isCavern = zone == ZoneId.CAVERN,
        )

        cameraRig.update(dt, snap.playerX, playerY, snap.playerZ, snap.cameraMode, elapsedSec)
        updateAtmosphereAndLights(snap, campfires, playerY)

        Matrix.setLookAtM(
            viewM, 0,
            cameraRig.camPos[0], cameraRig.camPos[1], cameraRig.camPos[2],
            cameraRig.lookTarget[0], cameraRig.lookTarget[1], cameraRig.lookTarget[2],
            0f, 1f, 0f,
        )
        Matrix.multiplyMM(viewProjM, 0, projM, 0, viewM, 0)

        sceneDrawer.renderShadowPass(snap, sunDir, elapsedSec)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shaders.hdrFbo)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        GLES30.glClearColor(skyColor[0], skyColor[1], skyColor[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        sceneDrawer.renderWorldPass(
            snap = snap,
            playerY = playerY,
            viewProjM = viewProjM,
            camPos = cameraRig.camPos,
            sunDir = sunDir,
            sunColor = sunColor,
            ambientColor = ambientColor,
            fogColor = fogColor,
            pLight0PosRad = pLight0PosRad,
            pLight0Col = pLight0Col,
            pLight1PosRad = pLight1PosRad,
            pLight1Col = pLight1Col,
            elapsedSec = elapsedSec,
            walkCyclePhase = walkCyclePhase,
            toolSwingTimer = toolSwingTimer,
        )
        sceneDrawer.renderWaterPass(snap, viewProjM, cameraRig.camPos, sunDir, sunColor, skyColor, fogColor, elapsedSec)
        if (snap.cameraMode == CameraMode.GRID_MODE && zone == ZoneId.HOMESTEAD) {
            sceneDrawer.renderGridHighlights(snap)
        }
        sceneDrawer.renderParticlesPass(particles)

        renderPostFxPass(snap, curSettings)
    }

    private fun renderPostFxPass(snap: GameStateSnapshot, curSettings: GameSettings) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        shaders.postFxProgram.use()
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.hdrColorTex)
        GLES30.glUniform1i(shaders.postFxProgram.loc("uHdrTex"), 0)
        GLES30.glUniform2f(shaders.postFxProgram.loc("uTexelSize"), 1f / viewportW, 1f / viewportH)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uBloomEnabled"), if (curSettings.graphicsQuality.bloomEnabled) 1f else 0f)
        val dehydBlur = if (snap.vitals.isDehydrated) 1f else if (snap.vitals.isThirstLow) 0.25f else 0f
        val dangerVig = (1f - (snap.vitals.hp / 35f)).coerceIn(0f, 1f)
        val coldVig = if (snap.vitals.isFreezing) ((15f - snap.vitals.bodyTempC) / 10f).coerceIn(0.2f, 1f) else 0f
        GLES30.glUniform1f(shaders.postFxProgram.loc("uDehydrationBlur"), dehydBlur)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uDangerVignette"), dangerVig)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uColdVignette"), coldVig)
        shaders.drawFullscreenQuad()
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun updateAtmosphereAndLights(snap: GameStateSnapshot, campfires: List<Triple<Float, Float, Float>>, playerY: Float) {
        val zone = snap.activeZone
        val dayFactor = snap.time.daylightFactor()
        val m = snap.time.minuteOfDay % 1440f
        val sunArc = ((m - 360f) / 720f) * Math.PI.toFloat()
        val sx = cos(sunArc).coerceIn(-0.9f, 0.9f)
        val sy = sin(sunArc).coerceAtLeast(0.28f)
        val sz = 0.42f
        val len = sqrt(sx * sx + sy * sy + sz * sz)
        sunDir[0] = sx / len; sunDir[1] = sy / len; sunDir[2] = sz / len

        if (zone == ZoneId.CAVERN) {
            val biome = CavernBiome.forFloor(snap.cavernFloor)
            sunColor[0] = 0.16f; sunColor[1] = 0.16f; sunColor[2] = 0.22f
            ambientColor[0] = 0.14f + biome.fogR * 0.4f
            ambientColor[1] = 0.15f + biome.fogG * 0.4f
            ambientColor[2] = 0.20f + biome.fogB * 0.4f
            skyColor[0] = biome.fogR; skyColor[1] = biome.fogG; skyColor[2] = biome.fogB
            fogColor[0] = biome.fogR; fogColor[1] = biome.fogG; fogColor[2] = biome.fogB
        } else {
            val weatherScale = when (snap.time.weather) {
                WeatherType.RAINY, WeatherType.SNOW -> 0.75f
                WeatherType.THUNDERSTORM, WeatherType.BLIZZARD -> 0.56f
                WeatherType.HEATWAVE -> 1.12f
                else -> 1.0f
            }
            val warmSunset = if (m in 1060f..1220f || m in 340f..440f) 1.0f else 0f
            val heatTint = if (snap.time.weather == WeatherType.HEATWAVE) 0.16f else 0f
            val winterCool = if (snap.snowCoverAmount > 0.2f || zone == ZoneId.NORTHERN_PEAKS) 0.14f else 0f

            sunColor[0] = (0.35f + 0.85f * dayFactor + warmSunset * 0.28f + heatTint - winterCool) * weatherScale
            sunColor[1] = (0.38f + 0.72f * dayFactor - warmSunset * 0.08f) * weatherScale
            sunColor[2] = (0.58f + 0.50f * dayFactor - warmSunset * 0.25f + winterCool * 1.4f) * weatherScale

            ambientColor[0] = (0.14f + 0.28f * dayFactor) * weatherScale
            ambientColor[1] = (0.17f + 0.31f * dayFactor) * weatherScale
            ambientColor[2] = (0.26f + 0.29f * dayFactor + winterCool) * weatherScale

            skyColor[0] = (0.05f + 0.44f * dayFactor + warmSunset * 0.30f + heatTint * 0.6f) * weatherScale
            skyColor[1] = (0.07f + 0.62f * dayFactor + warmSunset * 0.08f) * weatherScale
            skyColor[2] = (0.16f + 0.72f * dayFactor - warmSunset * 0.14f + winterCool) * weatherScale

            if (zone == ZoneId.MISTY_WOODS) {
                fogColor[0] = skyColor[0] * 0.72f + 0.08f
                fogColor[1] = skyColor[1] * 0.82f + 0.14f
                fogColor[2] = skyColor[2] * 0.80f + 0.12f
            } else {
                fogColor[0] = skyColor[0] * 0.95f
                fogColor[1] = skyColor[1] * 0.96f
                fogColor[2] = skyColor[2] * 0.98f
            }
        }

        val nearestFire = campfires.minByOrNull { snap.distanceTo(it.first, it.third) }
        val flicker = 1f + sin(elapsedSec * 14f) * 0.09f + cos(elapsedSec * 23f) * 0.05f
        if (nearestFire != null) {
            pLight0PosRad[0] = nearestFire.first
            pLight0PosRad[1] = nearestFire.second + 0.65f
            pLight0PosRad[2] = nearestFire.third
            pLight0PosRad[3] = 10.5f * flicker
            pLight0Col[0] = 2.4f * flicker; pLight0Col[1] = 1.25f * flicker; pLight0Col[2] = 0.45f
        } else {
            pLight0PosRad[3] = 0f
        }

        if (snap.isLanternLit || dayFactor < 0.45f || zone == ZoneId.CAVERN) {
            pLight1PosRad[0] = snap.playerX
            pLight1PosRad[1] = playerY + 1.25f
            pLight1PosRad[2] = snap.playerZ
            pLight1PosRad[3] = when {
                snap.isLanternLit && zone == ZoneId.CAVERN -> 13.5f
                snap.isLanternLit -> 11.0f
                zone == ZoneId.CAVERN -> 6.5f
                else -> 5.0f
            }
            pLight1Col[0] = 1.8f; pLight1Col[1] = 1.25f; pLight1Col[2] = 0.55f
        } else {
            pLight1PosRad[3] = 0f
        }
    }

    fun release() {
        meshes.releaseAll()
        textures.release()
        shaders.release()
    }
}
