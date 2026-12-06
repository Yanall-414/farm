package com.example.engine

import android.opengl.GLES30
import com.example.domain.GrassDensity
import com.example.domain.Season
import com.example.domain.ZoneId
import com.example.simulation.HomesteadWorld
import com.example.simulation.ZoneWorldBuilder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * GPU-instanced 3D cross-blade meadow grass renderer using glDrawElementsInstanced.
 * Generates deterministic per-zone tuft buffers skipping buildings, roads, water, and tilled farm soil.
 */
internal class InstancedGrassRenderer {

    private class ZoneGrassBuffer(
        val vao: Int,
        val instanceVbo: Int,
        val maxInstances: Int,
    )

    private var bladeVbo = 0
    private var bladeIbo = 0
    private var bladeIndexCount = 0
    private val zoneBuffers = HashMap<ZoneId, ZoneGrassBuffer>(4)

    fun init() {
        val tuft = buildGrassTuftMesh()
        bladeIndexCount = tuft.indices.size
        val bufs = IntArray(2)
        GLES30.glGenBuffers(2, bufs, 0)
        bladeVbo = bufs[0]
        bladeIbo = bufs[1]

        val vBuf = ByteBuffer.allocateDirect(tuft.vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(tuft.vertices); position(0)
            }
        val iBuf = ByteBuffer.allocateDirect(tuft.indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(tuft.indices); position(0)
            }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, bladeVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, tuft.vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, bladeIbo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, tuft.indices.size * 2, iBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)

