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

    // Shadow Map FBO
    var shadowFbo = 0
    var shadowDepthTex = 0
    var shadowSize = 1536

    // HDR Offscreen FBO + Fullscreen Quad
    var hdrFbo = 0
    var hdrColorTex = 0
    var hdrDepthRbo = 0
    var screenWidth = 1
    var screenHeight = 1
    private var fullscreenVao = 0
    private var fullscreenVbo = 0

    fun init(initialShadowSize: Int) {
        shadowSize = initialShadowSize
        shadowProgram = ShaderProgram(SHADOW_VS, SHADOW_FS, "Shadow")
        worldProgram = ShaderProgram(WORLD_VS, WORLD_FS, "WorldPBR")
        waterProgram = ShaderProgram(WATER_VS, WATER_FS, "Water")
        postFxProgram = ShaderProgram(POSTFX_VS, POSTFX_FS, "PostFX")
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
        // Prefer RGBA16F when supported, fallback to RGBA8 if incomplete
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

    companion object {
        private const val SHADOW_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 3) in float aWindWeight;
uniform mat4 uLightMvp;
uniform mat4 uModel;
uniform float uWindTime;
uniform float uWindStrength;
void main() {
    vec4 worldPos = uModel * vec4(aPos, 1.0);
    float sway = sin(uWindTime * 2.1 + worldPos.x * 0.7 + worldPos.z * 0.5) * uWindStrength * aWindWeight;
    worldPos.x += sway;
    gl_Position = uLightMvp * worldPos;
}
"""
        private const val SHADOW_FS = """#version 300 es
precision mediump float;
void main() { }
"""

        private const val WORLD_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;
layout(location = 3) in float aWindWeight;

uniform mat4 uViewProj;
uniform mat4 uModel;
uniform mat4 uLightMvp;
uniform float uWindTime;
uniform float uWindStrength;

out vec3 vWorldPos;
out vec3 vNormal;
out vec2 vUv;
out vec4 vShadowCoord;

void main() {
    vec4 worldPos = uModel * vec4(aPos, 1.0);
    float sway = sin(uWindTime * 2.1 + worldPos.x * 0.7 + worldPos.z * 0.5) * uWindStrength * aWindWeight;
    worldPos.x += sway;
    worldPos.z += sway * 0.35;
    vWorldPos = worldPos.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    vUv = aUv;
    vShadowCoord = uLightMvp * worldPos;
    gl_Position = uViewProj * worldPos;
}
"""

        private const val WORLD_FS = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec2 vUv;
in vec4 vShadowCoord;

uniform sampler2D uAlbedoTex;
uniform sampler2D uShadowMap;
uniform vec2 uShadowTexelSize;

uniform vec4 uBaseColor;      // rgb + alpha
uniform vec4 uMaterialParams; // x=roughness, y=metallic, z=emissive, w=useTex
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uAmbientColor;
uniform vec3 uFogColor;
uniform float uFogDensity;

// 2 dynamic point lights: [0] Campfire, [1] Oil Lantern
uniform vec4 uPointLight0PosRad; // xyz + radius
uniform vec3 uPointLight0Color;
uniform vec4 uPointLight1PosRad;
uniform vec3 uPointLight1Color;

out vec4 fragColor;

float computeShadowPCF(vec4 sc, vec3 n, vec3 lDir) {
    vec3 proj = sc.xyz / sc.w;
    proj = proj * 0.5 + 0.5;
    if (proj.z > 1.0 || proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0) {
        return 1.0;
    }
    float bias = max(0.0022 * (1.0 - dot(n, lDir)), 0.0007);
    float lit = 0.0;
    for (int dx = -1; dx <= 1; dx++) {
        for (int dy = -1; dy <= 1; dy++) {
            float d = texture(uShadowMap, proj.xy + vec2(float(dx), float(dy)) * uShadowTexelSize).r;
            lit += (proj.z - bias <= d) ? 1.0 : 0.24;
        }
    }
    return lit / 9.0;
}

vec3 calcPointLight(vec4 posRad, vec3 color, vec3 wPos, vec3 n, vec3 viewDir, float rough) {
    if (posRad.w <= 0.01) return vec3(0.0);
    vec3 toL = posRad.xyz - wPos;
    float dist = length(toL);
    if (dist >= posRad.w) return vec3(0.0);
    vec3 lDir = toL / max(dist, 0.001);
    float att = pow(1.0 - dist / posRad.w, 1.8);
    float diff = max(dot(n, lDir), 0.0);
    vec3 halfV = normalize(lDir + viewDir);
    float spec = pow(max(dot(n, halfV), 0.0), mix(64.0, 12.0, rough)) * (1.0 - rough * 0.6);
    return color * (diff + spec * 0.5) * att;
}

void main() {
    vec3 n = normalize(vNormal);
    vec3 viewDir = normalize(uCameraPos - vWorldPos);
    vec3 lDir = normalize(uSunDir);

    vec3 texRgb = (uMaterialParams.w > 0.5) ? texture(uAlbedoTex, vUv).rgb : vec3(1.0);
    vec3 albedo = uBaseColor.rgb * texRgb;

    float rough = clamp(uMaterialParams.x, 0.08, 1.0);
    float metal = clamp(uMaterialParams.y, 0.0, 1.0);
    float emissive = uMaterialParams.z;

    float shadow = computeShadowPCF(vShadowCoord, n, lDir);
    float nDotL = max(dot(n, lDir), 0.0);
    vec3 halfV = normalize(lDir + viewDir);
    float specPow = mix(96.0, 14.0, rough);
    float spec = pow(max(dot(n, halfV), 0.0), specPow) * mix(0.25, 1.15, metal) * (1.0 - rough * 0.7);
    float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.5) * (0.18 + 0.35 * (1.0 - rough));

    // Grounded contact ambient occlusion near Y=0
    float contactAo = mix(0.76, 1.0, clamp(vWorldPos.y * 1.8 + 0.35, 0.0, 1.0));

    vec3 direct = (albedo * nDotL + mix(vec3(1.0), albedo, metal) * spec) * uSunColor * shadow;
    vec3 hemiAmbient = uAmbientColor * mix(0.75, 1.1, n.y * 0.5 + 0.5) * albedo * contactAo;
    vec3 pointContrib =
        calcPointLight(uPointLight0PosRad, uPointLight0Color, vWorldPos, n, viewDir, rough) * albedo +
        calcPointLight(uPointLight1PosRad, uPointLight1Color, vWorldPos, n, viewDir, rough) * albedo;

    vec3 color = hemiAmbient + direct + pointContrib + uSunColor * fresnel * 0.35 + albedo * emissive;

    // Exponential atmospheric depth fog
    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.55));
    color = mix(color, uFogColor, clamp(fogFactor, 0.0, 0.92));

    fragColor = vec4(color, uBaseColor.a);
}
"""

        private const val WATER_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 2) in vec2 aUv;
uniform mat4 uViewProj;
uniform mat4 uModel;
uniform float uTime;
out vec3 vWorldPos;
out vec2 vUv;
void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    wp.y += sin(wp.z * 1.4 + uTime * 2.4) * 0.045 + cos(wp.x * 2.0 + uTime * 1.9) * 0.025;
    vWorldPos = wp.xyz;
    vUv = aUv;
    gl_Position = uViewProj * wp;
}
"""

        private const val WATER_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec2 vUv;
