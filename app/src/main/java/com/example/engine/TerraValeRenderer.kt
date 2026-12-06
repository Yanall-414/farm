package com.example.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.domain.CameraMode
import com.example.domain.CavernBiome
import com.example.domain.FloatingIndicator
import com.example.domain.GameSettings
import com.example.domain.GameStateSnapshot
import com.example.domain.NodeKind
import com.example.domain.ProjectedIndicator
import com.example.domain.TargetFpsMode
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.pow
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
    private val onProjectedIndicators: (List<ProjectedIndicator>) -> Unit = {},
) : GLSurfaceView.Renderer {

    private val shaders = ShaderPipeline()
    private val textures = ProceduralTextures()
    private val meshes = MeshRegistry()
    private val grassRenderer = InstancedGrassRenderer()
    private val sceneDrawer = WorldSceneDrawer(shaders, textures, meshes)
    val cameraRig = HybridCameraRig()
    private val particles = ParticleSystem()

    @Volatile var snapshot: GameStateSnapshot = GameStateSnapshot()
    @Volatile var settings: GameSettings = GameSettings()
    @Volatile var floatingIndicators: List<FloatingIndicator> = emptyList()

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
    private val invProjM = FloatArray(16)
    private val invViewM = FloatArray(16)
    private val scratchVec = FloatArray(4)
    private val scratchRes = FloatArray(4)

    private val sunDir = FloatArray(3)
    private val sunColor = FloatArray(3)
    private val ambientColor = FloatArray(3)
    private val skyZenith = FloatArray(3)
    private val skyHorizon = FloatArray(3)
    private val fogColor = FloatArray(3)
    private val pLight0PosRad = FloatArray(4)
    private val pLight0Col = FloatArray(3)
    private val pLight1PosRad = FloatArray(4)
    private val pLight1Col = FloatArray(3)

    private var nightAmount = 0f
    private var rainWetness = 0f
    private var lightningFlash = 0f
    private var sunScreenX = 0.5f
    private var sunScreenY = 0.7f
    private var sunVisible = 0f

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
        grassRenderer.init()
        lastNanoTime = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        shaders.resizeHdrTarget(viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projM, 0, 48f, aspect, 0.15f, 280f)
        Matrix.invertM(invProjM, 0, projM, 0)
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
        if (fpsAccumTime >= 0.75f) {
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
        updateAtmosphereAndLights(snap, curSettings, campfires, playerY)

        Matrix.setLookAtM(
            viewM, 0,
            cameraRig.camPos[0], cameraRig.camPos[1], cameraRig.camPos[2],
            cameraRig.lookTarget[0], cameraRig.lookTarget[1], cameraRig.lookTarget[2],
            0f, 1f, 0f,
        )
        Matrix.invertM(invViewM, 0, viewM, 0)
        Matrix.multiplyMM(viewProjM, 0, projM, 0, viewM, 0)
        updateSunScreenProjection(snap)
        projectIndicators()

        sceneDrawer.renderShadowPass(snap, sunDir, elapsedSec)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shaders.hdrFbo)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        GLES30.glClearColor(skyHorizon[0], skyHorizon[1], skyHorizon[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        renderSkyPass(snap, curSettings)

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
            rainWetness = rainWetness,
            lightningFlash = lightningFlash,
        )

        val windAmp = if (zone == ZoneId.CAVERN) 0f else if (snap.time.weather == WeatherType.WINDY || snap.time.weather == WeatherType.BLIZZARD) 0.14f else 0.055f
        grassRenderer.drawZoneGrass(
            zone = zone,
            season = snap.time.season,
            density = curSettings.grassDensity,
            shaders = shaders,
            viewProjM = viewProjM,
            lightMvpM = sceneDrawer.lightMvpM,
            camPos = cameraRig.camPos,
            sunDir = sunDir,
            sunColor = sunColor,
            ambientColor = ambientColor,
            fogColor = fogColor,
            fogDensity = sceneDrawer.computeFogDensity(snap),
            windTime = elapsedSec,
            windStrength = windAmp,
            playerX = snap.playerX,
            playerY = playerY,
            playerZ = snap.playerZ,
            snowAmount = sceneDrawer.computeSnowBlend(snap),
            rainWetness = rainWetness,
            lightningFlash = lightningFlash,
        )

        shaders.copySceneDepthForSampling()
        sceneDrawer.renderWaterPass(
            snap = snap,
            viewProjM = viewProjM,
            camPos = cameraRig.camPos,
            sunDir = sunDir,
            sunColor = sunColor,
            skyColor = skyZenith,
            fogColor = fogColor,
            elapsedSec = elapsedSec,
            reflectionsEnabled = curSettings.waterReflectionsEnabled,
            rainWetness = rainWetness,
        )
        if (snap.cameraMode == CameraMode.GRID_MODE && zone == ZoneId.HOMESTEAD) {
            sceneDrawer.renderGridHighlights(snap)
        }
        sceneDrawer.renderParticlesPass(particles)

        renderBloomAndPostFxPass(snap, curSettings)
    }

    private fun renderSkyPass(snap: GameStateSnapshot, curSettings: GameSettings) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)
        val p = shaders.skyProgram
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uInvProj"), 1, false, invProjM, 0)
        GLES30.glUniformMatrix4fv(p.loc("uInvView"), 1, false, invViewM, 0)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(p.loc("uSkyZenith"), 1, skyZenith, 0)
        GLES30.glUniform3fv(p.loc("uSkyHorizon"), 1, skyHorizon, 0)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, fogColor, 0)
        GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
        GLES30.glUniform1f(p.loc("uNightAmount"), nightAmount)
        GLES30.glUniform1f(p.loc("uCloudsEnabled"), if (curSettings.dynamicCloudsEnabled) 1f else 0f)
        val cloudDensity = when (snap.time.weather) {
            WeatherType.THUNDERSTORM, WeatherType.BLIZZARD -> 0.92f
            WeatherType.RAINY, WeatherType.SNOW, WeatherType.CLOUDY -> 0.70f
            else -> 0.34f
        }
        GLES30.glUniform1f(p.loc("uCloudDensity"), cloudDensity)
        GLES30.glUniform1f(p.loc("uLightningFlash"), lightningFlash)
        GLES30.glUniform1f(p.loc("uIsCavern"), if (snap.activeZone == ZoneId.CAVERN) 1f else 0f)
        shaders.drawFullscreenQuad()
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun updateSunScreenProjection(snap: GameStateSnapshot) {
        if (snap.activeZone == ZoneId.CAVERN || sunDir[1] < 0.05f) {
            sunVisible = 0f
            return
        }
        scratchVec[0] = cameraRig.camPos[0] + sunDir[0] * 120f
        scratchVec[1] = cameraRig.camPos[1] + sunDir[1] * 120f
        scratchVec[2] = cameraRig.camPos[2] + sunDir[2] * 120f
        scratchVec[3] = 1f
        Matrix.multiplyMV(scratchRes, 0, viewProjM, 0, scratchVec, 0)
        val w = scratchRes[3]
        if (w <= 0.1f) {
            sunVisible = 0f
            return
        }
        val ndcX = scratchRes[0] / w
        val ndcY = scratchRes[1] / w
        sunScreenX = (ndcX * 0.5f + 0.5f)
        sunScreenY = (ndcY * 0.5f + 0.5f)
        val edgeFade = (1f - (maxOf(kotlin.math.abs(ndcX), kotlin.math.abs(ndcY)) - 0.85f).coerceAtLeast(0f) * 2.2f).coerceIn(0f, 1f)
        val weatherFade = if (snap.time.weather in setOf(WeatherType.THUNDERSTORM, WeatherType.BLIZZARD)) 0.25f else 1.0f
        sunVisible = (1f - nightAmount) * edgeFade * weatherFade
    }

    private fun projectIndicators() {
        val list = floatingIndicators
        if (list.isEmpty()) {
            onProjectedIndicators(emptyList())
            return
        }
        val out = ArrayList<ProjectedIndicator>(list.size)
        for (ind in list) {
            scratchVec[0] = ind.worldX
            scratchVec[1] = ind.worldY + ind.ageSec * 0.75f
            scratchVec[2] = ind.worldZ
            scratchVec[3] = 1f
            Matrix.multiplyMV(scratchRes, 0, viewProjM, 0, scratchVec, 0)
            val w = scratchRes[3]
            if (w > 0.1f) {
                val ndcX = scratchRes[0] / w
                val ndcY = scratchRes[1] / w
                val sx = (ndcX * 0.5f + 0.5f).coerceIn(0.06f, 0.94f)
                val sy = (0.5f - ndcY * 0.5f).coerceIn(0.10f, 0.88f)
                val alpha = (1f - (ind.ageSec / 1.85f)).coerceIn(0f, 1f)
                if (alpha > 0.02f) {
                    out += ProjectedIndicator(ind.id, sx, sy, ind.text, ind.colorArgb, alpha)
                }
            }
        }
        onProjectedIndicators(out)
    }

    private fun renderBloomAndPostFxPass(snap: GameStateSnapshot, curSettings: GameSettings) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        val useSsao = curSettings.ssaoAndBloomEnabled
        val useRays = curSettings.volumetricRaysEnabled && snap.activeZone != ZoneId.CAVERN
        val useBloom = curSettings.ssaoAndBloomEnabled && shaders.brightFbo != 0

        if ((useSsao || useRays) && shaders.ssaoFbo != 0) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shaders.ssaoFbo)
            GLES30.glViewport(0, 0, shaders.ssaoWidth, shaders.ssaoHeight)
            val sp = shaders.ssaoRaysProgram
            sp.use()
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.depthCopyTex)
            GLES30.glUniform1i(sp.loc("uDepthTex"), 0)
            GLES30.glUniform2f(sp.loc("uTexelSize"), 1f / shaders.ssaoWidth, 1f / shaders.ssaoHeight)
            GLES30.glUniform2f(sp.loc("uSunScreenPos"), sunScreenX, sunScreenY)
            GLES30.glUniform1f(sp.loc("uSunVisible"), sunVisible)
            GLES30.glUniform1f(sp.loc("uSsaoEnabled"), if (useSsao) 1f else 0f)
            GLES30.glUniform1f(sp.loc("uRaysEnabled"), if (useRays) 1f else 0f)
            GLES30.glUniform1f(sp.loc("uNearPlane"), 0.15f)
            GLES30.glUniform1f(sp.loc("uFarPlane"), 280f)
            shaders.drawFullscreenQuad()
        }

        if (useBloom) {
            val bw = shaders.bloomWidth
            val bh = shaders.bloomHeight
            GLES30.glViewport(0, 0, bw, bh)

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shaders.brightFbo)
            shaders.bloomExtractProgram.use()
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.hdrColorTex)
            GLES30.glUniform1i(shaders.bloomExtractProgram.loc("uHdrTex"), 0)
            shaders.drawFullscreenQuad()

            shaders.blurProgram.use()
            val uInput = shaders.blurProgram.loc("uInputTex")
            val uDir = shaders.blurProgram.loc("uDirection")
            GLES30.glUniform1i(uInput, 0)

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shaders.blurFboA)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.brightTex)
            GLES30.glUniform2f(uDir, 1.45f / bw, 0f)
            shaders.drawFullscreenQuad()

            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shaders.blurFboB)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.blurTexA)
            GLES30.glUniform2f(uDir, 0f, 1.45f / bh)
            shaders.drawFullscreenQuad()
        }

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        shaders.postFxProgram.use()
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.hdrColorTex)
        GLES30.glUniform1i(shaders.postFxProgram.loc("uHdrTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.blurTexB)
        GLES30.glUniform1i(shaders.postFxProgram.loc("uBloomTex"), 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.ssaoTex)
        GLES30.glUniform1i(shaders.postFxProgram.loc("uSsaoRaysTex"), 2)

        GLES30.glUniform2f(shaders.postFxProgram.loc("uTexelSize"), 1f / viewportW, 1f / viewportH)
        GLES30.glUniform3fv(shaders.postFxProgram.loc("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uBloomEnabled"), if (useBloom) 1f else 0f)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uSsaoEnabled"), if (useSsao) 1f else 0f)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uRaysEnabled"), if (useRays) 1f else 0f)
        val dehydBlur = if (snap.vitals.isDehydrated) 1f else if (snap.vitals.isThirstLow) 0.25f else 0f
        val dangerVig = (1f - (snap.vitals.hp / 35f)).coerceIn(0f, 1f)
        val coldVig = if (snap.vitals.isFreezing) ((15f - snap.vitals.bodyTempC) / 10f).coerceIn(0.2f, 1f) else 0f
        GLES30.glUniform1f(shaders.postFxProgram.loc("uDehydrationBlur"), dehydBlur)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uDangerVignette"), dangerVig)
        GLES30.glUniform1f(shaders.postFxProgram.loc("uColdVignette"), coldVig)
        shaders.drawFullscreenQuad()
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun updateAtmosphereAndLights(
        snap: GameStateSnapshot,
        curSettings: GameSettings,
        campfires: List<Triple<Float, Float, Float>>,
        playerY: Float,
    ) {
        val zone = snap.activeZone
        val dayFactor = snap.time.daylightFactor()
        nightAmount = (1f - (dayFactor - 0.08f) / 0.92f).coerceIn(0f, 1f)
        val m = snap.time.minuteOfDay % 1440f
        val sunArc = ((m - 360f) / 720f) * Math.PI.toFloat()
        val sx = cos(sunArc).coerceIn(-0.92f, 0.92f)
        val sy = sin(sunArc).coerceAtLeast(0.24f)
        val sz = 0.44f
        val len = sqrt(sx * sx + sy * sy + sz * sz)
        sunDir[0] = sx / len; sunDir[1] = sy / len; sunDir[2] = sz / len

        val isWetWeather = snap.time.weather == WeatherType.RAINY || snap.time.weather == WeatherType.THUNDERSTORM
        rainWetness = if (zone != ZoneId.CAVERN && curSettings.rainShaderEnabled && isWetWeather) {
            if (snap.time.weather == WeatherType.THUNDERSTORM) 1.0f else 0.78f
        } else 0f

        lightningFlash = if (zone != ZoneId.CAVERN && curSettings.rainShaderEnabled && snap.time.weather == WeatherType.THUNDERSTORM) {
            val cycle = (elapsedSec % 11.5f)
            if (cycle < 0.22f) sin((cycle / 0.22f) * Math.PI.toFloat()).pow(2f) * 1.15f else 0f
        } else 0f

        if (zone == ZoneId.CAVERN) {
            val biome = CavernBiome.forFloor(snap.cavernFloor)
            sunColor[0] = 0.16f; sunColor[1] = 0.16f; sunColor[2] = 0.22f
            ambientColor[0] = 0.14f + biome.fogR * 0.4f
            ambientColor[1] = 0.15f + biome.fogG * 0.4f
            ambientColor[2] = 0.20f + biome.fogB * 0.4f
            skyZenith[0] = biome.fogR; skyZenith[1] = biome.fogG; skyZenith[2] = biome.fogB
            skyHorizon[0] = biome.fogR; skyHorizon[1] = biome.fogG; skyHorizon[2] = biome.fogB
            fogColor[0] = biome.fogR; fogColor[1] = biome.fogG; fogColor[2] = biome.fogB
        } else {
            val weatherScale = when (snap.time.weather) {
                WeatherType.RAINY, WeatherType.SNOW -> 0.74f
                WeatherType.THUNDERSTORM, WeatherType.BLIZZARD -> 0.54f
                WeatherType.HEATWAVE -> 1.12f
                else -> 1.0f
            }
            val warmSunset = if (m in 1050f..1225f || m in 330f..450f) 1.0f else 0f
            val heatTint = if (snap.time.weather == WeatherType.HEATWAVE) 0.16f else 0f
            val winterCool = if (snap.snowCoverAmount > 0.2f || zone == ZoneId.NORTHERN_PEAKS) 0.14f else 0f

            sunColor[0] = (0.32f + 0.88f * dayFactor + warmSunset * 0.30f + heatTint - winterCool) * weatherScale
            sunColor[1] = (0.36f + 0.74f * dayFactor - warmSunset * 0.08f) * weatherScale
            sunColor[2] = (0.56f + 0.52f * dayFactor - warmSunset * 0.26f + winterCool * 1.4f) * weatherScale

            ambientColor[0] = (0.14f + 0.28f * dayFactor) * weatherScale
            ambientColor[1] = (0.17f + 0.31f * dayFactor) * weatherScale
            ambientColor[2] = (0.26f + 0.30f * dayFactor + winterCool) * weatherScale

            skyZenith[0] = (0.04f + 0.22f * dayFactor + warmSunset * 0.16f) * weatherScale
            skyZenith[1] = (0.07f + 0.46f * dayFactor - warmSunset * 0.05f) * weatherScale
            skyZenith[2] = (0.18f + 0.76f * dayFactor - warmSunset * 0.12f + winterCool) * weatherScale

            skyHorizon[0] = (0.08f + 0.52f * dayFactor + warmSunset * 0.36f + heatTint * 0.5f) * weatherScale
            skyHorizon[1] = (0.10f + 0.66f * dayFactor + warmSunset * 0.12f) * weatherScale
            skyHorizon[2] = (0.19f + 0.72f * dayFactor - warmSunset * 0.16f + winterCool) * weatherScale

            if (zone == ZoneId.MISTY_WOODS) {
                fogColor[0] = skyHorizon[0] * 0.70f + 0.08f
                fogColor[1] = skyHorizon[1] * 0.82f + 0.14f
                fogColor[2] = skyHorizon[2] * 0.80f + 0.12f
            } else {
                fogColor[0] = skyHorizon[0] * 0.94f
                fogColor[1] = skyHorizon[1] * 0.95f
                fogColor[2] = skyHorizon[2] * 0.98f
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
        grassRenderer.release()
        textures.release()
        shaders.release()
    }
}
