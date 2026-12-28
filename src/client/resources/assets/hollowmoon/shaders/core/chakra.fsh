#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:oit.glsl>

// U packs a surface style: U = style * 64 + 1 + u, with u in 0..62. See FxSurface.
layout(location = 0) in vec2 energyUv;
layout(location = 1) in vec4 energyColor;
layout(location = 2) in float sphericalDistance;
layout(location = 3) in float cylindricalDistance;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

const float TAU = 6.2831853;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float fbm(vec2 p) {
    float sum = 0.0;
    float gain = 0.5;
    for (int i = 0; i < 4; i++) {
        sum += gain * noise(p);
        p = mat2(1.6, 1.2, -1.2, 1.6) * p + 7.3;
        gain *= 0.5;
    }
    return sum;
}

// x = body strength, y = white-hot core strength
vec2 glow(vec2 uv) {
    float r = length(uv * 2.0 - 1.0);
    float fall = max(0.0, 1.0 - r);
    return vec2(fall * fall * 0.62, pow(fall, 9.0) * 0.75);
}

vec2 flow(vec2 uv, float t) {
    float warp = fbm(uv * vec2(3.0, 5.0) - vec2(t * 1.3, t * 0.4));
    float body = fbm(uv * vec2(5.0, 9.0) + warp * 2.2 - vec2(t * 2.4, 0.0));
    float edge = smoothstep(0.0, 0.35, uv.y) * smoothstep(1.0, 0.65, uv.y);
    float strands = smoothstep(0.38, 0.72, body);
    return vec2((0.18 + strands * 0.8) * edge, pow(strands, 4.0) * edge * 0.45);
}

vec2 brokenRing(vec2 uv, float t) {
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    float turn = fract(atan(p.y, p.x) / TAU + 0.5 + t * 0.04);
    float gap = smoothstep(0.0, 0.03, turn) * smoothstep(0.86, 0.80, turn);
    float line = exp(-pow((r - 0.82) * 38.0, 2.0));
    float inner = exp(-pow((r - 0.62) * 60.0, 2.0)) * step(0.5, fract(turn * 24.0));
    float halo = exp(-pow((r - 0.82) * 8.0, 2.0)) * 0.35;
    float cut = smoothstep(1.0, 0.95, r);
    return vec2((line + halo) * gap + inner * 0.6, line * gap * 0.9) * cut;
}

vec2 beam(vec2 uv, float t) {
    float d = abs(uv.y * 2.0 - 1.0);
    float flicker = 0.75 + 0.25 * noise(vec2(uv.x * 14.0, t * 22.0));
    return vec2(pow(1.0 - d, 2.0), smoothstep(0.32, 0.0, d)) * flicker;
}

vec2 facet(vec2 uv, float t) {
    float rim = pow(clamp(max(abs(uv.x - 0.5), abs(uv.y - 0.5)) * 2.0, 0.0, 1.0), 5.0);
    float vein = smoothstep(0.06, 0.0, abs(fbm(uv * 4.0 + t * 0.15) - 0.48));
    return vec2(0.28 + rim + vein * 0.7, rim * 0.5 + vein * 0.6);
}

vec4 finishColor(vec4 color) {
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    #endif
    return color;
}

void main() {
    float style = floor(energyUv.x / 64.0);
    vec2 uv = vec2(energyUv.x - style * 64.0 - 1.0, energyUv.y);
    float t = GameTime * 1200.0;

    vec2 energy;
    if (style < 0.5) energy = glow(uv);
    else if (style < 1.5) energy = flow(uv, t);
    else if (style < 2.5) energy = brokenRing(uv, t);
    else if (style < 3.5) energy = beam(uv, t);
    else energy = facet(uv, t);

    float fog = 1.0 - total_fog_value(sphericalDistance, cylindricalDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    float alpha = clamp(energy.x + energy.y, 0.0, 1.0) * energyColor.a * ColorModulator.a * fog;
    if (alpha < 0.003) {
        discard;
    }
    vec3 tint = mix(energyColor.rgb, vec3(1.0), clamp(energy.y, 0.0, 0.92));
    vec4 color = vec4(tint * ColorModulator.rgb, alpha);

    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
    #else
    fragColor = finishColor(color);
    #endif
}
