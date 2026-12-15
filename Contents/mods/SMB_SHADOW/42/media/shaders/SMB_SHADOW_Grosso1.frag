#version 330
#extension GL_ARB_texture_gather : enable

uniform sampler2D uMapaBruto;
uniform sampler2D uVeuMapa;
uniform vec2 uTamMapa;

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

void main()
{
    vec2 base = floor(gl_FragCoord.xy) * 8.0;
    float menor = 1.0;
    float maior = 0.0;
    float veu = 0.0;
    for (int j = 0; j < 4; j++) {
        for (int i = 0; i < 4; i++) {
            vec2 uv = (base + vec2(float(i) * 2.0 + 1.0, float(j) * 2.0 + 1.0)) / uTamMapa;
            vec4 d = SMB_JUNTAR(uMapaBruto, uv);
            vec4 v = SMB_JUNTAR(uVeuMapa, uv);
            menor = min(menor, min(min(d.x, d.y), min(d.z, d.w)));
            maior = max(maior, max(max(d.x, d.y), max(d.z, d.w)));
            veu = max(veu, max(max(v.x, v.y), max(v.z, v.w)));
        }
    }
    corSaida = vec4(menor, maior, veu, 1.0);
}
