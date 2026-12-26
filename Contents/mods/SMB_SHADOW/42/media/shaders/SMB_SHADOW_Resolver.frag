#version 330
#extension GL_ARB_texture_gather : enable

uniform sampler2D uProf;
uniform sampler2D uMascara;
uniform sampler2D uMapaBruto;
uniform sampler2D uVeuMapa;
uniform sampler2D uIdMapa;
uniform sampler2D uGrosso;
uniform sampler2D uGrossoFino;
uniform vec2 uGrossoFinoGeo;
uniform sampler2D uCorpos;
uniform int uTemCorpos;
uniform vec3 uGrossoGeo;
uniform ivec2 uOrigemId;
uniform float uComprimento;
uniform vec2 uTamMapa;
uniform vec4 uPonta;
uniform float uAbertura;
uniform vec4 uVista;
uniform float uZoom;
uniform vec2 uOff;
uniform vec2 uTremor;
uniform float uS;
uniform int uModo;
uniform int uTemMapa;
uniform vec2 uSombra;
uniform vec2 uSombraC;
uniform float uRuidoChao;
uniform float uMistura;
uniform sampler2D uMapaBrutoV;
uniform sampler2D uIdMapaV;
uniform sampler2D uVeuMapaV;
uniform vec4 uMapaGeoV;
uniform vec2 uMapaZV;
uniform vec2 uSombraV;
uniform vec2 uTamMapaV;
uniform vec4 uMapaGeo;
uniform vec2 uMapaZ;
uniform vec2 uRaio;
uniform vec4 uMascaraGeo;
uniform float uMascaraNiveis;
uniform vec3 uLuz;
uniform float uForca;
uniform float uForcaEmPe;
uniform int uReceber;
uniform float uRecuo;
uniform vec4 uRasteiro;
uniform vec2 uFino;
uniform vec2 uVies;
uniform float uFrio;
uniform float uIncidencia;
uniform float uParedePlano;
#ifdef SMB_DENTRO
uniform vec4 uDentro;
uniform float uCeuJogo;
uniform float uAberturaDentro;
uniform sampler2D uDentroMascara;
#define ALFA_FORA (uDentro.w > 0.0 ? 0.0 : 1.0)
#else
#define ALFA_FORA 1.0
#endif
#ifdef SMB_HELI
uniform vec4 uHeliPos;
uniform vec4 uHeliRumo;
uniform vec4 uHeliExtra;
#endif
#ifdef SMB_LUZES
uniform int uNLuzes;
uniform mat4 uLuzMat[8];
uniform vec4 uLuzPos[8];
uniform vec4 uLuzCor[8];
uniform vec4 uLuzDir[8];
uniform ivec2 uLuzCod[8];
uniform vec4 uLuzSuave[8];
uniform float uLuzTexel[8];
uniform sampler2DArrayShadow uLuzMapas;
uniform sampler2DArray uLuzBruto;
uniform int uLuzCorposCamada;
uniform sampler2D uQuadLuz;
uniform sampler2D uQuadCod;
uniform ivec2 uOrigemQ;
uniform vec3 uAmbExt;
uniform vec3 uAmbInt;
uniform float uLuzForca;
uniform float uLuzQueda;
uniform int uLuzSuaveLigado;
#endif

out vec4 corSaida;
#if defined(GL_ARB_texture_gather) && !defined(SMB_SEM_GATHER)
#define SMB_JUNTAR(s, c) textureGather(s, c)
#define SMB_JUNTAR_CAMADA(s, c) textureGather(s, c)
#else
vec4 smbJuntar(sampler2D s, vec2 uv)
{
    ivec2 tam = textureSize(s, 0);
    ivec2 a = ivec2(floor(uv * vec2(tam) - 0.5));
    ivec2 lim = tam - 1;
    ivec2 p0 = clamp(a, ivec2(0), lim);
    ivec2 p1 = clamp(a + 1, ivec2(0), lim);
    return vec4(texelFetch(s, ivec2(p0.x, p1.y), 0).r, texelFetch(s, p1, 0).r, texelFetch(s, ivec2(p1.x, p0.y), 0).r, texelFetch(s, p0, 0).r);
}
#define SMB_JUNTAR(s, c) smbJuntar(s, c)
#endif
#if !defined(GL_ARB_texture_gather) || defined(SMB_SEM_GATHER)
vec4 smbJuntarCamada(sampler2DArray s, vec3 c)
{
    ivec2 tam = textureSize(s, 0).xy;
    ivec2 a = ivec2(floor(c.xy * vec2(tam) - 0.5));
    ivec2 lim = tam - 1;
    ivec2 p0 = clamp(a, ivec2(0), lim);
    ivec2 p1 = clamp(a + 1, ivec2(0), lim);
    int k = int(c.z + 0.5);
    return vec4(texelFetch(s, ivec3(p0.x, p1.y, k), 0).r, texelFetch(s, ivec3(p1, k), 0).r, texelFetch(s, ivec3(p1.x, p0.y, k), 0).r, texelFetch(s, ivec3(p0, k), 0).r);
}
#define SMB_JUNTAR_CAMADA(s, c) smbJuntarCamada(s, c)
#endif
#ifdef SMB_CAMINHO
int gCaminho = 0;
#define SMB_MARCAR(n) gCaminho = n
#else
#define SMB_MARCAR(n)
#endif

const float ANDAR = 2.44949;
const vec2 ANEL[6] = vec2[](
    vec2(0.45, 0.0), vec2(0.40, 0.69), vec2(-0.50, 0.87), vec2(-0.90, 0.0), vec2(-0.35, -0.61), vec2(0.50, -0.87));

vec3 mundoEm(ivec2 texel, out float prof)
{
    prof = texelFetch(uProf, texel, 0).r;
    vec2 frag = vec2(texel) + 0.5 + uVista.xy;
    float tx = (frag.x - uVista.x) * uZoom;
    float ty = (uVista.y + uVista.w - frag.y) * uZoom;
    float d1 = (tx + uOff.x) / 64.0;
    float d2 = (ty + uOff.y) / 32.0;
    float q = 180.0 - prof / uS;
    float z = (q - d2) / 8.0;
    float a = q - 2.0 * z;
    return vec3((a + d1) * 0.5 - uTremor.x, (a - d1) * 0.5 - uTremor.y, z);
}

vec3 metrico(vec3 p)
{
    return vec3(p.xy, p.z * ANDAR);
}

vec3 normalEm(ivec2 t, vec3 centro, float profCentro, int passo)
{
    ivec2 limite = ivec2(uVista.zw) - 1;
    float pa;
    float pb;
    vec3 a = mundoEm(clamp(t + ivec2(passo, 0), ivec2(0), limite), pa);
    vec3 b = mundoEm(clamp(t - ivec2(passo, 0), ivec2(0), limite), pb);
    vec3 dx = abs(pa - profCentro) < abs(pb - profCentro) ? metrico(a) - metrico(centro) : metrico(centro) - metrico(b);
    vec3 c = mundoEm(clamp(t + ivec2(0, passo), ivec2(0), limite), pa);
    vec3 e = mundoEm(clamp(t - ivec2(0, passo), ivec2(0), limite), pb);
    vec3 dy = abs(pa - profCentro) < abs(pb - profCentro) ? metrico(c) - metrico(centro) : metrico(centro) - metrico(e);
    vec3 n = cross(dx, dy);
    float l = length(n);
    if (l < 1e-6) {
        return vec3(0.0, 0.0, 1.0);
    }
    n /= l;
    if (dot(n, vec3(1.0, 1.0, 0.8165)) < 0.0) {
        n = -n;
    }
    return n;
}

int mascaraEm(vec3 p)
{
    if (uTemMapa == 0) {
        return 0;
    }
    float m = uMascaraGeo.w;
    float ix = floor(p.x - uMascaraGeo.x);
    float iy = floor(p.y - uMascaraGeo.y);
    float nivel = floor(p.z + 0.02) - uMascaraGeo.z;
    if (ix < 0.0 || iy < 0.0 || ix >= m || iy >= m || nivel < 0.0 || nivel >= uMascaraNiveis) {
        return 0;
    }
    return int(texelFetch(uMascara, ivec2(int(ix), int(iy + nivel * m)), 0).r * 255.0 + 0.5);
}

// Debaixo de teto o proprio quadrado conta como sombra dali para cima; a ceu aberto a exclusao vale inteira.
float gTopo = 1.0e9;

vec4 outroOuAcima(vec4 ids, float proprio, vec4 altura)
{
    return max(vec4(greaterThan(abs(ids - vec4(proprio)), vec4(0.5))), vec4(greaterThan(altura, vec4(gTopo)))) * vec4(lessThan(ids, vec4(65534.5)));
}

vec4 refsPlano(vec2 uv, float ref, vec3 plano)
{
    return min(vec4(ref + dot(floor(uv * uTamMapa - 0.5), plano.xy)) + vec4(plano.y, plano.x + plano.y, plano.x, 0.0), vec4(plano.z));
}

