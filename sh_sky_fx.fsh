#version 330

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform SkyConfig {
    vec4 CamR;
    vec4 CamU;
    vec4 CamF;
    vec4 CamPos;
    vec4 P0;   // time, skyStrength, wet, steps
    vec4 P1;   // tanX, tanY, far, reflStrength
    vec4 ColTop;
    vec4 ColHor;
    vec4 ColAcc;
    vec4 P2;   // aurora, nebula, stars, ripple
};

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float hash3(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }

float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

float fbm(vec2 p) {
    float a = 0.5, s = 0.0;
    for (int i = 0; i < 3; i++) { s += a * vnoise(p); p = p * 2.03 + 7.1; a *= 0.5; }
    return s;
}

float linZ(float d) {
    float n = 0.05, f = P1.z;
    float z = d * 2.0 - 1.0;
    return 2.0 * n * f / (f + n - z * (f - n));
}

vec3 dirAt(vec2 uv) {
    vec2 nd = uv * 2.0 - 1.0;
    return CamF.xyz + CamR.xyz * (nd.x * P1.x) + CamU.xyz * (nd.y * P1.y);
}

vec3 skyColor(vec3 d, bool full) {
    float h = d.y;
    float t = P0.x;
    vec3 col = mix(ColHor.rgb, ColTop.rgb, pow(clamp(h, 0.0, 1.0), 0.55));
    if (h < 0.0) col = mix(ColHor.rgb, ColHor.rgb * 0.5, clamp(-h * 3.0, 0.0, 1.0));
    col += ColAcc.rgb * 0.35 * exp(-abs(h) * 7.0);
    if (!full) return col;
    float up = smoothstep(-0.02, 0.2, h);
    // nebula
    if (P2.y > 0.01 && h > -0.05) {
        vec2 q = d.xz / (abs(h) + 0.45) * 2.2;
        float n = fbm(q + t * 0.004);
        float m = smoothstep(0.38, 0.85, n * 1.25 + fbm(q * 2.3 - 3.0) * 0.4);
        vec3 nc = mix(ColAcc.rgb, ColTop.rgb * 2.2 + 0.05, fbm(q * 1.7 + 11.0));
        col += nc * m * P2.y * 0.85 * up;
    }
    // stars
    if (P2.z > 0.01) {
        vec3 p = d * 70.0;
        vec3 c = floor(p);
        float r = hash3(c);
        if (r > 0.965) {
            vec3 f = fract(p) - 0.5 + (vec3(hash3(c + 3.1), hash3(c + 7.7), hash3(c + 1.3)) - 0.5) * 0.5;
            float s = smoothstep(0.22, 0.0, length(f));
            float tw = 0.65 + 0.35 * sin(t * (1.5 + r * 6.0) + r * 60.0);
            vec3 sc = mix(vec3(1.0), ColAcc.rgb * 1.3 + 0.4, hash3(c + 9.0));
            col += sc * s * tw * P2.z * up * (r > 0.992 ? 2.2 : 1.0);
        }
    }
    // aurora
    if (P2.x > 0.01 && h > 0.04 && h < 0.75) {
        float a = 0.0;
        vec2 q = d.xz / (h + 0.25);
        float w = sin(q.x * 1.6 + fbm(q * 0.7 + t * 0.02) * 4.0 + t * 0.05);
        float band = exp(-pow((h - 0.3 - 0.07 * w) * 7.0, 2.0));
        float rays = 0.55 + 0.45 * vnoise(vec2(q.x * 9.0 + w * 3.0, t * 0.15));
        a = band * rays;
        vec3 ac = mix(ColAcc.rgb, vec3(0.3, 1.0, 0.6), 0.5 * (0.5 + 0.5 * sin(q.x + t * 0.05)));
        col += ac * a * P2.x * 1.1;
    }
    return col;
}

void main() {
    vec4 old = texture(InSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    vec3 dir = dirAt(texCoord);
    vec3 ndir = normalize(dir);
    vec3 outc = old.rgb;

    if (depth >= 0.99999) {
        if (P0.y > 0.01) {
            vec3 extra = max(old.rgb - max(ColTop.rgb, ColHor.rgb) * 1.08, 0.0);
            vec3 sky = skyColor(ndir, true) + extra;
            outc = mix(old.rgb, sky, P0.y);
        }
    } else if (P0.z > 0.02 && P1.w > 0.01) {
        float lz = linZ(depth);
        vec3 wp = CamPos.xyz + dir * lz;
        vec3 n = normalize(cross(dFdx(wp), dFdy(wp)));
        if (n.y < 0.0) n = -n;
        if (n.y > 0.95 && lz < 60.0) {
            vec3 ap = wp + vec3(CamPos.w, 0.0, CamPos.w * 0.37);
            float pn = fbm(ap.xz * 0.35) * 0.75 + vnoise(ap.xz * 1.3) * 0.25;
            float mask = smoothstep(0.52 - P0.z * 0.28, 0.62 - P0.z * 0.2, pn + P0.z * 0.22);
            mask *= smoothstep(60.0, 35.0, lz);
            if (mask > 0.01) {
                // yağmur halkaları
                vec2 g = ap.xz * 2.2;
                vec2 gi = floor(g);
                vec2 gf = fract(g) - 0.5;
                float ph = fract(P0.x * 0.9 + hash(gi));
                float ring = sin((length(gf) - ph * 0.5) * 42.0) * smoothstep(0.5, 0.0, ph) * smoothstep(0.5, 0.0, length(gf));
                vec3 nn = normalize(n + vec3(gf.x, 0.0, gf.y) * ring * P2.w * 0.35 + vec3(vnoise(ap.xz * 6.0 + P0.x) - 0.5, 0.0, vnoise(ap.xz * 6.0 - P0.x) - 0.5) * 0.02);
                vec3 rd = reflect(ndir, nn);
                if (rd.y < 0.02) rd.y = 0.02 + (0.02 - rd.y) * 0.3;
                rd = normalize(rd);
                vec3 refl = skyColor(rd, false);
                float steps = P0.w;
                float t = 0.4;
                float dt = 0.5;
                for (float i = 0.0; i < 24.0; i++) {
                    if (i >= steps) break;
                    vec3 rp = wp + rd * t + vec3(0.0, 0.02, 0.0);
                    vec3 v = rp - CamPos.xyz;
                    float z = dot(v, CamF.xyz);
                    if (z < 0.1) break;
                    vec2 uv = vec2(dot(v, CamR.xyz) / (z * P1.x), dot(v, CamU.xyz) / (z * P1.y)) * 0.5 + 0.5;
                    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) break;
                    float sd = texture(DepthSampler, uv).r;
                    if (sd < 0.99999) {
                        float sz = linZ(sd);
                        float diff = z - sz;
                        if (diff > 0.0 && diff < 0.5 + t * 0.25) {
                            vec2 e = min(uv, 1.0 - uv);
                            float fade = smoothstep(0.0, 0.12, min(e.x, e.y));
                            refl = mix(refl, texture(InSampler, uv).rgb * 1.05, fade);
                            break;
                        }
                    }
                    t += dt;
                    dt *= 1.3;
                }
                float fr = 0.06 + 0.94 * pow(1.0 - clamp(dot(-ndir, nn), 0.0, 1.0), 4.0);
                fr = clamp(fr * 1.15 + 0.2, 0.0, 1.0);
                vec3 wet = old.rgb * 0.7;
                vec3 res = mix(wet, refl, fr * P1.w);
                outc = mix(old.rgb, res, mask * clamp(P0.z * 1.4, 0.0, 1.0));
            }
        }
    }
    fragColor = vec4(outc, 1.0);
}
