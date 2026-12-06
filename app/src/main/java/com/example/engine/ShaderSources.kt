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

    const val SKY_VS = """#version 300 es
layout(location = 0) in vec2 aPos;
out vec2 vNdc;
void main() {
    vNdc = aPos;
    gl_Position = vec4(aPos, 0.9999, 1.0);
}
"""

    const val SKY_FS = """#version 300 es
precision highp float;

in vec2 vNdc;

uniform mat4 uInvProj;
uniform mat4 uInvView;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyZenith;
uniform vec3 uSkyHorizon;
uniform vec3 uFogColor;
uniform float uTime;
uniform float uNightAmount;
uniform float uCloudsEnabled;
uniform float uCloudDensity;
uniform float uLightningFlash;
uniform float uIsCavern;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    mat2 rot = mat2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        v += a * vnoise(p);
        p = rot * p * 2.04 + vec2(17.1, 31.4);
        a *= 0.5;
    }
    return v;
}

void main() {
    if (uIsCavern > 0.5) {
        fragColor = vec4(uFogColor, 1.0);
        return;
    }
    vec4 clipPos = vec4(vNdc, 1.0, 1.0);
    vec4 viewPos = uInvProj * clipPos;
    viewPos /= max(viewPos.w, 0.0001);
    vec3 dir = normalize((uInvView * vec4(viewPos.xyz, 0.0)).xyz);

    float elev = clamp(dir.y, 0.0, 1.0);
    vec3 sky = mix(uSkyHorizon, uSkyZenith, pow(elev, 0.52));

    // Mie horizon haze & solar disc
    vec3 sDir = normalize(uSunDir);
    float sunDot = max(dot(dir, sDir), 0.0);
    float mieGlow = pow(sunDot, 10.0) * 0.48 + pow(sunDot, 72.0) * 0.65;
    float sunDisc = smoothstep(0.9985, 0.9996, sunDot) * (1.0 - uNightAmount * 0.85);
    sky += uSunColor * (mieGlow * (1.0 - uNightAmount * 0.7) + sunDisc * 3.2);

    // Night stars & crescent moon
    if (uNightAmount > 0.05 && dir.y > 0.04) {
        vec2 starUv = dir.xz / (dir.y + 0.35) * 95.0;
        vec2 cell = floor(starUv);
        vec2 f = fract(starUv) - 0.5;
        float rnd = hash21(cell);
        if (rnd > 0.972) {
            float twinkle = 0.6 + 0.4 * sin(uTime * (2.5 + rnd * 4.0) + rnd * 30.0);
            float star = smoothstep(0.26, 0.03, length(f)) * twinkle;
            sky += vec3(0.85, 0.92, 1.0) * star * uNightAmount * smoothstep(0.04, 0.25, dir.y) * 1.4;
        }
        vec3 moonDir = normalize(vec3(-sDir.x * 0.8, 0.46, -sDir.z));
        float mDot = max(dot(dir, moonDir), 0.0);
        float moon = smoothstep(0.9978, 0.9989, mDot);
        sky += vec3(0.82, 0.90, 1.0) * moon * uNightAmount * 1.35;
    }

    // Drifting multi-layer volumetric clouds
    if (uCloudsEnabled > 0.5 && dir.y > 0.025) {
        float horizonFade = smoothstep(0.025, 0.18, dir.y);
        vec2 cUv1 = dir.xz / (dir.y + 0.16) * 1.35 + vec2(uTime * 0.012, uTime * 0.005);
        vec2 cUv2 = dir.xz / (dir.y + 0.22) * 2.15 + vec2(-uTime * 0.008, uTime * 0.014);
        float n1 = fbm(cUv1);
        float n2 = fbm(cUv2);
        float cover = mix(0.47, 0.32, clamp(uCloudDensity, 0.0, 1.0));
        float cloudAlpha = smoothstep(cover, cover + 0.28, n1 * 0.68 + n2 * 0.32) * horizonFade * 0.86;
        float lightFace = clamp(0.48 + 0.52 * (n1 - n2 + 0.35 * sunDot), 0.25, 1.0);
        vec3 cloudLit = mix(uSkyHorizon * 0.72, uSunColor * 0.95 + vec3(0.32), lightFace);
        vec3 cloudShadow = mix(uSkyZenith * 0.65, vec3(0.28, 0.32, 0.40), clamp(uCloudDensity, 0.0, 1.0));
        vec3 cloudCol = mix(cloudShadow, cloudLit, lightFace);
        sky = mix(sky, cloudCol, cloudAlpha);
    }

    if (uLightningFlash > 0.01) {
        sky += vec3(0.68, 0.80, 1.0) * uLightningFlash * (0.45 + 0.55 * (1.0 - elev));
    }

    if (dir.y < 0.05) {
        sky = mix(uFogColor, sky, smoothstep(-0.04, 0.05, dir.y));
    }
    fragColor = vec4(sky, 1.0);
}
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
    float gust = sin(uWindTime * 2.2 + worldPos.x * 0.65 + worldPos.z * 0.50) * 0.75 +
                 cos(uWindTime * 3.7 + worldPos.z * 0.9) * 0.25;
    float sway = gust * uWindStrength * aWindWeight;
    worldPos.x += sway;
    worldPos.z += sway * 0.38;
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
uniform sampler2D uNormalTex;
uniform vec2 uShadowTexelSize;

uniform vec4 uBaseColor;      // rgb + alpha
uniform vec4 uMaterialParams; // x=roughness, y=metallic, z=emissive, w=useTex
uniform float uUseNormal;
uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uAmbientColor;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform float uSnowAmount;
uniform float uReceiveSnow;
uniform float uRainWetness;
uniform float uLightningFlash;

// 2 dynamic point lights: [0] Campfire, [1] Oil Lantern
uniform vec4 uPointLight0PosRad;
uniform vec3 uPointLight0Color;
uniform vec4 uPointLight1PosRad;
uniform vec3 uPointLight1Color;

out vec4 fragColor;

const float PI = 3.14159265;

vec3 perturbNormal(vec3 N, vec3 p, vec2 uv) {
    vec3 mapN = texture(uNormalTex, uv).xyz * 2.0 - 1.0;
    vec3 dp1 = dFdx(p);
    vec3 dp2 = dFdy(p);
    vec2 duv1 = dFdx(uv);
    vec2 duv2 = dFdy(uv);
    vec3 dp2perp = cross(dp2, N);
    vec3 dp1perp = cross(N, dp1);
    vec3 T = dp2perp * duv1.x + dp1perp * duv2.x;
    vec3 B = dp2perp * duv1.y + dp1perp * duv2.y;
    float maxSq = max(dot(T, T), dot(B, B));
    if (maxSq < 1e-6) return N;
    float invmax = inversesqrt(maxSq);
    return normalize(mat3(T * invmax, B * invmax, N) * mapN);
}

float computeShadowPoissonPCF(vec4 sc, vec3 n, vec3 lDir) {
    vec3 proj = sc.xyz / sc.w;
    proj = proj * 0.5 + 0.5;
    if (proj.z > 1.0 || proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0) {
        return 1.0;
    }
    float bias = max(0.0020 * (1.0 - dot(n, lDir)), 0.0006);
    vec2 poisson[16] = vec2[](
        vec2(-0.9420, -0.3991), vec2(0.9456, -0.7689), vec2(-0.0942, -0.9294), vec2(0.3449, 0.2939),
        vec2(-0.9159, 0.4577), vec2(-0.8154, -0.8791), vec2(-0.3828, 0.2768), vec2(0.9748, 0.7565),
        vec2(0.4432, -0.9751), vec2(0.5374, -0.4737), vec2(-0.2650, -0.4189), vec2(0.7920, 0.1909),
        vec2(-0.2419, 0.9971), vec2(-0.8141, 0.9144), vec2(0.1998, 0.7864), vec2(0.1438, -0.1410)
    );
    float ang = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) * 6.28318;
    float ca = cos(ang);
    float sa = sin(ang);
    mat2 rot = mat2(ca, -sa, sa, ca);
    float radius = 1.85;
    float lit = 0.0;
    for (int i = 0; i < 16; i++) {
        vec2 off = (rot * poisson[i]) * uShadowTexelSize * radius;
        float d = texture(uShadowMap, proj.xy + off).r;
        lit += (proj.z - bias <= d) ? 1.0 : 0.18;
    }
    return lit / 16.0;
}

float distributionGGX(float nDotH, float rough) {
    float a = rough * rough;
    float a2 = a * a;
    float denom = nDotH * nDotH * (a2 - 1.0) + 1.0;
    return a2 / max(PI * denom * denom, 0.0001);
}

float geometrySmith(float nDotV, float nDotL, float rough) {
    float r = rough + 1.0;
    float k = (r * r) / 8.0;
    float gv = nDotV / (nDotV * (1.0 - k) + k);
    float gl = nDotL / (nDotL * (1.0 - k) + k);
    return gv * gl;
}

vec3 fresnelSchlick(float cosTheta, vec3 f0) {
    return f0 + (1.0 - f0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

vec3 cookTorranceBrdf(vec3 albedo, vec3 n, vec3 v, vec3 l, vec3 lightCol, float rough, float metal) {
    float nDotL = max(dot(n, l), 0.0);
    if (nDotL <= 0.0) return vec3(0.0);
    float nDotV = max(dot(n, v), 0.001);
    vec3 h = normalize(l + v);
    float nDotH = max(dot(n, h), 0.0);
    float hDotV = max(dot(h, v), 0.0);

    vec3 f0 = mix(vec3(0.04), albedo, metal);
    float ndf = distributionGGX(nDotH, rough);
    float geo = geometrySmith(nDotV, nDotL, rough);
    vec3 f = fresnelSchlick(hDotV, f0);

    vec3 spec = (ndf * geo * f) / max(4.0 * nDotV * nDotL, 0.001);
    vec3 kD = (vec3(1.0) - f) * (1.0 - metal);
    return (kD * albedo / PI + spec) * lightCol * nDotL * 2.15;
}

vec3 calcPointLight(vec4 posRad, vec3 color, vec3 wPos, vec3 n, vec3 viewDir, vec3 albedo, float rough, float metal) {
    if (posRad.w <= 0.01) return vec3(0.0);
    vec3 toL = posRad.xyz - wPos;
    float dist = length(toL);
    if (dist >= posRad.w) return vec3(0.0);
    vec3 lDir = toL / max(dist, 0.001);
    float att = pow(1.0 - dist / posRad.w, 1.75);
    return cookTorranceBrdf(albedo, n, viewDir, lDir, color * att, rough, metal);
}

void main() {
    vec3 geoN = normalize(vNormal);
    vec3 n = (uUseNormal > 0.5 && uMaterialParams.w > 0.5) ? perturbNormal(geoN, vWorldPos, vUv) : geoN;
    vec3 viewDir = normalize(uCameraPos - vWorldPos);
    vec3 lDir = normalize(uSunDir);

    vec3 texRgb = (uMaterialParams.w > 0.5) ? texture(uAlbedoTex, vUv).rgb : vec3(1.0);
    vec3 albedo = uBaseColor.rgb * texRgb;

    float rough = clamp(uMaterialParams.x, 0.08, 1.0);
    float metal = clamp(uMaterialParams.y, 0.0, 1.0);
    float emissive = uMaterialParams.z;

    if (uRainWetness > 0.01 && emissive < 0.3 && uSnowAmount < 0.35) {
        float upSurface = smoothstep(0.15, 0.85, geoN.y);
        float wet = uRainWetness * upSurface;
        albedo *= mix(1.0, 0.72, wet);
        rough = mix(rough, 0.14, wet * 0.85);
    }

    if (uSnowAmount > 0.01 && uReceiveSnow > 0.5 && emissive < 0.3) {
        float upSlope = smoothstep(0.32, 0.80, geoN.y);
        float meltFactor = 1.0;
        if (uPointLight0PosRad.w > 0.1) {
            float fireDist = length(vWorldPos.xz - uPointLight0PosRad.xz);
            meltFactor = smoothstep(1.8, 4.8, fireDist);
        }
        float snowMask = clamp(upSlope * uSnowAmount * meltFactor, 0.0, 0.94);
        albedo = mix(albedo, vec3(0.91, 0.95, 0.99), snowMask);
        rough = mix(rough, 0.42, snowMask * 0.7);
    }

    float shadow = computeShadowPoissonPCF(vShadowCoord, geoN, lDir);
    vec3 sunRadiance = uSunColor + vec3(0.75, 0.86, 1.0) * uLightningFlash;
    vec3 direct = cookTorranceBrdf(albedo, n, viewDir, lDir, sunRadiance, rough, metal) * shadow;

    float contactAo = mix(0.74, 1.0, clamp(vWorldPos.y * 1.6 + 0.35, 0.0, 1.0));
    vec3 skyAmb = uAmbientColor + vec3(0.32, 0.40, 0.55) * uLightningFlash;
    vec3 hemiAmbient = skyAmb * mix(0.68, 1.18, n.y * 0.5 + 0.5) * albedo * contactAo;

    float rim = pow(1.0 - max(dot(n, viewDir), 0.0), 4.0) * (0.14 + 0.36 * (1.0 - rough));
    vec3 pointContrib =
        calcPointLight(uPointLight0PosRad, uPointLight0Color, vWorldPos, n, viewDir, albedo, rough, metal) +
        calcPointLight(uPointLight1PosRad, uPointLight1Color, vWorldPos, n, viewDir, albedo, rough, metal);

    vec3 color = hemiAmbient + direct + pointContrib + skyAmb * rim + albedo * emissive;

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.52));
    color = mix(color, uFogColor, clamp(fogFactor, 0.0, 0.92));

    fragColor = vec4(color, uBaseColor.a);
}
"""

    const val GRASS_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;
