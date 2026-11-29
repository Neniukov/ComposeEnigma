#version 300 es
precision highp float;
precision highp int;

in vec3 vWorld;
in vec3 vLocal;
in vec3 vNormal;
in vec3 vColor;
in vec4 vSun;
flat in int vSurface;
out vec4 outColor;

uniform vec3 uEye;
uniform vec3 uSun;
uniform sampler2D uShadow;
uniform sampler2D uPanorama;
uniform bool uHasShadow;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 a) {
    vec2 i = floor(a);
    vec2 f = fract(a);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1,0)), f.x),
               mix(hash(i + vec2(0,1)), hash(i + vec2(1,1)), f.x), f.y);
}

float fibers(vec2 uv) {
    vec2 cell = uv * 143.0;
    vec2 keep = 1.0 - smoothstep(vec2(0.22), vec2(0.88), fwidth(cell));
    return 1.0 + 0.055 * (sin(cell.x * 6.283) * keep.x + sin(cell.y * 6.283) * keep.y);
}

vec2 wallUV(vec3 p, vec3 n) {
    return abs(n.x) > 0.7 ? p.zy : p.xy;
}

vec3 texturedColor(vec3 n) {
    vec3 p = vLocal;
    float value = 1.0;
    if (vSurface == 0) {
        vec2 uv = abs(n.y) > 0.66 ? p.xz : wallUV(p, n);
        value = 0.95 + 0.09 * noise(uv * 3.3) + 0.035 * noise(uv * 24.0);
    } else if (vSurface == 1) {
        float lane = floor(p.x / 0.186);
        vec2 uv = vec2(p.x / 0.186, (p.z + hash(vec2(lane, 99.0)) * 2.6) / 1.41);
        vec2 part = fract(uv);
        vec2 edge = min(part, 1.0 - part);
        float gap = smoothstep(0.002, 0.016 + fwidth(uv.x), edge.x)
                  * smoothstep(0.001, 0.003 + fwidth(uv.y), edge.y);
        float seed = hash(floor(uv));
        float grain = sin(p.x * 173.0 + noise(vec2(p.z * 2.0, p.x * 13.0)) * 3.7);
        float fine = noise(vec2(p.x * 52.0, p.z * 3.5));
        value = mix(0.47, 0.82 + seed * 0.36 + grain * 0.032 + fine * 0.11, gap);
    } else if (vSurface == 2) {
        vec2 uv = abs(n.y) > 0.61 ? p.zx : wallUV(p, n);
        float warp = noise(uv * vec2(13.0, 2.0));
        float grain = sin(uv.x * 180.0 + warp * 4.1);
        value = 0.85 + 0.22 * warp + 0.065 * grain / (1.0 + fwidth(uv.x) * 180.0);
    } else if (vSurface == 3 || vSurface == 7) {
        vec2 uv = abs(n.y) > 0.55 ? p.xz : wallUV(p, n);
        value = vSurface == 3 ? fibers(uv) * (0.91 + 0.17 * noise(uv * 38.0)) : 0.9 + noise(uv * 42.0) * 0.25;
    } else if (vSurface == 4) {
        vec2 uv = abs(n.y) > 0.7 ? p.xz : wallUV(p, n);
        float large = noise(uv * 7.0);
        value = 0.89 + 0.14 * large + 0.06 * noise(uv * 71.0);
        if (n.y > 0.8 && (p.z > 9.08 || p.z < -0.16) && p.y < 0.01) {
            vec2 grid = uv / 0.61;
            vec2 f = fract(grid);
            vec2 e = min(f, 1.0 - f);
            value *= mix(0.54, 0.91 + 0.13 * hash(floor(grid)), smoothstep(0.003, 0.008 + length(fwidth(grid)), min(e.x,e.y)));
        }
    } else if (vSurface == 6) {
        vec2 uv = p.xz;
        float edge = min(min(p.x + 0.63, 3.17 - p.x), min(p.z - 4.79, 8.48 - p.z));
        float motif = abs(fract(uv.x * 2.6 + 0.12) - 0.5) + abs(fract(uv.y * 2.6) - 0.5);
        float stripe = smoothstep(0.032, 0.047, abs(edge - 0.165)) *
                       smoothstep(0.014, 0.025, abs(edge - 0.103));
        float drawing = smoothstep(0.045, 0.083, abs(motif - 0.44));
        value = fibers(uv) * (0.91 + 0.14 * noise(uv * 57.0)) * mix(0.68, 1.04, stripe);
        if (edge > 0.19) value *= mix(0.81, 1.05, drawing);
    } else if (vSurface == 11) {
        vec2 uv = abs(n.y) > 0.68 ? p.xz : wallUV(p, n);
        float paper = 0.93 + noise(uv * 132.0) * 0.12;
        float shape = sin((uv.x + sin(uv.y * 3.2) * 0.18) * 6.8) + sin(uv.y * 5.3 + uv.x);
        float stroke = noise(uv * vec2(19, 76)) * 0.18;
        return mix(vColor * paper, vec3(0.18, 0.225, 0.135) * paper, smoothstep(0.03, 0.13, shape + stroke) * 0.8);
    }
    return vColor * value;
}

