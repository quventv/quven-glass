package tv.quven.glass

/** The most surfaces one glass layer joins; a container holding more leaves the rest to draw themselves. */
internal const val MaxGlassSurfaces = 4

/**
 * The forms the Liquid Glass program is built in, from the lightest on, the first that serves drawing each layer: a driver strips what a constant
 * rules out, where it would weigh a uniform again for every pixel.
 *
 * @property surfaces The most surfaces the form joins.
 * @property live Whether the form answers presses and draws pills, wedges and glass over a see-through backdrop.
 */
internal enum class LiquidGlassForm(val surfaces: Int, val live: Boolean) {
    /** A single surface that neither moves nor answers a finger. */
    Still(1, live = false),

    /** A single surface that moves or answers a finger. */
    Live(1, live = true),

    /** Two surfaces of a container, such as a panel with its point. */
    Paired(2, live = true),

    /** As many surfaces as a container joins. */
    Joined(MaxGlassSurfaces, live = true),
    ;

    /** Gets the form's AGSL source, its numbers written out: Android 13 compares a loop's index with nothing but a literal. */
    val source: String
        get() = LiquidGlassSource.replace("SURFACES", surfaces.toString()).replace("LIVE", live.toString())
}

/**
 * The uniforms of [LiquidGlassSource], each with the number of floats it takes.
 *
 * @property uniform The uniform's name.
 * @property floats The number of floats the uniform takes; zero for an integer.
 */
internal enum class LiquidGlassUniform(val uniform: String, val floats: Int) {
    ShapeRect("shapeRect", 4 * MaxGlassSurfaces),
    ShapeRadii("shapeRadii", 4 * MaxGlassSurfaces),
    ShapeBevel("shapeBevel", 3 * MaxGlassSurfaces),
    ShapePicture("shapePicture", 4 * MaxGlassSurfaces),
    ShapeAura("shapeAura", 4 * MaxGlassSurfaces),
    ShapeYield("shapeYield", MaxGlassSurfaces),
    ShapeState("shapeState", 4 * MaxGlassSurfaces),
    ShapeTouch("shapeTouch", 4 * MaxGlassSurfaces),
    ShapeShine("shapeShine", 4 * MaxGlassSurfaces),
    PillRect("pillRect", 4 * MaxGlassSurfaces),
    PillLook("pillLook", 4 * MaxGlassSurfaces),
    ShapeCount("shapeCount", 0),
    Blend("blend", 1),
    Aura("aura", 4),
    AuraEdge("auraEdge", 4),
    Haze("haze", 4),
    HazeEdge("hazeEdge", 4),
    HazeLook("hazeLook", 2),
    Far("far", 4),
    FarEdge("farEdge", 4),
    FarLook("farLook", 2),
    Light("light", 4),
    RimLook("rimLook", 4),
    Detail("detail", 4),
    LensLook("lensLook", 4),
    Parting("parting", 4),
    RimDark("rimDark", 4),
    Tint("tint", 4),
    TintLift("tintLift", 4),
    Platter("platter", 4),
    LightPlatter("lightPlatter", 4),
    PlatterTone("platterTone", 4),
    PressGlow("pressGlow", 1),
    RimGlow("rimGlow", 1),
    Zoom("zoom", 1),
    SeeThrough("seeThrough", 1),
    BackdropDim("backdropDim", 1),
    PressTintGlow("pressTintGlow", 1),
    PressLight("pressLight", 1),
    RimLight("rimLight", 1),
    PressLighten("pressLighten", 1),
    PressSaturation("pressSaturation", 1),
    PressZoom("pressZoom", 1),
    PressBlur("pressBlur", 1),
    PressBrighten("pressBrighten", 1),
    TouchDeepens("touchDeepens", 1),
}

/** The name of the shader uniform the backdrop is bound to. */
internal const val LiquidGlassContent = "content"

