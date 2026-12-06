package com.example.engine

internal object PostFxShaderSources {
    const val FULLSCREEN_VS = """#version 300 es
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aUv;
out vec2 vUv;
void main() {
    vUv = aUv;
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    const val SSAO_RAYS_FS = """#version 300 es
precision highp float;

in vec2 vUv;

uniform sampler2D uDepthTex;
uniform vec2 uTexelSize;
uniform vec2 uSunScreenPos;
uniform float uSunVisible;
uniform float uSsaoEnabled;
uniform float uRaysEnabled;
uniform float uNearPlane;
uniform float uFarPlane;

out vec4 fragColor;

float linearDepth(vec2 uv) {
    float d = texture(uDepthTex, clamp(uv, 0.001, 0.999)).r;
    float z = d * 2.0 - 1.0;
    return (2.0 * uNearPlane * uFarPlane) / max(uFarPlane + uNearPlane - z * (uFarPlane - uNearPlane), 0.001);
}

void main() {
    float centerRaw = texture(uDepthTex, vUv).r;
    float centerLin = linearDepth(vUv);

    float ao = 1.0;
    if (uSsaoEnabled > 0.5 && centerRaw < 0.9995) {
        vec2 dirs[8] = vec2[](
            vec2(1.0, 0.0), vec2(-1.0, 0.0), vec2(0.0, 1.0), vec2(0.0, -1.0),
            vec2(0.707, 0.707), vec2(-0.707, 0.707), vec2(0.707, -0.707), vec2(-0.707, -0.707)
        );
        float ang = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) * 6.28318;
        float c = cos(ang);
        float s = sin(ang);
        mat2 rot = mat2(c, -s, s, c);

        float occ = 0.0;
        float radiusPx = clamp(24.0 / max(centerLin, 1.5), 2.5, 11.0);
        for (int i = 0; i < 8; i++) {
            vec2 off = (rot * dirs[i]) * uTexelSize * radiusPx;
            float sLin = linearDepth(vUv + off);
            float diff = centerLin - sLin;
            if (diff > 0.05 && diff < 2.2) {
                occ += smoothstep(0.05, 0.55, diff) * (1.0 - smoothstep(1.2, 2.2, diff));
            }
        }
        ao = clamp(1.0 - (occ / 8.0) * 0.62, 0.42, 1.0);
    }

    float rays = 0.0;
    if (uRaysEnabled > 0.5 && uSunVisible > 0.01) {
        vec2 deltaUv = (vUv - uSunScreenPos) * (1.0 / 12.0) * 0.88;
        vec2 sampleUv = vUv;
        float weight = 1.0;
        for (int i = 0; i < 12; i++) {
            sampleUv -= deltaUv;
            if (sampleUv.x < 0.0 || sampleUv.x > 1.0 || sampleUv.y < 0.0 || sampleUv.y > 1.0) break;
            float d = texture(uDepthTex, sampleUv).r;
            float skyHit = step(0.9992, d);
            rays += skyHit * weight;
            weight *= 0.88;
        }
        rays = (rays / 12.0) * uSunVisible;
    }

    fragColor = vec4(ao, clamp(rays, 0.0, 1.0), 0.0, 1.0);
}
"""

    const val BLOOM_EXTRACT_FS = """#version 300 es
precision highp float;
in vec2 vUv;
uniform sampler2D uHdrTex;
out vec4 fragColor;
void main() {
    vec3 col = texture(uHdrTex, vUv).rgb;
    float lum = dot(col, vec3(0.2126, 0.7152, 0.0722));
    vec3 bright = max(col - vec3(0.88), vec3(0.0)) * smoothstep(0.76, 1.48, lum);
    fragColor = vec4(bright, 1.0);
}
"""

    const val GAUSSIAN_BLUR_FS = """#version 300 es
precision highp float;
in vec2 vUv;
uniform sampler2D uInputTex;
uniform vec2 uDirection;
out vec4 fragColor;
void main() {
    float weights[5] = float[](0.227027, 0.1945946, 0.1216216, 0.054054, 0.016216);
    vec3 res = texture(uInputTex, vUv).rgb * weights[0];
    for (int i = 1; i < 5; i++) {
        vec2 off = uDirection * float(i);
        res += texture(uInputTex, vUv + off).rgb * weights[i];
        res += texture(uInputTex, vUv - off).rgb * weights[i];
    }
    fragColor = vec4(res, 1.0);
}
"""

    const val POSTFX_FS = """#version 300 es
