package com.example.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates deterministic 256x256 multi-octave procedural PBR textures & matching Sobel normal maps:
 * 0: Lush organic meadow grass weave (+ normalTextureIds[0])
 * 1: Tilled & loamy farm soil ridges (+ normalTextureIds[1])
 * 2: Hand-planed weathered timber planks (+ normalTextureIds[2])
 * 3: Layered chiseled field stone strata (+ normalTextureIds[3])
 * 4: Water ripple foam pattern
 */
class ProceduralTextures {
    val textureIds = IntArray(5)
    val normalTextureIds = IntArray(4)

    companion object {
        private const val TEX_SIZE = 256
        private const val TEX_MASK = TEX_SIZE - 1
    }

    fun init() {
        GLES30.glGenTextures(5, textureIds, 0)
        GLES30.glGenTextures(4, normalTextureIds, 0)

        val grassH = buildGrassHeights()
        val soilH = buildSoilHeights()
        val timberH = buildTimberHeights()
        val stoneH = buildStoneHeights()

        uploadTexture(textureIds[0], colorizeHeights(grassH) { h, x, y ->
            val blade = sin(x * 0.24f + y * 0.14f) * 0.06f + cos(x * 0.55f - y * 0.35f) * 0.04f
            val clover = if (fbmInt(x / 6, y / 6) > 0.72f) 0.06f else 0f
            val l = (0.74f + h * 0.22f + blade + clover).coerceIn(0f, 1f)
            Triple((l * 208).toInt(), (l * 255).toInt(), (l * 192).toInt())
        })
        uploadTexture(normalTextureIds[0], sobelNormalBytes(grassH, strength = 2.4f))

        uploadTexture(textureIds[1], colorizeHeights(soilH) { h, x, y ->
            val pebble = if (hash(x / 3, y / 3) > 0.88f) 0.07f else 0f
            val l = (0.64f + h * 0.32f + pebble).coerceIn(0.30f, 1f)
            Triple((l * 242).toInt(), (l * 218).toInt(), (l * 192).toInt())
        })
        uploadTexture(normalTextureIds[1], sobelNormalBytes(soilH, strength = 3.6f))

        uploadTexture(textureIds[2], colorizeHeights(timberH) { h, x, y ->
            val seam = if (y % 64 == 0 || y % 64 == 1) 0.52f else 1.0f
            val plankShift = (hash(0, y / 64) - 0.5f) * 0.08f
            val nail = if ((y % 64 == 14 || y % 64 == 50) && (x % 128 in 10..13)) 0.62f else 1.0f
            val l = ((0.74f + h * 0.22f + plankShift) * seam * nail).coerceIn(0.25f, 1f)
            Triple((l * 255).toInt(), (l * 234).toInt(), (l * 206).toInt())
        })
        uploadTexture(normalTextureIds[2], sobelNormalBytes(timberH, strength = 2.9f))

        uploadTexture(textureIds[3], colorizeHeights(stoneH) { h, x, y ->
            val moss = if (fbmInt(x / 8, y / 8) > 0.76f) 0.06f else 0f
            val l = (0.65f + h * 0.33f).coerceIn(0.28f, 1f)
            Triple(((l - moss * 0.5f) * 252).toInt(), ((l + moss * 0.6f) * 255).toInt(), ((l - moss * 0.3f) * 250).toInt())
        })
        uploadTexture(normalTextureIds[3], sobelNormalBytes(stoneH, strength = 3.8f))

        uploadTexture(textureIds[4], generateFoamBytes())
    }

    private fun uploadTexture(texId: Int, rgba: ByteArray) {
        val buf = ByteBuffer.allocateDirect(rgba.size).apply {
            put(rgba)
            position(0)
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, TEX_SIZE, TEX_SIZE, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf,
        )
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
    }

