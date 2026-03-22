#version 300 es
precision highp float;

in vec4 vColor;
in float vLife;

out vec4 fragColor;

void main() {
    vec2 coord = gl_PointCoord - vec2(0.5);
    float dist = length(coord);
    if (dist > 0.5) discard;

    float alpha = smoothstep(0.5, 0.1, dist) * vLife;
    float glow = exp(-dist * 4.0) * 0.8;

    vec3 color = vColor.rgb + vec3(glow);
    fragColor = vec4(color, alpha * vColor.a);
}
