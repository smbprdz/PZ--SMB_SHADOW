#version 330

layout (location = 0) in vec3 aPos;
layout (location = 2) in vec4 aPesos;
layout (location = 3) in vec4 aOssos;
layout (location = 4) in vec2 aUV;

uniform mat4 uMVP;
layout (std140) uniform SMBShadowPaleta
{
    mat4 uPaleta[60];
};
uniform vec4 uDados;

out vec2 vUV;

void main()
{
    mat4 m = mat4(0.0);
    if (aPesos.x > 0.0) {
        m += uPaleta[int(aOssos.x)] * aPesos.x;
    }
    if (aPesos.y > 0.0) {
        m += uPaleta[int(aOssos.y)] * aPesos.y;
    }
    if (aPesos.z > 0.0) {
        m += uPaleta[int(aOssos.z)] * aPesos.z;
    }
    if (aPesos.w > 0.0) {
        m += uPaleta[int(aOssos.w)] * aPesos.w;
    }
    vec4 q = vec4(aPos, 1.0) * m;
    gl_Position = uMVP * q;
    vUV = aUV * uDados.zw;
}