vec3 toque(vec2 uv, vec4 refs, float zq, float proprio)
{
    vec2 t = uv * uTamMapa - 0.5;
    vec2 f = fract(t);
    vec4 peso = vec4((1.0 - f.x) * f.y, f.x * f.y, f.x * (1.0 - f.y), (1.0 - f.x) * (1.0 - f.y));
    vec4 d = SMB_JUNTAR(uMapaBruto, uv);
    vec4 bloq = vec4(greaterThan(refs, d));
    if (proprio > 0.5) {
        vec4 ids = SMB_JUNTAR(uIdMapa, uv) * 65535.0;
        bloq *= outroOuAcima(ids, proprio, vec4(uMapaZ.x) - d / uMapaZ.y);
    }
    vec4 dist = max(vec4(0.0), vec4(uMapaZ.x) - d / uMapaZ.y - vec4(zq)) * uComprimento;
    vec4 forca = uPonta.x > 0.0 ? 1.0 - uPonta.x * smoothstep(vec4(uPonta.y), vec4(uPonta.z), dist) : vec4(1.0);
    vec4 longe = smoothstep(vec4(uPonta.y * 0.5), vec4(uPonta.w), dist);
    vec4 b = peso * bloq * forca;
    vec4 af = bloq * forca * longe;
    return vec3(dot(b, vec4(1.0) - longe), dot(b, longe), max(max(af.x, af.y), max(af.z, af.w)));
}

float capimEm(vec2 uv, float ref)
{
    vec4 veu = texture(uVeuMapa, uv);
    return ref > 1.0 - veu.a + 0.004 ? veu.b : 0.0;
}

bool livreFino(vec2 uv, vec2 raio, float ref)
{
    vec2 c = uv * uTamMapa - 0.5;
    vec2 r = raio * uTamMapa * 1.004 + 1.0;
    ivec2 lim = ivec2(uGrossoFinoGeo) - 1;
    ivec2 a = clamp(ivec2(floor((c - r) / 8.0)), ivec2(0), lim);
    ivec2 b = clamp(ivec2(floor((c + r) / 8.0)), ivec2(0), lim);
    for (int j = a.y; j <= b.y; j++) {
        for (int i = a.x; i <= b.x; i++) {
            vec4 g = texelFetch(uGrossoFino, ivec2(i, j), 0);
            if (g.r < ref || g.b > 0.0) {
                return false;
            }
        }
    }
    return true;
}

#ifdef SMB_CAMINHO
bool cheioFino(vec2 uv, vec2 raio, float ref)
{
    vec2 c = uv * uTamMapa - 0.5;
    vec2 r = raio * uTamMapa * 1.004 + 1.0;
    ivec2 lim = ivec2(uGrossoFinoGeo) - 1;
    ivec2 a = clamp(ivec2(floor((c - r) / 8.0)), ivec2(0), lim);
    ivec2 b = clamp(ivec2(floor((c + r) / 8.0)), ivec2(0), lim);
    for (int j = a.y; j <= b.y; j++) {
        for (int i = a.x; i <= b.x; i++) {
            vec4 g = texelFetch(uGrossoFino, ivec2(i, j), 0);
            if (g.g >= ref || g.b > 0.0) {
                return false;
            }
        }
    }
    return true;
}
#endif

vec2 uvContinuo(vec3 q, vec2 uvS, float menor)
{
    vec2 d = uSombra - uSombraC;
    vec2 dUV = vec2((d.x - d.y) * uMapaGeo.z, (d.x + d.y) * uMapaGeo.w);
    if (dot(dUV, dUV) < 1e-14) {
        return uvS;
    }
    vec2 base = uvS - q.z * dUV;
    float topo = max(q.z, uMapaZ.x - menor / uMapaZ.y);
    float h = topo;
    for (int i = 0; i < 2; i++) {
        float d0 = textureLod(uMapaBruto, base + h * dUV, 0.0).r;
        h = clamp(uMapaZ.x - d0 / uMapaZ.y, q.z, topo);
    }
    return base + h * dUV;
}


vec2 uvContinuoV(vec3 q, vec2 uvS, float topoAltura)
{
    vec2 d = uSombraV - uSombraC;
    vec2 dUV = vec2((d.x - d.y) * uMapaGeoV.z, (d.x + d.y) * uMapaGeoV.w);
    if (dot(dUV, dUV) < 1e-14) {
        return uvS;
    }
    vec2 base = uvS - q.z * dUV;
    float topo = max(q.z, topoAltura);
    float h = topo;
    for (int i = 0; i < 2; i++) {
        float d0 = textureLod(uMapaBrutoV, base + h * dUV, 0.0).r;
        h = clamp(uMapaZV.x - d0 / uMapaZV.y, q.z, topo);
    }
    return base + h * dUV;
}

vec4 refsPlanoV(vec2 uv, float ref, vec3 plano)
{
    return min(vec4(ref + dot(floor(uv * uTamMapaV - 0.5), plano.xy)) + vec4(plano.y, plano.x + plano.y, plano.x, 0.0), vec4(plano.z));
}

vec3 toqueVelho(vec2 uv, vec4 refs, float zq, float proprio)
{
    vec2 t = uv * uTamMapaV - 0.5;
    vec2 f = fract(t);
    vec4 peso = vec4((1.0 - f.x) * f.y, f.x * f.y, f.x * (1.0 - f.y), (1.0 - f.x) * (1.0 - f.y));
    vec4 d = SMB_JUNTAR(uMapaBrutoV, uv);
    vec4 bloq = vec4(greaterThan(refs, d));
    if (proprio > 0.5) {
        vec4 ids = SMB_JUNTAR(uIdMapaV, uv) * 65535.0;
        bloq *= outroOuAcima(ids, proprio, vec4(uMapaZV.x) - d / uMapaZV.y);
    }
    vec4 dist = max(vec4(0.0), vec4(uMapaZV.x) - d / uMapaZV.y - vec4(zq)) * length(uSombraV);
    vec4 forca = uPonta.x > 0.0 ? 1.0 - uPonta.x * smoothstep(vec4(uPonta.y), vec4(uPonta.z), dist) : vec4(1.0);
    vec4 longe = smoothstep(vec4(uPonta.y * 0.5), vec4(uPonta.w), dist);
    vec4 b = peso * bloq * forca;
    vec4 af = bloq * forca * longe;
    return vec3(dot(b, vec4(1.0) - longe), dot(b, longe), max(max(af.x, af.y), max(af.z, af.w)));
}

vec3 toqueDuplo(vec2 uv, vec4 refs, float zq, float proprio, out vec3 corpo)
{
    vec2 t = uv * uTamMapa - 0.5;
    vec2 f = fract(t);
    vec4 peso = vec4((1.0 - f.x) * f.y, f.x * f.y, f.x * (1.0 - f.y), (1.0 - f.x) * (1.0 - f.y));
    vec4 d = SMB_JUNTAR(uMapaBruto, uv);
    vec4 bloq = vec4(greaterThan(refs, d));
    vec4 ids = SMB_JUNTAR(uIdMapa, uv) * 65535.0;
    if (proprio > 0.5) {
        bloq *= outroOuAcima(ids, proprio, vec4(uMapaZ.x) - d / uMapaZ.y);
    }
    vec4 bloqC = bloq * vec4(greaterThan(ids, vec4(16384.5))) * vec4(lessThan(ids, vec4(65534.5)));
    vec4 dist = max(vec4(0.0), vec4(uMapaZ.x) - d / uMapaZ.y - vec4(zq)) * uComprimento;
    vec4 forca = uPonta.x > 0.0 ? 1.0 - uPonta.x * smoothstep(vec4(uPonta.y), vec4(uPonta.z), dist) : vec4(1.0);
    vec4 longe = smoothstep(vec4(uPonta.y * 0.5), vec4(uPonta.w), dist);
    vec4 b = peso * bloq * forca;
    vec4 af = bloq * forca * longe;
    vec4 bc = peso * bloqC * forca;
    vec4 afc = bloqC * forca * longe;
    corpo = vec3(dot(bc, vec4(1.0) - longe), dot(bc, longe), max(max(afc.x, afc.y), max(afc.z, afc.w)));
    return vec3(dot(b, vec4(1.0) - longe), dot(b, longe), max(max(af.x, af.y), max(af.z, af.w)));
}

float somarAnel(float perto, float longe, float teto)
{
    float fracao = teto > 0.0 ? clamp(longe / (6.0 * teto), 0.0, 1.0) : 0.0;
    return clamp(perto / 6.0 + teto * fracao * smoothstep(uFino.x, uFino.y, fracao), 0.0, 1.0);
}