float sunVisibility(vec3 n) {
    if (!uHasShadow) return 1.0;
    vec3 coord = vSun.xyz / vSun.w * 0.5 + 0.5;
    if (any(lessThan(coord, vec3(0.0))) || any(greaterThan(coord, vec3(1.0)))) return 1.0;
    float bias = max(0.00034, 0.0015 * (1.0 - dot(n, uSun)));
    vec2 pixel = vec2(1.7) / vec2(textureSize(uShadow, 0));
    float visibility = 0.0;
    for (int x = -1; x <= 1; ++x) {
        for (int y = -1; y <= 1; ++y) {
            visibility += step(coord.z - bias, texture(uShadow, coord.xy + vec2(x,y) * pixel).r);
        }
    }
    return visibility / 9.0;
}

float areaLamp(vec3 source, vec3 n) {
    vec3 toward = source - vWorld;
    float distance = dot(toward, toward);
    float facing = max(dot(n, toward * inversesqrt(max(distance, 0.002))), 0.0);
    return facing / (0.54 + distance);
}

float groundOccluder(vec2 p, vec2 center, vec2 halfSize) {
    vec2 outside = max(abs(p - center) - halfSize, vec2(0.0));
    return exp(-length(outside) * 11.0);
}

vec3 displayColor(vec3 light) {
    vec3 mapped = (light * (1.0 + light * 0.22)) / (1.0 + light * 0.48);
    return pow(max(mapped, 0.0), vec3(1.0 / 2.2));
}

