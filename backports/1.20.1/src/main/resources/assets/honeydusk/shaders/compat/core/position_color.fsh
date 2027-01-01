#version 330
#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vertexColor;
out vec4 fragColor;

void main() {
    fragColor = ColorModulator * vertexColor;
    if (fragColor.a == 0.0) discard;
}
