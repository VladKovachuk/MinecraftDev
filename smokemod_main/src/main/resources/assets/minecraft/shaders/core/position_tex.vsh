#version 150

in vec3 Position;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 texCoord0;

uniform float Trip;
uniform float TripTime;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position + Trip*vec3(sin(Position.y*0.1+TripTime*0.3),cos(Position.x*0.1+TripTime*0.2),0.0)*0.2, 1.0);

    texCoord0 = UV0;
}
