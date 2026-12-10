#version 330

layout (location = 0) in vec4 iA;
layout (location = 1) in vec4 iB;
layout (location = 2) in vec4 iInfo;

uniform vec4 uVista;
uniform float uZoom;
uniform vec2 uOff;
uniform vec2 uTremor;

flat out vec4 vA;
flat out vec4 vB;
flat out vec4 vInfo;

vec2 tela(vec2 xy, float z)
{
    vec2 p = xy + uTremor;
    float d1 = p.x - p.y;
    float d2 = (p.x + p.y) - 6.0 * z;
    return vec2((d1 * 64.0 - uOff.x) / uZoom, (d2 * 32.0 - uOff.y) / uZoom);
}

void main()
{
    vec2 c = (iA.xy + iA.zw + iB.xy + iB.zw) * 0.25;
    vec2 q0 = c + (iA.xy - c) * iInfo.w;
    vec2 q1 = c + (iA.zw - c) * iInfo.w;
    vec2 q2 = c + (iB.xy - c) * iInfo.w;
    vec2 q3 = c + (iB.zw - c) * iInfo.w;
    if (iInfo.z > 0.5) {
        // A profundidade da face pode cair do outro lado do limite da pegada.
        const float margem = 0.06;
        vec2 ab = q1 - q0;
        vec2 ad = q3 - q0;
        vec2 longo = ab * (margem / max(length(ab), 0.001));
        vec2 curto = ad * (margem / max(length(ad), 0.001));
        q0 -= longo + curto;
        q1 += longo - curto;
        q2 += longo + curto;
        q3 += curto - longo;
    }
    vec2 lo = vec2(1e9);
    vec2 hi = vec2(-1e9);
    for (int k = 0; k < 2; k++) {
        float z = iInfo.x + (k == 0 ? 0.0 : iInfo.y);
        vec2 s0 = tela(q0, z);
        vec2 s1 = tela(q1, z);
        vec2 s2 = tela(q2, z);
        vec2 s3 = tela(q3, z);
        lo = min(lo, min(min(s0, s1), min(s2, s3)));
        hi = max(hi, max(max(s0, s1), max(s2, s3)));
    }
    lo -= vec2(2.0);
    hi += vec2(2.0);
    vec2 canto = vec2((gl_VertexID & 1) == 0 ? lo.x : hi.x, (gl_VertexID & 2) == 0 ? lo.y : hi.y);
    gl_Position = vec4(canto.x / uVista.z * 2.0 - 1.0, (uVista.w - canto.y) / uVista.w * 2.0 - 1.0, 0.0, 1.0);
    vA = vec4(q0, q1);
    vB = vec4(q2, q3);
    vInfo = iInfo;
}
