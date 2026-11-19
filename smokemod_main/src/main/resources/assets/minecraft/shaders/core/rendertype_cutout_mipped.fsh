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
in vec4 normal;

out vec4 fragColor;

uniform float Opium;
uniform float TripTime;
in vec3 tripPosition;
void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.5) {
        discard;
    }
    float pulse = sin(dot(tripPosition, vec3(0.8,0.5,0.65)) - TripTime*1.4);
    vec3 tint = 0.7 + 0.3*cos(vec3(0.0,2.1,4.2) + tripPosition.y*0.4 + TripTime*0.6 + pulse);
    float gray = dot(color.rgb, vec3(0.299,0.587,0.114));
    vec3 vivid = mix(vec3(gray),color.rgb,1.7)*(1.25+0.15*pulse)*tint;
    color.rgb = mix(color.rgb,clamp(vivid,0.0,1.0),Opium);
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
