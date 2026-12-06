package com.example.engine

import kotlin.math.sqrt

/**
 * Zero-allocation Gribb/Hartmann 6-plane View-Frustum Culler.
 * Extracts Left, Right, Bottom, Top, Near, Far planes from Android OpenGL column-major viewProjM
 * and skips draw calls for objects behind the camera or outside the screen bounds.
 */
class FrustumCuller {
    // 6 planes x 4 floats (a, b, c, d)
    private val planes = FloatArray(24)

    fun extractFromViewProj(m: FloatArray) {
        // Row i in column-major 4x4 matrix is (m[i], m[i+4], m[i+8], m[i+12])
        // Left: row3 + row0
        setNormalizedPlane(0, m[3] + m[0], m[7] + m[4], m[11] + m[8], m[15] + m[12])
        // Right: row3 - row0
        setNormalizedPlane(1, m[3] - m[0], m[7] - m[4], m[11] - m[8], m[15] - m[12])
        // Bottom: row3 + row1
        setNormalizedPlane(2, m[3] + m[1], m[7] + m[5], m[11] + m[9], m[15] + m[13])
        // Top: row3 - row1
        setNormalizedPlane(3, m[3] - m[1], m[7] - m[5], m[11] - m[9], m[15] - m[13])
        // Near: row3 + row2
        setNormalizedPlane(4, m[3] + m[2], m[7] + m[6], m[11] + m[10], m[15] + m[14])
        // Far: row3 - row2
        setNormalizedPlane(5, m[3] - m[2], m[7] - m[6], m[11] - m[10], m[15] - m[14])
    }

    private fun setNormalizedPlane(idx: Int, a: Float, b: Float, c: Float, d: Float) {
        val len = sqrt(a * a + b * b + c * c).coerceAtLeast(1e-6f)
        val base = idx * 4
        planes[base] = a / len
        planes[base + 1] = b / len
        planes[base + 2] = c / len
        planes[base + 3] = d / len
    }

    fun isSphereVisible(cx: Float, cy: Float, cz: Float, radius: Float): Boolean {
        for (i in 0 until 6) {
            val base = i * 4
            val dist = planes[base] * cx + planes[base + 1] * cy + planes[base + 2] * cz + planes[base + 3]
            if (dist < -radius) return false
        }
        return true
    }
}
