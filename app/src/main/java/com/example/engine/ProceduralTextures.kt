package com.example.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sin

/**
 * Generates deterministic procedural diffuse + detail textures in GL memory:
 * 0: Lush organic grass/meadow weave
 * 1: Tilled & ridged farm soil
 * 2: Warm hand-planed timber planks
 * 3: Fractured field stone strata
 * 4: Water ripple foam pattern
 */
class ProceduralTextures {
    val textureIds = IntArray(5)

    fun init() {
        GLES30.glGenTextures(5, textureIds, 0)
        uploadTexture(textureIds[0], generateGrassBytes())
        uploadTexture(textureIds[1], generateSoilBytes())
        uploadTexture(textureIds[2], generateTimberBytes())
        uploadTexture(textureIds[3], generateStoneBytes())
        uploadTexture(textureIds[4], generateFoamBytes())
    }

    private fun uploadTexture(texId: Int, rgba: ByteArray) {
        val buf = ByteBuffer.allocateDirect(rgba.size).apply {
            put(rgba)
            position(0)
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, 128, 128, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf
        )
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
    }

    private fun hash(x: Int, y: Int): Float {
        var n = x * 374761393 + y * 668265263
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff) / 2147483647f
    }

    private fun generateGrassBytes(): ByteArray {
        val out = ByteArray(128 * 128 * 4)
        for (y in 0 until 128) {
            for (x in 0 until 128) {
                val h = hash(x / 2, y / 2)
                val blade = sin(x * 0.45f + y * 0.25f) * 0.5f + 0.5f
                val lum = (0.82f + h * 0.14f + blade * 0.08f).coerceIn(0f, 1f)
                val idx = (y * 128 + x) * 4
                out[idx] = (lum * 220).toInt().toByte()
                out[idx + 1] = (lum * 255).toInt().toByte()
                out[idx + 2] = (lum * 205).toInt().toByte()
                out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    private fun generateSoilBytes(): ByteArray {
        val out = ByteArray(128 * 128 * 4)
        for (y in 0 until 128) {
            val furrow = sin(y * 0.392f) * 0.18f
            for (x in 0 until 128) {
                val grit = (hash(x, y) - 0.5f) * 0.18f
                val lum = (0.78f + furrow + grit).coerceIn(0.35f, 1f)
                val idx = (y * 128 + x) * 4
                out[idx] = (lum * 245).toInt().toByte()
                out[idx + 1] = (lum * 225).toInt().toByte()
                out[idx + 2] = (lum * 205).toInt().toByte()
                out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    private fun generateTimberBytes(): ByteArray {
        val out = ByteArray(128 * 128 * 4)
        for (y in 0 until 128) {
            val seam = if (y % 32 == 0) 0.55f else 1.0f
            for (x in 0 until 128) {
                val grain = sin(y * 0.65f + sin(x * 0.12f) * 2.2f) * 0.10f
                val lum = ((0.88f + grain) * seam).coerceIn(0.3f, 1f)
                val idx = (y * 128 + x) * 4
                out[idx] = (lum * 255).toInt().toByte()
                out[idx + 1] = (lum * 238).toInt().toByte()
                out[idx + 2] = (lum * 215).toInt().toByte()
                out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    private fun generateStoneBytes(): ByteArray {
        val out = ByteArray(128 * 128 * 4)
        for (y in 0 until 128) {
            for (x in 0 until 128) {
                val block = hash(x / 8, y / 8)
                val fine = hash(x, y) * 0.15f
                val vein = if (abs((x + y * 2) % 37 - 18) < 2) -0.14f else 0f
                val lum = (0.74f + block * 0.22f + fine + vein).coerceIn(0.35f, 1f)
                val v = (lum * 255).toInt().toByte()
                val idx = (y * 128 + x) * 4
                out[idx] = v; out[idx + 1] = v; out[idx + 2] = v; out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    private fun generateFoamBytes(): ByteArray {
        val out = ByteArray(128 * 128 * 4)
        for (y in 0 until 128) {
            for (x in 0 until 128) {
                val wave = sin(x * 0.25f + y * 0.15f) * 0.5f + 0.5f
                val cell = hash(x / 4, y / 4)
                val lum = (0.55f + wave * 0.30f + cell * 0.15f).coerceIn(0f, 1f)
                val idx = (y * 128 + x) * 4
                out[idx] = (lum * 220).toInt().toByte()
                out[idx + 1] = (lum * 245).toInt().toByte()
                out[idx + 2] = (lum * 255).toInt().toByte()
                out[idx + 3] = 255.toByte()
            }
        }
        return out
    }

    fun release() {
        GLES30.glDeleteTextures(textureIds.size, textureIds, 0)
    }
}
