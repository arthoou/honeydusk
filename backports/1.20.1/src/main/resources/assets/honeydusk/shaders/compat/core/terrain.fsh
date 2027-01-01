#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

// 1.21.1 reads the atlas straight, with its mipmaps
vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixel) {
    return texture(source, uv);
}

// four reads on a turned grid, for smoothing within a pixel (UseRgss stays 0 in honeydusk.gpu)
vec4 sampleRGSS(sampler2D source, vec2 uv, vec2 pixel) {
    vec2 a = vec2(0.125, 0.375) * pixel, b = vec2(0.375, -0.125) * pixel;
    return (texture(source, uv + a) + texture(source, uv - a) + texture(source, uv + b) + texture(source, uv - b)) * 0.25;
}

void main() {
    vec4 color = (UseRgss == 1 ? sampleRGSS(Sampler0, texCoord0, 1.0f / TextureSize) : sampleNearest(Sampler0, texCoord0, 1.0f / TextureSize)) * vertexColor;
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    color = mix(FogColor * vec4(1, 1, 1, color.a), color, ChunkVisibility);
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
