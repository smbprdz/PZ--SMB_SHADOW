#version 330

uniform sampler2D uTextura;
uniform vec4 uDados;

in vec2 vUV;

layout (location = 0) out vec4 corSaida;
layout (location = 1) out vec4 idSaida;

void main()
{
    if (uDados.z > 0.0 && texture(uTextura, vUV).a < 0.5) {
        discard;
    }
    if (uDados.x < 0.999) {
        vec2 c = floor(gl_FragCoord.xy);
        if (fract(52.9829189 * fract(dot(c, vec2(0.06711056, 0.00583715)))) >= uDados.x) {
            discard;
        }
    }
    corSaida = vec4(0.0);
    idSaida = vec4(uDados.y, 0.0, 0.0, 1.0);
}