precision highp float;
in vec2 vUv;
uniform sampler2D uHdrTex;
uniform sampler2D uBloomTex;
uniform sampler2D uSsaoRaysTex;
uniform vec2 uTexelSize;
uniform vec3 uSunColor;
uniform float uBloomEnabled;
uniform float uSsaoEnabled;
uniform float uRaysEnabled;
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

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

// Fast single-pass FXAA directional edge smoothing tuned for mobile GPU
vec3 sampleHdrFxaa(vec2 uv, vec2 px) {
    vec3 rgbM  = texture(uHdrTex, uv).rgb;
    vec3 rgbNW = texture(uHdrTex, uv + vec2(-px.x, -px.y)).rgb;
    vec3 rgbNE = texture(uHdrTex, uv + vec2( px.x, -px.y)).rgb;
    vec3 rgbSW = texture(uHdrTex, uv + vec2(-px.x,  px.y)).rgb;
    vec3 rgbSE = texture(uHdrTex, uv + vec2( px.x,  px.y)).rgb;

    float lM  = luma(rgbM);
    float lNW = luma(rgbNW);
    float lNE = luma(rgbNE);
    float lSW = luma(rgbSW);
    float lSE = luma(rgbSE);

    float lMin = min(lM, min(min(lNW, lNE), min(lSW, lSE)));
    float lMax = max(lM, max(max(lNW, lNE), max(lSW, lSE)));
    float contrast = lMax - lMin;
    if (contrast < max(0.05, lMax * 0.12)) {
        return rgbM;
    }

    vec2 dir;
    dir.x = -((lNW + lNE) - (lSW + lSE));
    dir.y =  ((lNW + lSW) - (lNE + lSE));
    float dirReduce = max((lNW + lNE + lSW + lSE) * 0.03125, 0.0078125);
    float rcpDirMin = 1.0 / (min(abs(dir.x), abs(dir.y)) + dirReduce);
    dir = clamp(dir * rcpDirMin, vec2(-4.0), vec2(4.0)) * px;

    vec3 rgbA = 0.5 * (
        texture(uHdrTex, uv + dir * (1.0 / 3.0 - 0.5)).rgb +
        texture(uHdrTex, uv + dir * (2.0 / 3.0 - 0.5)).rgb
    );
    vec3 rgbB = rgbA * 0.5 + 0.25 * (
        texture(uHdrTex, uv + dir * -0.5).rgb +
        texture(uHdrTex, uv + dir *  0.5).rgb
    );
    float lB = luma(rgbB);
    return (lB < lMin || lB > lMax) ? rgbA : rgbB;
}

void main() {
    vec3 col = sampleHdrFxaa(vUv, uTexelSize);

    if (uDehydrationBlur > 0.01) {
        vec2 off = uTexelSize * (2.5 * uDehydrationBlur);
        col = (col +
            texture(uHdrTex, vUv + vec2(off.x, 0.0)).rgb +
            texture(uHdrTex, vUv - vec2(off.x, 0.0)).rgb +
            texture(uHdrTex, vUv + vec2(0.0, off.y)).rgb +
            texture(uHdrTex, vUv - vec2(0.0, off.y)).rgb) * 0.2;
    }

    vec2 ssaoRays = texture(uSsaoRaysTex, vUv).rg;
    if (uSsaoEnabled > 0.5) {
        col *= mix(1.0, ssaoRays.r, 0.72);
    }
    if (uRaysEnabled > 0.5) {
        col += uSunColor * ssaoRays.g * 0.34;
    }
    if (uBloomEnabled > 0.5) {
        col += texture(uBloomTex, vUv).rgb * 0.85;
    }

    col = acesFilm(col * 1.08);

    float radial = length(vUv - vec2(0.5)) * 1.45;
    float subtleVig = smoothstep(0.65, 1.35, radial) * 0.14;
    col *= (1.0 - subtleVig);

    float vig = smoothstep(0.45, 1.05, radial);
    col = mix(col, vec3(0.65, 0.08, 0.06), vig * uDangerVignette * 0.65);
    col = mix(col, vec3(0.18, 0.55, 0.85), vig * uColdVignette * 0.55);

    fragColor = vec4(col, 1.0);
}
"""
}
