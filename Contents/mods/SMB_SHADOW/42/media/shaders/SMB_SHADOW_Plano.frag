#version 330

uniform sampler2D uCor;
uniform int uVeu;
uniform float uDensidadeVeu;
uniform int uModoLuz;
uniform float uLimiar;

in vec2 vCel;
flat in vec4 vRet;
flat in vec4 vUV;
flat in float vId;

layout (location = 0) out vec4 corSaida;
layout (location = 1) out vec4 idSaida;

float alfaEm(vec2 cel)
{
    vec2 local = cel - vRet.xy;
    if (local.x < 0.0 || local.y < 0.0 || local.x >= vRet.z || local.y >= vRet.w) {
        return 0.0;
    }
    return textureLod(uCor, vUV.xy + local * vUV.zw, 0.0).a;
}

void main()
{
    if (uModoLuz == 1) {
        if (uVeu == 1) {
            float soma = 0.0;
            for (int j = 0; j < 6; j++) {
                for (int i = 0; i < 6; i++) {
                    soma += alfaEm(vCel + vec2(float(i), float(j)) - 2.5) > 0.5 ? 1.0 : 0.0;
                }
            }
            vec2 bloco = floor(vCel / 6.0);
            float sorteio = fract(52.9829189 * fract(dot(bloco, vec2(0.06711056, 0.00583715))));
            if (soma / 36.0 <= sorteio) {
                discard;
            }
        } else if (alfaEm(vCel) < uLimiar) {
            discard;
        }
        corSaida = vec4(0.0);
        idSaida = vec4(0.0);
        return;
    }
    if (uVeu == 1) {
        float soma = 0.0;
        for (int j = 0; j < 6; j++) {
            for (int i = 0; i < 6; i++) {
                vec2 o = (vec2(float(i), float(j)) - 2.5) * 3.0;
                soma += alfaEm(vCel + o) > 0.5 ? 1.0 : 0.0;
            }
        }
        if (soma < 0.5) {
            discard;
        }
        corSaida = vec4(soma / 36.0 * uDensidadeVeu, 1.0 - gl_FragCoord.z, 0.0, 1.0);
        idSaida = vec4(0.0);
        return;
    }
    if (uVeu >= 2) {
        vec2 dx = dFdx(vCel) / 3.0;
        vec2 dy = dFdy(vCel) / 3.0;
        float cobertura = 0.0;
        float pico = 0.0;
        for (int j = -1; j <= 1; j++) {
            for (int i = -1; i <= 1; i++) {
                float alfa = alfaEm(vCel + float(i) * dx + float(j) * dy);
                cobertura += alfa;
                pico = max(pico, alfa);
            }
        }
        if (pico < 0.35) {
            discard;
        }
        if (uVeu == 3) {
            corSaida = vec4(cobertura / 9.0 * uDensidadeVeu, 1.0 - gl_FragCoord.z, 0.0, 1.0);
            idSaida = vec4(0.0);
        } else {
            corSaida = vec4(0.0);
            idSaida = vec4(vId, 0.0, 0.0, 1.0);
        }
        return;
    }
    vec2 dx = dFdx(vCel) * 0.25;
    vec2 dy = dFdy(vCel) * 0.25;
    float cobertura = 0.0;
    cobertura += alfaEm(vCel - dx - dy) > 0.8 ? 1.0 : 0.0;
    cobertura += alfaEm(vCel + dx - dy) > 0.8 ? 1.0 : 0.0;
    cobertura += alfaEm(vCel - dx + dy) > 0.8 ? 1.0 : 0.0;
    cobertura += alfaEm(vCel + dx + dy) > 0.8 ? 1.0 : 0.0;
    if (cobertura < 2.0) {
        discard;
    }
    corSaida = vec4(0.0);
    idSaida = vec4(vId, 0.0, 0.0, 1.0);
}