mat2 giroEm(vec3 q, vec2 uv, out mat2 rotLonge)
{
    vec2 celula = uRuidoChao > 0.5 ? floor(q.xy * (96.0 / max(uZoom, 0.05))) : floor(uv * uTamMapa * 2.0);
    float giro = 6.2831853 * fract(52.9829189 * fract(dot(celula, vec2(0.06711056, 0.00583715))));
    float c = cos(giro);
    float sn = sin(giro);
    rotLonge = mat2(-sn, c, -c, -sn);
    return mat2(c, sn, -sn, c);
}

float anelVelho(vec2 uv, float ref, vec3 planoTexel, bool plano, vec2 raioPerto, vec2 raioLonge, mat2 rot, mat2 rotLonge, float zq, float proprio)
{
    float perto = 0.0;
    float longe = 0.0;
    float teto = 0.0;
#ifdef SMB_LEVE
    const int PASSO = 2;
    const int DESLOC = 1;
    const float PESO = 2.0;
#else
    const int PASSO = 1;
    const int DESLOC = 0;
    const float PESO = 1.0;
#endif
    for (int i = 0; i < 6; i += PASSO) {
        vec2 o1 = (rot * ANEL[i]) * raioPerto;
        vec2 o2 = (rotLonge * ANEL[i + DESLOC]) * raioLonge;
        vec4 r1 = plano ? refsPlanoV(uv + o1, ref, planoTexel) : vec4(ref);
        vec4 r2 = plano ? refsPlanoV(uv + o2, ref, planoTexel) : vec4(ref);
        perto += PESO * toqueVelho(uv + o1, r1, zq, proprio).x;
        vec3 l = toqueVelho(uv + o2, r2, zq, proprio);
        longe += PESO * l.y;
        teto = max(teto, l.z);
    }
    return somarAnel(perto, longe, teto);
}

float misturar(vec3 q, float vies, bool comCapim, vec2 grad, float alturaTopo, bool plano, vec2 raioPertoA, mat2 rot, mat2 rotLonge,
    float proprio, float corpo, float resultadoA)
{
    float u = (q.x - q.y) + q.z * (uSombraV.x - uSombraV.y);
    float v = (q.x + q.y) + q.z * (uSombraV.x + uSombraV.y);
    vec2 uvB = vec2((u - uMapaGeoV.x) * uMapaGeoV.z, (v - uMapaGeoV.y) * uMapaGeoV.w);
    if (uvB.x <= 0.0 || uvB.y <= 0.0 || uvB.x >= 1.0 || uvB.y >= 1.0) {
        return mix(1.0 - corpo, resultadoA, uMistura);
    }
    uvB = uvContinuoV(q, uvB, alturaTopo);
    float refB = (uMapaZV.x - (q.z + vies)) * uMapaZV.y;
    float refToqueB = refB;
    vec3 planoTexelB = vec3(0.0);
    if (plano) {
        vec2 gradB;
        if (grad.x * grad.y > 0.0) {
            float sx = uSombraV.x < 0.0 ? min(uSombraV.x, -0.02) : max(uSombraV.x, 0.02);
            gradB = (-uMapaZV.y / (2.0 * sx)) * vec2(1.0 / uMapaGeoV.z, 1.0 / uMapaGeoV.w);
        } else {
            float sy = uSombraV.y < 0.0 ? min(uSombraV.y, -0.02) : max(uSombraV.y, 0.02);
            gradB = (uMapaZV.y / (2.0 * sy)) * vec2(1.0 / uMapaGeoV.z, -1.0 / uMapaGeoV.w);
        }
        vec2 gradTexelB = gradB / uTamMapaV;
        planoTexelB = vec3(gradTexelB, refB + max(0.0, q.z - floor(q.z + 0.02)) * uMapaZV.y);
        refToqueB = refB + dot(0.5 - uvB * uTamMapaV, gradTexelB);
    }
    vec2 raioPertoB = raioPertoA * (uMapaGeoV.zw / uMapaGeo.zw);
    vec2 raioLongeB = raioPertoB + uAbertura * uMapaGeoV.zw;
    float sombraB = anelVelho(uvB, refToqueB, planoTexelB, plano, raioPertoB, raioLongeB, rot, rotLonge, q.z, proprio);
    vec4 veuB = texture(uVeuMapaV, uvB);
    float veuAquiB = refB > 1.0 - veuB.g + 0.004 ? veuB.r : 0.0;
    float capimB = comCapim && refB > 1.0 - veuB.a + 0.004 ? veuB.b : 0.0;
    float resultadoB = 1.0 - max(max(sombraB, corpo), max(veuAquiB, capimB));
    return mix(resultadoB, resultadoA, uMistura);
}

#ifdef SMB_HELI
float elipseHeli(vec2 p, vec2 r)
{
    float k0 = length(p / r);
    float k1 = length(p / (r * r));
    return k1 > 1e-5 ? k0 * (k0 - 1.0) / k1 : -min(r.x, r.y);
}

float segmentoHeli(vec2 p, vec2 a, vec2 b, float ra, float rb)
{
    vec2 pa = p - a;
    vec2 ba = b - a;
    float t = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * t) - mix(ra, rb, t);
}

