#version 330

uniform sampler2D uNivel1;
uniform int uPassos;

out vec4 corSaida;

void main()
{
    ivec2 base = ivec2(floor(gl_FragCoord.xy)) * uPassos;
    ivec2 limite = textureSize(uNivel1, 0) - 1;
    float menor = 1.0;
    float maior = 0.0;
    float veu = 0.0;
    for (int j = 0; j < uPassos; j++) {
        for (int i = 0; i < uPassos; i++) {
            vec4 g = texelFetch(uNivel1, min(base + ivec2(i, j), limite), 0);
            menor = min(menor, g.r);
            maior = max(maior, g.g);
            veu = max(veu, g.b);
        }
    }
    corSaida = vec4(menor, maior, veu, 1.0);
}
