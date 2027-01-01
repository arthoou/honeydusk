#version 330

layout(std140) uniform Projection {
    mat4 ProjMat;
};

// from clip space to the 0..1 square of a texture read at the same place, w kept
vec4 projection_from_position(vec4 position) {
    vec4 projected = position * 0.5;
    projected.xy += projected.w;
    projected.zw = position.zw;
    return projected;
}
