#version 150

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;

in vec2 texCoord0;

out vec4 fragColor;

uniform float Trip;
uniform float TripTime;
void main() {
    vec4 color = texture(Sampler0, texCoord0);
    vec4 echo = texture(Sampler0, clamp(texCoord0 + vec2(0.035*sin(TripTime*0.4),0.025),0.0,1.0));
    color = mix(color, max(color,echo*vec4(0.7,0.2,0.9,0.45)), Trip*0.7);
    color.rgb *= 1.0 + Trip*0.15*sin(TripTime);
    if (color.a == 0.0) {
        discard;
    }
    fragColor = color * ColorModulator;
}
