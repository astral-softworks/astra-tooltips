#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

void main() {
    float dist = length(texCoord0);
    if (dist > 1.0) {
        discard;
    }
    vec2 size = vec2(textureSize(Sampler0, 0));
    float rim = smoothstep(0.75, 1.0, dist);
    float radius = 1.0 / max(fwidth(dist), 0.0001);
    vec2 bend = vec2(texCoord0.x, -texCoord0.y) * rim * rim * radius * 0.08 / size;
    vec3 color = texture(Sampler0, gl_FragCoord.xy / size - bend).rgb;
    if (dist > vertexColor.r) {
        color = 1.0 - color;
    } else {
        float gray = dot(color, vec3(0.299, 0.587, 0.114));
        color = vec3(pow(gray, 0.85));
    }
    color = mix(color, vec3(1.0), smoothstep(0.92, 1.0, dist) * 0.7);
    fragColor = vec4(color, 1.0);
}
