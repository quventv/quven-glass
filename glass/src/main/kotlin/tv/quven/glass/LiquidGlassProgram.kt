package tv.quven.glass

/** The most surfaces one glass layer joins; a container holding more leaves the rest to draw themselves. */
internal const val MaxGlassSurfaces = 4

/**
 * The forms the Liquid Glass program is built in, the lightest that serves drawing each layer: a driver strips what a constant
 * rules out, where it would weigh a uniform again for every pixel.
 *
 * @property surfaces The most surfaces the form joins.
 * @property live Whether the form answers presses and draws pills, wedges and glass over a see-through backdrop.
 */
internal enum class LiquidGlassForm(val surfaces: Int, val live: Boolean) {
    /** One surface that never moves nor answers a finger. */
    Still(1, live = false),

    /** One surface that does. */
    Live(1, live = true),

    /** The surfaces of a container. */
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
    ShapeBevel("shapeBevel", 2 * MaxGlassSurfaces),
    ShapePicture("shapePicture", 4 * MaxGlassSurfaces),
    ShapeAura("shapeAura", 4 * MaxGlassSurfaces),
    ShapeState("shapeState", 4 * MaxGlassSurfaces),
    ShapeWedge("shapeWedge", MaxGlassSurfaces),
    ShapeTouch("shapeTouch", 4 * MaxGlassSurfaces),
    PillRect("pillRect", 4 * MaxGlassSurfaces),
    PillLook("pillLook", 4 * MaxGlassSurfaces),
    ShapeCount("shapeCount", 0),
    Blend("blend", 1),
    Aura("aura", 4),
    AuraEdge("auraEdge", 4),
    Light("light", 3),
    Detail("detail", 2),
    Tint("tint", 4),
    Platter("platter", 4),
    LightPlatter("lightPlatter", 4),
    PlatterTone("platterTone", 4),
    PressGlow("pressGlow", 1),
    RimGlow("rimGlow", 1),
    Veil("veil", 1),
    Zoom("zoom", 1),
    SeeThrough("seeThrough", 1),
    BackdropDim("backdropDim", 1),
    PressTintGlow("pressTintGlow", 1),
    RimLight("rimLight", 1),
    PressLighten("pressLighten", 1),
    PressSaturation("pressSaturation", 1),
    PressZoom("pressZoom", 1),
    PressBlur("pressBlur", 1),
    PressBrighten("pressBrighten", 1),
    TouchLook("touchLook", 3),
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
 * Lens. The edge is a quarter of a circle: `shapeBevel` holds its width `w` and how far in the rim shows, `r`, and a pixel at a
 * depth `d` shows the backdrop `r (1 - sqrt(1 - (1 - d / w)^2))` further in. Red and blue part by `detail.x` of the bend;
 * `detail.y` is the pixels in a density-independent pixel.
 *
 * Colour. The picture `x` the lens bends and the aura `h`, the wide blur, which stays in place and which the layer keeps at
 * `aura`, show with their luminances `X` and `H` as `x (p0 - p1 X + p3 H) + h (a0 - a1 H + p3 X) + p2 X + a2 H + a3`, `p` and `a`
 * being `shapePicture` and `shapeAura`, which [GlassConstants] works out of the material.
 *
 * Light. Two lights, from `light.yz` and from its opposite, draw a line on the rim that faces them and a sheen fading inwards;
 * where neither reaches, a line as dark stands just outside the edge. They lie over the tint, and the pill's platter, which clears
 * into a lens while the pill is lifted, over them. `platterTone` holds the lift, gain and saturation of what the pill makes of the
 * glass under it, and how far it blurs it.
 *
 * Press. `shapeState` holds how far a surface is lifted, lit, turned towards white and turned light. Where `pressGlow` is
 * positive, a lit surface turns towards the untoned backdrop lit `pressGlow` times, its saturation scaled by `pressSaturation`
 * and `pressBrighten` added, blurred `pressBlur` further, while it reads the backdrop
 * `pressZoom` times further from its centre; where `pressLighten` is, it turns towards white by `pressLighten` times the mean
 * luminance under it. Interactive glass brightens around the finger as a Gaussian, by `touchLook`. Where `rimGlow` is positive,
 * the rim shows what lies just outside it `rimGlow` times brighter. Over a see-through backdrop the glass keeps the backdrop's
 * alpha, its light alone showing where the backdrop is clear, `veil` strong. Every read of the backdrop sees it darkened by
 * `backdropDim`.
 */
private const val LiquidGlassSource: String = """
uniform shader content;
uniform float4 shapeRect[4];
uniform float4 shapeRadii[4];
uniform float2 shapeBevel[4];
uniform float4 shapePicture[4];
uniform float4 shapeAura[4];
uniform float4 shapeState[4];
uniform float shapeWedge[4];
uniform float4 shapeTouch[4];
uniform float4 pillRect[4];
uniform float4 pillLook[4];
uniform int shapeCount;
uniform float blend;
uniform float4 aura;
uniform float4 auraEdge;
uniform float3 light;
uniform float2 detail;
uniform float4 tint;
uniform float4 platter;
uniform float4 lightPlatter;
uniform float4 platterTone;
uniform float pressGlow;
uniform float rimGlow;
uniform float veil;
uniform float zoom;
uniform float seeThrough;
uniform float backdropDim;
uniform float pressTintGlow;
uniform float rimLight;
uniform float pressLighten;
uniform float pressSaturation;
uniform float pressZoom;
uniform float pressBlur;
uniform float pressBrighten;
uniform float3 touchLook;

const float FAR = 100000.0;
const float EPSILON = 0.0001;
const half3 LUMA = half3(0.2126, 0.7152, 0.0722);
const float EDGE_FEATHER = 2.0;
const float WEDGE_TIP_DP = 1.5;
const float PILL_JOIN_DP = 6.0;
const float LIFT_REACH_GAIN = 0.3;
const float PILL_MAGNIFY = 0.25;
const float PILL_FOLD_DP = 17.6;
const float PILL_CURVE = 2.5;
const float MIN_SPREAD_PX = 0.5;
const half PLATTER_CLEARING = 1.0;
const float RIM_WIDTH_DP = 1.5;
const float SHEEN_END_DP = 12.0;
const float LINE_DP = 1.0;
const float LINE_GAIN = 0.235;
const float LINE_FALL = 0.21;
const float SHEEN_GAIN = 0.075;
const float SHEEN_DP = 2.6;
const float LINE_SPREAD = 0.6;
const float DARK_LINE_DP = 0.5;
// Apple's continuous corner, read on an iPhone with iOS 27: |x|^2.7 + |y|^2.7 over 1.29 times the radius it is given.
const float CORNER_POWER = 2.7;
const float CORNER_REACH = 0.29;
const half DARK_LINE = 0.32;
// How dark the line about glass is where it is drawn over what it cannot read.
const float SEEN_THROUGH_LINE = 0.13;
const half TINT_GLOW = 0.09;
const half TINT_SHINE = 0.38;
const half TINT_SHINE_OWN = 1.4;
const float LIFT_GLOW = 0.05;
const float RIM_REACH_DP = 2.0;

half luma(half3 c) {
    return dot(c, LUMA);
}

// The direction away from a rounded rectangle, and the signed distance to it.
float3 roundBox(float2 p, float4 rect, float4 radii) {
    float2 q = p - 0.5 * (rect.xy + rect.zw);
    float2 halves = 0.5 * (rect.zw - rect.xy);
    float2 side = float2(q.x < 0.0 ? -1.0 : 1.0, q.y < 0.0 ? -1.0 : 1.0);
    float r = q.x < 0.0 ? (q.y < 0.0 ? radii.x : radii.w) : (q.y < 0.0 ? radii.y : radii.z);
    // A corner with straight sides beside it runs into them; one that meets the next, as a capsule's does, is a circle.
    float runs = clamp((min(halves.x, halves.y) - r) / max(CORNER_REACH * r, EPSILON), 0.0, 1.0);
    r *= 1.0 + CORNER_REACH * runs;
    float2 d = abs(q) - halves + r;
    if (min(d.x, d.y) > 0.0) {
        if (runs == 0.0) {
            float away = length(d);
            return float3(side * d / max(away, EPSILON), away - r);
        }
        float bend = mix(2.0, CORNER_POWER, runs);
        float away = pow(pow(d.x, bend) + pow(d.y, bend), 1.0 / bend);
        float2 slope = pow(d / away, float2(bend - 1.0));
        float steep = length(slope);
        return float3(side * slope / steep, (away - r) / steep);
    }
    return d.x > d.y ? float3(side.x, 0.0, d.x - r) : float3(0.0, side.y, d.y - r);
}

// The union of two outlines, rounded where they come within k of each other, its direction blended as its distance is.
float3 joined(float3 a, float3 b, float k) {
    float h = max(k - abs(a.z - b.z), 0.0) / max(k, EPSILON);
    float3 near = a.z < b.z ? a : b;
    float3 far = a.z < b.z ? b : a;
    return float3(mix(near.xy, far.xy, 0.5 * h), near.z - h * h * k * 0.25);
}

// The signed distance from p to an isosceles wedge filling rect, its apex in the middle of the bottom edge for a positive
// apex and of the top edge for a negative one, its tip rounded by tip.
float wedgeBox(float2 p, float4 rect, float apex, float tip) {
    float2 q = float2(0.5 * (rect.z - rect.x), rect.w - rect.y);
    float2 d = float2(abs(p.x - 0.5 * (rect.x + rect.z)), apex > 0.0 ? rect.w - tip - p.y : p.y - rect.y - tip);
    float2 a = d - q * clamp(dot(d, q) / dot(q, q), 0.0, 1.0);
    float2 b = d - q * float2(clamp(d.x / q.x, 0.0, 1.0), 1.0);
    float k = -sign(q.y);
    float2 m = min(float2(dot(a, a), k * (d.x * q.y - d.y * q.x)), float2(dot(b, b), k * (d.y - q.y)));
    return -sqrt(m.x) * sign(m.y) - tip;
}

// A surface's outline: its rounded rectangle, turned as far as its wedge into a wedge.
float3 outlineOf(float2 p, float4 rect, float4 radii, float wedge) {
    float3 box = roundBox(p, rect, radii);
    if (!LIVE || wedge == 0.0) {
        return box;
    }
    float tip = WEDGE_TIP_DP * detail.y;
    float here = wedgeBox(p, rect, wedge, tip);
    float2 rises = float2(wedgeBox(p + float2(1.0, 0.0), rect, wedge, tip), wedgeBox(p + float2(0.0, 1.0), rect, wedge, tip)) - here;
    return mix(box, float3(rises, here), abs(wedge));
}

// How far in from a pixel at a depth inside the edge the backdrop it shows lies.
float foldAt(float depth, float2 bevel) {
    float across = 1.0 - depth / bevel.x;
    return bevel.y * (1.0 - sqrt(1.0 - across * across));
}

half3 pictureAt(float2 at) {
    half4 seen = content.eval(at);
    half3 rgb = LIVE && seeThrough > 0.5 ? seen.rgb / max(seen.a, 0.001) : seen.rgb;
    return rgb * half(1.0 - backdropDim);
}

half3 auraAt(float2 around) {
    return content.eval(clamp(aura.xy + around * aura.z, auraEdge.xy, auraEdge.zw)).rgb * half(1.0 - backdropDim);
}

half3 backdropAt(float2 p) {
    half3 seen = pictureAt(p);
    return aura.w > 0.0 ? mix(seen, auraAt(p), half(aura.w)) : seen;
}

// The colour c with its saturation scaled by saturation and its brightness by gain, as a press or a finger lights it.
half3 vividOf(half3 c, float saturation, float gain) {
    return mix(half3(luma(c)), c, half(saturation)) * half(gain);
}

// The backdrop about p blurred over two rings, of radius r and half of it turned between, its middle weighed twice, as a
// pressed surface softens it; one ring alone left ghosts of a sharp edge.
half3 softBackdropAt(float2 p, float r) {
    half3 sum = backdropAt(p) * 2.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        sum += backdropAt(p + float2(cos(a), sin(a)) * r);
        sum += backdropAt(p + float2(cos(a + 0.392699), sin(a + 0.392699)) * (0.5 * r));
    }
    return sum / 18.0;
}

// The mean luminance of the backdrop in a rectangle, read on a grid of three by three inside it.
half lumaUnder(float4 rect) {
    half sum = 0.0;
    for (int x = 0; x < 3; x++) {
        for (int y = 0; y < 3; y++) {
            sum += luma(backdropAt(mix(rect.xy, rect.zw, float2(0.25 + 0.25 * float(x), 0.25 + 0.25 * float(y)))));
        }
    }
    return sum / 9.0;
}

// What one pixel stands on: the outline it is nearest to, and what the surfaces holding it are doing.
struct Ground {
    float3 edge;
    float4 rect;
    float2 bevel;
    half4 picture;
    half4 aura;
    float turned;
    float lift;
    float glow;
    float white;
    float touched;
};

Ground groundAt(float2 coord) {
    Ground g;
    g.edge = float3(0.0, -1.0, FAR);
    g.rect = shapeRect[0];
    g.bevel = shapeBevel[0];
    g.picture = half4(shapePicture[0]);
    g.aura = half4(shapeAura[0]);
    g.turned = shapeState[0].w;
    g.lift = 0.0;
    g.glow = 0.0;
    g.white = 0.0;
    g.touched = 0.0;
    float closest = FAR;
    for (int i = 0; i < SURFACES; i++) {
        if (SURFACES == 1 || i < shapeCount) {
            float3 outline = outlineOf(coord, shapeRect[i], shapeRadii[i], shapeWedge[i]);
            g.edge = SURFACES == 1 ? outline : joined(g.edge, outline, blend);
            if (SURFACES > 1 && outline.z < closest) {
                closest = outline.z;
                g.rect = shapeRect[i];
                g.bevel = shapeBevel[i];
                g.picture = half4(shapePicture[i]);
                g.aura = half4(shapeAura[i]);
                g.turned = shapeState[i].w;
            }
            if (LIVE) {
                float4 state = shapeState[i];
                float within = 1.0 - smoothstep(-EDGE_FEATHER, EDGE_FEATHER, outline.z);
                g.lift = max(g.lift, state.x * within);
                g.glow = max(g.glow, state.y * within);
                g.white = max(g.white, state.z * state.y * within);
                if (shapeTouch[i].w > 0.0) {
                    float2 away = coord - shapeTouch[i].xy;
                    float sigma = shapeTouch[i].z;
                    g.touched += within * shapeTouch[i].w * exp(-dot(away, away) / (2.0 * sigma * sigma));
                }
                float4 look = pillLook[i];
                if (look.x > 0.0 && look.w > 0.0) {
                    float3 pill = roundBox(coord, pillRect[i], float4(look.z));
                    g.edge = joined(g.edge, pill, PILL_JOIN_DP * detail.y);
                    float pillLift = look.w * look.x * (1.0 - smoothstep(-EDGE_FEATHER, EDGE_FEATHER, pill.z));
                    g.lift = max(g.lift, pillLift);
                    g.glow = max(g.glow, pillLift);
                }
            }
        }
    }
    return g;
}

// How much of a pill covers a pixel.
float pillCover(float2 coord, float4 rect, float4 look) {
    return look.x > 0.0 ? clamp(0.5 - roundBox(coord, rect, float4(look.z)).z, 0.0, 1.0) * look.x : 0.0;
}

// Where a lifted pill, a lens of its own, sends the ray that would have landed at a point.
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

// The picture about a point under a pill, blurred, with its colours weighed by their luminance: the toned glass is what is
// blurred there, so what its tone is worked out of, the picture and its square, is.
void mistAt(float2 coord, float2 at, inout half3 x, inout half3 squared) {
    for (int i = 0; i < SURFACES; i++) {
        float covered = i < shapeCount ? pillCover(coord, pillRect[i], pillLook[i]) * (1.0 - pillLook[i].w) : 0.0;
        if (covered > 0.0) {
            half3 sum = half3(0.0);
            half3 squares = half3(0.0);
            for (int tap = 0; tap < 12; tap++) {
                float turn = float(tap) * (tap < 4 ? 1.570796 : 0.785398) + 0.392699;
                half3 near = pictureAt(at + float2(cos(turn), sin(turn)) * platterTone.w * (tap < 4 ? 0.75 : 1.65));
                sum += near;
                squares += near * luma(near);
            }
            x = mix(x, sum / 12.0, half(covered));
            squared = mix(squared, squares / 12.0, half(covered));
        }
    }
}

// The colour of still glass before its light, unclamped, and what a press sees through it.
half3 tonedAt(Ground g, half3 x, half3 squared, float2 around, out half3 seen) {
    half X = luma(x);
    half3 toned = x * g.picture.x - squared * g.picture.y + g.picture.z * X + g.aura.w;
    seen = x;
    if (aura.w > 0.0) {
        half3 h = auraAt(around);
        half H = luma(h);
        toned += x * (g.picture.w * H) + h * (g.aura.x - g.aura.y * H + g.picture.w * X) + g.aura.z * H;
        seen = mix(x, h, half(aura.w));
    }
    return toned;
}

// The light the rim catches at a depth inside the edge, given how squarely it faces the two lights.
float rimShine(float inside, float facing) {
    if (inside >= SHEEN_END_DP) {
        return 0.0;
    }
    float focused = facing * facing;
    focused *= focused;
    focused *= focused;
    float line = max(LINE_GAIN - LINE_FALL * inside, 0.0) * (1.0 - smoothstep(LINE_DP - 0.1, LINE_DP + 0.1, inside));
    return light.x * mix(focused, facing, LINE_SPREAD) * (line + SHEEN_GAIN * exp(-inside / SHEEN_DP));
}

// The glass under its pills, each a tone and a colour over it.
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

// The glass lit by a press, and by the finger on interactive glass.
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
    if (g.touched > 0.0) {
        if (touchLook.y > 0.0) {
            rgb = mix(rgb, clamp(vividOf(rgb, touchLook.z, touchLook.y), 0.0, 1.0), half(g.touched));
        }
        rgb = clamp(rgb + half(g.touched * touchLook.x), 0.0, 1.0);
    }
    return rgb;
}

half4 main(float2 coord) {
    float pixel = detail.y;
    Ground g = groundAt(coord);
    float d = g.edge.z;
    if (d > 1.0 + DARK_LINE_DP * pixel) {
        return half4(0.0);
    }
    float depth = max(-d, 0.0);
    float2 n = g.edge.xy / max(length(g.edge.xy), EPSILON);

    // Where the ray lands.
    float shift = depth < g.bevel.x ? foldAt(depth, g.bevel) * (1.0 + LIFT_REACH_GAIN * g.lift) : 0.0;
    float2 at = coord - n * shift;
    float2 around = coord;
    if (LIVE) {
        float zoomed = zoom * mix(1.0, pressZoom, g.glow);
        if (zoomed != 1.0 && d < 0.0) {
            float2 centre = 0.5 * (g.rect.xy + g.rect.zw);
            at = centre + (at - centre) * zoomed;
            around = centre + (around - centre) * zoomed;
        }
        at = throughPills(coord, at);
    }

    // The colour it brings back.
    half3 x = pictureAt(at);
    float spread = detail.x * abs(shift);
    if (spread > MIN_SPREAD_PX) {
        x = half3(pictureAt(at + n * spread).r, x.g, pictureAt(at - n * spread).b);
    }
    half3 squared = x * luma(x);
    if (LIVE && platterTone.w > 0.0) {
        mistAt(coord, at, x, squared);
    }
    half3 seen;
    half3 toned = tonedAt(g, x, squared, around, seen);

    // A tint covers the glass and brightens a little with what lies under it; the rim catches its light over the tint.
    half3 hue = half3(tint.rgb);
    half covers = half(tint.a);
    half3 rgb = mix(clamp(toned, 0.0, 1.0), hue + (1.0 - hue) * (TINT_GLOW * luma(seen)), covers);
    float facing = dot(n, light.yz);
    facing *= facing;
    float inside = depth / pixel;
    bool lit = pressLighten > 0.0 || g.white > 0.0 || g.touched > 0.0;
    float shine = rimShine(inside, facing) + (LIVE && !lit ? LIFT_GLOW * g.glow : 0.0);
    rgb += half(shine) * mix(half3(1.0), min(TINT_SHINE + TINT_SHINE_OWN * hue, 1.0), covers);
    half rim = half(1.0 - smoothstep(0.0, RIM_WIDTH_DP, inside));
    if (LIVE) {
        if (pressTintGlow > 1.0) {
            rgb = mix(rgb, clamp(rgb * half(pressTintGlow), 0.0, 1.0), half(g.glow) * covers);
        }
        rgb = answering(g, underPills(coord, rgb, g.turned), seen, at);
        if (rimGlow > 0.0 && rim > 0.0) {
            rgb = mix(rgb, clamp(backdropAt(coord + n * RIM_REACH_DP * pixel) * half(rimGlow), 0.0, 1.0), rim);
        }
    }
    rgb = clamp(mix(rgb, half3(1.0), rim * half(rimLight)), 0.0, 1.0);

    float alpha = clamp(0.5 - d, 0.0, 1.0);
    half dark = half(light.x * (1.0 - facing) * (1.0 - alpha) * clamp(0.5 - d + DARK_LINE_DP * pixel, 0.0, 1.0));
    if (LIVE && seeThrough > 0.5) {
        half body = half(alpha) * content.eval(at).a;
        // Where the content is clear the glass shows only its light: the shine and the rim's own light.
        half shown = (half(alpha) - body) * half(clamp(shine + float(rim) * rimLight + veil, 0.0, 1.0));
        return half4(rgb * body + shown, body + shown + dark * half(SEEN_THROUGH_LINE));
    }
    half3 outside = clamp(mix(toned, hue, covers) - DARK_LINE, 0.0, 1.0);
    return half4(rgb * half(alpha) + outside * dark, half(alpha) + dark);
}
"""
