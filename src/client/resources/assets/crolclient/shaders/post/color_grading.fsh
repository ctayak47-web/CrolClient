#version 330
precision highp float;
precision highp int;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
layout(std140) uniform CrolColor {
    vec4 Params;
    vec4 TintColor;
};

uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    float tintStrength = Params.x;
    float saturation = Params.y;
    float contrast = Params.z;
    float brightness = Params.w;
    float vignette = TintColor.a;

    float luma = dot(c, vec3(0.2126, 0.7152, 0.0722));
    c = mix(vec3(luma), c, saturation);
    c = (c - vec3(0.5)) * contrast + vec3(0.5);
    c *= brightness;
    c = mix(c, c * (TintColor.rgb * 1.6 + vec3(0.15)), tintStrength);

    vec2 d = texCoord - vec2(0.5);
    float v = smoothstep(0.85, 0.25, length(d) * (0.9 + vignette));
    c *= mix(1.0, 0.55 + 0.45 * v, vignette);

    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
