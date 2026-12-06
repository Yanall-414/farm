package com.example.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Interleaved vertex layout (9 floats = 36 bytes):
 * [x, y, z, nx, ny, nz, u, v, windWeight]
 */
data class MeshData(
    val vertices: FloatArray,
    val indices: ShortArray,
)

class GpuMesh(meshData: MeshData) {
    val vao: Int
    val vbo: Int
    val ibo: Int
    val indexCount: Int = meshData.indices.size

    init {
        val vaos = IntArray(1)
        val bufs = IntArray(2)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(2, bufs, 0)
        vao = vaos[0]
        vbo = bufs[0]
        ibo = bufs[1]

        val vBuf = ByteBuffer.allocateDirect(meshData.vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(meshData.vertices)
                position(0)
            }
        val iBuf = ByteBuffer.allocateDirect(meshData.indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(meshData.indices)
                position(0)
            }

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, meshData.vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, meshData.indices.size * 2, iBuf, GLES30.GL_STATIC_DRAW)

        val stride = 9 * 4
        // 0: position (3)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        // 1: normal (3)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        // 2: uv (2)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        // 3: windWeight (1)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 1, GLES30.GL_FLOAT, false, stride, 8 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
        GLES30.glDeleteBuffers(2, intArrayOf(vbo, ibo), 0)
    }
}

