#version 330

#ifdef GL_ES
precision highp float;
precision highp int;
#endif

in vec4 vertexColor;
in vec2 localPos;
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
    float aa = max(fwidth(roundedBoxSDF), 1e-4);
    float thickness = max(0.75, aa);
    float outer = clamp(0.5 - roundedBoxSDF / aa, 0.0, 1.0);
    float inner = clamp(0.5 + (roundedBoxSDF + thickness) / aa, 0.0, 1.0);
    float fresnel = mix(0.65, 1.35, clamp(0.5 - localPos.y / max(2.0 * halfSize.y, 1.0), 0.0, 1.0));
    fragColor = vec4(vertexColor.rgb, clamp(vertexColor.a * fresnel, 0.0, 1.0) * outer * inner);
}
