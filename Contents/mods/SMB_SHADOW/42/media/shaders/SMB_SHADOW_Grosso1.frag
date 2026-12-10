#version 330
#extension GL_ARB_texture_gather : require

uniform sampler2D uMapaBruto;
uniform sampler2D uVeuMapa;
uniform vec2 uTamMapa;

out vec4 corSaida;

void main()
{
    vec2 base = floor(gl_FragCoord.xy) * 8.0;
    float menor = 1.0;
    float maior = 0.0;
    float veu = 0.0;
    for (int j = 0; j < 4; j++) {
        for (int i = 0; i < 4; i++) {
            vec2 uv = (base + vec2(float(i) * 2.0 + 1.0, float(j) * 2.0 + 1.0)) / uTamMapa;
            vec4 d = textureGather(uMapaBruto, uv);
            vec4 v = textureGather(uVeuMapa, uv);
            menor = min(menor, min(min(d.x, d.y), min(d.z, d.w)));
            maior = max(maior, max(max(d.x, d.y), max(d.z, d.w)));
            veu = max(veu, max(max(v.x, v.y), max(v.z, v.w)));
        }
    }
    corSaida = vec4(menor, maior, veu, 1.0);
}
