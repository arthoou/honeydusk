#version 330

// honeydusk.gpu: the values shared by every draw (written by honeydusk.gpu.Gpu.bindDefaultUniforms)
layout(std140) uniform Globals {
    ivec3 CameraBlockPos;
    vec3 CameraOffset;
    vec2 ScreenSize;
    float GlintAlpha;
    float GameTime;
    int MenuBlurRadius;
    int UseRgss;
};
