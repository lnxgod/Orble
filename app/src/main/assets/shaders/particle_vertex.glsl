#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aColor;
layout(location = 2) in float aSize;
layout(location = 3) in float aLife;

uniform mat4 uViewMatrix;
uniform mat4 uProjectionMatrix;

out vec4 vColor;
out float vLife;

void main() {
    vColor = aColor;
    vLife = aLife;
    vec4 viewPos = uViewMatrix * vec4(aPosition, 1.0);
    gl_Position = uProjectionMatrix * viewPos;
    gl_PointSize = aSize * (300.0 / -viewPos.z);
}
