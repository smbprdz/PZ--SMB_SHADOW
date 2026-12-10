#version 330

uniform sampler2D uProf;
uniform vec4 uVista;
uniform float uZoom;
uniform vec2 uOff;
uniform vec2 uTremor;
uniform float uS;

flat in vec4 vA;
flat in vec4 vB;
flat in vec4 vInfo;

out vec4 corSaida;

float lado(vec2 a, vec2 b, vec2 p)
{
    return (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x);
}

void main()
{
    ivec2 t = ivec2(gl_FragCoord.xy);
    float prof = texelFetch(uProf, t, 0).r;
    if (prof >= 0.99999) {
        discard;
    }
    vec2 frag = vec2(t) + 0.5;
    float tx = frag.x * uZoom;
    float ty = (uVista.w - frag.y) * uZoom;
    float d1 = (tx + uOff.x) / 64.0;
    float d2 = (ty + uOff.y) / 32.0;
    float q = 180.0 - prof / uS;
    float z = (q - d2) / 8.0;
    float a = q - 2.0 * z;
    vec2 p = vec2((a + d1) * 0.5 - uTremor.x, (a - d1) * 0.5 - uTremor.y);
    if (z < vInfo.x + 0.02 || z > vInfo.x + vInfo.y) {
        discard;
    }
    float e0 = lado(vA.xy, vA.zw, p);
    float e1 = lado(vA.zw, vB.xy, p);
    float e2 = lado(vB.xy, vB.zw, p);
    float e3 = lado(vB.zw, vA.xy, p);
    bool dentro = (e0 >= 0.0 && e1 >= 0.0 && e2 >= 0.0 && e3 >= 0.0) || (e0 <= 0.0 && e1 <= 0.0 && e2 <= 0.0 && e3 <= 0.0);
    if (!dentro) {
        discard;
    }
    vec2 c = (vA.xy + vA.zw + vB.xy + vB.zw) * 0.25;
    gl_FragDepth = clamp(length(p - c) * 0.25, 0.0, 1.0);
    corSaida = vec4(vInfo.z, 0.0, 0.0, 1.0);
}
