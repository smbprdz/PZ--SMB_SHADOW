#version 330

flat in float vId;

layout (location = 0) out vec4 corSaida;
layout (location = 1) out vec4 idSaida;

void main()
{
    corSaida = vec4(0.0);
    idSaida = vec4(vId, 0.0, 0.0, 1.0);
}
