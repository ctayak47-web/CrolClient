#version 330
precision highp float;
precision highp int;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
layout(std140) uniform CrolPost {
    vec4 Params4;
    vec4 Params2_4;
    vec4 SkyRot4;
    vec4 ViewScale4;
    vec4 CloudDrift4;
    vec4 SkyZenith4;
    vec4 SkyHorizon4;
    vec4 SkyNadir4;
    vec4 SunDir4;
    vec4 SunColor4;
    vec4 CloudLit4;
    vec4 CloudShadow4;
    vec4 HazeColor4;
    vec4 GlowDir4;
};

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

vec3 getSkyDirection(vec3 v) {
    vec3 p = vec3(v.x, v.y * SkyRot4.x + v.z * SkyRot4.y, v.z * SkyRot4.x - v.y * SkyRot4.y);
    p = normalize(p);
    return vec3(p.x * SkyRot4.z + p.z * SkyRot4.w, p.y, p.z * SkyRot4.z - p.x * SkyRot4.w);
}

float hash21(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float valueNoise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = p - i;
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// Fast 2-octave 2D cloud layer (mobile GPU friendly: ~8 hashes/pixel vs 120+ 3D hashes).
vec4 cloudLayer(vec3 dir, float sunAlign) {
    float cover = Params4.z;
    if (cover <= 0.001 || dir.y < 0.025) {
        return vec4(0.0);
    }

    float cloudDark = Params4.w;
    float dy = max(dir.y, 0.065);
    float scale = Params2_4.x * 0.72;
    vec2 uv = (dir.xz / dy) * scale + CloudDrift4.xy;

    float n = 0.68 * valueNoise2(uv) + 0.32 * valueNoise2(uv * 2.13 + vec2(1.7, CloudDrift4.z));
    float c = clamp(cover, 0.0, 1.0);
    float threshold = mix(0.68, 0.30, c);
    float density = smoothstep(threshold, threshold + 0.28, n);
    if (density <= 0.001) {
        return vec4(0.0);
    }

    float litFactor = clamp(0.35 + 0.65 * (n - threshold) * 2.2, 0.0, 1.0) * (1.0 - 0.45 * cloudDark);
    vec3 shadow = CloudShadow4.xyz * (1.0 - 0.50 * cloudDark);
    vec3 lit = CloudLit4.xyz;
    vec3 col = mix(shadow, lit, litFactor);

    float s2 = sunAlign * sunAlign;
    float s4 = s2 * s2;
    col += SunColor4.xyz * (s4 * 0.22 * (1.0 - cloudDark));

    float horizonFade = smoothstep(0.025, 0.22, dir.y);
    float distant = 1.0 - smoothstep(0.08, 0.60, dir.y);
    col = mix(col, SkyHorizon4.xyz, distant * 0.52);

    float alpha = density * horizonFade * mix(0.55, 0.90, c);
    return vec4(col, alpha);
}

vec3 weatherSky(vec3 dir, bool liteMode) {
    float sunAlign = max(dot(dir, SunDir4.xyz), 0.0);

    float up = clamp(dir.y, 0.0, 1.0);
    vec3 color = mix(SkyHorizon4.xyz, SkyZenith4.xyz, pow(up, 0.58));
    color = mix(color, SkyNadir4.xyz, smoothstep(0.0, 0.62, -dir.y));

    float s2 = sunAlign * sunAlign;
    float s4 = s2 * s2;
    float s8 = s4 * s4;
    float s16 = s8 * s8;
    float glare = s4 * s2 * sunAlign * 0.14 + s16 * s8 * 0.35;
    float horizonFade = 0.30 + 0.70 * smoothstep(-0.20, 0.10, dir.y);
    color += SunColor4.xyz * (glare * Params4.y * horizonFade);

    if (!liteMode) {
        vec4 clouds = cloudLayer(dir, sunAlign);
        color = mix(color, clouds.rgb, clouds.a);

        float hazeAmount = Params2_4.y;
        if (hazeAmount > 0.001) {
            float band = exp(-abs(dir.y) * (3.4 - 1.6 * hazeAmount));
            float g = max(dot(dir, GlowDir4.xyz), 0.0);
            float g2 = g * g;
            float sun = 0.75 + 0.50 * g2 * g2 * Params2_4.z;
            color += HazeColor4.xyz * (hazeAmount * band * sun);
        }
    }

    color = vec3(1.0) - exp(-color * 1.85);
    return clamp(color, 0.0, 1.0);
}

void main() {
    float amount = clamp(Params4.x, 0.0, 1.0);
    if (amount <= 0.001) {
        fragColor = texture(InSampler, texCoord);
        return;
    }

    bool liteMode = Params2_4.w > 0.5;
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 viewDirection = normalize(vec3(ndc.x * ViewScale4.x, ndc.y * ViewScale4.y, -1.0));
    vec3 skyDirection = getSkyDirection(viewDirection);
    vec3 shaderColor = weatherSky(skyDirection, liteMode);

    float lowerSky = 1.0 - smoothstep(-0.18, 0.18, skyDirection.y);
    float blend = clamp(mix(amount, max(amount, 0.96), lowerSky * smoothstep(0.02, 0.18, amount)), 0.0, 1.0);

    if (blend > 0.999) {
        fragColor = vec4(shaderColor, 1.0);
    } else {
        vec4 source = texture(InSampler, texCoord);
        fragColor = vec4(mix(source.rgb, shaderColor, blend), source.a);
    }
}
