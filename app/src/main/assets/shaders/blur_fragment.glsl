#version 300 es
precision highp float;

in vec2 vTexCoord;
out vec4 fragColor;

uniform sampler2D uImage;
uniform bool uHorizontal;
uniform float uTexelSize;

const float weights[5] = float[](0.227027, 0.1945946, 0.1216216, 0.054054, 0.016216);

void main() {
    vec3 result = texture(uImage, vTexCoord).rgb * weights[0];

    if (uHorizontal) {
        for (int i = 1; i < 5; i++) {
            result += texture(uImage, vTexCoord + vec2(uTexelSize * float(i), 0.0)).rgb * weights[i];
            result += texture(uImage, vTexCoord - vec2(uTexelSize * float(i), 0.0)).rgb * weights[i];
        }
    } else {
        for (int i = 1; i < 5; i++) {
            result += texture(uImage, vTexCoord + vec2(0.0, uTexelSize * float(i))).rgb * weights[i];
            result += texture(uImage, vTexCoord - vec2(0.0, uTexelSize * float(i))).rgb * weights[i];
        }
    }

    fragColor = vec4(result, 1.0);
}