float uniaoHeli(float a, float b, float k)
{
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

float coberturaHeli(float d, float w)
{
    return 1.0 - smoothstep(-w, w, d);
}

float heliEm(vec3 q)
{
    if (q.z >= uHeliPos.z) {
        return 0.0;
    }
    vec2 m = q.xy - (uHeliPos.z - q.z) * uSombraC - uHeliPos.xy;
    float w = uHeliPos.w;
    float alcance = 10.0 + 2.0 * w;
    if (dot(m, m) > alcance * alcance) {
        return 0.0;
    }
    vec2 p = vec2(m.x * uHeliRumo.x + m.y * uHeliRumo.y, (m.y * uHeliRumo.x - m.x * uHeliRumo.y) / uHeliExtra.x);
    float cv = coberturaHeli(length(p) - 6.5, max(w, 0.35)) * uHeliRumo.w;
    float cc = 0.0;
    if (p.x < -10.6 - w || p.x > 5.3 + w || abs(p.y) > 2.1 + w) {
        float hf = clamp(0.5 - 0.5 * cv / 0.06, 0.0, 1.0);
        return (mix(cv, 0.0, hf) + 0.06 * hf * (1.0 - hf)) * uHeliRumo.z;
    }
    float nariz = elipseHeli(p - vec2(2.5, 0.0), vec2(2.1, 1.45));
    float cabine = elipseHeli(p - vec2(0.6, 0.0), vec2(2.2, 1.15));
    float cone = segmentoHeli(p, vec2(-1.2, 0.0), vec2(-3.4, 0.0), 0.95, 0.42);
    float cauda = segmentoHeli(p, vec2(-3.4, 0.0), vec2(-9.1, 0.0), 0.42, 0.2);
    float estabilizador = segmentoHeli(p, vec2(-6.9, -1.0), vec2(-6.9, 1.0), 0.24, 0.24);
    float rotorCauda = segmentoHeli(p, vec2(-9.75, 0.38), vec2(-8.75, 0.38), 0.22, 0.22);
    float corpo = uniaoHeli(uniaoHeli(nariz, cabine, 0.6), cone, 0.5);
    float traseira = uniaoHeli(uniaoHeli(cauda, estabilizador, 0.15), rotorCauda, 0.12);
    float d = uniaoHeli(corpo, traseira, 0.2);
    cc = coberturaHeli(d, w);
    float hv = clamp(0.5 + 0.5 * (cc - cv) / 0.06, 0.0, 1.0);
    float c = mix(cv, cc, hv) + 0.06 * hv * (1.0 - hv);
    return c * uHeliRumo.z;
}

float compararMapa(vec3 q, float vies, float escala, float proprio, bool comCapim, vec2 grad);

float comparar(vec3 q, float vies, float escala, float proprio, bool comCapim, vec2 grad)
{
    return min(compararMapa(q, vies, escala, proprio, comCapim, grad), 1.0 - heliEm(q));
}

float compararMapa(vec3 q, float vies, float escala, float proprio, bool comCapim, vec2 grad)
#else
float comparar(vec3 q, float vies, float escala, float proprio, bool comCapim, vec2 grad)
#endif
{
    float u = (q.x - q.y) + q.z * (uSombra.x - uSombra.y);
    float v = (q.x + q.y) + q.z * (uSombra.x + uSombra.y);
    vec2 uv = vec2((u - uMapaGeo.x) * uMapaGeo.z, (v - uMapaGeo.y) * uMapaGeo.w);
    if (uv.x <= 0.0 || uv.y <= 0.0 || uv.x >= 1.0 || uv.y >= 1.0) {
        SMB_MARCAR(1);
        return 1.0;
    }
    float ref = (uMapaZ.x - (q.z + vies)) * uMapaZ.y;
    float planoMax = uMapaZ.y;
    vec2 raioPerto = uRaio * escala;
    vec2 raioLonge = raioPerto + uAbertura * uMapaGeo.zw;
    float refLivre = ref;
    float refCheio = ref;
    float refToque = ref;
    vec3 planoTexel = vec3(0.0);
    bool plano = grad.x != 0.0 || grad.y != 0.0;
    if (plano) {
        float refTeto = ref + max(0.0, q.z - floor(q.z + 0.02)) * uMapaZ.y;
        vec2 gradTexel = grad / uTamMapa;
        planoTexel = vec3(gradTexel, refTeto);
        refToque = ref + dot(0.5 - uv * uTamMapa, gradTexel);
        refLivre = min(ref + dot(abs(grad), raioLonge + 1.0 / uTamMapa), refTeto);
        refCheio = ref - min(dot(abs(grad), vec2(2.0 * uGrossoGeo.x) / uTamMapa), planoMax);
    }
    ivec2 limite = ivec2(uGrossoGeo.yz) - 1;
    vec2 cg = uv * uTamMapa / uGrossoGeo.x - 0.5;
    ivec2 g0 = clamp(ivec2(floor(cg)), ivec2(0), limite);
    ivec2 g1 = min(g0 + 1, limite);
    vec4 ga = texelFetch(uGrosso, g0, 0);
    vec4 gb = texelFetch(uGrosso, ivec2(g1.x, g0.y), 0);
    vec4 gc = texelFetch(uGrosso, ivec2(g0.x, g1.y), 0);
    vec4 gd = texelFetch(uGrosso, g1, 0);
    float veuPerto = max(max(ga.b, gb.b), max(gc.b, gd.b));
    float menor = min(min(ga.r, gb.r), min(gc.r, gd.r));
    if (veuPerto <= 0.0) {
        if (menor >= refLivre) {
            SMB_MARCAR(2);
            return comCapim ? 1.0 - capimEm(uv, ref) : 1.0;
        }
        float maior = max(max(ga.g, gb.g), max(gc.g, gd.g));
        if (proprio < 0.5 && maior < refCheio) {
            float d0 = textureLod(uMapaBruto, uv, 0.0).r;
            float dist0 = max(0.0, uMapaZ.x - d0 / uMapaZ.y - q.z) * uComprimento;
            SMB_MARCAR(3);
            return uPonta.x * smoothstep(uPonta.y, uPonta.z, dist0);
        }
    }
    uv = uvContinuo(q, uv, menor);
    bool misturando = uMistura < 0.999;
    if (livreFino(uv, raioLonge, refLivre)) {
        SMB_MARCAR(4);
        float livre = comCapim ? 1.0 - capimEm(uv, ref) : 1.0;
        if (misturando) {
            mat2 rlL;
            mat2 rL = giroEm(q, uv, rlL);
            livre = misturar(q, vies, comCapim, grad, uMapaZ.x - menor / uMapaZ.y, plano, raioPerto, rL, rlL, proprio, 0.0, livre);
        }
        return livre;
    }
    SMB_MARCAR(5);
#ifdef SMB_CAMINHO
    if (cheioFino(uv, raioLonge, ref)) {
        SMB_MARCAR(6);
    }
#endif
    vec2 celula = uRuidoChao > 0.5 ? floor(q.xy * (96.0 / max(uZoom, 0.05))) : floor(uv * uTamMapa * 2.0);
    float giro = 6.2831853 * fract(52.9829189 * fract(dot(celula, vec2(0.06711056, 0.00583715))));
    float c = cos(giro);
    float sn = sin(giro);
    mat2 rot = mat2(c, sn, -sn, c);
    mat2 rotLonge = mat2(-sn, c, -c, -sn);
    float perto = 0.0;
    float longe = 0.0;
    float teto = 0.0;
    float pertoC = 0.0;
    float longeC = 0.0;
    float tetoC = 0.0;
#ifdef SMB_LEVE
    const int PASSO = 2;
    const int DESLOC = 1;
    const float PESO = 2.0;
#else
    const int PASSO = 1;
    const int DESLOC = 0;
    const float PESO = 1.0;
#endif
    if (misturando) {
        for (int i = 0; i < 6; i += PASSO) {
            vec2 o1 = (rot * ANEL[i]) * raioPerto;
            vec2 o2 = (rotLonge * ANEL[i + DESLOC]) * raioLonge;
            vec4 r1 = plano ? refsPlano(uv + o1, refToque, planoTexel) : vec4(ref);
            vec4 r2 = plano ? refsPlano(uv + o2, refToque, planoTexel) : vec4(ref);
            vec3 c1;
            vec3 c2;
            perto += PESO * toqueDuplo(uv + o1, r1, q.z, proprio, c1).x;
            pertoC += PESO * c1.x;
            vec3 l = toqueDuplo(uv + o2, r2, q.z, proprio, c2);
            longe += PESO * l.y;
            teto = max(teto, l.z);
            longeC += PESO * c2.y;
            tetoC = max(tetoC, c2.z);
        }
    } else if (plano) {
        for (int i = 0; i < 6; i += PASSO) {
            vec2 o1 = (rot * ANEL[i]) * raioPerto;
            vec2 o2 = (rotLonge * ANEL[i + DESLOC]) * raioLonge;
            perto += PESO * toque(uv + o1, refsPlano(uv + o1, refToque, planoTexel), q.z, proprio).x;
            vec3 l = toque(uv + o2, refsPlano(uv + o2, refToque, planoTexel), q.z, proprio);
            longe += PESO * l.y;
            teto = max(teto, l.z);
        }
    } else {
        for (int i = 0; i < 6; i += PASSO) {
            vec2 o1 = (rot * ANEL[i]) * raioPerto;
            vec2 o2 = (rotLonge * ANEL[i + DESLOC]) * raioLonge;
            perto += PESO * toque(uv + o1, vec4(ref), q.z, proprio).x;
            vec3 l = toque(uv + o2, vec4(ref), q.z, proprio);
            longe += PESO * l.y;
            teto = max(teto, l.z);
        }
    }
    float fracao = teto > 0.0 ? clamp(longe / (6.0 * teto), 0.0, 1.0) : 0.0;
    float sombra = clamp(perto / 6.0 + teto * fracao * smoothstep(uFino.x, uFino.y, fracao), 0.0, 1.0);
    vec4 veu = texture(uVeuMapa, uv);
    float veuAqui = ref > 1.0 - veu.g + 0.004 ? veu.r : 0.0;
    float capimAqui = comCapim && ref > 1.0 - veu.a + 0.004 ? veu.b : 0.0;
    float resultado = 1.0 - max(sombra, max(veuAqui, capimAqui));
    if (misturando) {
        resultado = misturar(q, vies, comCapim, grad, uMapaZ.x - menor / uMapaZ.y, plano, raioPerto, rot, rotLonge, proprio,
            somarAnel(pertoC, longeC, tetoC), resultado);
    }
    return resultado;
}

#ifdef SMB_DENTRO
const vec3 QUENTE = vec3(1.0, 0.93, 0.80);

int dentroEm(vec3 p)
{
    float m = uMascaraGeo.w;
    float ix = floor(p.x - uMascaraGeo.x);
    float iy = floor(p.y - uMascaraGeo.y);
    float nivel = floor(p.z + 0.02) - uMascaraGeo.z;
    if (ix < 0.0 || iy < 0.0 || ix >= m || iy >= m || nivel < 0.0 || nivel >= uMascaraNiveis) {
        return 0;
    }
    return int(texelFetch(uDentroMascara, ivec2(int(ix), int(iy + nivel * m)), 0).r * 255.0 + 0.5);
}

float ganhoDentro(int passos, float forca)
{
    float razao = forca / max(1.0 - forca, 0.05);
    float luzDentro = max(uCeuJogo - 0.0627451 * float(passos), 0.05);
    float teto = 1.0 / (uDentro.z * luzDentro) - 1.0;
    return clamp(min(razao, teto), 0.0, 1.0);
}

bool paredePropria(vec3 q)
{
    int r = mascaraEm(q);
    int d = dentroEm(q);
    vec2 base = floor(q.xy);
    float topo = floor(q.z + 0.02) + 0.98;
    if ((r & 4) != 0 && (d & 32) == 0 && uSombra.x > 1e-3) {
        float t = (q.x - (base.x + 0.045)) / uSombra.x;
        float y = q.y - uSombra.y * t;
        if (t >= 0.0 && q.z + t < topo && y > base.y - 0.07 && y < base.y + 1.07) {
            return true;
        }
    }
    if ((r & 2) != 0 && (d & 64) == 0 && uSombra.y > 1e-3) {
        float t = (q.y - (base.y + 0.06)) / uSombra.y;
        float x = q.x - uSombra.x * t;
        if (t >= 0.0 && q.z + t < topo && x > base.x - 0.07 && x < base.x + 1.07) {
            return true;
        }
    }
    return false;
}

float viesDentro(float z, float vies)
{
    return min(vies, max(0.0, floor(z + 0.02) + 0.97 - z));
}

float toqueDentro(vec2 uv, float ref, float proprio, float topo)
{
    vec2 t = uv * uTamMapa - 0.5;
    vec2 f = fract(t);
    vec4 peso = vec4((1.0 - f.x) * f.y, f.x * f.y, f.x * (1.0 - f.y), (1.0 - f.x) * (1.0 - f.y));
    vec4 d = SMB_JUNTAR(uMapaBruto, uv);
    vec4 bloq = vec4(greaterThan(vec4(ref), d));
    if (proprio > 0.5) {
        vec4 ids = SMB_JUNTAR(uIdMapa, uv) * 65535.0;
        vec4 acima = vec4(greaterThan(vec4(uMapaZ.x) - d / uMapaZ.y, vec4(topo)));
        bloq *= max(vec4(greaterThan(abs(ids - vec4(proprio)), vec4(0.5))), acima) * vec4(lessThan(ids, vec4(65534.5)));
    }
    return dot(peso, bloq);
}

float toqueDentroMistura(int modo, vec2 uv, float ref, float proprio, float topo)
{
    vec2 t = uv * (modo == 0 ? uTamMapa : uTamMapaV) - 0.5;
    vec2 f = fract(t);
    vec4 peso = vec4((1.0 - f.x) * f.y, f.x * f.y, f.x * (1.0 - f.y), (1.0 - f.x) * (1.0 - f.y));
    vec4 d;
    vec4 ids;
    vec2 z;
    if (modo == 0) {
        d = SMB_JUNTAR(uMapaBruto, uv);
        ids = SMB_JUNTAR(uIdMapa, uv) * 65535.0;
        z = uMapaZ;
    } else {
        d = SMB_JUNTAR(uMapaBrutoV, uv);
        ids = SMB_JUNTAR(uIdMapaV, uv) * 65535.0;
        z = uMapaZV;
    }
    vec4 bloq = vec4(greaterThan(vec4(ref), d));
    if (modo == 0) {
        bloq *= vec4(greaterThan(ids, vec4(16384.5))) * vec4(lessThan(ids, vec4(65534.5)));
    }
    if (proprio > 0.5) {
        vec4 acima = vec4(greaterThan(vec4(z.x) - d / z.y, vec4(topo)));
        bloq *= max(vec4(greaterThan(abs(ids - vec4(proprio)), vec4(0.5))), acima) * vec4(lessThan(ids, vec4(65534.5)));
    }
    return dot(peso, bloq);
}

float misturarDentro(vec3 q, float vies, float proprio, float topo, float alturaTopo, vec2 uvA, float refA, vec2 raioA, mat2 rot, float resultadoA)
{
    float corpo = toqueDentroMistura(0, uvA, refA, proprio, topo);
    for (int i = 0; i < 6; i++) {
        corpo += toqueDentroMistura(0, uvA + (rot * ANEL[i]) * raioA, refA, proprio, topo);
    }
    corpo /= 7.0;
    float u = (q.x - q.y) + q.z * (uSombraV.x - uSombraV.y);
    float v = (q.x + q.y) + q.z * (uSombraV.x + uSombraV.y);
    vec2 uvB = vec2((u - uMapaGeoV.x) * uMapaGeoV.z, (v - uMapaGeoV.y) * uMapaGeoV.w);
    if (uvB.x <= 0.0 || uvB.y <= 0.0 || uvB.x >= 1.0 || uvB.y >= 1.0) {
        return mix(1.0 - corpo, resultadoA, uMistura);
    }
    uvB = uvContinuoV(q, uvB, alturaTopo);
    float refB = (uMapaZV.x - (q.z + vies)) * uMapaZV.y;
    vec2 raioB = raioA * (uMapaGeoV.zw / uMapaGeo.zw);
    float sombraB = toqueDentroMistura(1, uvB, refB, proprio, topo);
    for (int i = 0; i < 6; i++) {
        sombraB += toqueDentroMistura(1, uvB + (rot * ANEL[i]) * raioB, refB, proprio, topo);
    }
    sombraB /= 7.0;
    vec4 veuB = texture(uVeuMapaV, uvB);
    float veuAquiB = refB > 1.0 - veuB.g + 0.004 ? veuB.r : 0.0;
    return mix(1.0 - max(max(sombraB, corpo), veuAquiB), resultadoA, uMistura);
}

float compararDentro(vec3 q, float vies, float escala, float proprio)
{
    float u = (q.x - q.y) + q.z * (uSombra.x - uSombra.y);
    float v = (q.x + q.y) + q.z * (uSombra.x + uSombra.y);
    vec2 uv = vec2((u - uMapaGeo.x) * uMapaGeo.z, (v - uMapaGeo.y) * uMapaGeo.w);
    if (uv.x <= 0.0 || uv.y <= 0.0 || uv.x >= 1.0 || uv.y >= 1.0) {
        return 0.0;
    }
    float topo = floor(q.z + 0.02) + 0.98;
    if ((dentroEm(vec3(q.xy - uSombra * max(topo - q.z, 0.0), q.z)) & 16) != 0) {
        return 0.0;
    }
    float ref = (uMapaZ.x - (q.z + vies)) * uMapaZ.y;
    ivec2 limite = ivec2(uGrossoGeo.yz) - 1;
    vec2 cg = uv * uTamMapa / uGrossoGeo.x - 0.5;
    ivec2 g0 = clamp(ivec2(floor(cg)), ivec2(0), limite);
    ivec2 g1 = min(g0 + 1, limite);
    vec4 ga = texelFetch(uGrosso, g0, 0);
    vec4 gb = texelFetch(uGrosso, ivec2(g1.x, g0.y), 0);
    vec4 gc = texelFetch(uGrosso, ivec2(g0.x, g1.y), 0);
    vec4 gd = texelFetch(uGrosso, g1, 0);
    float veuPerto = max(max(ga.b, gb.b), max(gc.b, gd.b));
    float menor = min(min(ga.r, gb.r), min(gc.r, gd.r));
    if (veuPerto <= 0.0) {
        if (menor >= ref) {
            return 1.0;
        }
        if (proprio < 0.5 && max(max(ga.g, gb.g), max(gc.g, gd.g)) < ref) {
            return 0.0;
        }
    }
    uv = uvContinuo(q, uv, menor);
    vec2 raio = uRaio * escala + 0.5 * uAbertura * uAberturaDentro * uMapaGeo.zw;
    vec2 celula = uRuidoChao > 0.5 ? floor(q.xy * (96.0 / max(uZoom, 0.05))) : floor(uv * uTamMapa * 2.0);
    float giro = 6.2831853 * fract(52.9829189 * fract(dot(celula, vec2(0.06711056, 0.00583715))));
    mat2 rot = mat2(cos(giro), sin(giro), -sin(giro), cos(giro));
    float sombra = toqueDentro(uv, ref, proprio, topo);
    for (int i = 0; i < 6; i++) {
        sombra += toqueDentro(uv + (rot * ANEL[i]) * raio, ref, proprio, topo);
    }
    sombra /= 7.0;
    vec4 veu = texture(uVeuMapa, uv);
    float veuAqui = ref > 1.0 - veu.g + 0.004 ? veu.r : 0.0;
    float resultado = 1.0 - max(sombra, veuAqui);
    if (uMistura < 0.999) {
        resultado = misturarDentro(q, vies, proprio, topo, uMapaZ.x - menor / uMapaZ.y, uv, ref, raio, rot, resultado);
    }
    return resultado;
}

#endif

vec3 paredePlano(vec3 p, bool oeste)
{
    if (uParedePlano < 0.5) {
        return p;
    }
    return oeste ? vec3(floor(p.x) + 0.045, p.yz) : vec3(p.x, floor(p.y) + 0.06, p.z);
}

vec2 paredeGrad(bool oeste)
{
    if (uParedePlano < 0.5) {
        return vec2(0.0);
    }
    if (oeste) {
        float sx = uSombra.x < 0.0 ? min(uSombra.x, -0.02) : max(uSombra.x, 0.02);
        return (-uMapaZ.y / (2.0 * sx)) * vec2(1.0 / uMapaGeo.z, 1.0 / uMapaGeo.w);
    }
    float sy = uSombra.y < 0.0 ? min(uSombra.y, -0.02) : max(uSombra.y, 0.02);
    return (uMapaZ.y / (2.0 * sy)) * vec2(1.0 / uMapaGeo.z, -1.0 / uMapaGeo.w);
}

float idQuadrado(vec3 p)
{
    ivec2 c = (ivec2(floor(p.xy - 0.02)) + uOrigemId) & 127;
    return float(((c.x << 7) | c.y) + 1);
}

#ifdef SMB_LUZES
const vec2 DISCO[4] = vec2[](vec2(0.82, 0.30), vec2(-0.30, 0.82), vec2(-0.82, -0.30), vec2(0.30, -0.82));
const vec2 VOGEL[8] = vec2[](vec2(0.250, 0.000), vec2(-0.319, 0.293), vec2(0.044, -0.555), vec2(0.420, 0.475), vec2(-0.712, -0.096), vec2(0.628, -0.468), vec2(-0.163, 0.854), vec2(-0.471, -0.811));
const vec3 TINTA = vec3(1.0, 0.93, 0.80);

bool lerQuadrado(ivec2 qa, int nivel, out vec3 luz, out bool ext, out vec4 cods, out int cont, out int paredes)
{
    ivec2 tc = ivec2(qa.x & 255, (qa.y & 255) + 256 * (nivel & 7));
    vec4 a = texelFetch(uQuadLuz, tc, 0);
    int f = int(a.a * 255.0 + 0.5);
    int e = (f & 15) - 1;
    luz = a.rgb;
    ext = (e >> 1) == 0;
    paredes = max((e >> 1) - 1, 0);
    cods = floor(texelFetch(uQuadCod, tc, 0) * 255.0 + 0.5);
    cont = (e & 1) == 1 ? 6 : int(dot(vec4(greaterThan(cods, vec4(0.5))), vec4(1.0)) + 0.5);
    return e >= 0 && ((f >> 4) & 3) == ((qa.x >> 8) & 3) && ((f >> 6) & 3) == ((qa.y >> 8) & 3);
}

vec3 luzCanto(ivec2 qa, int nivel, vec3 reserva)
{
    vec4 a = texelFetch(uQuadLuz, ivec2(qa.x & 255, (qa.y & 255) + 256 * (nivel & 7)), 0);
    int f = int(a.a * 255.0 + 0.5);
    bool ok = (f & 15) != 0 && ((f >> 4) & 3) == ((qa.x >> 8) & 3) && ((f >> 6) & 3) == ((qa.y >> 8) & 3);
    return ok ? a.rgb : reserva;
}

vec3 luzBilinear(vec2 xy, int nivel, vec3 centro)
{
    ivec2 q0 = ivec2(floor(xy)) + uOrigemQ;
    vec2 f = fract(xy);
    vec3 l10 = luzCanto(q0 + ivec2(1, 0), nivel, centro);
    vec3 l01 = luzCanto(q0 + ivec2(0, 1), nivel, centro);
    vec3 l11 = luzCanto(q0 + ivec2(1, 1), nivel, centro);
    return mix(mix(centro, l10, f.x), mix(l01, l11, f.x), f.y);
}

vec3 contribuicao(int i, vec3 pm)
{
    vec4 l = uLuzPos[i];
    vec2 d = pm.xy - l.xy;
    float dist = length(d);
    float g = pow(clamp(1.0 - dist / l.w, 0.0, 1.0), uLuzQueda);
    float cone = 1.0;
    vec4 c = uLuzCor[i];
    if (c.w > -1.5 && dist > 1e-3) {
        cone = smoothstep(c.w - 0.04, c.w + 0.06, dot(d / dist, uLuzDir[i].xy));
    }
    return c.rgb * (g * cone);
}

float giroPixel()
{
    vec2 c = floor(gl_FragCoord.xy);
    return 6.2831853 * fract(52.9829189 * fract(dot(c, vec2(0.06711056, 0.00583715))));
}

float amostraLuz(vec4 c, int i, int extra)
{
    if (c.w <= 1e-4) {
        return 0.0;
    }
    vec3 ndc = c.xyz / c.w;
    if (abs(ndc.x) >= 1.0 || abs(ndc.y) >= 1.0 || ndc.z >= 1.0) {
        return 0.0;
    }
    vec2 uv = ndc.xy * 0.5 + 0.5;
    float ref = ndc.z * 0.5 + 0.5;
    float camada = float(i + extra);
    float borda = 1.0 - smoothstep(0.85, 1.0, max(abs(ndc.x), abs(ndc.y)));
    if (uLuzSuaveLigado == 0) {
        return borda * (1.0 - texture(uLuzMapas, vec4(uv, camada, ref)));
    }
    vec4 g = SMB_JUNTAR_CAMADA(uLuzBruto, vec3(uv, camada));
    float somaB = 0.0;
    float contB = 0.0;
    for (int k = 0; k < 4; k++) {
        if (g[k] < ref) {
            somaB += g[k];
            contB += 1.0;
        }
    }
    if (contB < 0.5) {
        return 0.0;
    }
    vec4 sv = uLuzSuave[i];
    float wr = sv.y / max(sv.x - (2.0 * ref - 1.0), 1e-4);
    float wb = sv.y / max(sv.x - (2.0 * (somaB / contB) - 1.0), 1e-4);
    float pen = sv.z * max(wr - wb, 0.0) / max(wb, 0.05);
    float raio = uLuzTexel[i];
    float r = clamp(pen * sv.w, raio, max(raio, min(raio * 10.0, min(0.35, 1.5 * sv.z) * sv.w)));
    float gr = giroPixel();
    mat2 rot = mat2(cos(gr), sin(gr), -sin(gr), cos(gr));
    float s = 0.0;
    for (int k = 0; k < 8; k++) {
        s += texture(uLuzMapas, vec4(uv + rot * VOGEL[k] * r, camada, ref));
    }
    return borda * (1.0 - s * 0.125);
}

float oclusaoLuz(int i, vec3 pm, int classe, float pisoM)
{
    vec3 l = uLuzPos[i].xyz;
    vec3 paraLuz = l - pm;
    float dl = max(length(paraLuz), 1e-3);
    vec2 d2 = paraLuz.xy;
    float l2 = max(length(d2), 1e-3);
    vec3 q;
    if (classe == 0) {
        q = pm + paraLuz / dl * 0.03 + vec3(0.0, 0.0, 0.01);
    } else if (classe == 1) {
        q = vec3(pm.xy + d2 / l2 * 0.6, pisoM + 0.02);
    } else {
        q = pm + paraLuz / dl * 0.6;
        vec4 c = uLuzMat[i] * vec4(q, 1.0);
        bool valido = q.z < l.z - 0.02 && c.w > 1e-4 && max(abs(c.x), abs(c.y)) < 0.8 * c.w;
        if (!valido) {
            q = vec3(pm.xy + d2 / l2 * 0.3, pisoM + 0.02);
        }
    }
    return amostraLuz(uLuzMat[i] * vec4(q, 1.0), i, classe == 3 ? uLuzCorposCamada : 0);
}

const float LARGURA_BORDA = 0.5;

vec4 codsVizinho(ivec2 qa, int nivel, out bool todas, out bvec2 muro)
{
    vec3 luz;
    bool ext;
    vec4 cods;
    int cont;
    int paredes;
    bool valido = lerQuadrado(qa, nivel, luz, ext, cods, cont, paredes);
    todas = !valido || ext;
    muro = bvec2(valido && (paredes & 1) != 0, valido && (paredes & 2) != 0);
    return valido ? cods : vec4(0.0);
}

float listaTem(vec4 cods, ivec2 c2)
{
    float achou = dot(vec4(equal(cods, vec4(float(c2.x)))), vec4(1.0));
    if (c2.y > 0) {
        achou += dot(vec4(equal(cods, vec4(float(c2.y)))), vec4(1.0));
    }
    return achou;
}

float esmaecerBorda(ivec2 c2, vec4 codsX, vec4 codsY, vec4 codsD, bvec3 todas, vec3 dist)
{
    vec3 falta = vec3(todas.x || listaTem(codsX, c2) > 0.5 ? 0.0 : 1.0, todas.y || listaTem(codsY, c2) > 0.5 ? 0.0 : 1.0,
        todas.z || listaTem(codsD, c2) > 0.5 ? 0.0 : 1.0);
    vec3 s = mix(vec3(1.0), smoothstep(0.0, LARGURA_BORDA, dist), falta);
    return min(s.x, min(s.y, s.z));
}

vec4 fatorLuzes(vec3 p, int classe, float escuroCeu)
{
    vec3 pm = vec3(p.xy, p.z * ANDAR);
    int nivelQ = int(floor(p.z + 0.02));
    float pisoM = float(nivelQ) * ANDAR;
    ivec2 qa = ivec2(floor(p.xy)) + uOrigemQ;
    vec3 luzQ;
    bool extQ;
    vec4 cods;
    int contQ;
    int paredesQ;
    bool valido = lerQuadrado(qa, nivelQ, luzQ, extQ, cods, contQ, paredesQ);
    vec3 amb = extQ ? uAmbExt : uAmbInt;
    if (!valido) {
        luzQ = uAmbExt;
        amb = uAmbExt;
        cods = vec4(0.0);
        contQ = 6;
        extQ = true;
    }
    vec3 soma = vec3(0.0);
    float casadas = 0.0;
    vec3 tira = vec3(0.0);
    vec3 depura = vec3(0.0);
    vec3 wv[8];
    for (int i = 0; i < 8; i++) {
        wv[i] = vec3(0.0);
        if (i >= uNLuzes) {
            break;
        }
        ivec2 c2 = uLuzCod[i];
        if (c2.x == 0) {
            continue;
        }
        float achou = dot(vec4(equal(cods, vec4(float(c2.x)))), vec4(1.0));
        if (c2.y > 0) {
            achou += dot(vec4(equal(cods, vec4(float(c2.y)))), vec4(1.0));
        }
        if (!extQ && achou < 0.5) {
            continue;
        }
        casadas += achou;
        vec3 w = contribuicao(i, pm);
        if (max(w.r, max(w.g, w.b)) < 0.002) {
            continue;
        }
        soma += w;
        wv[i] = w;
    }
    vec3 total = luzQ;
    if (max(soma.r, max(soma.g, soma.b)) > 0.0 || escuroCeu > 0.0) {
        total = luzBilinear(p.xy, nivelQ, luzQ);
    }
    total = max(total, amb);
    const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);
    float parte = dot(max(total - amb, vec3(0.0)), LUMA) / max(dot(soma, LUMA), 1e-3);
    if (float(contQ) > casadas + 0.5) {
        parte = min(parte, 1.0);
    }
    float limiar = 0.015 * max(dot(min(total, vec3(1.0)), LUMA), 0.02);
    if (classe != 2) {
        bool borda = !extQ && max(soma.r, max(soma.g, soma.b)) > 0.0;
        vec4 codsX = vec4(0.0);
        vec4 codsY = vec4(0.0);
        vec4 codsD = vec4(0.0);
        bvec3 todas = bvec3(true);
        vec3 dist = vec3(1.0);
        if (borda) {
            vec2 f = fract(p.xy);
            ivec2 lado = ivec2(f.x < 0.5 ? -1 : 1, f.y < 0.5 ? -1 : 1);
            vec2 d = min(f, 1.0 - f);
            bool tx;
            bool ty;
            bool td;
            bvec2 mx;
            bvec2 my;
            bvec2 md;
            codsX = codsVizinho(qa + ivec2(lado.x, 0), nivelQ, tx, mx);
            codsY = codsVizinho(qa + ivec2(0, lado.y), nivelQ, ty, my);
            codsD = codsVizinho(qa + lado, nivelQ, td, md);
            // Vizinho atras de parede nao conta: x e y sao a parede do meu lado, xd e yd as do caminho ate a diagonal.
            bool px = lado.x < 0 ? (paredesQ & 1) != 0 : mx.x;
            bool py = lado.y < 0 ? (paredesQ & 2) != 0 : my.y;
            bool pxd = lado.y < 0 ? mx.y : md.y;
            bool pyd = lado.x < 0 ? my.x : md.x;
            // Na propria face da parede (x ou y no comeco do quadrado) o que esta atras dela tambem nao conta.
            bool fw = classe == 3 && f.x < 0.09 && (px || pyd);
            bool fn = classe == 3 && f.y < 0.09 && (py || pxd);
            todas = bvec3(tx || px || fw, ty || py || fn, td || fw || fn || ((px || pxd) && (py || pyd)));
            dist = vec3(d, length(d));
        }
        for (int i = 0; i < 8; i++) {
            if (i >= uNLuzes) {
                break;
            }
            vec3 w = wv[i];
            if (dot(w, LUMA) * parte * uLuzForca * uLuzDir[i].w < limiar) {
                continue;
            }
            float esm = borda ? esmaecerBorda(uLuzCod[i], codsX, codsY, codsD, todas, dist) : 1.0;
            if (esm <= 0.0) {
                continue;
            }
            float o = oclusaoLuz(i, pm, classe, pisoM) * esm;
            tira += o * w * uLuzDir[i].w;
            if (i < 3) {
                depura[i] = o * uLuzDir[i].w;
            }
        }
    }
    if (uModo == 5) {
        float m = max(depura.r, max(depura.g, depura.b));
        return m > 0.001 ? vec4(depura, 0.75) : vec4(0.0);
    }
    float peso = classe == 1 ? 0.6 : 1.0;
    vec3 novo = max(total - tira * (parte * uLuzForca * peso), amb);
    vec3 base = min(total, vec3(1.0));
    float fl = clamp(dot(min(novo, vec3(1.0)), LUMA) / max(dot(base, LUMA), 1e-3), 0.0, 1.0);
    vec3 ceuTira = escuroCeu * mix(TINTA, vec3(1.0), uFrio) * min(amb, total) / max(base, vec3(1e-3));
    vec3 fator = clamp(vec3(fl) - ceuTira, 0.0, 1.0);
    if (classe == 1) {
        fator = max(fator, vec3(0.7));
    }
    return vec4(fator, 1.0);
}
#endif

