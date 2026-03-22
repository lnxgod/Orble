#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;

uniform mat4 uViewMatrix;
uniform mat4 uProjectionMatrix;

out vec3 vWorldPos;

void main() {
    vWorldPos = aPosition;
    mat4 rotView = mat4(mat3(uViewMatrix));
    vec4 pos = uProjectionMatrix * rotView * vec4(aPosition, 1.0);
    gl_Position = pos.xyww;
}
