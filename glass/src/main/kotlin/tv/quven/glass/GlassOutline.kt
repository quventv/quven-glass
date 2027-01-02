package tv.quven.glass

/**
 * The AGSL of a rounded outline and of the lens its edge makes, which every program that bends something at the edge of glass shares.
 *
 * `roundBox` gives the normal and the signed distance of a rounded rectangle, and `foldAt` how far in the edge shows at a depth inside it. A corner
 * that stands between straight sides runs into them without a break, `|x|^p + |y|^p = R^p`.
 */
internal const val GlassOutlineSource: String = """
const float EPSILON = 0.0001;
// A continuous corner: its reach, in radii, and its exponent.
const float CORNER_POWER = 3.61;
const float CORNER_REACH = 0.528665;
// How far a capsule's end stands inside a half circle.
const float SHOULDER_INSET = 0.0172;

// How far a capsule's outline stands inside its half circle.
// d is the offset from the end's centre, n the edge's normal.
float shoulderInset(float2 d, float2 halves, float2 n, float r) {
    float room = clamp(abs(halves.x - halves.y) / max(CORNER_REACH * r, EPSILON), 0.0, 1.0);
    bool lies = halves.x > halves.y;
    float from = 1.0 - (lies ? d.x : d.y) / r;
    float falls = clamp((from - 0.9) / (0.1 + CORNER_REACH), 0.0, 1.0);
    return SHOULDER_INSET * r * room * smoothstep(0.42, 0.86, from) * pow(1.0 - falls, 1.6) * abs(lies ? n.y : n.x);
}

// The normal and the signed distance of a rounded rectangle at p.
float3 roundBox(float2 p, float4 rect, float4 radii) {
    float2 q = p - 0.5 * (rect.xy + rect.zw);
    float2 halves = 0.5 * (rect.zw - rect.xy);
    float2 side = float2(q.x < 0.0 ? -1.0 : 1.0, q.y < 0.0 ? -1.0 : 1.0);
    float r = q.x < 0.0 ? (q.y < 0.0 ? radii.x : radii.w) : (q.y < 0.0 ? radii.y : radii.z);
    // A corner without a straight side beside it is a circle.
    float runs = clamp((min(halves.x, halves.y) - r) / max(CORNER_REACH * r, EPSILON), 0.0, 1.0);
    r *= 1.0 + CORNER_REACH * runs;
    float2 d = abs(q) - halves + r;
    float3 box = d.x > d.y ? float3(side.x, 0.0, d.x - r) : float3(0.0, side.y, d.y - r);
    if (min(d.x, d.y) > 0.0) {
        // Lines of equal depth are the outline scaled about the corner's centre.
        float bend = mix(2.0, CORNER_POWER, runs);
        float away = runs == 0.0 ? length(d) : pow(pow(d.x, bend) + pow(d.y, bend), 1.0 / bend);
        box = float3(side * d / max(length(d), EPSILON), away - r);
    }
    box.z += runs < 1.0 ? (1.0 - runs) * shoulderInset(d, halves, box.xy, r) : 0.0;
    return box;
}

// How far inward the backdrop shown at a depth lies.
float foldAt(float depth, float2 bevel) {
    float across = 1.0 - depth / bevel.x;
    return bevel.y * (1.0 - sqrt(1.0 - across * across));
}
"""
