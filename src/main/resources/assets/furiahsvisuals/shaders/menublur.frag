#version 120

// One-direction gaussian for the menu background blur.
//
// Nine taps with weights derived from a real sigma, sampled with LINEAR
// filtering: the previous version used a fixed five-tap kernel and NEAREST
// sampling, which made the result look like flat blocks instead of a smooth
// gradient. Two horizontal+vertical passes at half resolution add up to the
// requested radius.
uniform sampler2D DiffuseSampler;
uniform vec2 TexelSize;
uniform vec2 Direction;
uniform float Sigma;

varying vec4 texcoord;

void main() {
    vec2 step = TexelSize * Direction;
    float sigma = max(Sigma, 0.35);
    float twoSigma2 = 2.0 * sigma * sigma;

    vec4 sum = texture2D(DiffuseSampler, texcoord.st);
    float wsum = 1.0;
    for (int i = 1; i <= 4; i++) {
        float fi = float(i);
        float w = exp(-(fi * fi) / twoSigma2);
        sum += texture2D(DiffuseSampler, texcoord.st + step * fi) * w;
        sum += texture2D(DiffuseSampler, texcoord.st - step * fi) * w;
        wsum += 2.0 * w;
    }
    gl_FragColor = vec4(sum.rgb / wsum, 1.0);
}