layout(location = 3) in float aWindWeight;
layout(location = 4) in vec4 aInstance; // xyz=worldPos, w=scale

uniform mat4 uViewProj;
uniform mat4 uLightMvp;
uniform float uWindTime;
uniform float uWindStrength;
uniform vec3 uPlayerPos;

out vec3 vWorldPos;
out vec3 vNormal;
out float vTipFactor;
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

    // Interactive player push-aside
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
    vShadowCoord = uLightMvp * vec4(worldPos, 1.0);
    gl_Position = uViewProj * vec4(worldPos, 1.0);
}
"""

    const val GRASS_FS = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in float vTipFactor;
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
    vec3 albedo = mix(uRootColor, uTipColor, clamp(vTipFactor, 0.0, 1.0));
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

    // Depth-based shore foam
    vec2 screenUv = (vClipPos.xy / max(vClipPos.w, 0.0001)) * 0.5 + 0.5;
    float sceneZ = linearizeDepth(texture(uSceneDepthTex, clamp(screenUv, 0.001, 0.999)).r);
    float waterZ = linearizeDepth(gl_FragCoord.z);
    float depthDiff = max(sceneZ - waterZ, 0.0);
    float shoreFoam = (1.0 - smoothstep(0.04, 0.68, depthDiff)) * (0.55 + 0.45 * foam);

    // Rain ripple rings when raining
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

    // Analytical reflected sky + sun shimmer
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
