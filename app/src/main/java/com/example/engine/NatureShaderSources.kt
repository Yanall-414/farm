package com.example.engine

internal object NatureShaderSources {
    const val GRASS_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;
layout(location = 3) in float aWindWeight;
layout(location = 4) in vec4 aInstance; // xyz=worldPos, w=scale
layout(location = 5) in float aColorVar; // 0..1 per-tuft color variation

uniform mat4 uViewProj;
uniform mat4 uLightMvp;
uniform float uWindTime;
uniform float uWindStrength;
uniform vec3 uPlayerPos;

out vec3 vWorldPos;
out vec3 vNormal;
out float vTipFactor;
out float vColorVar;
out vec4 vShadowCoord;

void main() {
    float yaw = fract(sin(dot(aInstance.xz, vec2(12.9898, 78.233))) * 43758.5453) * 6.28318;
    float c = cos(yaw);
    float s = sin(yaw);
    vec3 local = aPos * aInstance.w;
    vec3 rotPos = vec3(local.x * c - local.z * s, local.y, local.x * s + local.z * c);
    vec3 rotN = vec3(aNormal.x * c - aNormal.z * s, aNormal.y, aNormal.x * s + aNormal.z * c);

    vec3 worldPos = aInstance.xyz + rotPos;
    float wave = sin(uWindTime * 2.8 + worldPos.x * 0.85 + worldPos.z * 0.65) * 0.7 +
                 cos(uWindTime * 4.9 + worldPos.x * 1.4 - worldPos.z * 1.1) * 0.3;
    float bend = wave * (uWindStrength * 2.2) * aWindWeight;
    worldPos.x += bend;
    worldPos.z += bend * 0.45;

    vec2 toGrass = worldPos.xz - uPlayerPos.xz;
    float pDist = length(toGrass);
    if (pDist < 1.25 && pDist > 0.001) {
        float push = (1.0 - pDist / 1.25) * 0.36 * aWindWeight;
        worldPos.xz += (toGrass / pDist) * push;
        worldPos.y -= push * 0.25;
    }

    vWorldPos = worldPos;
    vNormal = normalize(rotN + vec3(0.0, 0.35, 0.0));
    vTipFactor = aWindWeight;
    vColorVar = aColorVar;
    vShadowCoord = uLightMvp * vec4(worldPos, 1.0);
    gl_Position = uViewProj * vec4(worldPos, 1.0);
}
"""

    const val GRASS_FS = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in float vTipFactor;
in float vColorVar;
in vec4 vShadowCoord;

uniform sampler2D uShadowMap;
uniform vec2 uShadowTexelSize;
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uAmbientColor;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform vec3 uRootColor;
uniform vec3 uTipColor;
uniform float uSnowAmount;
uniform float uRainWetness;
uniform float uLightningFlash;

out vec4 fragColor;

float shadowSample(vec4 sc) {
    vec3 proj = sc.xyz / sc.w;
    proj = proj * 0.5 + 0.5;
    if (proj.z > 1.0 || proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0) return 1.0;
    float d = texture(uShadowMap, proj.xy).r;
    return (proj.z - 0.0018 <= d) ? 1.0 : 0.32;
}

void main() {
    vec3 warmTip = uTipColor * vec3(1.12, 1.05, 0.80);
    vec3 lushTip = uTipColor * vec3(0.84, 1.08, 0.96);
    vec3 variedTip = mix(lushTip, warmTip, vColorVar);
    vec3 albedo = mix(uRootColor * mix(0.86, 1.12, vColorVar), variedTip, clamp(vTipFactor, 0.0, 1.0));
    if (uRainWetness > 0.05) {
        albedo *= mix(1.0, 0.78, uRainWetness);
    }
    if (uSnowAmount > 0.1) {
        albedo = mix(albedo, vec3(0.90, 0.94, 0.98), uSnowAmount * vTipFactor * 0.82);
    }
    vec3 n = normalize(vNormal);
    vec3 lDir = normalize(uSunDir);
    vec3 vDir = normalize(uCameraPos - vWorldPos);
    float s = shadowSample(vShadowCoord);
    float wrapDiff = max((dot(n, lDir) + 0.45) / 1.45, 0.0);
    float translucency = pow(max(dot(-vDir, lDir), 0.0), 3.0) * 0.35 * vTipFactor;
    float wetSpec = pow(max(dot(n, normalize(lDir + vDir)), 0.0), 28.0) * uRainWetness * 0.35;

    vec3 sunRad = uSunColor + vec3(0.75, 0.86, 1.0) * uLightningFlash;
    vec3 col = albedo * (uAmbientColor * mix(0.65, 1.15, vTipFactor) + sunRad * (wrapDiff + translucency) * s) +
               sunRad * wetSpec * s;

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.52));
    col = mix(col, uFogColor, clamp(fogFactor, 0.0, 0.92));
    fragColor = vec4(col, 1.0);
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
out vec4 vClipPos;
void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    float waveAmp = 1.0 - clamp(uFrozen, 0.0, 1.0);
    float w1 = sin(wp.z * 1.4 + uTime * 2.5) * 0.042;
    float w2 = cos(wp.x * 2.1 + uTime * 1.9) * 0.025;
    float w3 = sin((wp.x + wp.z) * 3.1 - uTime * 3.1) * 0.015;
    wp.y += (w1 + w2 + w3) * waveAmp;
    vWorldPos = wp.xyz;
    vUv = aUv;
    vClipPos = uViewProj * wp;
    gl_Position = vClipPos;
}
"""

