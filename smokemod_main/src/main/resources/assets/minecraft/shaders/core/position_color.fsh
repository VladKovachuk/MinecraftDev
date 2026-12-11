#version 150

in vec4 vertexColor;

uniform vec4 ColorModulator;

out vec4 fragColor;

uniform float Trip;
uniform float TripTime;
void main() {
    vec4 color = vertexColor;
    color.rgb *= 1.0 + Trip * 0.18 * sin(TripTime * 1.5);
    if (color.a == 0.0) {
        discard;
    }
    color.rgb = mix(color.rgb, color.rgb*(0.8+0.5*cos(vec3(0,2,4)+TripTime*0.2)) + vec3(0.06,0.01,0.09)*color.a, Trip);
    fragColor = color * ColorModulator;
}
