package tv.quven.glass

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Describes the glass material: the frosted look every API level draws, and the Liquid Glass optics drawn over a live
 * backdrop from Android 13.
 *
 * Liquid Glass bends the backdrop towards the rim as a [lens] does, blurs it and tones it by the
 * surface's thickness: [thinTone] up to [thinSize], [thickTone] from [thickSize], [largeTone] from [largeSize], blended
 * between; where [adaptation] is given, thin glass over a bright backdrop turns to [lightTone]. A thin rim catches the
 * light. [Standard] is regular glass at Apple's default opacity; [withOpacity] takes another level of it.
 *
 * @property ground The colour under the frost of the static material, transparent where the surface stands on one of
 * its own.
 * @property trackTop The static material's frost at the surface's top.
 * @property trackBottom The static material's frost at the surface's foot.
 * @property rimTop The static material's rim at its top.
 * @property rimBottom The static material's rim at its foot.
 * @property pillTop The static pill's frost at its top.
 * @property pillBottom The static pill's frost at its foot.
 * @property pillRim The static pill's rim.
 * @property pillShadow The elevation of the static pill's shadow.
 * @property slideDamping The damping ratio of the spring the pill slides and the surface swells on.
 * @property slideStiffness The stiffness of the spring the pill slides and the surface swells on.
 * @property thinTone The tone of a surface whose shorter side is no longer than [thinSize].
 * @property thickTone The tone of a surface whose shorter side is no shorter than [thickSize].
 * @property thinSize The shorter side at and below which a surface is thin glass.
 * @property thickSize The shorter side at and above which a surface is thick glass.
 * @property lightTone The tone of thin glass turned light over a bright backdrop.
 * @property adaptation When thin glass turns light over a bright backdrop and back, or `null`, as Apple's glass in its
 * dark appearance never does since iOS 27.
 * @property tint The colour laid over the toned backdrop, by its alpha; [tinted] sets it at the material's own strength.
 * @property tintStrength How much of a tint [tinted] lays over the glass, from 0 to 1.
 * @property brighten The share of white added to everything the glass shows, as clear glass lightens what it stands over.
 * @property thinFrost The blur of the backdrop under a surface whose shorter side is no longer than [thinSize].
 * @property backdropScale The resolution the backdrop is recorded and blurred at, as a share of the screen's, from 0.25
 * to 1; the outline, the fold and the rim are always drawn at full resolution.
 * @property lens The lens the glass makes of its edge, which bends the backdrop towards the rim.
 * @property dispersion The share of the bend by which red and blue part along the edge, from 0, as Apple's glass since iOS 27,
 * to 1.
 * @property specular The strength of the light caught by the rim, 1 for regular glass: it brightens the rim where it faces the
 * light or turns its back on it, and draws a dark line outside it at the sides.
 * @property lightAngle The direction the rim's light comes from, in degrees clockwise from the top.
 * @property platter The colour of the pill marking the held option on Liquid Glass.
 * @property lightPlatter The colour of that pill on glass turned light.
 * @property tabPlatter A colour over the pill marking the chosen tab of a tab bar, which [tabTone] draws.
 * @property pressGrowth The share of its shorter side by which a pressed surface swells.
 * @property pressGlow How brightly a pressed surface lights its backdrop: fully pressed, the glass shows the backdrop
 * this many times brighter and untoned, as a glass button lights under the finger; 0 keeps the toned glass.
 * @property rimGlow How brightly the rim shows what lies just outside the glass: the backdrop there, this many times
 * brighter and untoned, as the rim of a system menu shows it; 0 keeps the toned rim.
 * @property shadow The colour of the soft shadow under a Liquid Glass surface at its deepest, from [largeFrostSize]; smaller
 * glass, thinner, casts less of it.
 * @property shadowRadius The blur radius of the shadow from [largeFrostSize].
 * @property zoom How much smaller Liquid Glass shows what lies under its body: 1 shows it at its own size, and 1.25 a
 * fifth smaller, as the lens a control's thumb lifts into shows its track.
 * @property backdropDim The share of black Liquid Glass sees laid over its backdrop before it tones it, from 0 to 1, as
 * glass standing over a dimmed screen reads the screen dimmed; its rim reads it dimmed too.
 * @property pressExpansion How far a pressed surface's longer side grows, the shorter growing in proportion, as Apple's
 * glass buttons grow under the finger; 0 leaves [pressGrowth] alone to swell it.
 * @property pressTintGlow How much brighter a tinted surface turns while pressed, as a prominent button lightens under the
 * finger; 1 keeps its tint.
 * @property rimLight The share of white the rim turns all the way round, from 0 to 1, as a glass button's rim catches the
 * light; 0 leaves the rim to [specular].
 * @property pressLighten How far a pressed surface turns towards white, the whole surface alike, as a multiple of the
 * mean luminance of what lies under it, as Apple's glass buttons lighten under the finger: barely over dark content, to
 * white over bright content; 0 leaves it to [pressGlow].
 * @property pressWhite The share of white a pressed surface turns towards at least, whatever lies under it, from 0 to 1, as
 * the items of Apple's tab bar light under the finger even over black; 0 leaves it to [pressLighten].
 * @property pressSaturation How saturated a pressed surface shows its backdrop as [pressGlow] lights it: 1 keeps its
 * colours, more deepens them, as Apple's glass buttons deepen what lies under them while they light.
 * @property pressZoom How much further from its centre a pressed surface reads its backdrop, as Apple's glass buttons
 * show more of what lies around them while they swell; 1 reads it where it lies.
 * @property pressBlur How much further a pressed surface blurs its backdrop as [pressGlow] lights it, as the radius it
 * softens it over, as Apple's glass buttons soften what lies under them while they light.
 * @property pressBrighten How much light a pressed surface adds to its backdrop as [pressGlow] lights it, from 0 to 1,
 * the same whatever lies under it, so it lights even over black, as Apple's glass buttons do.
 * @property touchLight How much white light gathers under the finger on interactive glass and follows it, at its middle,
 * from 0 to 1; 0 for glass that adds no white where it is touched.
 * @property touchLightSpread How far the light under the finger spreads, as a Gaussian's standard deviation.
 * @property touchGlow How much brighter interactive glass shows its own colours under the finger, at its middle, as a
 * factor; 0 for glass whose colours do not brighten where it is touched.
 * @property touchSaturation The saturation of the colours [touchGlow] brightens, 1 leaving it unchanged.
 * @property touchPassesThrough Whether a press on glass that lights under the finger also reaches what lies under it, as
 * on Apple's interactive glass holding no controls of its own; `false` keeps the press for what stands on the glass.
 * @property thickFrost The blur under a surface whose shorter side is [thickFrostSize]; between [thinSize] and it the
 * blur passes from [thinFrost] in proportion, as Apple's glass frosts more deeply the larger it stands.
 * @property thickFrostSize The shorter side at which a surface takes [thickFrost].
 * @property largeFrost The blur under a surface whose shorter side is at least [largeFrostSize], passing from
 * [thickFrost] in proportion from [thickFrostSize].
 * @property largeFrostSize The shorter side from which a surface takes [largeFrost].
 * @property largeTone The tone of a surface whose shorter side is no shorter than [largeSize], as a panel, a sheet or a
 * sidebar, which Apple's glass veils more deeply than a bar.
 * @property largeFromSize The shorter side from which thick glass begins to turn into large glass.
 * @property largeSize The shorter side at and above which a surface is large glass.
 * @property tabTone What the pill marking the chosen tab of a tab bar makes of the glass under it: Apple's darkens it and deepens
 * its colours. [tabPlatter] lies over it.
 * @property tabMist How far that pill blurs the glass under it, as a standard deviation.
 * @property platterTone What the pill marking the held option makes of the glass under it; [QuvenGlassTone.None] leaves it.
 * @property platterMist How far that pill blurs the glass under it, as a standard deviation.
 * @property blursWithin Whether the blur of [thinFrost], [thickFrost] and [largeFrost] sees the backdrop within the surface's own
 * bounds alone, as the material under Apple's page control does, rather than what lies around it as well.
 * @property rim The colour of the light at the rim.
 */
