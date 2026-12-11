#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

uniform float Trip;
uniform float TripTime;
void main() {
    vec4 color = texture(Sampler0, clamp(texCoord0 + Trip*vec2(sin(TripTime*0.4),cos(TripTime*0.3))*0.25, 0.0, 1.0));
    color *= vertexColor * ColorModulator;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
