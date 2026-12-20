#version 450
#include <lumenrtx:motion_model.glsl>

layout(location=0) in vec2 texCoord;
layout(location=0) out vec4 motionOut;
uniform sampler2D Flow;
uniform sampler2D Current;
uniform sampler2D History;
uniform sampler2D Depth;
layout(std140) uniform MotionSettings {
    // Previous minus current sampling jitter, presentation flip, encoded input.
    vec4 params;
};

vec3 color(vec3 value) {
    value = clamp(value, 0.0, 1.0);
    return params.w > 0.5 ? value * value : value;
}

float errorRGB(vec3 a, vec3 b) {
    return min(1.0, dot(abs(a-b), vec3(4.0/3.0)));
}

bool inside(vec2 center, vec2 size) {
    return all(greaterThanEqual(center,vec2(0.5))) && all(lessThanEqual(center, size-0.5));
}

vec2 refine(ivec2 p, ivec2 resolution, vec2 m) {
    float z = texelFetch(Depth,p,0).r;
    if (!(z > 0.0) || dot(m,m) > 16384.0) return m;
    vec2 size = vec2(resolution);
    vec2 base = vec2(p) + 0.5 + params.xy;
    if (!inside(base+m,size)) return m;
    vec3 a = color(texelFetch(Current,p,0).rgb);
    float initial = errorRGB(a, color(textureLod(History,(base+m)/size,0.0).rgb));
    if (initial <= 0.05) return m;

    const ivec2 dirs[4] = ivec2[4](ivec2(1,0),ivec2(-1,0),ivec2(0,1),ivec2(0,-1));
    float best = 0.0;
    vec2 correction = vec2(0);
    for (int i=0; i<4; ++i) {
        ivec2 q = p + dirs[i];
        if (any(lessThan(q,ivec2(0))) || any(greaterThanEqual(q,resolution))) continue;
        vec2 other = texelFetch(Flow,q,0).rg;
        vec2 diff = other-m;
        float distancePx = length(diff);
        if (!(distancePx > 0.35 && distancePx < 8.0)) continue;
        float zn = texelFetch(Depth,q,0).r;
        vec2 adjacent = base+vec2(dirs[i]);
        if (!(zn > 0.0) || !inside(base+other,size) || !inside(adjacent+other,size)
              || !inside(adjacent+m,size)) continue;
        float candidate = errorRGB(a,color(textureLod(History,(base+other)/size,0.0).rgb));
        if (candidate + 0.05 >= initial) continue;
        vec3 b = color(texelFetch(Current,q,0).rgb);
        float own = errorRGB(b,color(textureLod(History,(adjacent+other)/size,0.0).rgb));
        float alternate = errorRGB(b,color(textureLod(History,(adjacent+m)/size,0.0).rgb));
        float confidence = motionConfidence(vec4(initial,candidate,errorRGB(a,b),own),
            vec4(alternate,abs(z-zn)/max(z,zn),min(1.0,distancePx/6.0),float(zn>z)));
        float weight = clamp((confidence-0.55)*2.5,0.0,1.0) * clamp((initial-candidate-0.05)*5.0,0.0,1.0);
        if (weight > best) {
            best = weight;
            correction = diff * min(1.0, 2.0/distancePx);
        }
    }
    return m + best * correction;
}

void main() {
    ivec2 size = textureSize(Flow,0);
    ivec2 p = clamp(ivec2(texCoord*vec2(size)),ivec2(0),size-1);
    bool presentation = params.z > 0.5;
    if (presentation) p.y = size.y-1-p.y;
    vec2 m = texelFetch(Flow,p,0).rg;
    vec2 result = any(isnan(m)) || any(isinf(m)) ? vec2(0) : refine(p,size,m);
    if (presentation) result.y = -result.y;
    motionOut = vec4(result,0,1);
}
