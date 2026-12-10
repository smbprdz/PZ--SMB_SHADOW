#version 330

layout (location = 0) in vec3 aPos;
layout (location = 1) in vec2 aCel;
layout (location = 2) in vec4 aRet;
layout (location = 3) in vec4 aUV;
layout (location = 4) in float aId;

uniform vec2 uDeslocLote;
uniform vec2 uSombra;
uniform vec4 uMapaGeo;
uniform vec2 uMapaZ;
uniform int uModoLuz;
uniform mat4 uMatLuz;

out vec2 vCel;
flat out vec4 vRet;
flat out vec4 vUV;
flat out float vId;

const float ANDAR = 2.44949;

void main()
{
    vec3 p = vec3(aPos.xy + uDeslocLote, aPos.z);
    if (uModoLuz == 1) {
        gl_Position = uMatLuz * vec4(p.xy, p.z * ANDAR, 1.0);
        vCel = aCel;
        vRet = aRet;
        vUV = aUV;
        vId = aId;
        return;
    }
    float u = (p.x - p.y) + p.z * (uSombra.x - uSombra.y);
    float v = (p.x + p.y) + p.z * (uSombra.x + uSombra.y);
    float cx = (u - uMapaGeo.x) * uMapaGeo.z * 2.0 - 1.0;
    float cy = (v - uMapaGeo.y) * uMapaGeo.w * 2.0 - 1.0;
    float cz = (uMapaZ.x - p.z) * uMapaZ.y * 2.0 - 1.0;
    gl_Position = vec4(cx, cy, cz, 1.0);
    vCel = aCel;
    vRet = aRet;
    vUV = aUV;
    vId = aId;
}