/**
 * The AGSL program of Liquid Glass over its backdrop: up to `SURFACES` rounded rectangles joined by a smooth union, each with an
 * optional pill inside, which a press swells out of its surface. [LiquidGlassForm] writes out `SURFACES` and `LIVE`.
 *
 * Outline. A rounded rectangle gives its signed distance and the direction of its gradient at once, and a union blends both, so the
 * direction light bends in costs no further look at the outline. A corner that stands between straight sides runs into them without
 * a break, as Apple's continuous corners do, `|x|^p + |y|^p = R^p`; its distance is the first order one, exact on the outline.
 *
 * Lens. The edge is a quarter of a circle: `shapeBevel` holds its width `w`, how far in the rim shows, `r`, and how far out it mirrors, and a pixel at a
 * depth `d` shows the backdrop `r (1 - sqrt(1 - (1 - d / w)^2))` further in. Red and blue part by `detail.x` of the bend;
 * `detail.y` is the pixels in a density-independent pixel, and `detail.w` how far outside the edge the dark line goes.
 *
 * Colour. The picture `x` the lens bends gives way, by `shapeYield`, to the aura `h`, the wide blur, which stays in place and which the
 * layer keeps at `aura`, wherever `h` is the darker of the two, colour by colour. What is left of it and `h` show with their luminances `X`
 * and `H` as `x (p0 - p1 X + p3 H) + h (a0 - a1 H + p3 X) + p2 X + a2 H + a3`, `p` and `a` being `shapePicture` and `shapeAura`, which
 * [GlassConstants] works out of the material. Large glass gains what a wider blur at `haze` has over `h`, `hazeLook.x` of its light and
 * `hazeLook.y` of its colour, `1 - haze.w H` times.
 *
 * Light. Two lights, from `light.yz` and, `light.w` as strong, from its opposite, draw a line on the rim that faces them, on frosted glass a mirror of the page outside, and a sheen fading inwards;
 * where neither reaches, a line as dark stands just outside the edge. They lie over the tint, and the pill's platter, which clears
 * into a lens while the pill is lifted, over them. `platterTone` holds the lift, gain and saturation of what the pill makes of the
 * glass under it, and how far it blurs it.
 *
 * Press. `shapeState` holds how far a surface is lit, turned towards white, turned light and turned into a wedge. Where `pressGlow` is
 * positive, a lit surface turns towards the untoned backdrop lit `pressGlow` times, its saturation scaled by `pressSaturation`
 * and `pressBrighten` added, blurred `pressBlur` further, while it reads the backdrop
 * `pressZoom` times further from its centre; where `pressLighten` is, it turns towards white by `pressLighten` times the mean
 * luminance under it. About a finger, at `shapeTouch`, a surface shines by `shapeShine`. Where `rimGlow` is positive,
 * the rim shows what lies just outside it `rimGlow` times brighter. Over a see-through backdrop the glass keeps the backdrop's
 * alpha, its light alone showing where the backdrop is clear, as much of it as it adds to what it shows. Every read of
 * the backdrop sees it darkened by `backdropDim`.
 */
