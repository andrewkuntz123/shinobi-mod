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

// Sheets of water: bright caustic lines over a dim body, with foam along the top edge.
vec2 water(vec2 uv, float t) {
    vec2 p = uv * vec2(2.5, 3.0);
    p += 0.35 * vec2(fbm(p + t * 0.5), fbm(p - t * 0.4 + 9.0));
    float a = abs(noise(p * 2.0 + vec2(0.0, t * 1.4)) - 0.5);
    float b = abs(noise(p * 3.7 - vec2(t * 0.6, -t * 1.9)) - 0.5);
    float net = smoothstep(0.09, 0.0, a) + 0.6 * smoothstep(0.07, 0.0, b);
    float foam = smoothstep(0.80, 1.0, uv.y + 0.12 * noise(vec2(uv.x * 9.0, t * 3.0)));
    float edge = smoothstep(0.0, 0.06, uv.y);
    return vec2((0.20 + net * 0.55 + foam * 0.3) * edge, (net * 0.16 + foam * 0.16) * edge);
}

// Cooling crust over something very hot.
vec2 molten(vec2 uv, float t) {
    vec2 p = uv * vec2(1.7, 2.1);
    p += 0.5 * vec2(fbm(p + t * 0.12), fbm(p + 4.0 - t * 0.1));
    float crack = smoothstep(0.13, 0.0, abs(fbm(p * 1.7) - 0.47));
    float heat = fbm(p * 0.9 - t * 0.25);
    return vec2(0.10 + heat * 0.35 + crack * 0.9, pow(crack, 3.0) * 0.85);
}

// One feather: u runs from quill to tip, v across. Barbs slant away from a bright shaft.
vec2 feather(vec2 uv, float t) {
    float d = abs(uv.y * 2.0 - 1.0);
    float width = sin(pow(clamp(uv.x, 0.0, 1.0), 0.6) * 3.1416) * 0.96 + 0.03;
    float inside = smoothstep(width, width - 0.12, d);
    float barbs = 0.55 + 0.45 * smoothstep(0.25, 0.6, fract(uv.x * 22.0 - d * 3.5));
    float shaft = smoothstep(0.10, 0.0, d);
    float rim = smoothstep(width - 0.24, width, d) * inside;
    float shimmer = 0.8 + 0.2 * noise(vec2(uv.x * 4.0 - t * 1.6, uv.y * 3.0));
    return vec2((inside * barbs * 0.42 + rim * 0.45 + shaft * inside * 0.7) * shimmer, (shaft * 0.55 + rim * 0.22) * inside);
}

// Flow with a soft round edge, for smoke, fog and fire that must not show its corners.
vec2 puff(vec2 uv, float t) {
    float r = length(uv * 2.0 - 1.0);
    float ragged = r + 0.55 * (fbm(uv * 3.0 + vec2(t * 0.5, -t * 0.8)) - 0.45);
    float mask = smoothstep(0.95, 0.15, ragged) * smoothstep(1.0, 0.85, r);
    float body = fbm(uv * 4.0 + fbm(uv * 3.0 - t * 0.7) * 1.8 - vec2(0.0, t * 1.1));
    float strands = smoothstep(0.32, 0.75, body);
    return vec2((0.22 + strands * 0.6) * mask, pow(strands, 4.0) * mask * 0.3);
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
    else if (style < 4.5) energy = facet(uv, t);
    else if (style < 5.5) energy = water(uv, t);
    else if (style < 6.5) energy = molten(uv, t);
    else if (style < 7.5) energy = feather(uv, t);
    else energy = puff(uv, t);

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
