#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;
layout(location = 1) in float aAlpha;

uniform mat4 uViewMatrix;
uniform mat4 uProjectionMatrix;
uniform vec3 uColor;

out vec4 vColor;

void main() {
    vColor = vec4(uColor, aAlpha);
    gl_Position = uProjectionMatrix * uViewMatrix * vec4(aPosition, 1.0);
}
