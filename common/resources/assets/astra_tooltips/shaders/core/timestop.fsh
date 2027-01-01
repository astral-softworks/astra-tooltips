#version 330

// The stopped-time bubble: a copy of the screen, drawn again inside a circle.
uniform sampler2D Sampler0;

// Distance from the middle of the bubble, 1 at its edge.
in vec2 texCoord0;
// Red says how far out the black and white has got.
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float dist = length(texCoord0);
    if (dist > 1.0) {
        discard;
    }
    vec2 size = vec2(textureSize(Sampler0, 0));
    // The skin of the bubble bends what is behind it a little.
    float rim = smoothstep(0.75, 1.0, dist);
    // The radius in screen pixels, so that a small bubble bends as little as it should.
    float radius = 1.0 / max(fwidth(dist), 0.0001);
    vec2 bend = vec2(texCoord0.x, -texCoord0.y) * rim * rim * radius * 0.08 / size;
    vec3 color = texture(Sampler0, gl_FragCoord.xy / size - bend).rgb;
    if (dist > vertexColor.r) {
        // The shock that runs ahead turns every color inside out.
        color = 1.0 - color;
    } else {
        float gray = dot(color, vec3(0.299, 0.587, 0.114));
        // Lifted a little, so that night does not go solid black.
        color = vec3(pow(gray, 0.85));
    }
    color = mix(color, vec3(1.0), smoothstep(0.92, 1.0, dist) * 0.7);
    fragColor = vec4(color, 1.0);
}
