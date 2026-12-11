#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Strength;
uniform float Vintage;
uniform float Dream;
uniform float Opium;
uniform float CuredStrength;
uniform float Withdrawal;
uniform float EffectTime;
in vec2 texCoord;
out vec4 fragColor;

// Adapted from Psychedelicraft shaderUtils.frag (Lukas Tenbrink, 2014).
// See META-INF/licenses/psychedelicraft.txt.
vec3 getIntensifiedColor(vec3 color) {
    float gray = dot(color, vec3(0.3086, 0.6084, 0.0820));
    vec3 saturated = color * 2.0 - vec3(gray);
    return clamp(saturated * saturated * 10.0, 0.0, 1.0);
}

mat2 rotation(float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return mat2(c, s, -s, c);
}

vec2 distortedUv(vec2 uv, float strength) {
    if (strength <= 0.0) return uv;
    float aspect = InSize.x / max(InSize.y, 1.0);
    vec2 p = (uv - 0.5) * vec2(aspect, 1.0);
    float ticks = EffectTime * 20.0;
    // Slow, overlapping waves reverse direction continuously, without a fast spinning stretch.
    float wobble = strength * 0.12;
    float base = 5.0 / (wobble * wobble + 5.0) - wobble * 0.04;
    base *= base;
    vec2 wave = sin(vec2(ticks / 150.0, ticks / 170.0) * 3.14159265);
    float swayAngle = 0.35 * sin(EffectTime * 0.27) + 0.18 * sin(EffectTime * 0.41);
    mat2 turn = rotation(swayAngle);
    vec2 warped = turn * ((rotation(-swayAngle) * p) * (base + wobble * wave * 0.5));

    // Gentle central twist that slowly reverses direction.
    float radius = length(p);
    float twist = strength * (0.16 * sin(EffectTime * 0.19) + 0.04 * sin(EffectTime * 0.11))
            * (1.0 - smoothstep(0.0, 0.45, radius));
    warped = rotation(twist) * warped;
    warped += vec2(sin(p.y * 12.0 + ticks * 3.14159265 / 190.0),
                   sin(p.x * 10.5 - ticks * 3.14159265 / 170.0))
            * (0.012 * strength * smoothstep(0.0, 0.15, radius));

    // Cured-only breathing: a slow, small expansion/contraction around the fixed crosshair.
    warped *= 1.0 + 0.04 * strength * sin(EffectTime * 1.8);

    // Anchor the border so twisting never exposes black corners or mirrored terrain.
    vec2 edge = min(uv, 1.0 - uv);
    float edgeFade = smoothstep(0.0, 0.08, min(edge.x, edge.y));
    vec2 result = uv + (warped - p) / vec2(aspect, 1.0) * edgeFade;
    vec2 halfPixel = 0.5 / InSize;
    return clamp(result, halfPixel, 1.0 - halfPixel);
}

void main() {
    float strength = clamp(Strength, 0.0, 1.0);
    float cured = clamp(CuredStrength, 0.0, 1.0);
    vec2 uv = distortedUv(texCoord, cured);
    // Withdrawal tremor stays in the world pass so the HUD remains readable.
    float tremor = clamp(Withdrawal, 0.0, 1.0);
    vec2 edge = min(texCoord, 1.0 - texCoord);
    float edgeFade = smoothstep(0.0, 0.08, min(edge.x, edge.y));
    vec2 jitter = vec2(sin(EffectTime * 76.0) + 0.45 * sin(EffectTime * 119.0),
                       cos(EffectTime * 68.0) + 0.40 * cos(EffectTime * 107.0));
    uv = clamp(uv + jitter * (1.5 * tremor / InSize) * edgeFade,
               0.5 / InSize, 1.0 - 0.5 / InSize);
    vec3 color = texture(DiffuseSampler, clamp(uv, 0.5/InSize, 1.0-0.5/InSize)).rgb;
    // DrugCannabis.superSaturationHallucinationStrength: clamp(value / 0.5) * 0.3.
    float intensification = clamp(strength / 0.5, 0.0, 1.0) * 0.3;
    color = mix(color, getIntensifiedColor(color), intensification);
    color *= 1.0 + 0.12 * strength;
    float breath = 0.5 + 0.5 * sin(EffectTime * 0.72);
    // Gentle amber light breathing, strongest in the periphery, exclusive to cured buds.
    float peripheral = smoothstep(0.10, 0.65, length(texCoord - 0.5));
    color += vec3(0.040, 0.023, 0.006) * cured * breath * peripheral;
    if (Dream > 0.001) {
        float breathPhase = sin(EffectTime * 0.65);
        vec2 echoUv = (uv - 0.5) * (0.965 + 0.012 * breathPhase) + 0.5;
        vec3 echo = texture(DiffuseSampler, echoUv).rgb;
        vec3 soft = mix(color, echo, 0.32);
        float light = dot(soft, vec3(0.299, 0.587, 0.114));
        vec3 palette = mix(vec3(0.38, 0.19, 0.57), vec3(1.0, 0.78, 0.40), smoothstep(0.1, 0.8, light));
        color = mix(color, soft * 0.56 + palette * (0.13 + light * 0.62), Dream);
    }
    if (Vintage > 0.001) {
        float luma = dot(color, vec3(0.299, 0.587, 0.114));
        vec3 printColor = mix(vec3(luma), color, 0.72);
        printColor = printColor * vec3(0.96, 0.87, 0.72) + vec3(0.065, 0.045, 0.037);
        printColor += vec3(0.065, 0.034, 0.0) * smoothstep(0.18, 0.85, luma);
        printColor *= 1.0 - 0.14 * peripheral;
        vec2 grainCell = floor(gl_FragCoord.xy) + mod(floor(EffectTime * 12.0), 64.0);
        float grain = fract(52.9829189 * fract(dot(grainCell, vec2(0.06711056, 0.00583715))));
        color = mix(color, printColor + (grain - 0.5) * 0.024, Vintage);
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
