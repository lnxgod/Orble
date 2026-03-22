#version 300 es
precision highp float;

in vec3 vWorldPos;
out vec4 fragColor;

uniform float uTime;

// Procedural space skybox with stars and nebula
float hash(vec3 p) {
    p = fract(p * vec3(443.897, 441.423, 437.195));
    p += dot(p, p.yzx + 19.19);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);

    float a = hash(i);
    float b = hash(i + vec3(1.0, 0.0, 0.0));
    float c = hash(i + vec3(0.0, 1.0, 0.0));
    float d = hash(i + vec3(1.0, 1.0, 0.0));
    float e = hash(i + vec3(0.0, 0.0, 1.0));
    float f1 = hash(i + vec3(1.0, 0.0, 1.0));
    float g = hash(i + vec3(0.0, 1.0, 1.0));
    float h = hash(i + vec3(1.0, 1.0, 1.0));

    return mix(mix(mix(a, b, f.x), mix(c, d, f.x), f.y),
               mix(mix(e, f1, f.x), mix(g, h, f.x), f.y), f.z);
}

void main() {
    vec3 dir = normalize(vWorldPos);

    // Deep space background
    vec3 color = vec3(0.01, 0.01, 0.03);

    // Stars
    float stars = hash(floor(dir * 300.0));
    stars = smoothstep(0.98, 1.0, stars);
    float twinkle = 0.7 + 0.3 * sin(uTime * 2.0 + hash(floor(dir * 300.0)) * 100.0);
    color += vec3(stars) * twinkle;

    // Bright stars with color
    float brightStar = hash(floor(dir * 100.0));
    brightStar = smoothstep(0.995, 1.0, brightStar);
    vec3 starColor = vec3(
        0.8 + 0.2 * sin(hash(floor(dir * 100.0)) * 6.28),
        0.8 + 0.2 * sin(hash(floor(dir * 100.0 + 1.0)) * 6.28),
        1.0
    );
    color += brightStar * starColor * 2.0;

    // Nebula
    float n1 = noise(dir * 3.0 + uTime * 0.02);
    float n2 = noise(dir * 6.0 - uTime * 0.01);
    float n3 = noise(dir * 12.0 + uTime * 0.03);
    float nebula = n1 * 0.5 + n2 * 0.3 + n3 * 0.2;
    nebula = smoothstep(0.3, 0.8, nebula) * 0.15;

    vec3 nebulaColor1 = vec3(0.2, 0.05, 0.4);
    vec3 nebulaColor2 = vec3(0.05, 0.2, 0.5);
    color += mix(nebulaColor1, nebulaColor2, n2) * nebula;

    fragColor = vec4(color, 1.0);
}
