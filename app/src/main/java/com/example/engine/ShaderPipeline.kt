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
    lateinit var skyProgram: ShaderProgram
    lateinit var worldProgram: ShaderProgram
    lateinit var grassProgram: ShaderProgram
    lateinit var waterProgram: ShaderProgram
    lateinit var ssaoRaysProgram: ShaderProgram
    lateinit var bloomExtractProgram: ShaderProgram
    lateinit var blurProgram: ShaderProgram
    lateinit var postFxProgram: ShaderProgram

    var shadowFbo = 0
    var shadowDepthTex = 0
    var shadowSize = 1536

    var hdrFbo = 0
    var hdrColorTex = 0
    var hdrDepthTex = 0

    var depthCopyFbo = 0
    var depthCopyTex = 0

    var ssaoFbo = 0
    var ssaoTex = 0
    var ssaoWidth = 1
    var ssaoHeight = 1

    var brightFbo = 0
    var brightTex = 0
    var blurFboA = 0
    var blurTexA = 0
    var blurFboB = 0
    var blurTexB = 0
    var bloomWidth = 1
    var bloomHeight = 1

    var screenWidth = 1
    var screenHeight = 1
    private var fullscreenVao = 0
    private var fullscreenVbo = 0

    fun init(initialShadowSize: Int) {
        shadowSize = initialShadowSize
        shadowProgram = ShaderProgram(WorldShaderSources.SHADOW_VS, WorldShaderSources.SHADOW_FS, "Shadow")
        skyProgram = ShaderProgram(WorldShaderSources.SKY_VS, WorldShaderSources.SKY_FS, "SkyDome")
        worldProgram = ShaderProgram(WorldShaderSources.WORLD_VS, WorldShaderSources.WORLD_FS, "WorldPBR")
        grassProgram = ShaderProgram(NatureShaderSources.GRASS_VS, NatureShaderSources.GRASS_FS, "InstancedGrass")
        waterProgram = ShaderProgram(NatureShaderSources.WATER_VS, NatureShaderSources.WATER_FS, "Water")
        ssaoRaysProgram = ShaderProgram(PostFxShaderSources.FULLSCREEN_VS, PostFxShaderSources.SSAO_RAYS_FS, "SsaoRays")
        bloomExtractProgram = ShaderProgram(PostFxShaderSources.FULLSCREEN_VS, PostFxShaderSources.BLOOM_EXTRACT_FS, "BloomExtract")
        blurProgram = ShaderProgram(PostFxShaderSources.FULLSCREEN_VS, PostFxShaderSources.GAUSSIAN_BLUR_FS, "GaussianBlur")
        postFxProgram = ShaderProgram(PostFxShaderSources.FULLSCREEN_VS, PostFxShaderSources.POSTFX_FS, "PostFX")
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
        releaseBloomFbos()
        releaseSsaoFbo()
        screenWidth = width
        screenHeight = height
        ssaoWidth = (width / 2).coerceAtLeast(1)
        ssaoHeight = (height / 2).coerceAtLeast(1)
        bloomWidth = (width / 4).coerceAtLeast(1)
        bloomHeight = (height / 4).coerceAtLeast(1)
        createHdrFbo(width, height)
        createSsaoFbo(ssaoWidth, ssaoHeight)
        createBloomFbos(bloomWidth, bloomHeight)
    }

    fun copySceneDepthForSampling() {
        if (hdrFbo == 0 || depthCopyFbo == 0) return
        GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, hdrFbo)
        GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, depthCopyFbo)
        GLES30.glBlitFramebuffer(
            0, 0, screenWidth, screenHeight,
            0, 0, screenWidth, screenHeight,
            GLES30.GL_DEPTH_BUFFER_BIT, GLES30.GL_NEAREST,
        )
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, hdrFbo)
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
        configureDepthTexture(shadowDepthTex, size, size)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_TEXTURE_2D, shadowDepthTex, 0,
        )
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun createHdrFbo(w: Int, h: Int) {
        val fbos = IntArray(2)
        val texs = IntArray(3)
        GLES30.glGenFramebuffers(2, fbos, 0)
        GLES30.glGenTextures(3, texs, 0)
        hdrFbo = fbos[0]
        depthCopyFbo = fbos[1]
        hdrColorTex = texs[0]
        hdrDepthTex = texs[1]
        depthCopyTex = texs[2]

        allocateColorTex(hdrColorTex, w, h, halfFloat = true)
        configureDepthTexture(hdrDepthTex, w, h)
        configureDepthTexture(depthCopyTex, w, h)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, hdrFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, hdrColorTex, 0)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, hdrDepthTex, 0)
        if (GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) != GLES30.GL_FRAMEBUFFER_COMPLETE) {
            allocateColorTex(hdrColorTex, w, h, halfFloat = false)
        }

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, depthCopyFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, depthCopyTex, 0)
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun createSsaoFbo(w: Int, h: Int) {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        ssaoFbo = fbos[0]
        ssaoTex = texs[0]
        allocateColorTex(ssaoTex, w, h, halfFloat = false)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, ssaoFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, ssaoTex, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun createBloomFbos(w: Int, h: Int) {
        val fbos = IntArray(3)
        val texs = IntArray(3)
        GLES30.glGenFramebuffers(3, fbos, 0)
        GLES30.glGenTextures(3, texs, 0)
        brightFbo = fbos[0]; brightTex = texs[0]
        blurFboA = fbos[1]; blurTexA = texs[1]
        blurFboB = fbos[2]; blurTexB = texs[2]
        for (i in 0 until 3) {
            allocateColorTex(texs[i], w, h, halfFloat = true)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbos[i])
            GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, texs[i], 0)
            if (GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) != GLES30.GL_FRAMEBUFFER_COMPLETE) {
                allocateColorTex(texs[i], w, h, halfFloat = false)
            }
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun configureDepthTexture(texId: Int, w: Int, h: Int) {
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24,
            w, h, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null,
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
    }

    private fun allocateColorTex(texId: Int, w: Int, h: Int, halfFloat: Boolean) {
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        if (halfFloat) {
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA16F, w, h, 0, GLES30.GL_RGBA, GLES30.GL_HALF_FLOAT, null)
        } else {
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        }
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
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
        val fbos = intArrayOf(hdrFbo, depthCopyFbo).filter { it != 0 }.toIntArray()
        val texs = intArrayOf(hdrColorTex, hdrDepthTex, depthCopyTex).filter { it != 0 }.toIntArray()
        if (fbos.isNotEmpty()) GLES30.glDeleteFramebuffers(fbos.size, fbos, 0)
        if (texs.isNotEmpty()) GLES30.glDeleteTextures(texs.size, texs, 0)
        hdrFbo = 0; depthCopyFbo = 0; hdrColorTex = 0; hdrDepthTex = 0; depthCopyTex = 0
    }

    private fun releaseSsaoFbo() {
        if (ssaoFbo != 0) GLES30.glDeleteFramebuffers(1, intArrayOf(ssaoFbo), 0)
        if (ssaoTex != 0) GLES30.glDeleteTextures(1, intArrayOf(ssaoTex), 0)
        ssaoFbo = 0; ssaoTex = 0
    }

    private fun releaseBloomFbos() {
        val fbos = intArrayOf(brightFbo, blurFboA, blurFboB).filter { it != 0 }.toIntArray()
        val texs = intArrayOf(brightTex, blurTexA, blurTexB).filter { it != 0 }.toIntArray()
        if (fbos.isNotEmpty()) GLES30.glDeleteFramebuffers(fbos.size, fbos, 0)
        if (texs.isNotEmpty()) GLES30.glDeleteTextures(texs.size, texs, 0)
        brightFbo = 0; brightTex = 0; blurFboA = 0; blurTexA = 0; blurFboB = 0; blurTexB = 0
    }

    fun release() {
        shadowProgram.release()
        skyProgram.release()
        worldProgram.release()
        grassProgram.release()
        waterProgram.release()
        ssaoRaysProgram.release()
        bloomExtractProgram.release()
        blurProgram.release()
        postFxProgram.release()
        releaseShadowFbo()
        releaseHdrFbo()
        releaseSsaoFbo()
        releaseBloomFbos()
        if (fullscreenVao != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(fullscreenVao), 0)
        if (fullscreenVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(fullscreenVbo), 0)
    }
}