        for (zone in listOf(ZoneId.HOMESTEAD, ZoneId.WILLOW_TOWN, ZoneId.MISTY_WOODS, ZoneId.NORTHERN_PEAKS)) {
            zoneBuffers[zone] = buildZoneBuffer(zone)
        }
    }

    fun drawZoneGrass(
        zone: ZoneId,
        season: Season,
        density: GrassDensity,
        shaders: ShaderPipeline,
        viewProjM: FloatArray,
        lightMvpM: FloatArray,
        camPos: FloatArray,
        sunDir: FloatArray,
        sunColor: FloatArray,
        ambientColor: FloatArray,
        fogColor: FloatArray,
        fogDensity: Float,
        windTime: Float,
        windStrength: Float,
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        snowAmount: Float,
        rainWetness: Float,
        lightningFlash: Float,
    ) {
        if (density == GrassDensity.OFF || zone == ZoneId.CAVERN) return
        val zb = zoneBuffers[zone] ?: return
        val count = (zb.maxInstances * density.multiplier).toInt().coerceAtLeast(0)
        if (count == 0) return

        val p = shaders.grassProgram
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjM, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightMvp"), 1, false, lightMvpM, 0)
        GLES30.glUniform1f(p.loc("uWindTime"), windTime)
        GLES30.glUniform1f(p.loc("uWindStrength"), windStrength)
        GLES30.glUniform3f(p.loc("uPlayerPos"), playerX, playerY, playerZ)
        GLES30.glUniform3fv(p.loc("uCameraPos"), 1, camPos, 0)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(p.loc("uAmbientColor"), 1, ambientColor, 0)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, fogColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform1f(p.loc("uSnowAmount"), snowAmount)
        GLES30.glUniform1f(p.loc("uRainWetness"), rainWetness)
        GLES30.glUniform1f(p.loc("uLightningFlash"), lightningFlash)

        val (rootCol, tipCol) = grassPalette(zone, season)
        GLES30.glUniform3f(p.loc("uRootColor"), rootCol.first, rootCol.second, rootCol.third)
        GLES30.glUniform3f(p.loc("uTipColor"), tipCol.first, tipCol.second, tipCol.third)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shaders.shadowDepthTex)
        GLES30.glUniform1i(p.loc("uShadowMap"), 1)
        GLES30.glUniform2f(p.loc("uShadowTexelSize"), 1f / shaders.shadowSize, 1f / shaders.shadowSize)

        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glBindVertexArray(zb.vao)
        GLES30.glDrawElementsInstanced(GLES30.GL_TRIANGLES, bladeIndexCount, GLES30.GL_UNSIGNED_SHORT, 0, count)
        GLES30.glBindVertexArray(0)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun buildZoneBuffer(zone: ZoneId): ZoneGrassBuffer {
        val rawInstances = ArrayList<Float>(12000)
        val step = when (zone) {
            ZoneId.MISTY_WOODS, ZoneId.HOMESTEAD -> 0.88f
            else -> 1.12f
        }
        val limit = 29.0f
        var gz = -limit
        var rowIdx = 0
        while (gz <= limit) {
            var gx = -limit
            var colIdx = 0
            while (gx <= limit) {
                val h1 = hash2d(colIdx, rowIdx, zone.ordinal * 31 + 7)
                val h2 = hash2d(colIdx + 97, rowIdx + 53, zone.ordinal * 19 + 3)
                val wx = gx + (h1 - 0.5f) * step * 0.85f
                val wz = gz + (h2 - 0.5f) * step * 0.85f
                if (isGrassAllowed(zone, wx, wz)) {
                    val wy = HomesteadWorld.terrainHeightAt(wx, wz, zone)
                    val scale = 0.72f + hash2d(colIdx * 3, rowIdx * 5, 11) * 0.56f
                    val colorVar = hash2d(colIdx * 7 + 13, rowIdx * 11 + 29, zone.ordinal * 41 + 5)
                    rawInstances += wx
                    rawInstances += wy - 0.02f
                    rawInstances += wz
                    rawInstances += scale
                    rawInstances += colorVar
                }
                gx += step
                colIdx++
            }
            gz += step
            rowIdx++
        }

        // Deterministic pseudo-shuffle so slicing count for STANDARD vs DENSE lowers density uniformly
        val total = rawInstances.size / 5
        val order = IntArray(total) { it }
        for (i in total - 1 downTo 1) {
            val j = (hash2d(i, zone.ordinal, 911) * (i + 1)).toInt().coerceIn(0, i)
            val tmp = order[i]; order[i] = order[j]; order[j] = tmp
        }
        val shuffled = FloatArray(rawInstances.size)
        for (i in 0 until total) {
            val src = order[i] * 5
            val dst = i * 5
            shuffled[dst] = rawInstances[src]
            shuffled[dst + 1] = rawInstances[src + 1]
            shuffled[dst + 2] = rawInstances[src + 2]
            shuffled[dst + 3] = rawInstances[src + 3]
            shuffled[dst + 4] = rawInstances[src + 4]
        }

        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        val vao = vaos[0]
        val instVbo = vbos[0]

        val iBuf = ByteBuffer.allocateDirect(shuffled.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(shuffled); position(0)
            }

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, bladeVbo)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, bladeIbo)
        val stride = 9 * 4
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2); GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glEnableVertexAttribArray(3); GLES30.glVertexAttribPointer(3, 1, GLES30.GL_FLOAT, false, stride, 8 * 4)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, shuffled.size * 4, iBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(4)
        GLES30.glVertexAttribPointer(4, 4, GLES30.GL_FLOAT, false, 20, 0)
        GLES30.glVertexAttribDivisor(4, 1)
        GLES30.glEnableVertexAttribArray(5)
        GLES30.glVertexAttribPointer(5, 1, GLES30.GL_FLOAT, false, 20, 16)
        GLES30.glVertexAttribDivisor(5, 1)

        GLES30.glBindVertexArray(0)
        return ZoneGrassBuffer(vao, instVbo, total)
    }

    private fun isGrassAllowed(zone: ZoneId, x: Float, z: Float): Boolean = when (zone) {
        ZoneId.HOMESTEAD -> {
            val nearRiver = x >= HomesteadWorld.RIVER_CENTER_X - HomesteadWorld.RIVER_HALF_WIDTH - 1.4f
            val nearFarmhouse = x in -8.8f..0.8f && z in -13.5f..-4.2f
            val inFarmPlot = x in -7.8f..6.2f && z in -5.2f..6.4f
            val nearGreenhouse = x in -15.5f..-6.5f && z in -0.5f..7.8f
            val nearRanch = z < -14.2f && x < 7.2f
            val nearWell = abs(x - HomesteadWorld.WELL_X) < 1.8f && abs(z - HomesteadWorld.WELL_Z) < 1.8f
            !(nearRiver || nearFarmhouse || inFarmPlot || nearGreenhouse || nearRanch || nearWell)
        }
        ZoneId.WILLOW_TOWN -> {
            val inPlaza = abs(x) < 8.6f && abs(z) < 8.6f
            val nearOcean = z < -18.2f
            val nearShop = (x in -18f..-8f && z in 7.5f..14.5f) ||
                (x in 7f..17f && z in 7f..14f) ||
                (x in -19f..-8f && z in -14f..-7f) ||
                (x in 7.5f..18.5f && z in -14f..-7f) ||
                (x in -7.2f..2.2f && z in 12f..19f) ||
                (x in -23f..-15f && z in -1f..5f)
            !(inPlaza || nearOcean || nearShop)
        }
        ZoneId.MISTY_WOODS -> {
            val inTemple = abs(x) < 4.4f && z in 5.2f..13.8f
            val inStream = x > 15.8f
            !(inTemple || inStream)
        }
        ZoneId.NORTHERN_PEAKS -> {
            val hotSpring = abs(x - ZoneWorldBuilder.HOT_SPRING_X) < 5.5f && abs(z - ZoneWorldBuilder.HOT_SPRING_Z) < 5.5f
            val mtnLake = abs(x - ZoneWorldBuilder.MOUNTAIN_LAKE_X) < 6.0f && abs(z - ZoneWorldBuilder.MOUNTAIN_LAKE_Z) < 6.0f
            !(hotSpring || mtnLake)
        }
        ZoneId.CAVERN -> false
    }

    private fun buildGrassTuftMesh(): MeshData {
        tempVertIdx = 0
        val acc = MeshGeometryAccumulator()
        val bladeCount = 3
        val halfW = 0.095f
        val midH = 0.22f
        val tipH = 0.44f
        for (i in 0 until bladeCount) {
            val ang = (i.toFloat() / bladeCount) * Math.PI.toFloat()
            val c = cos(ang); val s = sin(ang)
            val nx = -s; val nz = c
            val lean = (i - 1) * 0.05f
            val baseL = accVertex(acc, -halfW * c, 0f, -halfW * s, nx, 0.2f, nz, 0f, 1f, 0f)
            val baseR = accVertex(acc, halfW * c, 0f, halfW * s, nx, 0.2f, nz, 1f, 1f, 0f)
            val midL = accVertex(acc, -halfW * 0.6f * c + nx * 0.03f, midH, -halfW * 0.6f * s + nz * 0.03f, nx, 0.4f, nz, 0f, 0.5f, 0.45f)
            val midR = accVertex(acc, halfW * 0.6f * c + nx * 0.03f, midH, halfW * 0.6f * s + nz * 0.03f, nx, 0.4f, nz, 1f, 0.5f, 0.45f)
            val tip = accVertex(acc, nx * (0.08f + lean), tipH, nz * (0.08f + lean), nx * 0.4f, 0.9f, nz * 0.4f, 0.5f, 0f, 1.0f)

            acc.pushTriangle(baseL, baseR, midR)
            acc.pushTriangle(baseL, midR, midL)
            acc.pushTriangle(midL, midR, tip)
        }
        return acc.build()
    }

    private var tempVertIdx = 0
    private fun accVertex(
        acc: MeshGeometryAccumulator,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float, w: Float,
    ): Short {
        acc.pushVertex(x, y, z, nx, ny, nz, u, v, w)
        return (tempVertIdx++).toShort()
    }

    private fun grassPalette(zone: ZoneId, season: Season): Pair<Triple<Float, Float, Float>, Triple<Float, Float, Float>> =
        when (zone) {
            ZoneId.MISTY_WOODS -> Triple(0.10f, 0.26f, 0.14f) to Triple(0.24f, 0.52f, 0.28f)
            ZoneId.NORTHERN_PEAKS -> Triple(0.22f, 0.30f, 0.24f) to Triple(0.46f, 0.56f, 0.42f)
            else -> when (season) {
                Season.SPRING -> Triple(0.16f, 0.34f, 0.12f) to Triple(0.36f, 0.68f, 0.26f)
                Season.SUMMER -> Triple(0.18f, 0.36f, 0.10f) to Triple(0.44f, 0.68f, 0.22f)
                Season.AUTUMN -> Triple(0.34f, 0.24f, 0.10f) to Triple(0.70f, 0.48f, 0.18f)
                Season.WINTER -> Triple(0.26f, 0.30f, 0.28f) to Triple(0.50f, 0.54f, 0.50f)
            }
        }

    private fun hash2d(x: Int, y: Int, seed: Int): Float {
        var n = x * 374761393 + y * 668265263 + seed * 1442695041
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff) / 2147483647f
    }

    fun release() {
        if (bladeVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(bladeVbo), 0)
        if (bladeIbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(bladeIbo), 0)
        zoneBuffers.values.forEach {
            GLES30.glDeleteVertexArrays(1, intArrayOf(it.vao), 0)
            GLES30.glDeleteBuffers(1, intArrayOf(it.instanceVbo), 0)
        }
        zoneBuffers.clear()
        bladeVbo = 0; bladeIbo = 0
    }
}
