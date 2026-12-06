package com.example.engine

internal object ShaderSources {
    const val SHADOW_VS = """#version 300 es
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

    const val SHADOW_FS = """#version 300 es
precision mediump float;
void main() { }
"""

    const val WORLD_VS = """#version 300 es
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

    const val WORLD_FS = """#version 300 es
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
uniform float uSnowAmount;
uniform float uReceiveSnow;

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

    // Winter Snow Accumulation on upward-facing outdoor surfaces (melts near campfire)
    if (uSnowAmount > 0.01 && uReceiveSnow > 0.5 && emissive < 0.3) {
        float upSlope = smoothstep(0.32, 0.80, n.y);
        float meltFactor = 1.0;
        if (uPointLight0PosRad.w > 0.1) {
            float fireDist = length(vWorldPos.xz - uPointLight0PosRad.xz);
            meltFactor = smoothstep(1.8, 4.8, fireDist);
        }
        float snowMask = clamp(upSlope * uSnowAmount * meltFactor, 0.0, 0.94);
        albedo = mix(albedo, vec3(0.91, 0.95, 0.99), snowMask);
        rough = mix(rough, 0.42, snowMask * 0.7);
    }

    float shadow = computeShadowPCF(vShadowCoord, n, lDir);
    float nDotL = max(dot(n, lDir), 0.0);
    vec3 halfV = normalize(lDir + viewDir);
    float specPow = mix(96.0, 14.0, rough);
    float spec = pow(max(dot(n, halfV), 0.0), specPow) * mix(0.25, 1.15, metal) * (1.0 - rough * 0.7);
    float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.5) * (0.18 + 0.35 * (1.0 - rough));

    float contactAo = mix(0.76, 1.0, clamp(vWorldPos.y * 1.8 + 0.35, 0.0, 1.0));

    vec3 direct = (albedo * nDotL + mix(vec3(1.0), albedo, metal) * spec) * uSunColor * shadow;
    vec3 hemiAmbient = uAmbientColor * mix(0.75, 1.1, n.y * 0.5 + 0.5) * albedo * contactAo;
    vec3 pointContrib =
        calcPointLight(uPointLight0PosRad, uPointLight0Color, vWorldPos, n, viewDir, rough) * albedo +
        calcPointLight(uPointLight1PosRad, uPointLight1Color, vWorldPos, n, viewDir, rough) * albedo;

    vec3 color = hemiAmbient + direct + pointContrib + uSunColor * fresnel * 0.35 + albedo * emissive;

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.55));
    color = mix(color, uFogColor, clamp(fogFactor, 0.0, 0.92));

    fragColor = vec4(color, uBaseColor.a);
}
"""

    const val WATER_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 2) in vec2 aUv;
uniform mat4 uViewProj;
uniform mat4 uModel;
uniform float uTime;
uniform float uFrozen;
out vec3 vWorldPos;
out vec2 vUv;
void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    float waveAmp = 1.0 - clamp(uFrozen, 0.0, 1.0);
    wp.y += (sin(wp.z * 1.4 + uTime * 2.4) * 0.045 + cos(wp.x * 2.0 + uTime * 1.9) * 0.025) * waveAmp;
    vWorldPos = wp.xyz;
    vUv = aUv;
    gl_Position = uViewProj * wp;
}
"""

    const val WATER_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec2 vUv;
uniform sampler2D uFoamTex;
uniform float uTime;
uniform float uFrozen;
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyColor;
uniform vec3 uFogColor;
uniform float uFogDensity;
out vec4 fragColor;
void main() {
    float flowSpeed = (1.0 - clamp(uFrozen, 0.0, 1.0)) * 0.25;
    vec2 flowUv = vUv * vec2(2.0, 8.0) + vec2(0.0, -uTime * flowSpeed);
    float foam = texture(uFoamTex, flowUv).r;
    float edgeMask = smoothstep(0.32, 0.50, abs(vUv.x - 0.5));

    float waveScale = 1.0 - clamp(uFrozen, 0.0, 0.92);
    vec3 n = normalize(vec3(
        sin(vWorldPos.z * 3.2 + uTime * 3.0) * 0.14 * waveScale,
        1.0,
        cos(vWorldPos.x * 3.6 + uTime * 2.3) * 0.14 * waveScale
    ));
    vec3 viewDir = normalize(uCameraPos - vWorldPos);
    float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0);
    vec3 halfV = normalize(normalize(uSunDir) + viewDir);
    float spec = pow(max(dot(n, halfV), 0.0), mix(96.0, 140.0, uFrozen));

    vec3 deepWater = vec3(0.06, 0.30, 0.42);
    vec3 shallowWater = vec3(0.16, 0.55, 0.68);
    vec3 baseCol = mix(deepWater, shallowWater, foam * 0.55 + edgeMask * 0.45);
    vec3 iceCol = mix(vec3(0.66, 0.86, 0.96), vec3(0.90, 0.97, 1.0), foam * 0.6 + edgeMask * 0.4);
    baseCol = mix(baseCol, iceCol, clamp(uFrozen, 0.0, 1.0));

    vec3 col = mix(baseCol, uSkyColor * 0.95, clamp(fresnel * 0.70, 0.0, 0.85));
    col += uSunColor * spec * (0.95 + uFrozen * 0.45);
    col += vec3(0.85, 0.96, 1.0) * edgeMask * foam * 0.45;

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.55));
    col = mix(col, uFogColor, clamp(fogFactor, 0.0, 0.92));
    fragColor = vec4(col, mix(0.86, 0.96, uFrozen));
}
"""

    const val POSTFX_VS = """#version 300 es
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aUv;
out vec2 vUv;
void main() {
    vUv = aUv;
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    const val POSTFX_FS = """#version 300 es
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

    col = acesFilm(col * 1.06);

    float radial = length(vUv - vec2(0.5)) * 1.45;
    float vig = smoothstep(0.45, 1.05, radial);
    col = mix(col, vec3(0.65, 0.08, 0.06), vig * uDangerVignette * 0.65);
    col = mix(col, vec3(0.18, 0.55, 0.85), vig * uColdVignette * 0.55);

    fragColor = vec4(col, 1.0);
}
"""
}
