#version 330
precision highp float;
precision highp int;

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 localPos;
in vec2 texCoord;
flat in vec2 halfSize;
flat in vec4 radii;

out vec4 fragColor;

float cornerRadius(vec2 p) {
    return p.x < 0.0 ? (p.y < 0.0 ? radii.x : radii.w) : (p.y < 0.0 ? radii.y : radii.z);
}

void main() {
    float radius = cornerRadius(localPos);
    vec2 q = abs(localPos) - halfSize + radius;
    float roundedBoxSDF = min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - radius;
    float coverage = clamp(0.5 - roundedBoxSDF / max(fwidth(roundedBoxSDF), 1e-4), 0.0, 1.0);
    vec2 uv = clamp((localPos + halfSize) / max(2.0 * halfSize, vec2(1e-4)), 0.0, 1.0);
    vec4 tex = texture(Sampler0, uv);
    fragColor = vec4(vertexColor.rgb * tex.rgb, vertexColor.a * tex.a * coverage);
}