private const val LiquidGlassSource: String = """
uniform shader content;
uniform float4 shapeRect[4];
uniform float4 shapeRadii[4];
uniform float3 shapeBevel[4];
uniform float4 shapePicture[4];
uniform float4 shapeAura[4];
uniform float shapeYield[4];
uniform float4 shapeState[4];
uniform float4 shapeTouch[4];
uniform float4 shapeShine[4];
uniform float4 pillRect[4];
uniform float4 pillLook[4];
uniform int shapeCount;
uniform float blend;
uniform float4 aura;
uniform float4 auraEdge;
uniform float4 haze;
uniform float4 hazeEdge;
uniform float2 hazeLook;
uniform float4 far;
uniform float4 farEdge;
uniform float2 farLook;
uniform float4 light;
uniform float4 rimLook;
uniform float4 detail;
uniform float4 lensLook;
uniform float4 parting;
uniform float4 rimDark;
uniform float4 tint;
uniform float4 tintLift;
uniform float4 platter;
uniform float4 lightPlatter;
uniform float4 platterTone;
uniform float pressGlow;
uniform float rimGlow;
uniform float zoom;
uniform float seeThrough;
uniform float backdropDim;
uniform float pressTintGlow;
uniform float pressLight;
uniform float rimLight;
uniform float pressLighten;
uniform float pressSaturation;
uniform float pressZoom;
uniform float pressBlur;
uniform float pressBrighten;
uniform float touchDeepens;

const float FAR = 100000.0;
const float EPSILON = 0.0001;
const half3 LUMA = half3(0.2126, 0.7152, 0.0722);
const float EDGE_FEATHER = 2.0;
const float WEDGE_TIP_DP = 1.5;
const float PILL_JOIN_DP = 6.0;
const float LEAST_SLOPE = 0.05;
const float PILL_REACH_GAIN = 0.3;
const float PILL_MAGNIFY = 0.25;
const float PILL_FOLD_DP = 17.6;
const float PILL_CURVE = 2.5;
const float MIN_SPREAD_PX = 0.5;
// How much further a lens gathers along its shorter side.
const float SPREAD_BY_SIDE = 0.0152;
// The spacing of the three samples of a lens's pixel.
const float FOOTPRINT_PX = 0.667;
// How fast the gathering turns outward along a lens's length.
const float LEAN = 0.74;
const float QUARTER_TURNS = 0.63662;
// The inset, drop and blur of a lens's shade.
const float SHADE_INSET_DP = 2.75;
const float SHADE_DROP_DP = 7.95;
const float SHADE_BLUR_DP = 3.7;
const half PLATTER_CLEARING = 1.0;
const float RIM_WIDTH_DP = 1.5;
const float MIRROR_FROM = 0.46;
const float MIRROR_TO = $MirrorFurthest;
const half MIRROR_COVERS = 3.0;
const half MIRROR_LIFT = 0.58;
const half MIRROR_LIGHT = 0.33;
const half MIRROR_COLOUR = 1.45;
const float SHEEN_END_DP = 12.0;
const float LINE_DP = 1.0;
const float LINE_GAIN = 0.235;
const float LINE_FALL = 0.21;
const float SHEEN_GAIN = 0.075;
const float SHEEN_DP = 2.6;
const float LINE_SPREAD = 0.6;
// A continuous corner: its reach, in radii, and its exponent.
const float CORNER_POWER = 3.61;
const float CORNER_REACH = 0.528665;
// How far a capsule's end stands inside a half circle.
const float SHOULDER_INSET = 0.0172;
// What the outer line keeps of the page, dark and bright.
const half LINE_KEEPS = 0.1;
const half LINE_SPARES = 0.6;
const half LINE_BRIGHT = 0.55;
// The opacity of the outer line where the page cannot be read.
const half SEEN_THROUGH_LINE = 0.6;
const half TINT_SHARPNESS = 0.44;
const half TINT_SHINE = 0.38;
const half TINT_SHINE_OWN = 1.4;
const float RIM_REACH_DP = 2.0;

half luma(half3 c) {
    return dot(c, LUMA);
}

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

// The union of two outlines, rounded within k of each other.
float3 joined(float3 a, float3 b, float k) {
    float h = max(k - abs(a.z - b.z), 0.0) / max(k, EPSILON);
    float3 near = a.z < b.z ? a : b;
    float3 far = a.z < b.z ? b : a;
    return float3(mix(near.xy, far.xy, 0.5 * h), near.z - h * h * k * 0.25);
}

// The share of the blend between edges: full facing, none parallel.
float facingShare(float2 a, float2 b) {
    return 0.5 - 0.5 * dot(a, b) / max(length(a) * length(b), EPSILON);
}

// The signed distance from p to the wedge filling rect.
// A positive apex points down, a negative one up.
float wedgeBox(float2 p, float4 rect, float apex, float tip) {
    float2 q = float2(0.5 * (rect.z - rect.x), rect.w - rect.y);
    float2 d = float2(abs(p.x - 0.5 * (rect.x + rect.z)), apex > 0.0 ? rect.w - tip - p.y : p.y - rect.y - tip);
    float2 a = d - q * clamp(dot(d, q) / dot(q, q), 0.0, 1.0);
    float2 b = d - q * float2(clamp(d.x / q.x, 0.0, 1.0), 1.0);
    float k = -sign(q.y);
    float2 m = min(float2(dot(a, a), k * (d.x * q.y - d.y * q.x)), float2(dot(b, b), k * (d.y - q.y)));
    return -sqrt(m.x) * sign(m.y) - tip;
}

// A surface's outline, from rounded rectangle to wedge.
float3 outlineOf(float2 p, float4 rect, float4 radii, float wedge) {
    float3 box = roundBox(p, rect, radii);
    if (!LIVE || wedge == 0.0) {
        return box;
    }
    // A wedge facing sideways is one facing down with its axes swapped.
    bool lies = abs(wedge) > 1.0;
    float2 at = lies ? p.yx : p;
    float4 room = lies ? rect.yxwz : rect;
    float apex = lies ? 0.5 * wedge : wedge;
    float tip = WEDGE_TIP_DP * detail.y;
    float here = wedgeBox(at, room, apex, tip);
    float2 rises = float2(wedgeBox(at + float2(1.0, 0.0), room, apex, tip), wedgeBox(at + float2(0.0, 1.0), room, apex, tip)) - here;
    return mix(box, float3(lies ? rises.yx : rises, here), abs(apex));
}

// How far inward the backdrop shown at a depth lies.
float foldAt(float depth, float2 bevel) {
    float across = 1.0 - depth / bevel.x;
    return bevel.y * (1.0 - sqrt(1.0 - across * across));
}

// The direction a wide lens gathers in, n the outline's normal.
float2 leaning(float2 n, float2 coord, float4 rect) {
    float2 halves = 0.5 * (rect.zw - rect.xy);
    float2 q = coord - 0.5 * (rect.xy + rect.zw);
    float upright = 1.0 - acos(min(abs(n.y), 1.0)) * QUARTER_TURNS;
    float along = LEAN * min(abs(q.x), max(halves.x - halves.y, 0.0)) / halves.x;
    float lean = atan(along, max(abs(q.y) / halves.y, 0.001)) * QUARTER_TURNS * upright * upright;
    return n + lean * float2(sign(q.x) * abs(n.y), -sign(n.y) * abs(n.x));
}

// The offset along the edge of a lens's outermost colour, red first.
float2 spectrumReach(float2 n) {
    return float2(dot(parting.xy, n), dot(parting.zw, n));
}

half3 pictureAt(float2 at) {
    half4 seen = content.eval(at);
    half3 rgb = LIVE && seeThrough > 0.5 ? seen.rgb / max(seen.a, 0.001) : seen.rgb;
    return rgb * half(1.0 - backdropDim);
}

// A blurred sample of the backdrop, clamped to its picture.
half3 blurAt(float2 around, float4 place, float4 edge) {
    return content.eval(clamp(place.xy + around * place.z, edge.xy, edge.zw)).rgb * half(1.0 - backdropDim);
}

half3 auraAt(float2 around) {
    return blurAt(around, aura, auraEdge);
}

// The light large glass takes from beyond its aura h.
half3 hazeOver(half3 h, float2 around) {
    half3 more = blurAt(around, haze, hazeEdge) - h;
    half own = luma(more);
    return (half(hazeLook.x) * own + half(hazeLook.y) * (more - own)) * max(1.0 - half(haze.w) * luma(h), 0.0);
}

// Whether the layer keeps an aura.
bool glows() {
    return auraEdge.z > auraEdge.x;
}

// The picture x lowered towards the aura h where h is darker.
half3 yielding(half3 x, half3 h, half yields) {
    return x + yields * min(h - x, half3(0.0));
}

// The aura about a point, or x for glass without one.
half3 groundOf(float2 around, half3 x) {
    return glows() ? auraAt(around) : x;
}

half3 backdropAt(float2 p) {
    half3 seen = pictureAt(p);
    return glows() ? mix(seen, auraAt(p), half(aura.w)) : seen;
}

// The colour c with its saturation and its brightness scaled.
half3 vividOf(half3 c, float saturation, float gain) {
    return mix(half3(luma(c)), c, half(saturation)) * half(gain);
}

// The backdrop about p blurred over two rings; one leaves ghosts.
half3 softBackdropAt(float2 p, float r) {
    half3 sum = backdropAt(p) * 2.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        sum += backdropAt(p + float2(cos(a), sin(a)) * r);
        sum += backdropAt(p + float2(cos(a + 0.392699), sin(a + 0.392699)) * (0.5 * r));
    }
    return sum / 18.0;
}

// The mean luminance of a rectangle of the backdrop.
half lumaUnder(float4 rect) {
    half sum = 0.0;
    for (int x = 0; x < 3; x++) {
        for (int y = 0; y < 3; y++) {
            sum += luma(backdropAt(mix(rect.xy, rect.zw, float2(0.25 + 0.25 * float(x), 0.25 + 0.25 * float(y)))));
        }
    }
    return sum / 9.0;
}

// The nearest outline to a pixel, and the state of its surfaces.
struct Ground {
    float3 edge;
    float4 rect;
    float3 bevel;
    half4 picture;
    half4 aura;
    half yields;
    float turned;
    float swelling;
    float glow;
    float white;
    float3 shine;
    float everywhere;
    float spares;
};

Ground groundAt(float2 coord) {
    Ground g;
    g.edge = float3(0.0, -1.0, FAR);
    g.rect = shapeRect[0];
    g.bevel = shapeBevel[0];
    g.picture = half4(shapePicture[0]);
    g.aura = half4(shapeAura[0]);
    g.yields = half(shapeYield[0]);
    g.turned = shapeState[0].z;
    g.swelling = 0.0;
    g.glow = 0.0;
    g.white = 0.0;
    g.shine = float3(0.0);
    g.everywhere = 0.0;
    g.spares = 0.0;
    float closest = FAR;
    for (int i = 0; i < SURFACES; i++) {
        if (SURFACES == 1 || i < shapeCount) {
            float3 outline = outlineOf(coord, shapeRect[i], shapeRadii[i], shapeState[i].w);
            g.edge = SURFACES == 1 ? outline : joined(g.edge, outline, shapeState[i].w == 0.0 ? blend * facingShare(g.edge.xy, outline.xy) : blend);
            if (SURFACES > 1 && outline.z < closest) {
                closest = outline.z;
                g.rect = shapeRect[i];
                g.bevel = shapeBevel[i];
                g.picture = half4(shapePicture[i]);
                g.aura = half4(shapeAura[i]);
                g.yields = half(shapeYield[i]);
                g.turned = shapeState[i].z;
            }
            if (LIVE) {
                float4 state = shapeState[i];
                float within = 1.0 - smoothstep(-EDGE_FEATHER, EDGE_FEATHER, outline.z);
                g.glow = max(g.glow, state.x * within);
                g.white = max(g.white, state.y * state.x * within);
                if (shapeTouch[i].z > 0.0) {
                    float2 away = coord - shapeTouch[i].xy;
                    float sigma = shapeTouch[i].z;
                    g.shine += within * exp(-dot(away, away) / (2.0 * sigma * sigma)) * shapeShine[i].xyz;
                    g.everywhere += within * shapeTouch[i].w;
                    g.spares = max(g.spares, within * shapeShine[i].w);
                }
                float4 look = pillLook[i];
                if (look.x > 0.0 && look.w > 0.0) {
                    float3 pill = roundBox(coord, pillRect[i], float4(look.z));
                    g.edge = joined(g.edge, pill, PILL_JOIN_DP * detail.y);
                    float pillLift = look.w * look.x * (1.0 - smoothstep(-EDGE_FEATHER, EDGE_FEATHER, pill.z));
                    g.swelling = max(g.swelling, pillLift);
                    g.glow = max(g.glow, pillLift);
                }
            }
        }
    }
    // A blended union underestimates the distance; its gradient corrects it.
    g.edge.z /= max(length(g.edge.xy), LEAST_SLOPE);
    return g;
}

// How much of a pill covers a pixel.
float pillCover(float2 coord, float4 rect, float4 look) {
    return look.x > 0.0 ? clamp(0.5 - roundBox(coord, rect, float4(look.z)).z, 0.0, 1.0) * look.x : 0.0;
}

// Where a lifted pill bends the ray of a point.
float2 throughPills(float2 coord, float2 at) {
    for (int i = 0; i < SURFACES; i++) {
        float4 look = pillLook[i];
        if (i < shapeCount && look.x > 0.0 && look.y > 0.0) {
            float4 pr = pillRect[i];
            float3 pill = roundBox(coord, pr, float4(look.z));
            if (pill.z < 0.0) {
                float strength = look.x * look.y;
                float2 centre = 0.5 * (pr.xy + pr.zw);
                float band = max(0.5 * min(pr.z - pr.x, pr.w - pr.y), 1.0);
                at = centre + (at - centre) / (1.0 + PILL_MAGNIFY * strength);
                at -= pill.xy * pow(clamp(1.0 + pill.z / band, 0.0, 1.0), PILL_CURVE) * PILL_FOLD_DP * detail.y * strength;
            }
        }
    }
    return at;
}

// The blurred picture and its square under a pill, weighted by luminance.
void mistAt(float2 coord, float2 at, half3 h, half yields, inout half3 x, inout half3 squared) {
    for (int i = 0; i < SURFACES; i++) {
        float covered = i < shapeCount ? pillCover(coord, pillRect[i], pillLook[i]) * (1.0 - pillLook[i].w) : 0.0;
        if (covered > 0.0) {
            half3 sum = half3(0.0);
            half3 squares = half3(0.0);
            for (int tap = 0; tap < 12; tap++) {
                float turn = float(tap) * (tap < 4 ? 1.570796 : 0.785398) + 0.392699;
                half3 beside = yielding(pictureAt(at + float2(cos(turn), sin(turn)) * platterTone.w * (tap < 4 ? 0.75 : 1.65)), h, yields);
                sum += beside;
                squares += beside * luma(beside);
            }
            x = mix(x, sum / 12.0, half(covered));
            squared = mix(squared, squares / 12.0, half(covered));
        }
    }
}

// The colour of still glass before its light, unclamped.
half3 tonedAt(Ground g, half3 x, half3 squared, half3 h, float2 around) {
    half X = luma(x);
    half3 toned = x * g.picture.x - squared * g.picture.y + g.picture.z * X + g.aura.w;
    if (glows()) {
        half H = luma(h);
        toned += x * (g.picture.w * H) + h * (g.aura.x - g.aura.y * H + g.picture.w * X) + g.aura.z * H;
        if (hazeLook.y > 0.0) {
            toned += hazeOver(h, around);
        }
        if (farLook.y > 0.0) {
            half3 lit = blurAt(around, far, farEdge);
            half own = luma(lit);
            toned += half(farLook.x) * own + (lit - own) * max(half(farLook.y) - half(far.w) * H, 0.0);
        }
    }
    return toned;
}

// The light the rim catches at a depth, by how it faces.
float2 rimShine(float inside, float facing) {
    if (inside >= SHEEN_END_DP) {
        return float2(0.0);
    }
    float focused = facing * facing;
    focused *= focused;
    focused *= focused;
    float line = max(LINE_GAIN - LINE_FALL * inside, 0.0) * (1.0 - smoothstep(LINE_DP - 0.1, LINE_DP + 0.1, inside));
    return light.x * rimDark.w * mix(focused, facing, LINE_SPREAD) * float2(line, SHEEN_GAIN * exp(-inside / SHEEN_DP));
}

// The page outside that the rim's line mirrors.
half3 mirroredAt(float2 coord, float2 middle) {
    half3 page = half3(0.0);
    for (int i = 0; i < $MirrorLooks; i++) {
        page += pictureAt(coord + middle * mix(MIRROR_FROM, MIRROR_TO, (float(i) + 0.5) / $MirrorLooks.0));
    }
    return page / $MirrorLooks.0;
}

// The rim's light: a mirror of the page as far as rimLook.x,
// and light in the colours of x for the rest.
half3 rimLightOf(float2 coord, float2 middle, float2 shine, half3 x, half3 glass) {
    half3 own = max(1.0 + half(rimLook.y) * (x - half(rimDark.z) * luma(x)), 0.0);
    half3 line = own;
    if (rimLook.x > 0.0 && shine.x > 0.0) {
        half3 page = mirroredAt(coord, middle);
        half light = luma(page);
        half3 mirror = MIRROR_LIFT + MIRROR_LIGHT * light + MIRROR_COLOUR * (page - light);
        line = mix(own, MIRROR_COVERS * (mirror - glass), half(rimLook.x));
    }
    half spared = mix(1.0, min(1.0, 2.0 * (1.0 - luma(x))), half(rimLook.z));
    return (half(shine.x) * line + half(shine.y) * own) * spared;
}

// The line outside the glass, which darkens the page.
half3 outlineOver(float2 coord) {
    half3 page = pictureAt(coord);
    return page * clamp(LINE_KEEPS + LINE_SPARES * page - half(rimLook.w) * max(luma(page) - LINE_BRIGHT, 0.0), 0.0, 1.0);
}

// The glass under its pills, each a tone and a colour.
half3 underPills(float2 coord, half3 rgb, float turned) {
    for (int i = 0; i < SURFACES; i++) {
        half stands = i < shapeCount ? half(pillCover(coord, pillRect[i], pillLook[i])) * (1.0 - PLATTER_CLEARING * half(pillLook[i].w)) : 0.0;
        if (stands > 0.0) {
            float4 shown = mix(platter, lightPlatter, turned);
            half3 deep = half(platterTone.x) + rgb * half(platterTone.z) + luma(rgb) * half(platterTone.y - platterTone.z);
            rgb = mix(rgb, mix(clamp(deep, 0.0, 1.0), half3(shown.rgb), half(shown.a)), stands);
        }
    }
    return rgb;
}

// The glass lit by a press and by a finger.
half3 answering(Ground g, half3 rgb, half3 seen, float2 at) {
    half glow = half(g.glow);
    if (g.glow > 0.0) {
        if (pressGlow > 0.0) {
            half3 soft = pressBlur > 0.0 ? softBackdropAt(at, pressBlur * g.glow) : seen;
            rgb = mix(rgb, clamp(vividOf(soft, pressSaturation, pressGlow) + half(pressBrighten), 0.0, 1.0), glow);
        }
        if (pressLighten > 0.0 || g.white > 0.0) {
            float lighten = pressLighten > 0.0 ? clamp(pressLighten * float(lumaUnder(g.rect)), 0.0, 1.0) * g.glow : 0.0;
            rgb = mix(rgb, half3(1.0), half(max(g.white, lighten)));
        }
    }
    // Clamped last, so a colour past full keeps its hue.
    half3 base = rgb + half(g.everywhere) * (1.0 + half(touchDeepens) * (rgb - luma(rgb)));
    half l = luma(base);
    half3 shine = half3(g.shine) * (1.0 - half(g.spares) * l);
    return clamp(base + (base - l) * shine.x + l * shine.y + shine.z, 0.0, 1.0);
}

// How far from a point at a depth its light comes from.
// lensLook.xy are the depth and the reach of a lens's gathering.
float2 bentFrom(float2 coord, float shown, float2 n, Ground g) {
    float depth = shown + detail.z;
    if (depth < 0.0) {
        return float2(0.0);
    }
    float2 bent = depth < g.bevel.x ? -n * (foldAt(depth, g.bevel.xy) * (1.0 + PILL_REACH_GAIN * g.swelling)) : float2(0.0);
    if (lensLook.y > 0.0 && depth < lensLook.x) {
        float left = 1.0 - depth / lensLook.x;
        float side = min(g.rect.z - g.rect.x, g.rect.w - g.rect.y);
        bent += leaning(n, coord, g.rect) * ((lensLook.y + SPREAD_BY_SIDE * side) * left * left);
        bent = clamp(coord + bent, g.rect.xy - detail.z, g.rect.zw + detail.z) - coord;
    }
    return bent;
}

// Where a point's ray lands, and its place in the aura.
void landing(Ground g, float2 coord, float2 bent, out float2 at, out float2 around) {
    at = coord + bent;
    around = coord;
    if (LIVE) {
        float zoomed = zoom * mix(1.0, pressZoom, g.glow);
        if (zoomed != 1.0 && g.edge.z < 0.0) {
            float2 centre = 0.5 * (g.rect.xy + g.rect.zw);
            at = centre + (at - centre) * zoomed;
            around = centre + (around - centre) * zoomed;
        }
        at = throughPills(coord, at);
    }
}

// The share of the outer line at d outside the edge.
half lineAt(float d, float facing) {
    return half(min(light.x, 1.0) * (1.0 - facing * (1.0 - rimDark.y)) * (1.0 - clamp(0.5 - d, 0.0, 1.0)) * clamp(0.5 - d + detail.w, 0.0, 1.0));
}

// The backdrop as a lens shows it, averaged across the edge.
// A lens shrinks its rim, where one sample would alias.
half3 throughLens(float2 coord) {
    Ground g = groundAt(coord);
    float2 n = g.edge.xy / max(length(g.edge.xy), EPSILON);
    half3 sum = half3(0.0);
    for (int i = -1; i <= 1; i++) {
        float outward = float(i) * FOOTPRINT_PX;
        float2 place = coord + n * outward;
        sum += pictureAt(place + bentFrom(place, -g.edge.z - outward, n, g));
    }
    float towards = dot(n, light.yz);
    half line = lineAt(g.edge.z, towards * towards);
    return line > 0.0 ? mix(sum / 3.0, outlineOver(coord), line) : sum / 3.0;
}

// The spectrum a lens gathers from seven samples along reach.
half3 spectrumAt(float2 coord, half3 middle, float2 reach) {
    half3 gathered = half3(0.0, middle.g / 3.0, 0.0);
    for (int i = 1; i <= 3; i++) {
        float2 away = reach * (float(i) / 3.0);
        half3 ahead = throughLens(coord + away);
        half3 behind = throughLens(coord - away);
        half further = half(i);
        gathered += half3(ahead.r * further / 6.0, (ahead.g + behind.g) * (3.0 - further) / 9.0, behind.b * further / 6.0);
    }
    return gathered;
}

// The colour the ray brings back, its channels parted across the edge.
half3 broughtBack(float2 coord, float2 at, float2 n, float depth, float2 bent) {
    if (lensLook.w > 0.0 && depth < lensLook.z) {
        half3 seen = throughLens(coord);
        return mix(spectrumAt(coord, seen, spectrumReach(n)), seen, half(depth / lensLook.z));
    }
    half3 x = pictureAt(at);
    float across = detail.x * length(bent);
    if (across > MIN_SPREAD_PX) {
        x = half3(pictureAt(at + n * across).r, x.g, pictureAt(at - n * across).b);
    }
    return x;
}

// The tint over its ground: tintLift.rgb is the light it gains,
// tintLift.a the hue it takes from below.
half3 tintOver(half3 ground, half3 x) {
    half dark = 1.0 - clamp(luma(ground), 0.0, 1.0);
    half3 under = mix(ground, x, TINT_SHARPNESS);
    return clamp(half3(tint.rgb) + half3(tintLift.rgb) * (1.0 - dark * sqrt(dark)) + half(tintLift.a) * (under - luma(under)), 0.0, 1.0);
}

// The glass's colour under its tint, with the light of its rim.
half3 litUnderTint(Ground g, float2 coord, float2 n, half3 toned, half3 x, float2 around, float2 shine, float glow) {
    half covers = half(tint.a);
    half3 rgb = clamp(toned, 0.0, 1.0);
    if (covers > 0.0) {
        rgb = mix(rgb, tintOver(groundOf(around, x), x), covers);
    }
    float whole = shine.x + shine.y + glow;
    half3 bare = whole > 0.0 && covers < 1.0 ? rimLightOf(coord, n * g.bevel.z, shine, x, rgb) + half(glow) : half3(0.0);
    return rgb + mix(bare, half(whole) * min(TINT_SHINE + TINT_SHINE_OWN * half3(tint.rgb), 1.0), covers);
}

// The lit glass under a press, a pill and a glowing rim.
half3 enlivened(Ground g, float2 coord, float2 n, half3 rgb, half3 seen, float2 at, half rim) {
    if (pressTintGlow > 1.0) {
        rgb = mix(rgb, clamp(rgb * half(pressTintGlow), 0.0, 1.0), half(g.glow * tint.a));
    }
    rgb = answering(g, underPills(coord, rgb, g.turned), seen, at);
    if (rimGlow > 0.0 && rim > 0.0) {
        rgb = mix(rgb, clamp(backdropAt(coord + n * RIM_REACH_DP * detail.y) * half(rimGlow), 0.0, 1.0), rim);
    }
    return rgb;
}

// The light the shade of a lens's rim takes.
half shadeAt(float2 coord) {
    float away = (groundAt(coord - float2(0.0, SHADE_DROP_DP * detail.y)).edge.z + SHADE_INSET_DP * detail.y) / (SHADE_BLUR_DP * detail.y);
    return half(rimDark.x * exp(-0.5 * away * away));
}

half4 main(float2 coord) {
    float pixel = detail.y;
    Ground g = groundAt(coord);
    float d = g.edge.z;
    half shade = rimDark.x > 0.0 ? shadeAt(coord) : 0.0;
    if (d > 1.0 + detail.w) {
        return half4(half3(0.0), shade);
    }
    float depth = max(-d, 0.0);
    float2 n = g.edge.xy / max(length(g.edge.xy), EPSILON);
    float2 bent = bentFrom(coord, depth, n, g);
    float2 at;
    float2 around;
    landing(g, coord, bent, at, around);

    half3 x = broughtBack(coord, at, n, depth, bent);
    half3 h = groundOf(around, x);
    half3 left = yielding(x, h, g.yields);
    half3 squared = left * luma(left);
    if (LIVE && platterTone.w > 0.0) {
        mistAt(coord, at, h, g.yields, left, squared);
    }
    half3 seen = mix(x, h, half(aura.w));
    half3 toned = tonedAt(g, left, squared, h, around);
    toned *= 1.0 - shade;

    float towards = dot(n, light.yz);
    float facing = towards * towards;
    float inside = depth / pixel;
    float glow = LIVE ? pressLight * g.glow : 0.0;
    float2 shine = rimShine(inside, facing) * (towards < 0.0 ? light.w : 1.0);
    half3 rgb = litUnderTint(g, coord, n, toned, x, around, shine, glow);
    half rim = half(1.0 - smoothstep(0.0, RIM_WIDTH_DP, inside));
    if (LIVE) {
        rgb = enlivened(g, coord, n, rgb, seen, at, rim);
    }
    rgb = clamp(mix(rgb, half3(1.0), rim * half(rimLight)), 0.0, 1.0);

    float alpha = clamp(0.5 - d, 0.0, 1.0);
    half dark = lineAt(d, facing);
    half shed = shade * half(1.0 - alpha);
    if (LIVE && seeThrough > 0.5) {
        half body = half(alpha) * content.eval(at).a;
        // Clear content shows the glass's light and shade alone.
        half shown = (half(alpha) - body) * half(clamp(shine.x + shine.y + glow + float(rim) * rimLight + g.aura.w, 0.0, 1.0));
        half shaded = (half(alpha) - body - shown) * shade;
        // A page that was not recorded gives a plain dark line.
        half known = dark > 0.0 ? content.eval(coord).a : 0.0;
        half3 line = known > 0.0 ? outlineOver(coord) * dark * known : half3(0.0);
        return half4(rgb * body + shown + line, body + shown + shaded + max(dark * mix(SEEN_THROUGH_LINE, 1.0, known), shed));
    }
    return half4(rgb * half(alpha) + (dark > 0.0 ? outlineOver(coord) : half3(0.0)) * dark, half(alpha) + max(dark, shed));
}
"""