    private fun hash(x: Int, y: Int): Float {
        var n = (x and TEX_MASK) * 374761393 + (y and TEX_MASK) * 668265263
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff) / 2147483647f
    }

    private fun fbmInt(x: Int, y: Int): Float =
        hash(x / 4, y / 4) * 0.55f + hash(x / 2, y / 2) * 0.30f + hash(x, y) * 0.15f

    private fun buildGrassHeights(): FloatArray {
        val h = FloatArray(TEX_SIZE * TEX_SIZE)
        for (y in 0 until TEX_SIZE) {
            for (x in 0 until TEX_SIZE) {
                val macro = fbmInt(x / 4, y / 4) * 0.45f
                val micro = hash(x / 2, y / 2) * 0.22f + hash(x, y) * 0.12f
                val blade = (sin(x * 0.28f + y * 0.16f) * 0.5f + 0.5f) * 0.21f
                h[y * TEX_SIZE + x] = (macro + micro + blade).coerceIn(0f, 1f)
            }
        }
        return h
    }

    private fun buildSoilHeights(): FloatArray {
        val h = FloatArray(TEX_SIZE * TEX_SIZE)
        for (y in 0 until TEX_SIZE) {
            val furrow = sin(y * 0.1963f) * 0.36f + 0.50f
            for (x in 0 until TEX_SIZE) {
                val clod = fbmInt(x / 3, y / 3) * 0.22f
                val grit = (hash(x, y) - 0.5f) * 0.24f
                h[y * TEX_SIZE + x] = (furrow + clod - 0.11f + grit).coerceIn(0f, 1f)
            }
        }
        return h
    }

    private fun buildTimberHeights(): FloatArray {
        val h = FloatArray(TEX_SIZE * TEX_SIZE)
        for (y in 0 until TEX_SIZE) {
            val groove = if (y % 64 < 2) 0.04f else 0.52f
            for (x in 0 until TEX_SIZE) {
                val warp = sin(x * 0.06f + (y / 64) * 2.1f) * 2.6f
                val grain = sin(y * 0.34f + warp) * 0.24f
                val fine = (hash(x / 2, y) - 0.5f) * 0.14f
                h[y * TEX_SIZE + x] = (groove + grain + fine).coerceIn(0f, 1f)
            }
        }
        return h
    }

    private fun buildStoneHeights(): FloatArray {
        val h = FloatArray(TEX_SIZE * TEX_SIZE)
        for (y in 0 until TEX_SIZE) {
            for (x in 0 until TEX_SIZE) {
                val block = hash(x / 16, y / 16) * 0.42f + hash(x / 8, y / 8) * 0.22f
                val fine = hash(x, y) * 0.18f
                val crack = if (abs((x + y * 2) % 67 - 33) < 2) -0.28f else 0.18f
                h[y * TEX_SIZE + x] = (block + fine + crack).coerceIn(0f, 1f)
            }
        }
        return h
    }

    private inline fun colorizeHeights(
        heights: FloatArray,
        mapper: (h: Float, x: Int, y: Int) -> Triple<Int, Int, Int>,
    ): ByteArray {
        val out = ByteArray(TEX_SIZE * TEX_SIZE * 4)
        for (y in 0 until TEX_SIZE) {
            for (x in 0 until TEX_SIZE) {
                val (r, g, b) = mapper(heights[y * TEX_SIZE + x], x, y)
                val idx = (y * TEX_SIZE + x) * 4
                out[idx] = r.coerceIn(0, 255).toByte()
                out[idx + 1] = g.coerceIn(0, 255).toByte()
                out[idx + 2] = b.coerceIn(0, 255).toByte()
                out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    private fun sobelNormalBytes(heights: FloatArray, strength: Float): ByteArray {
        val out = ByteArray(TEX_SIZE * TEX_SIZE * 4)
        fun sample(x: Int, y: Int): Float = heights[((y and TEX_MASK) * TEX_SIZE) + (x and TEX_MASK)]
        for (y in 0 until TEX_SIZE) {
            for (x in 0 until TEX_SIZE) {
                val tl = sample(x - 1, y - 1); val tc = sample(x, y - 1); val tr = sample(x + 1, y - 1)
                val ml = sample(x - 1, y);     val mr = sample(x + 1, y)
                val bl = sample(x - 1, y + 1); val bc = sample(x, y + 1); val br = sample(x + 1, y + 1)
                val dx = (tr + 2f * mr + br) - (tl + 2f * ml + bl)
                val dy = (bl + 2f * bc + br) - (tl + 2f * tc + tr)
                val nx = -dx * strength
                val ny = -dy * strength
                val nz = 1.0f
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                val idx = (y * TEX_SIZE + x) * 4
                out[idx] = (((nx / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[idx + 1] = (((ny / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[idx + 2] = (((nz / len) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    private fun generateFoamBytes(): ByteArray {
        val out = ByteArray(TEX_SIZE * TEX_SIZE * 4)
        for (y in 0 until TEX_SIZE) {
            for (x in 0 until TEX_SIZE) {
                val wave = sin(x * 0.14f + y * 0.08f) * 0.5f + 0.5f
                val caustic = sin(x * 0.22f - y * 0.18f) * 0.5f + 0.5f
                val cell = fbmInt(x / 4, y / 4)
                val lum = (0.48f + wave * 0.24f + caustic * 0.14f + cell * 0.14f).coerceIn(0f, 1f)
                val idx = (y * TEX_SIZE + x) * 4
                out[idx] = (lum * 224).toInt().toByte()
                out[idx + 1] = (lum * 246).toInt().toByte()
                out[idx + 2] = (lum * 255).toInt().toByte()
                out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    fun release() {
        GLES30.glDeleteTextures(textureIds.size, textureIds, 0)
        GLES30.glDeleteTextures(normalTextureIds.size, normalTextureIds, 0)
    }
}
