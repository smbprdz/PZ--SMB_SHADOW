#version 330

layout (location = 0) in vec2 aSuporte;
layout (location = 1) in vec3 iQuad;
layout (location = 2) in vec4 iRet;
layout (location = 3) in vec4 iCor;
layout (location = 4) in vec2 iCorD;
layout (location = 5) in vec4 iProf;
layout (location = 6) in vec2 iProfD;
layout (location = 7) in vec3 iIdAjustePoste;
layout (location = 8) in vec4 iHaste;

flat out float vId;

uniform sampler2D uCor;
uniform sampler2D uProf;
uniform vec2 uDeslocLote;
uniform vec2 uSombra;
uniform vec4 uMapaGeo;
uniform vec2 uMapaZ;
uniform float uPonto;
uniform ivec2 uGrade;
uniform int uModoLuz;
uniform mat4 uMatLuz;
uniform float uAlturaLuz;

void main()
{
    int i = gl_VertexID % uGrade.x;
    int j = gl_VertexID / uGrade.x;
    vec2 g = (vec2(float(i), float(j)) + 0.5) / vec2(uGrade);
    vec2 cel = mix(iRet.xy, iRet.zw, g);
    vec2 uvCor = iCor.zw + (cel - iCor.xy) * iCorD;
    vec2 uvProf = iProf.zw + (cel - iProf.xy) * iProfD;
    float alfa = textureLod(uCor, uvCor, 0.0).a;
    float d = textureLod(uProf, uvProf, 0.0).r;
    gl_PointSize = uPonto;
    vId = iIdAjustePoste.x;
    if (alfa <= 0.8 || d <= 0.0 || (iIdAjustePoste.y > 0.0 && cel.y < iIdAjustePoste.y)) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        return;
    }
    float qz = iQuad.z;
    float z = qz + (1.0 - d) * 0.5 - (cel.y - 192.0) / 256.0;
    float a = (iQuad.x + iQuad.y + 2.0 * qz) + 4.0 * (1.0 - d) - 2.0 * z;
    float dif = (iQuad.x - iQuad.y) + (cel.x - 64.0) / 64.0;
    vec3 p = vec3((a + dif) * 0.5 + uDeslocLote.x, (a - dif) * 0.5 + uDeslocLote.y, z);
    if (uModoLuz == 1) {
        vec4 c = uMatLuz * vec4(p.xy, p.z * 2.44949, 1.0);
        gl_PointSize = clamp(uPonto * uAlturaLuz / max(c.w, 0.05), 1.0, 10.0);
        gl_Position = c;
        return;
    }
    float altura = z - qz;
    if (iIdAjustePoste.z > 0.0) {
        p.z -= iIdAjustePoste.z * (1.0 - smoothstep(0.055, 0.205, altura));
    }
    // O atlas separa a haste do braco em profundidade: a haste sobe ate encostar (ganho, inicio, faixa, limite por variante).
    if (iHaste.x > 0.0 && altura < iHaste.w) {
        p.z += iHaste.x * clamp((altura - iHaste.y) / iHaste.z, 0.0, 1.0);
    }
    float u = (p.x - p.y) + p.z * (uSombra.x - uSombra.y);
    float v = (p.x + p.y) + p.z * (uSombra.x + uSombra.y);
    float cx = (u - uMapaGeo.x) * uMapaGeo.z * 2.0 - 1.0;
    float cy = (v - uMapaGeo.y) * uMapaGeo.w * 2.0 - 1.0;
    float cz = (uMapaZ.x - p.z) * uMapaZ.y * 2.0 - 1.0;
    gl_Position = vec4(cx, cy, cz, 1.0);
}