uniform sampler2D uFoamTex;
uniform float uTime;
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyColor;
uniform vec3 uFogColor;
uniform float uFogDensity;
out vec4 fragColor;
void main() {
    vec2 flowUv = vUv * vec2(2.0, 8.0) + vec2(0.0, -uTime * 0.25);
    float foam = texture(uFoamTex, flowUv).r;
    float edgeMask = smoothstep(0.32, 0.50, abs(vUv.x - 0.5));

    vec3 n = normalize(vec3(
        sin(vWorldPos.z * 3.2 + uTime * 3.0) * 0.14,
        1.0,
        cos(vWorldPos.x * 3.6 + uTime * 2.3) * 0.14
    ));
    vec3 viewDir = normalize(uCameraPos - vWorldPos);
    float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0);
    vec3 halfV = normalize(normalize(uSunDir) + viewDir);
    float spec = pow(max(dot(n, halfV), 0.0), 96.0);

    vec3 deepWater = vec3(0.06, 0.30, 0.42);
    vec3 shallowWater = vec3(0.16, 0.55, 0.68);
    vec3 baseCol = mix(deepWater, shallowWater, foam * 0.55 + edgeMask * 0.45);
    vec3 col = mix(baseCol, uSkyColor * 0.95, clamp(fresnel * 0.75, 0.0, 0.85));
    col += uSunColor * spec * 0.95;
    col += vec3(0.85, 0.96, 1.0) * edgeMask * foam * 0.45;

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.55));
    col = mix(col, uFogColor, clamp(fogFactor, 0.0, 0.92));
    fragColor = vec4(col, 0.86);
}
"""

        private const val POSTFX_VS = """#version 300 es
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aUv;
out vec2 vUv;
void main() {
    vUv = aUv;
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

        private const val POSTFX_FS = """#version 300 es
precision highp float;
in vec2 vUv;
uniform sampler2D uHdrTex;
uniform vec2 uTexelSize;
uniform float uBloomEnabled;
uniform float uDehydrationBlur;
uniform float uDangerVignette;
uniform float uColdVignette;

out vec4 fragColor;

vec3 acesFilm(vec3 x) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec3 col = texture(uHdrTex, vUv).rgb;

    if (uDehydrationBlur > 0.01) {
        vec2 off = uTexelSize * (2.5 * uDehydrationBlur);
        col = (col +
            texture(uHdrTex, vUv + vec2(off.x, 0.0)).rgb +
            texture(uHdrTex, vUv - vec2(off.x, 0.0)).rgb +
            texture(uHdrTex, vUv + vec2(0.0, off.y)).rgb +
            texture(uHdrTex, vUv - vec2(0.0, off.y)).rgb) * 0.2;
    }

    if (uBloomEnabled > 0.5) {
        vec3 bloom = vec3(0.0);
        vec2 stepUv = uTexelSize * 3.5;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                vec3 s = texture(uHdrTex, vUv + vec2(float(x), float(y)) * stepUv).rgb;
                float lum = dot(s, vec3(0.2126, 0.7152, 0.0722));
                bloom += max(s - vec3(0.95), vec3(0.0)) * smoothstep(0.85, 1.6, lum);
            }
        }
        col += (bloom / 9.0) * 0.55;
    }

    // ACES Filmic Tone Mapping
    col = acesFilm(col * 1.06);

    // Vital edge vignettes (Low HP / Dehydration / Freezing)
    float radial = length(vUv - vec2(0.5)) * 1.45;
    float vig = smoothstep(0.45, 1.05, radial);
    col = mix(col, vec3(0.65, 0.08, 0.06), vig * uDangerVignette * 0.65);
    col = mix(col, vec3(0.18, 0.55, 0.85), vig * uColdVignette * 0.55);

    fragColor = vec4(col, 1.0);
}
"""
    }
}