#ifdef SMB_DENTRO
bool sairDentro(vec3 p, float claro, int passos, float forca, int classe, bool luzes)
{
    vec3 soma = (claro * ganhoDentro(passos, forca) * uDentro.w) * mix(QUENTE, vec3(1.0), uFrio);
#ifdef SMB_LUZES
    if (luzes) {
        vec4 f = fatorLuzes(p, classe, 0.0);
        if (uModo == 5) {
            corSaida = f;
            return f.a > 0.0;
        }
        vec3 total = f.rgb + soma;
        float a = clamp(max(total.r, max(total.g, total.b)) - 1.0, 0.0, 1.0);
        corSaida = vec4(max(total - a, vec3(0.0)), a);
        return uModo != 0 || abs(total.r - 1.0) > 0.001 || abs(total.g - 1.0) > 0.001 || abs(total.b - 1.0) > 0.001;
    }
#endif
    if (uModo == 3) {
        corSaida = vec4(vec3(1.0) + soma, 1.0) * 0.5;
        return true;
    }
    corSaida = vec4(soma, 1.0);
    return uModo != 0 || max(soma.r, max(soma.g, soma.b)) >= 0.002;
}

#endif

void main()
{
    ivec2 t = ivec2(gl_FragCoord.xy - uVista.xy);
    float prof;
    vec3 p = mundoEm(t, prof);
    if (prof >= 0.99999) {
        discard;
    }
#ifdef SMB_DEPURACAO
    if (uModo == 1) {
        vec2 f = abs(fract(p.xy + 0.5) - 0.5);
        vec2 w = min(fwidth(p.xy) * 1.5, vec2(0.08));
        float linha = max(1.0 - smoothstep(0.0, w.x, f.x), 1.0 - smoothstep(0.0, w.y, f.y));
        float fz = abs(fract(p.z * 4.0 + 0.5) - 0.5);
        float wz = min(fwidth(p.z * 4.0) * 1.5, 0.08);
        float faixa = 1.0 - smoothstep(0.0, wz, fz);
        float nivel = fract(p.z + 0.01);
        vec3 cor = nivel < 0.03 ? vec3(0.1, 1.0, 0.2) : vec3(1.0, 0.25, 0.1);
        if (faixa > linha) {
            cor = vec3(0.2, 0.5, 1.0);
        }
        corSaida = vec4(cor, max(linha, faixa * 0.8) * 0.85);
        return;
    }
    if (uModo == 2) {
        corSaida = vec4(fract(p.x), fract(p.y), fract(p.z), 1.0);
        return;
    }
#endif
    float nivel = floor(p.z + 0.5);
    bool chao = abs(p.z - nivel) < 0.02;
#ifdef SMB_LUZES
    bool luzes = uNLuzes > 0;
#else
    bool luzes = false;
#endif
    if (uTemMapa == 0 && !luzes) {
        corSaida = uModo == 0 ? vec4(1.0) : vec4(0.0);
        return;
    }
    bool ceu = uTemMapa != 0;
    float corpo = uTemCorpos == 1 ? floor(texelFetch(uCorpos, t, 0).r * 65535.0 + 0.5) : 0.0;
    bool veiculo = corpo > 32767.5;
    float corpoId = veiculo ? corpo - 32768.0 : corpo;
    int classe = 3;
    float ext;
    float escuro;
    if (corpo > 0.5) {
        classe = veiculo ? 2 : 1;
        float pisoCorpo = floor(p.z + 0.02);
        int bitsCorpo = mascaraEm(vec3(p.xy, pisoCorpo));
        ext = float(bitsCorpo & 1);
#ifdef SMB_DEPURACAO
        if (uModo == 4) {
            corSaida = vec4(1.0, 0.3, 0.0, 0.45);
            return;
        }
#endif
#ifdef SMB_DENTRO
        if (ext < 0.5) {
            int passos = dentroEm(vec3(p.xy, pisoCorpo)) & 15;
            if (ceu && passos > 0 && uDentro.w > 0.001 && uReceber != 0) {
                float c = compararDentro(p, viesDentro(p.z, uVies.x + uRecuo), 2.5, corpoId);
                if (sairDentro(p, c, passos, uDentro.y, classe, luzes)) {
                    return;
                }
                discard;
            }
        }
#endif
        if (uModo == 0 && ext < 0.5 && !luzes) {
            discard;
        }
        escuro = 0.0;
        if (uReceber != 0 && ceu) {
            float projetada = 1.0 - comparar(p, uVies.x + uRecuo, 2.5, corpoId, true, vec2(0.0));
            if (veiculo && projetada < 0.999) {
                vec3 normal = normalEm(t, p, prof, 2);
                vec3 luz = normalize(vec3(-uSombraC, ANDAR));
                float faceNaSombra = smoothstep(0.025, 0.23, -dot(normal, luz));
                projetada = max(projetada, faceNaSombra);
            }
            escuro = uForcaEmPe * projetada;
        }
    } else if (chao) {
        classe = 0;
        int bitsChao = mascaraEm(vec3(p.xy, nivel));
        ext = float(bitsChao & 1);
        if ((bitsChao & 64) != 0) {
            gTopo = nivel + 0.98;
        }
#ifdef SMB_DEPURACAO
        if (uModo == 4) {
#ifdef SMB_DENTRO
            corSaida = ext > 0.5 ? vec4(0.1, 1.0, 0.1, 0.4) : (dentroEm(vec3(p.xy, nivel)) & 15) != 0 ? vec4(1.0, 0.8, 0.1, 0.45) : vec4(0.0, 0.0, 0.0, 0.5);
#else
            corSaida = ext > 0.5 ? vec4(0.1, 1.0, 0.1, 0.4) : vec4(0.0, 0.0, 0.0, 0.5);
#endif
            return;
        }
#endif
#ifdef SMB_DENTRO
        if (ext < 0.5) {
            int passos = dentroEm(vec3(p.xy, nivel)) & 15;
            if (ceu && passos > 0 && uDentro.w > 0.001) {
                vec3 qc = vec3(p.xy, nivel + 0.004);
                if ((bitsChao & 4) != 0) {
                    qc.x = max(qc.x, floor(p.x) + 0.06);
                }
                if ((bitsChao & 2) != 0) {
                    qc.y = max(qc.y, floor(p.y) + 0.08);
                }
                float c = compararDentro(qc, uVies.x, 1.0, (bitsChao & 8) != 0 ? 65535.0 : 0.0);
                if (sairDentro(p, c, passos, uDentro.x, classe, luzes)) {
                    return;
                }
                discard;
            }
        }
#endif
        if (uModo == 0 && ext < 0.5 && !luzes) {
            discard;
        }
        vec3 qChao = vec3(p.xy, nivel + 0.004);
        float proprioChao = (bitsChao & 8) != 0 ? 65535.0 : 0.0;
        if ((bitsChao & 56) == 56) {
            vec2 f = fract(p.xy);
            qChao.xy = f.y > f.x ? vec2(p.x, floor(p.y) + 1.02) : vec2(floor(p.x) + 1.02, p.y);
            proprioChao = idQuadrado(p);
        }
        escuro = !ceu ? 0.0 : uForca * (1.0 - comparar(qChao, uVies.x, 1.0, proprioChao, true, vec2(0.0)));
    } else {
        float piso = floor(p.z + 0.02);
        int bits = mascaraEm(vec3(p.xy, piso));
        ext = float(bits & 1);
        if ((bits & 64) != 0) {
            gTopo = piso + 0.98;
        }
        float altura = p.z - piso;
        float dW = abs(fract(p.x) - 0.045);
        float dN = abs(fract(p.y) - 0.06);
        bool naW = (bits & 4) != 0 && dW < 0.03;
        bool naN = (bits & 2) != 0 && dN < 0.03;
        bool parede = naW || naN;
        bool rasteiro = uRasteiro.w > 0.5 && !parede && (bits & 8) == 0 && altura < uRasteiro.z
            && (mascaraEm(vec3(p.xy - 0.02, piso)) & 8) == 0;
#ifdef SMB_DEPURACAO
        if (uModo == 4) {
            corSaida = uReceber == 0 || ext < 0.5 ? vec4(0.0, 0.0, 0.0, 0.5) : parede ? vec4(1.0, 0.1, 1.0, 0.4) : rasteiro ? vec4(0.1, 0.9, 1.0, 0.4) : vec4(1.0, 1.0, 0.1, 0.4);
            return;
        }
#endif
#ifdef SMB_DENTRO
        if (ext < 0.5) {
            int passos = dentroEm(vec3(p.xy, piso)) & 15;
            if (ceu && passos > 0 && uDentro.w > 0.001 && uReceber == 1) {
                float c;
                float forcaDentro;
                if (parede) {
                    bool usaW = naW && (!naN || dW < dN);
                    bool costas = usaW ? uSombra.x >= 0.0 : uSombra.y >= 0.0;
                    c = costas || paredePropria(p) ? 0.0 : compararDentro(p, viesDentro(p.z, uVies.x + uRecuo), 2.5, idQuadrado(p));
                    forcaDentro = uDentro.y;
                } else if (rasteiro) {
                    c = compararDentro(vec3(p.xy, piso + 0.004), uVies.x, 1.0, 0.0);
                    forcaDentro = uDentro.x;
                } else {
                    c = paredePropria(p) ? 0.0 : compararDentro(p, viesDentro(p.z, uVies.x + uRecuo), 2.5, idQuadrado(p));
                    forcaDentro = mix(uDentro.x, uDentro.y, smoothstep(uRasteiro.x, uRasteiro.y, altura));
                }
                if (sairDentro(p, c, passos, forcaDentro, classe, luzes)) {
                    return;
                }
                discard;
            }
        }
#endif
        if (uModo == 0 && (ext < 0.5 || uReceber == 0) && !luzes) {
            discard;
        }
        if (!ceu) {
            escuro = 0.0;
        } else if (uReceber == 0) {
            ext = 0.0;
            escuro = 0.0;
        } else if (uReceber == 1) {
            float forcaAltura = mix(uForca, uForcaEmPe, smoothstep(uRasteiro.x, uRasteiro.y, altura));
            if (parede) {
                bool usaW = naW && (!naN || dW < dN);
                float incidencia = smoothstep(0.0, max(uIncidencia, 0.001), (usaW ? -uSombraC.x : -uSombraC.y) / max(length(uSombraC), 0.0001));
                escuro = incidencia <= 0.0 ? 0.0 : incidencia * uForcaEmPe * (1.0 - comparar(paredePlano(p, usaW), uVies.x + uRecuo, 2.5, uParedePlano > 0.5 ? 0.0 : idQuadrado(p), true, paredeGrad(usaW)));
            } else if (rasteiro) {
                escuro = forcaAltura * (1.0 - comparar(vec3(p.xy, piso + 0.004), uVies.x, 1.0, 0.0, false, vec2(0.0)));
            } else {
                escuro = forcaAltura * (1.0 - comparar(p, uVies.x + uRecuo, 2.5, idQuadrado(p), true, vec2(0.0)));
            }
#ifdef SMB_DEPURACAO
        } else {
            vec3 n = normalEm(t, p, prof, 2);
            vec3 nLonge = normalEm(t, p, prof, 5);
            bool plano = dot(n, nLonge) > 0.985;
            if (plano && abs(n.z) < 0.25 && max(abs(n.x), abs(n.y)) > 0.93) {
                vec3 nTipo = abs(n.x) > abs(n.y) ? vec3(sign(n.x), 0.0, 0.0) : vec3(0.0, sign(n.y), 0.0);
                escuro = uForcaEmPe * (1.0 - comparar(p + vec3(nTipo.xy * 0.035, 0.0), uVies.x, 1.0, 0.0, true, vec2(0.0)));
            } else {
                escuro = uForcaEmPe * (1.0 - comparar(p, uVies.y, 1.0, 0.0, true, vec2(0.0)));
            }
#endif
        }
    }
#ifdef SMB_DEPURACAO
    if (uModo == 3) {
        corSaida = vec4(vec3(1.0 - escuro), 1.0);
        return;
    }
#endif
#ifdef SMB_CAMINHO
    if (uModo == 6) {
        const vec3 PALETA[8] = vec3[](vec3(0.5), vec3(0.0, 0.9, 0.9), vec3(0.0, 0.85, 0.0), vec3(0.0), vec3(0.0, 0.3, 1.0), vec3(1.0, 0.0, 0.0),
            vec3(1.0, 1.0, 0.0), vec3(0.6, 0.0, 0.8));
        corSaida = vec4(PALETA[ext < 0.5 ? 7 : gCaminho], 1.0);
        return;
    }
#endif
#ifdef SMB_LUZES
    if (luzes) {
        vec4 f = fatorLuzes(p, classe, escuro * ext);
        if (uModo == 5) {
            if (f.a <= 0.0) {
                discard;
            }
            corSaida = f;
            return;
        }
        if (uModo == 0 && f.r > 0.999 && f.g > 0.999 && f.b > 0.999) {
            discard;
        }
        corSaida = vec4(f.rgb, ALFA_FORA);
        return;
    }
#endif
    if (uModo == 0 && escuro * ext <= 0.0) {
        discard;
    }
    vec3 fator = vec3(1.0) - (escuro * ext) * mix(vec3(1.0, 0.93, 0.80), vec3(1.0), uFrio);
    corSaida = vec4(fator, ALFA_FORA);
}
