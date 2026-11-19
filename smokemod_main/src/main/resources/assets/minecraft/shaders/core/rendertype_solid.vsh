#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform int FogShape;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out vec4 normal;

uniform float Opium;
uniform float TripTime;
uniform vec3 CameraPosition;
out vec3 tripPosition;
void main() {
    vec3 pos = Position + ChunkOffset;
    tripPosition = pos + CameraPosition;
    pos += Opium * vec3(0.08*sin(tripPosition.z*0.8+TripTime), 0.13*sin(tripPosition.x*0.7+TripTime)*cos(tripPosition.z*0.6-TripTime*0.7), 0.08*cos(tripPosition.x*0.8-TripTime));
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_distance(ModelViewMat, pos, FogShape);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, UV2);
    texCoord0 = UV0;
    normal = ProjMat * ModelViewMat * vec4(Normal, 0.0);
}
