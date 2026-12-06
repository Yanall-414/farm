package com.example.engine

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(vertexSrc: String, fragmentSrc: String, label: String) {
    val programId: Int

    init {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSrc, "$label-VS")
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSrc, "$label-FS")
        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vs)
        GLES30.glAttachShader(programId, fs)
        GLES30.glLinkProgram(programId)
        val status = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Link error ($label): ${GLES30.glGetProgramInfoLog(programId)}")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
    }

    fun use() = GLES30.glUseProgram(programId)
    fun loc(name: String): Int = GLES30.glGetUniformLocation(programId, name)
    fun release() = GLES30.glDeleteProgram(programId)

    private fun compileShader(type: Int, src: String, label: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Compile error ($label): ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}

class ShaderPipeline {
    lateinit var shadowProgram: ShaderProgram
    lateinit var worldProgram: ShaderProgram
    lateinit var waterProgram: ShaderProgram
    lateinit var postFxProgram: ShaderProgram

    var shadowFbo = 0
    var shadowDepthTex = 0
    var shadowSize = 1536

    var hdrFbo = 0
    var hdrColorTex = 0
    var hdrDepthRbo = 0
    var screenWidth = 1
    var screenHeight = 1
    private var fullscreenVao = 0
    private var fullscreenVbo = 0

    fun init(initialShadowSize: Int) {
        shadowSize = initialShadowSize
        shadowProgram = ShaderProgram(ShaderSources.SHADOW_VS, ShaderSources.SHADOW_FS, "Shadow")
        worldProgram = ShaderProgram(ShaderSources.WORLD_VS, ShaderSources.WORLD_FS, "WorldPBR")
        waterProgram = ShaderProgram(ShaderSources.WATER_VS, ShaderSources.WATER_FS, "Water")
        postFxProgram = ShaderProgram(ShaderSources.POSTFX_VS, ShaderSources.POSTFX_FS, "PostFX")
        createShadowFbo(shadowSize)
        createFullscreenQuad()
    }

    fun ensureShadowSize(targetSize: Int) {
        if (targetSize == shadowSize && shadowFbo != 0) return
        releaseShadowFbo()
        shadowSize = targetSize
        createShadowFbo(shadowSize)
    }

    fun resizeHdrTarget(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        if (width == screenWidth && height == screenHeight && hdrFbo != 0) return
        releaseHdrFbo()
        screenWidth = width
        screenHeight = height
        createHdrFbo(width, height)
    }

    fun drawFullscreenQuad() {
        GLES30.glBindVertexArray(fullscreenVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)
    }

    private fun createShadowFbo(size: Int) {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        shadowFbo = fbos[0]
        shadowDepthTex = texs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowDepthTex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24,
            size, size, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_TEXTURE_2D, shadowDepthTex, 0
        )
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun createHdrFbo(w: Int, h: Int) {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        val rbos = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        GLES30.glGenRenderbuffers(1, rbos, 0)
        hdrFbo = fbos[0]
        hdrColorTex = texs[0]
        hdrDepthRbo = rbos[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdrColorTex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA16F, w, h, 0,
            GLES30.GL_RGBA, GLES30.GL_HALF_FLOAT, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, hdrDepthRbo)
        GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT24, w, h)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, hdrFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, hdrColorTex, 0)
        GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, hdrDepthRbo)

        if (GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) != GLES30.GL_FRAMEBUFFER_COMPLETE) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdrColorTex)
            GLES30.glTexImage2D(
                GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0,
                GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null
            )
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun createFullscreenQuad() {
        val quadData = floatArrayOf(
            -1f, -1f, 0f, 0f,
             1f, -1f, 1f, 0f,
            -1f,  1f, 0f, 1f,
             1f,  1f, 1f, 1f,
        )
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        fullscreenVao = vaos[0]
        fullscreenVbo = vbos[0]
        val buf = java.nio.ByteBuffer.allocateDirect(quadData.size * 4)
            .order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(quadData); position(0)
            }
        GLES30.glBindVertexArray(fullscreenVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, fullscreenVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quadData.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, 8)
        GLES30.glBindVertexArray(0)
    }

    private fun releaseShadowFbo() {
        if (shadowFbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(shadowFbo), 0)
        if (shadowDepthTex != 0) GLES30.glDeleteTextures(1, intArrayOf(shadowDepthTex), 0)
        shadowFbo = 0; shadowDepthTex = 0
    }

    private fun releaseHdrFbo() {
        if (hdrFbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(hdrFbo), 0)
        if (hdrColorTex != 0) GLES30.glDeleteTextures(1, intArrayOf(hdrColorTex), 0)
        if (hdrDepthRbo != 0) GLES30.glDeleteRenderbuffers(1, intArrayOf(hdrDepthRbo), 0)
        hdrFbo = 0; hdrColorTex = 0; hdrDepthRbo = 0
    }

    fun release() {
        shadowProgram.release()
        worldProgram.release()
        waterProgram.release()
        postFxProgram.release()
        releaseShadowFbo()
        releaseHdrFbo()
        if (fullscreenVao != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(fullscreenVao), 0)
        if (fullscreenVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(fullscreenVbo), 0)
    }
}
