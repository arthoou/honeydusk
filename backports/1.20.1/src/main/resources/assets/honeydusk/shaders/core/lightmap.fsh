#version 330

// The lightmap as Minecraft works it out from 26.1 on, which is what Honeydusk lays its atmosphere over: an ambient colour,
// the sky light in its own colour, the block light in a warm tint that whitens at its brightest, and the effects after.
layout(std140) uniform LightmapInfo {
    float SkyFactor;
    float BlockFactor;
    float NightVisionFactor;
    float DarknessScale;
    float BossOverlayWorldDarkeningFactor;
    float BrightnessFactor;
    vec3 BlockLightTint;
    vec3 SkyLightColor;
    vec3 AmbientColor;
    vec3 NightVisionColor;
} lightmapInfo;

in vec2 texCoord;

out vec4 fragColor;

float curve(float level) {
    return level / (4.0 - 3.0 * level);
}

// lifts a colour towards full brightness, keeping its hue
vec3 lifted(vec3 color) {
    float most = max(max(color.r, color.g), color.b);
    if (most <= 0.0) return color;
    float left = 1.0 - most;
    return color * ((1.0 - left * left * left * left) / most);
}

void main() {
    float blockLevel = floor(texCoord.x * 16.0) / 15.0;
    float skyLevel = floor(texCoord.y * 16.0) / 15.0;

    vec3 color = max(lightmapInfo.AmbientColor, lightmapInfo.NightVisionColor * lightmapInfo.NightVisionFactor);
    color += lightmapInfo.SkyLightColor * (curve(skyLevel) * lightmapInfo.SkyFactor);

    float middle = 2.0 * blockLevel - 1.0;
    vec3 blockColor = mix(lightmapInfo.BlockLightTint, vec3(1.0), 0.9 * middle * middle);
    color += blockColor * (curve(blockLevel) * lightmapInfo.BlockFactor);

    color = mix(color, color * vec3(0.7, 0.6, 0.6), lightmapInfo.BossOverlayWorldDarkeningFactor);
    color -= vec3(lightmapInfo.DarknessScale);
    color = clamp(color, 0.0, 1.0);
    color = mix(color, lifted(color), lightmapInfo.BrightnessFactor);

    fragColor = vec4(color, 1.0);
}
