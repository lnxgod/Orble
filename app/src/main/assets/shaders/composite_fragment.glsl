#version 300 es
precision highp float;

in vec2 vTexCoord;
out vec4 fragColor;

uniform sampler2D uSceneTexture;
uniform sampler2D uBloomTexture;
uniform float uBloomIntensity;
uniform float uExposure;
uniform float uVignetteIntensity;

void main() {
    vec3 scene = texture(uSceneTexture, vTexCoord).rgb;
    vec3 bloom = texture(uBloomTexture, vTexCoord).rgb;

    vec3 color = scene + bloom * uBloomIntensity;

    // Exposure
    color = vec3(1.0) - exp(-color * uExposure);

    // Vignette
    vec2 uv = vTexCoord * 2.0 - 1.0;
    float vignette = 1.0 - dot(uv, uv) * uVignetteIntensity;
    color *= clamp(vignette, 0.0, 1.0);

    // Chromatic aberration (subtle)
    float aberration = 0.002;
    float r = texture(uSceneTexture, vTexCoord + vec2(aberration, 0.0)).r;
    float b = texture(uSceneTexture, vTexCoord - vec2(aberration, 0.0)).b;
    color.r = mix(color.r, r, 0.3);
    color.b = mix(color.b, b, 0.3);

    fragColor = vec4(color, 1.0);
}