class MeshGeometryAccumulator {
    private val verts = ArrayList<Float>(1024)
    private val idx = ArrayList<Short>(1024)

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        windTop: Float = 0f,
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        // +Z front
        addQuad(
            cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz,
            cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz,
            0f, 0f, 1f, 0f, windTop
        )
        // -Z back
        addQuad(
            cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz,
            cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz,
            0f, 0f, -1f, 0f, windTop
        )
        // +X right
        addQuad(
            cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz,
            cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz,
            1f, 0f, 0f, 0f, windTop
        )
        // -X left
        addQuad(
            cx - hx, cy - hy, cz - hz, cx - hx, cy - hy, cz + hz,
            cx - hx, cy + hy, cz + hz, cx - hx, cy + hy, cz - hz,
            -1f, 0f, 0f, 0f, windTop
        )
        // +Y top
        addQuad(
            cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz,
            cx + hx, cy + hy, cz - hz, cx - hx, cy + hy, cz - hz,
            0f, 1f, 0f, windTop, windTop
        )
        // -Y bottom
        addQuad(
            cx - hx, cy - hy, cz - hz, cx + hx, cy - hy, cz - hz,
            cx + hx, cy - hy, cz + hz, cx - hx, cy - hy, cz + hz,
            0f, -1f, 0f, 0f, 0f
        )
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        wBottom: Float = 0f, wTop: Float = 0f,
    ) {
        val base = (verts.size / 9).toShort()
        pushVertex(x0, y0, z0, nx, ny, nz, 0f, 1f, wBottom)
        pushVertex(x1, y1, z1, nx, ny, nz, 1f, 1f, wBottom)
        pushVertex(x2, y2, z2, nx, ny, nz, 1f, 0f, wTop)
        pushVertex(x3, y3, z3, nx, ny, nz, 0f, 0f, wTop)
        idx += base; idx += (base + 1).toShort(); idx += (base + 2).toShort()
        idx += base; idx += (base + 2).toShort(); idx += (base + 3).toShort()
    }

    fun addCylinderOrCone(
        cx: Float, baseY: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float,
        segments: Int = 10,
        windBottom: Float = 0f, windTop: Float = 0f,
    ) {
        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = kotlin.math.cos(a0); val s0 = kotlin.math.sin(a0)
            val c1 = kotlin.math.cos(a1); val s1 = kotlin.math.sin(a1)
            val nx = kotlin.math.cos((a0 + a1) * 0.5f)
            val nz = kotlin.math.sin((a0 + a1) * 0.5f)
            val ny = ((rBottom - rTop) / height.coerceAtLeast(0.01f))
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            addQuad(
                cx + c0 * rBottom, baseY, cz + s0 * rBottom,
                cx + c1 * rBottom, baseY, cz + s1 * rBottom,
                cx + c1 * rTop, baseY + height, cz + s1 * rTop,
                cx + c0 * rTop, baseY + height, cz + s0 * rTop,
                nx / len, ny / len, nz / len,
                windBottom, windTop,
            )
        }
        // Top cap
        if (rTop > 0.01f) {
            val centerIdx = (verts.size / 9).toShort()
            pushVertex(cx, baseY + height, cz, 0f, 1f, 0f, 0.5f, 0.5f, windTop)
            val ringStart = (verts.size / 9).toShort()
            for (i in 0..segments) {
                val a = i * step
                pushVertex(
                    cx + kotlin.math.cos(a) * rTop,
                    baseY + height,
                    cz + kotlin.math.sin(a) * rTop,
                    0f, 1f, 0f, 0.5f, 0.5f, windTop
                )
            }
            for (i in 0 until segments) {
                idx += centerIdx
                idx += (ringStart + i + 1).toShort()
                idx += (ringStart + i).toShort()
            }
        }
    }

    fun addTaperedLimb(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r0: Float, r1: Float,
        segments: Int = 8,
        wind0: Float = 0f, wind1: Float = 0f,
    ) {
        val dx = x1 - x0; val dy = y1 - y0; val dz = z1 - z0
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.001f)
        val ax = dx / len; val ay = dy / len; val az = dz / len
        // Orthogonal basis (u, v) perpendicular to axis a
        val refX = if (kotlin.math.abs(ay) < 0.9f) 0f else 1f
        val refY = if (kotlin.math.abs(ay) < 0.9f) 1f else 0f
        val refZ = 0f
        var ux = ay * refZ - az * refY
        var uy = az * refX - ax * refZ
        var uz = ax * refY - ay * refX
        val uLen = sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(0.001f)
        ux /= uLen; uy /= uLen; uz /= uLen
        val vx = ay * uz - az * uy
        val vy = az * ux - ax * uz
        val vz = ax * uy - ay * ux

        val step = (Math.PI * 2.0 / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val c0 = kotlin.math.cos(a0); val s0 = kotlin.math.sin(a0)
            val c1 = kotlin.math.cos(a1); val s1 = kotlin.math.sin(a1)
            val n0x = ux * c0 + vx * s0; val n0y = uy * c0 + vy * s0; val n0z = uz * c0 + vz * s0
            val n1x = ux * c1 + vx * s1; val n1y = uy * c1 + vy * s1; val n1z = uz * c1 + vz * s1
            val mx = (n0x + n1x) * 0.5f; val my = (n0y + n1y) * 0.5f; val mz = (n0z + n1z) * 0.5f
            val mLen = sqrt(mx * mx + my * my + mz * mz).coerceAtLeast(0.001f)
            addQuad(
                x0 + n0x * r0, y0 + n0y * r0, z0 + n0z * r0,
                x0 + n1x * r0, y0 + n1y * r0, z0 + n1z * r0,
                x1 + n1x * r1, y1 + n1y * r1, z1 + n1z * r1,
                x1 + n0x * r1, y1 + n0y * r1, z1 + n0z * r1,
                mx / mLen, my / mLen, mz / mLen,
                wind0, wind1,
            )
        }
    }

    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        latSeg: Int = 6, lonSeg: Int = 10,
        windBottom: Float = 0f, windTop: Float = 0f,
    ) {
        val startVert = (verts.size / 9)
        for (lat in 0..latSeg) {
            val theta = (lat.toFloat() / latSeg) * Math.PI.toFloat()
            val sinT = kotlin.math.sin(theta)
            val cosT = kotlin.math.cos(theta)
            val yRatio = (1f - cosT) * 0.5f
            val w = windBottom + (windTop - windBottom) * yRatio
            for (lon in 0..lonSeg) {
                val phi = (lon.toFloat() / lonSeg) * (Math.PI * 2.0).toFloat()
                val sinP = kotlin.math.sin(phi)
                val cosP = kotlin.math.cos(phi)
                val nx = sinT * cosP
                val ny = -cosT
                val nz = sinT * sinP
                pushVertex(
                    cx + nx * rx, cy + ny * ry, cz + nz * rz,
                    nx, ny, nz,
                    lon.toFloat() / lonSeg, 1f - yRatio, w,
                )
            }
        }
        val stride = lonSeg + 1
        for (lat in 0 until latSeg) {
            for (lon in 0 until lonSeg) {
                val a = (startVert + lat * stride + lon).toShort()
                val b = (startVert + lat * stride + lon + 1).toShort()
                val c = (startVert + (lat + 1) * stride + lon).toShort()
                val d = (startVert + (lat + 1) * stride + lon + 1).toShort()
                idx += a; idx += c; idx += b
                idx += b; idx += c; idx += d
            }
        }
    }

    fun pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float, windWeight: Float,
    ) {
        verts += x; verts += y; verts += z
        verts += nx; verts += ny; verts += nz
        verts += u; verts += v; verts += windWeight
    }

    fun pushTriangle(i0: Short, i1: Short, i2: Short) {
        idx += i0; idx += i1; idx += i2
    }

    fun build(): MeshData = MeshData(verts.toFloatArray(), idx.toShortArray())
}