@Immutable
public data class QuvenGlassStyle(
    val ground: Color = Color.Transparent,
    val trackTop: Color = Color(0x29FFFFFF),
    val trackBottom: Color = Color(0x0DFFFFFF),
    val rimTop: Color = Color(0x4DFFFFFF),
    val rimBottom: Color = Color(0x12FFFFFF),
    val pillTop: Color = Color(0x52FFFFFF),
    val pillBottom: Color = Color(0x24FFFFFF),
    val pillRim: Color = Color(0x66FFFFFF),
    val pillShadow: Dp = 8.dp,
    val slideDamping: Float = 0.62f,
    val slideStiffness: Float = 520f,
    val thinTone: QuvenGlassTone = QuvenGlassTone.Thin,
    val thickTone: QuvenGlassTone = QuvenGlassTone.Thick,
    val thinSize: Dp = 62.dp,
    val thickSize: Dp = 70.dp,
    val lightTone: QuvenGlassTone = QuvenGlassTone.Light,
    val adaptation: QuvenGlassAdaptation? = null,
    val tint: Color = Color.Transparent,
    val tintStrength: Float = 1f,
    val brighten: Float = 0f,
    val thinFrost: QuvenGlassFrost = GlassOpacityLevels[1].thinFrost,
    val backdropScale: Float = 0.5f,
    val lens: QuvenGlassLens = QuvenGlassLens(),
    val dispersion: Float = 0f,
    val specular: Float = 1f,
    val lightAngle: Float = 0f,
    val platter: Color = Color(0x1CFFFFFF),
    val lightPlatter: Color = Color(0x12000000),
    val tabPlatter: Color = Color.Transparent,
    val pressGrowth: Float = 0.12f,
    val pressGlow: Float = 0f,
    val rimGlow: Float = 0f,
    val shadow: Color = Color(0x2B000000),
    val shadowRadius: Dp = 27.4.dp,
    val zoom: Float = 1f,
    val backdropDim: Float = 0f,
    val pressExpansion: Dp = 0.dp,
    val pressTintGlow: Float = 1f,
    val rimLight: Float = 0f,
    val pressLighten: Float = 0f,
    val pressWhite: Float = 0f,
    val pressSaturation: Float = 1f,
    val pressZoom: Float = 1f,
    val pressBlur: Dp = 0.dp,
    val pressBrighten: Float = 0f,
    val touchLight: Float = 0f,
    val touchLightSpread: Dp = 95.dp,
    val touchGlow: Float = 0f,
    val touchSaturation: Float = 1f,
    val touchPassesThrough: Boolean = false,
    val thickFrost: QuvenGlassFrost = GlassOpacityLevels[1].thickFrost,
    val thickFrostSize: Dp = 100.dp,
    val largeFrost: QuvenGlassFrost = GlassOpacityLevels[1].largeFrost,
    val largeFrostSize: Dp = 170.dp,
    val largeTone: QuvenGlassTone = QuvenGlassTone.Large,
    val largeFromSize: Dp = 70.dp,
    val largeSize: Dp = 102.dp,
    // Measured on the system's tab bar on an iPhone with iOS 27, over pictures and flat colours, within 2 levels of 255.
    val tabTone: QuvenGlassTone = QuvenGlassTone(lift = -0.0738f, depth = 0f, gain = 0.887f, saturation = 1.148f),
    val tabMist: Dp = 2.dp,
    val platterTone: QuvenGlassTone = QuvenGlassTone.None,
    val platterMist: Dp = 0.dp,
    val blursWithin: Boolean = false,
    val rim: QuvenGlassRim = QuvenGlassRim.Frosted,
) {

    /**
     * Returns the blur under a surface whose shorter side is [shorterSide]: [thinFrost] up to [thinSize], [thickFrost]
     * at [thickFrostSize], [largeFrost] from [largeFrostSize], in proportion between.
     *
     * @param shorterSide The surface's shorter side, in pixels.
     * @param density The density the sizes are read at.
     * @return The blur.
     */
    internal fun frostFor(shorterSide: Float, density: Density): QuvenGlassFrost = with(density) {
        val thin = thinSize.toPx()
        val thick = thickFrostSize.toPx().coerceAtLeast(thin)
        val large = largeFrostSize.toPx().coerceAtLeast(thick)
        when {
            shorterSide <= thin -> thinFrost
            shorterSide < thick -> lerpFrost(thinFrost, thickFrost, (shorterSide - thin) / (thick - thin))
            shorterSide < large -> lerpFrost(thickFrost, largeFrost, (shorterSide - thick) / (large - thick))
            else -> largeFrost
        }
    }

    /**
     * Returns this material as glass of one blur and one tone at every size, for a surface whose content has to be read whatever passes under
     * it: a deeper blur and a lower [QuvenGlassTone.gain] than the material's own hold a page of text back.
     *
     * @param blur The standard deviation of the blur, or 0 for glass that does not blur.
     * @param tone The tone.
     * @return The material.
     */
    public fun clouded(blur: Dp, tone: QuvenGlassTone): QuvenGlassStyle = withBlur(blur).withTone(tone)

    /**
     * Returns this material blurring the backdrop by [sigma] whatever its size.
     *
     * @param sigma The standard deviation of the blur.
     * @return The material.
     */
    internal fun withBlur(sigma: Dp): QuvenGlassStyle = withFrost(QuvenGlassFrost.uniform(sigma))

    /**
     * Returns this material making the same of the backdrop's colours at every size, turned light or not.
     *
     * @param tone What it makes of them.
     * @return The material.
     */
    internal fun withTone(tone: QuvenGlassTone): QuvenGlassStyle = copy(thinTone = tone, thickTone = tone, largeTone = tone, lightTone = tone)

    /**
     * Returns this material blurring the backdrop alike at every size.
     *
     * @param frost The blur.
     * @return The material.
     */
    internal fun withFrost(frost: QuvenGlassFrost): QuvenGlassStyle = copy(thinFrost = frost, thickFrost = frost, largeFrost = frost)

    /**
     * Returns this material at [opacity] of Apple's Liquid Glass opacity, from 0, fully translucent, to 1, fully opaque;
     * [Standard] is 0.5, Apple's default. It replaces the tones and blurs of thin, thick and large glass.
     *
     * @param opacity The level, from 0 to 1.
     * @return The material.
     */
    public fun withOpacity(opacity: Float): QuvenGlassStyle {
        val level = glassOpacityAt(opacity)
        return copy(
            thinTone = level.thinTone,
            thickTone = level.thickTone,
            largeTone = level.largeTone,
            thinFrost = level.thinFrost,
            thickFrost = level.thickFrost,
            largeFrost = level.largeFrost,
        )
    }

    /**
     * Returns the spring the pill slides on between options: quick, passing its place a little before it settles.
     *
     * @param T The type of the animated value.
     * @return The spring.
     */
    public fun <T> slideSpring(): SpringSpec<T> = spring(dampingRatio = slideDamping, stiffness = slideStiffness)

    /**
     * Returns this material tinted with [color], as Apple's glass takes a tint: opaque on regular glass, letting a
     * fifth of the backdrop through on clear glass.
     *
     * @param color The tint; its own alpha is replaced by the material's [tintStrength].
     * @return The tinted material.
     */
    public fun tinted(color: Color): QuvenGlassStyle = copy(tint = color.copy(alpha = tintStrength))

    /**
     * Returns this material as a glass button draws it, as Apple's glass buttons answer the finger: the button grows,
     * plain glass lights what lies under and around it, deepening its colours, and a prominent button, given a [tint],
     * lightens its tint.
     *
     * @param tint The tint of a prominent button, or [Color.Unspecified] for plain glass.
     * @return The button's material.
     */
    public fun forButtons(tint: Color = Color.Unspecified): QuvenGlassStyle =
        if (tint.isSpecified) {
            // A prominent button covers its glass whole with the tint.
            copy(
                tint = tint.copy(alpha = 1f),
                pressGrowth = 0f,
                pressExpansion = ButtonPressExpansion,
                pressTintGlow = ButtonTintGlow,
            )
        } else {
            copy(
                pressGlow = ButtonPressGlow,
                pressSaturation = ButtonPressSaturation,
                pressZoom = ButtonPressZoom,
                pressBlur = ButtonPressBlur,
                pressBrighten = ButtonPressBrighten,
                pressGrowth = 0f,
                pressExpansion = ButtonPressExpansion,
            )
        }

    /**
     * Returns this material as a menu draws it: its rim lit by what lies just outside it, and still lit by the press of
     * the control it grows from, as Apple's system menus are. Its tone and blur are those of its size.
     *
     * @return The menu's material.
     */
    public fun forMenus(): QuvenGlassStyle = copy(pressGlow = MenuPressGlow, rimGlow = MenuRimGlow)

    /**
     * Returns this material as a split view's sidebar draws it, as iPadOS draws its own: blurring what lies around it so
     * deeply that the detail beside it glows in from its edge, its rim lit.
     *
     * @return The sidebar's material.
     */
    internal fun forSidebars(): QuvenGlassStyle = withBlur(SidebarBlur).copy(rimLight = SidebarRimLight)

    /**
     * Returns this material as an alert draws it over the screen it dims, as Apple's alerts: a menu's glass, its rim
     * faintly lit.
     *
     * @return The alert's material.
     */
    internal fun forAlerts(): QuvenGlassStyle = forMenus().dimmed(ScreenDim).copy(rimLight = AlertRimLight)

    /** Gets whether this material lights under the finger, which makes its glass follow the finger. */
    internal val followsFinger: Boolean
        get() = touchLight > 0f || touchGlow > 0f

    /**
     * Returns this material as interactive glass draws it, for glass holding no controls of its own: its colours brighten
     * under the finger and the light follows it, while the press still reaches what lies under the glass, so a drag across
     * it scrolls what it stands over, as on Apple's interactive glass.
     *
     * @return The interactive material.
     */
    public fun interactive(): QuvenGlassStyle = copy(
        touchGlow = InteractiveTouchGlow,
        touchSaturation = InteractiveTouchSaturation,
        touchLightSpread = InteractiveTouchSpread,
        touchPassesThrough = true,
    )

    /**
     * Returns this material as a group of toolbar buttons draws it: it grows under the finger as a glass button does and
     * lights towards white around the finger even over black, as Apple's toolbar items do.
     *
     * @return The group's material.
     */
    internal fun forToolbarItems(): QuvenGlassStyle =
        forButtons().copy(pressGlow = 0f, pressWhite = ToolbarPressWhite, touchLight = ToolbarTouchLight, touchLightSpread = ToolbarTouchSpread)

    /**
     * Returns this material as a pressable item of a tab bar draws it, such as its Search circle: it grows under the finger
     * and lights towards white even over black, as Apple's tab bar items do.
     *
     * @return The item's material.
     */
    internal fun forBarItems(): QuvenGlassStyle = copy(pressWhite = BarItemPressWhite, pressGrowth = 0f, pressExpansion = BarItemPressExpansion)

    /**
     * Returns this material as a tab bar's track of options draws it: the whole track grows under the finger and lights
     * around it, and the chosen option stands on [tabPlatter], as Apple's tab bar does.
     *
     * @return The track's material.
     */
    internal fun forTracks(): QuvenGlassStyle = copy(
        pressGrowth = 0f,
        pressExpansion = TrackPressExpansion,
        touchLight = TrackTouchLight,
        touchLightSpread = TrackTouchSpread,
        platter = tabPlatter,
        platterTone = tabTone,
        platterMist = tabMist,
    )

    /**
     * Returns this material as a container holding a tab bar draws it. One program draws every surface of a container, so
     * the pill of the tabs takes its colour from the container's material.
     *
     * @return The container's material.
     */
    internal fun forTabBarContainers(): QuvenGlassStyle = copy(platter = tabPlatter, platterTone = tabTone, platterMist = tabMist)

    /**
     * Returns this material with its growth under the finger left out where motion is reduced, so a press only lights it.
     *
     * @param reduceMotion Whether motion is reduced.
     * @return This material, or this material without its growth.
     */
    internal fun growingUnless(reduceMotion: Boolean): QuvenGlassStyle =
        if (reduceMotion && (pressExpansion != 0.dp || pressGrowth != 0f)) copy(pressExpansion = 0.dp, pressGrowth = 0f) else this

    public companion object {
        /**
         * Gets the material of a surface standing over content of its own: Apple's regular glass in its dark appearance, at
         * the default opacity.
         */
        public val Standard: QuvenGlassStyle = QuvenGlassStyle()

        /**
         * Gets Apple's clear glass: a deeper lens than [Standard]'s, a light lift and a trace of blur, with neither its tone, its aura
         * nor its shadow, for glass standing over bright media.
         */
        public val Clear: QuvenGlassStyle = QuvenGlassStyle(
            tintStrength = 0.8f,
            lens = QuvenGlassLens(bevelShare = 0.36f, reachShare = 0.65f),
            shadow = Color.Transparent,
            specular = 1.67f,
            rim = QuvenGlassRim.Clear,
            // Clear glass blurs less the larger it is: from its middle, where every size reads 1.38 dp, the blur falls towards the rim, and farther on
            // a large piece. One blur serves a surface, so it takes what its rim, where the glass bends most, reads.
            thinFrost = QuvenGlassFrost.uniform(1.3.dp),
            thickFrost = QuvenGlassFrost.uniform(1.24.dp),
            largeFrost = QuvenGlassFrost.uniform(1.18.dp),
            thinSize = 36.dp,
            thickFrostSize = 100.dp,
            largeFrostSize = 170.dp,
        ).withTone(QuvenGlassTone.Clear)

        private const val BarItemPressWhite = 0.41f
        // Measured on an iPad's interactive glass: its colours 1.45 times as bright and 1.2 times as saturated under the
        // finger, falling as a Gaussian of 90 pt.
        private const val InteractiveTouchGlow = 1.45f
        private const val InteractiveTouchSaturation = 1.2f
        private val InteractiveTouchSpread = 90.dp
        private const val ToolbarTouchLight = 0.5f
        private const val ToolbarPressWhite = 0.11f
        private val ToolbarTouchSpread = 45.dp
        private val BarItemPressExpansion = 9.dp
        // Measured on the system's tab bar on an iPad: the track grows 17.5 pt along its length under the finger, which 16
        // asked of ours draw with the rim; it lights 35 levels over black there, falling as a Gaussian of about 104 pt.
        private val TrackPressExpansion = 16.dp
        private const val TrackTouchLight = 0.137f
        private val TrackTouchSpread = 104.dp
        private const val MenuPressGlow = 3.6f
        private const val ButtonTintGlow = 1.15f
        // Read on an iPhone with iOS 27 over black, greys, red and blue: a light of its own, the same over any of them.
        private const val ButtonPressGlow = 1.88f
        private const val ButtonPressSaturation = 1.96f
        private const val ButtonPressZoom = 1f
        private val ButtonPressBlur = 8.dp
        private const val ButtonPressBrighten = 0.373f
        private val ButtonPressExpansion = 16.dp
        private const val MenuRimGlow = 1.7f

        // Measured on a split view's sidebar on an iPad: what lies around it blurs by σ about 145 pt.
        private val SidebarBlur = 145.dp
        private const val SidebarRimLight = 0.2f
        private const val AlertRimLight = 0.06f
    }
}

/**
 * Returns this material as glass over a screen dimmed by [dim] draws it: it reads the screen dimmed, and its rim shows
 * the dimmed screen beyond it [DimmedRimGlow] times brighter, as the system's menus and alerts do over the screen they
 * dim.
 *
 * @param dim The share of black laid over the screen, from 0 to 1.
 * @return The material.
 */
internal fun QuvenGlassStyle.dimmed(dim: Float): QuvenGlassStyle = copy(backdropDim = dim, rimGlow = DimmedRimGlow)

/** How dark the screen turns behind a context menu's lifted control or an alert, as measured on the system's. */
internal const val ScreenDim = 0.48f

/** How much brighter the rim of glass over a dimmed screen shows the screen beyond it, as measured on the system's. */
private const val DimmedRimGlow = 1.2f
