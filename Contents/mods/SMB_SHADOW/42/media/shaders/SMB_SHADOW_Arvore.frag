#version 330

uniform sampler2D uCor;
uniform float uLimiar;
uniform int uModoVeu;
uniform float uDensidadeCapim;
uniform float uCorteTronco;

in vec2 vUV;
flat in float vId;
in float vAlong;
in float vLinha;

layout (location = 0) out vec4 corSaida;
layout (location = 1) out vec4 idSaida;

void main()
{
    if (texture(uCor, vUV).a < uLimiar || (vAlong < 0.0 && vLinha > uCorteTronco)) {
        discard;
    }
    if (uModoVeu == 1) {
        corSaida = vec4(0.0, 0.0, uDensidadeCapim, 1.0 - gl_FragCoord.z);
        idSaida = vec4(0.0);
        return;
    }
    corSaida = vec4(0.0);
    idSaida = vec4(vId, 0.0, 0.0, 1.0);
}
