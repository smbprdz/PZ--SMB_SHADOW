#version 330

layout (location = 0) in vec2 aCanto;
layout (location = 1) in vec3 aBase;
layout (location = 2) in vec2 aUV;
layout (location = 3) in vec4 aQuadro;
layout (location = 4) in vec2 aExtra;

uniform vec2 uDeslocLote;
uniform vec2 uSombra;
uniform vec4 uMapaGeo;
uniform vec2 uMapaZ;
uniform vec2 uLuzDir;
uniform vec2 uSenCos;
uniform float uVento[64];
uniform float uAlturaCapim;
uniform int uModoLuz;
uniform mat4 uMatLuz;
uniform vec2 uPosLuz;
uniform float uContato;
uniform float uRecuoLuz;

out vec2 vUV;
flat out float vId;
out float vAlong;
out float vLinha;

const float ANDAR = 2.44949;
const float PX_TILE = 90.50967;

void main()
{
    float largura = aQuadro.x;
    float altura = aQuadro.y;
    float linhaCentro = aQuadro.z;
    float px = aCanto.x + uVento[int(aExtra.x + 0.5)] * 128.0 * (1.0 - aCanto.y / altura);
    float w = (px - largura * 0.5) / PX_TILE;
    vec2 dirLuz = uLuzDir;
    float perto = 1.0;
    if (uModoLuz == 1) {
        vec2 d = aBase.xy + uDeslocLote - uPosLuz;
        float n = length(d);
        dirLuz = n > 1e-3 ? d / n : vec2(0.0, 1.0);
        perto = smoothstep(0.4, 1.2, n);
    }
    vec2 lado = vec2(-dirLuz.y, dirLuz.x);
    vec3 p;
    vAlong = 1.0;
    vLinha = aCanto.y;
    if (aQuadro.w < 0.5 || (uModoLuz == 1 && aQuadro.w < 1.5)) {
        float h = (altura - 32.0 - aCanto.y) / 192.0;
        p = vec3(aBase.xy + uDeslocLote + lado * (w * perto), aBase.z + h);
        if (uModoLuz != 1) {
            p += vec3(-uSombra * uContato, uContato);
        } else {
            p.xy += dirLuz * (uRecuoLuz * aExtra.y);
        }
    } else if (aQuadro.w > 1.5) {
        float topo = max(0.01, (altura - 32.0 - linhaCentro) / 192.0);
        float h = max(0.0, (altura - 32.0 - aCanto.y) / 192.0) * min(1.0, uAlturaCapim / topo);
        p = vec3(aBase.xy + uDeslocLote + lado * w, aBase.z + h);
    } else {
        float hc = (altura - 32.0 - linhaCentro) / 192.0;
        float t = (linhaCentro - aCanto.y) * (ANDAR / 192.0);
        p = vec3(aBase.xy + uDeslocLote + lado * w + uLuzDir * (t * uSenCos.x), aBase.z + hc + t * uSenCos.y / ANDAR);
        vAlong = t * uSenCos.x + (hc + t * uSenCos.y / ANDAR) * dot(uSombra, uLuzDir);
    }
    vUV = aUV;
    vId = aExtra.y;
    if (uModoLuz == 1) {
        gl_Position = uMatLuz * vec4(p.xy, p.z * ANDAR, 1.0);
        return;
    }
    float u = (p.x - p.y) + p.z * (uSombra.x - uSombra.y);
    float v = (p.x + p.y) + p.z * (uSombra.x + uSombra.y);
    gl_Position = vec4((u - uMapaGeo.x) * uMapaGeo.z * 2.0 - 1.0, (v - uMapaGeo.y) * uMapaGeo.w * 2.0 - 1.0,
            (uMapaZ.x - p.z) * uMapaZ.y * 2.0 - 1.0, 1.0);
    vUV = aUV;
    vId = aExtra.y;
}
