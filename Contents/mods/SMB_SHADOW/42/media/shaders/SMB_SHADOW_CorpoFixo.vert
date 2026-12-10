#version 330

layout (location = 0) in vec3 aPos;
layout (location = 2) in vec2 aUV;

uniform mat4 uMVP;
uniform vec4 uDados;

out vec2 vUV;

void main()
{
    gl_Position = uMVP * vec4(aPos, 1.0);
    vUV = aUV * uDados.zw;
}