    const val WATER_FS = """#version 300 es
precision highp float;
in vec3 vWorldPos;
in vec2 vUv;
in vec4 vClipPos;

uniform sampler2D uFoamTex;
uniform sampler2D uSceneDepthTex;
uniform float uTime;
uniform float uFrozen;
uniform vec3 uWaterTint;
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyColor;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform float uReflectionsEnabled;
uniform float uRainWetness;
uniform float uNearPlane;
uniform float uFarPlane;

out vec4 fragColor;

float linearizeDepth(float d) {
    float z = d * 2.0 - 1.0;
    return (2.0 * uNearPlane * uFarPlane) / max(uFarPlane + uNearPlane - z * (uFarPlane - uNearPlane), 0.001);
}

void main() {
    float flowSpeed = (1.0 - clamp(uFrozen, 0.0, 1.0)) * 0.24;
    vec2 flowUv1 = vUv * vec2(2.2, 8.0) + vec2(0.0, -uTime * flowSpeed);
    vec2 flowUv2 = vUv * vec2(3.4, 5.5) + vec2(uTime * flowSpeed * 0.35, -uTime * flowSpeed * 0.7);
    float foam = texture(uFoamTex, flowUv1).r * 0.65 + texture(uFoamTex, flowUv2).r * 0.35;
    float edgeMask = smoothstep(0.34, 0.50, abs(vUv.x - 0.5));

    vec2 screenUv = (vClipPos.xy / max(vClipPos.w, 0.0001)) * 0.5 + 0.5;
    float sceneZ = linearizeDepth(texture(uSceneDepthTex, clamp(screenUv, 0.001, 0.999)).r);
    float waterZ = linearizeDepth(gl_FragCoord.z);
    float depthDiff = max(sceneZ - waterZ, 0.0);
    float shoreFoam = (1.0 - smoothstep(0.04, 0.68, depthDiff)) * (0.55 + 0.45 * foam);

    float rainRipple = 0.0;
    if (uRainWetness > 0.1 && uFrozen < 0.5) {
        vec2 cell = floor(vWorldPos.xz * 1.4);
        vec2 f = fract(vWorldPos.xz * 1.4) - 0.5;
        float phase = fract(uTime * 1.4 + fract(sin(dot(cell, vec2(12.7, 31.4))) * 437.5));
        float ring = abs(length(f) - phase * 0.45);
        rainRipple = (1.0 - smoothstep(0.01, 0.06, ring)) * (1.0 - phase) * uRainWetness;
    }

    float waveScale = 1.0 - clamp(uFrozen, 0.0, 0.92);
    float nx = (sin(vWorldPos.z * 3.1 + uTime * 3.0) * 0.12 + cos((vWorldPos.x - vWorldPos.z) * 5.2 + uTime * 4.1) * 0.07) * waveScale;
    float nz = (cos(vWorldPos.x * 3.5 + uTime * 2.4) * 0.12 + sin((vWorldPos.x + vWorldPos.z) * 4.7 - uTime * 3.3) * 0.07) * waveScale;
    vec3 n = normalize(vec3(nx + rainRipple * 0.25, 1.0, nz + rainRipple * 0.25));

    vec3 viewDir = normalize(uCameraPos - vWorldPos);
    float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.4);
    vec3 halfV = normalize(normalize(uSunDir) + viewDir);
    float spec = pow(max(dot(n, halfV), 0.0), mix(128.0, 160.0, uFrozen));

    vec3 deepWater = uWaterTint * 0.36;
    vec3 shallowWater = uWaterTint * 1.08;
    float depthTintMix = smoothstep(0.15, 1.45, depthDiff);
    vec3 baseCol = mix(shallowWater, deepWater, depthTintMix);
    baseCol = mix(baseCol, shallowWater * 1.15, foam * 0.35);

    vec3 iceCol = mix(vec3(0.66, 0.86, 0.96), vec3(0.90, 0.97, 1.0), foam * 0.6 + edgeMask * 0.4);
    baseCol = mix(baseCol, iceCol, clamp(uFrozen, 0.0, 1.0));

    vec3 reflDir = reflect(-viewDir, n);
    vec3 reflSky = mix(uFogColor, uSkyColor * 1.15, clamp(reflDir.y * 1.4, 0.0, 1.0));
    float reflAmt = (uReflectionsEnabled > 0.5) ? clamp(fresnel * 0.82 + 0.08, 0.0, 0.88) : clamp(fresnel * 0.35, 0.0, 0.45);
    vec3 col = mix(baseCol, reflSky, reflAmt);

    col += uSunColor * spec * (1.25 + uFrozen * 0.45);
    float totalFoam = clamp(max(shoreFoam, edgeMask * foam * 0.55) + rainRipple * 0.35, 0.0, 1.0);
    col = mix(col, vec3(0.90, 0.97, 1.0), totalFoam * (1.0 - uFrozen * 0.5) * 0.72);

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.52));
    col = mix(col, uFogColor, clamp(fogFactor, 0.0, 0.92));
    float alpha = mix(clamp(0.64 + depthDiff * 0.25 + totalFoam * 0.2, 0.62, 0.94), 0.96, uFrozen);
    fragColor = vec4(col, alpha);
}
"""
}