void main() {
    vec3 n = normalize(vNormal);
    vec3 eye = normalize(uEye - vWorld);
    if (vSurface == 12) {
        vec3 direction = -eye;
        float heading = 0.5 - atan(direction.x, direction.z) / 3.14159265;
        float elevation = asin(clamp(direction.y, -1.0, 1.0));
        // Keep the horizon straight and roll off near the poles beyond the photographed field.
        float vertical = elevation > 0.0
            ? 0.536 * exp(-elevation * 1.13)
            : 1.0 - 0.464 * exp(elevation * 1.36);
        vec2 uv = vec2(1.0 - abs(mod(heading, 2.0) - 1.0), vertical);
        outColor = vec4(texture(uPanorama, uv).rgb, 1.0);
        return;
    }
    if (vSurface == 9) {
        float grazing = pow(1.0 - abs(dot(n, eye)), 3.4);
        float glare = pow(max(dot(reflect(-eye, n), uSun), 0.0), 11.0);
        outColor = vec4(displayColor(vColor * (0.69 + glare * 0.41)), 0.054 + 0.24 * grazing + glare * 0.11);
        return;
    }
    if (vSurface == 8) {
        float shade = 1.17 + n.y * 0.20 + n.z * 0.08;
        outColor = vec4(displayColor(vColor * shade), 1.0);
        return;
    }
    if (vSurface == 10) {
        vec3 base = vColor * (0.70 + max(dot(n, uSun), 0.0) * 0.48);
        if (abs(n.y) < 0.32) {
            vec2 uv = vec2(abs(n.x) > 0.5 ? vWorld.z : vWorld.x, vWorld.y) / vec2(0.94, 0.99);
            vec2 cell = abs(fract(uv) - 0.5);
            float window = (1.0 - smoothstep(0.24, 0.28, cell.x)) *
                           (1.0 - smoothstep(0.27, 0.30, cell.y));
            vec3 shade = mix(vec3(0.125,0.173,0.177), vec3(0.34,0.31,0.225), hash(floor(uv)));
            base = mix(base, shade, window * 0.78);
        }
        float haze = smoothstep(10.0, 116.0, length(vWorld - uEye));
        outColor = vec4(displayColor(mix(base, vec3(0.69, 0.73, 0.74), haze)), 1.0);
        return;
    }

    vec3 base = texturedColor(n);
    float living = smoothstep(3.12, 4.3, vWorld.z);
    float windowDistance = clamp(9.05 - vWorld.z, 0.0, 8.0);
    float skyBounce = living * (0.48 + 0.42 * exp(-windowDistance * 0.29));
    float outside = smoothstep(9.03, 9.30, vWorld.z);
    float ambient = mix(0.48, skyBounce, living) * (0.87 + 0.13 * max(n.y, 0.0));
    ambient = mix(ambient, 0.88, outside);
    if (vWorld.z > 3.51 && vWorld.z < 9.03) {
        vec2 p = vWorld.xz;
        float height = clamp(vWorld.y, 0.0, 2.81);
        float floorShade = exp(-height * 6.2);
        float wallEdge = max(exp(-(3.38 - abs(p.x)) * 11.0), exp(-(p.y - 3.42) * 10.0));
        float objects = max(
            groundOccluder(p, vec2(2.66, 6.69), vec2(0.61, 1.32)),
            groundOccluder(p, vec2(1.10, 6.66), vec2(0.31, 0.39))
        );
        objects = max(objects, groundOccluder(p, vec2(-2.98, 6.58), vec2(0.25, 1.29)) * 0.8);
        objects = max(objects, groundOccluder(p, vec2(2.14, 4.33), vec2(0.45, 0.43)) * 0.8);
        ambient *= 1.0 - floorShade * max(wallEdge * 0.26, objects * 0.52);
        ambient *= 1.0 - exp(-(2.81 - height) * 12.0) * (1.0 - abs(n.y)) * 0.20;
    } else if (vWorld.z < 3.42) {
        float side = exp(-abs(abs(vWorld.x) - (vWorld.z < 0.0 ? 1.31 : 1.12)) * 9.0);
        float boundary = max(exp(-max(vWorld.y, 0.0) * 9.0), exp(-abs(vWorld.y - 2.65) * 8.0));
        ambient *= 1.0 - side * boundary * 0.26;
    }
    float lamps = 0.0;
    if (vWorld.z < 3.51) {
        lamps += areaLamp(vec3(0.0, 2.44, -1.20), n) * (vWorld.z < 0.1 ? 0.92 : 0.02);
        lamps += areaLamp(vec3(0.0, 2.42, 0.76), n) * (vWorld.z > 0.08 ? 0.88 : 0.02);
        lamps += areaLamp(vec3(0.0, 2.44, 2.75), n) * (vWorld.z > 0.08 ? 0.86 : 0.02);
    } else if (vWorld.z < 9.12) {
        lamps += areaLamp(vec3(0.0, 2.04, 6.17), n) * 0.49;
        lamps += areaLamp(vec3(2.95, 1.45, 4.72), n) * 0.22;
    }
    float direct = living * max(dot(n, uSun), 0.0) * sunVisibility(n);
    vec3 light = vec3(0.98, 0.99, 1.03) * ambient + vec3(1.0, 0.78, 0.53) * lamps + vec3(1.41, 1.12, 0.77) * direct;
    float gloss = vSurface == 5 || vSurface == 13 ? 0.24 : (vSurface == 1 || vSurface == 2 ? 0.055 : 0.018);
    float fresnel = pow(1.0 - max(dot(n, eye), 0.0), 4.0);
    float glint = pow(max(dot(n, normalize(uSun + eye)), 0.0), vSurface == 5 ? 35.0 : 14.0);
    vec3 specular = vec3(1.0, 0.86, 0.69) * (glint * direct + fresnel * 0.26 * skyBounce) * gloss;
    if (vSurface == 13) specular += vec3(0.051, 0.060, 0.061) * pow(max(dot(n, eye), 0.0), 0.35);
    outColor = vec4(displayColor(base * light + specular), 1.0);
}
