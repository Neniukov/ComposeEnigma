#version 300 es
layout(location = 0) in vec3 aPoint;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;
layout(location = 3) in float aSurface;

uniform mat4 uModel;
uniform mat4 uViewProjection;
uniform mat4 uSunProjection;

out vec3 vWorld;
out vec3 vLocal;
out vec3 vNormal;
out vec3 vColor;
out vec4 vSun;
flat out int vSurface;

void main() {
    vec4 world = uModel * vec4(aPoint, 1.0);
    vWorld = world.xyz;
    vLocal = aPoint;
    vNormal = mat3(uModel) * aNormal;
    vColor = aColor;
    vSurface = int(aSurface);
    vSun = uSunProjection * world;
    gl_Position = uViewProjection * world;
}
