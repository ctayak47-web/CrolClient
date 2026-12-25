#version 330
precision highp float;
precision highp int;

uniform sampler2D Sampler0;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float a = texture(Sampler0, texCoord).a;
    fragColor = vec4(vertexColor.rgb, vertexColor.a * a);
}
