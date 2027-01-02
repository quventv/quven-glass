package tv.quven.glass

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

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
 * @property adaptation When thin glass turns light over a bright backdrop and back, or `null` for glass that
 * never does.
 * @property tint The colour laid over the toned backdrop, by its alpha; [tinted] sets it at the material's own strength.
 * @property tintStrength How much of a tint [tinted] lays over the glass, from 0 to 1.
 * @property far The light the glass takes from the whole screen about it, or `null` for none.
 * @property tintFollows How far a tint follows the light about it, from 0, a flat fill, to 1, as Apple's tinted glass does.
 * @property brighten The share of white added to everything the glass shows, as clear glass lightens what it stands over.
 * @property thinFrost The blur of the backdrop under a surface whose shorter side is no longer than [thinSize].
 * @property backdropScale The resolution the backdrop is recorded and blurred at, as a share of the screen's, from 0.25
 * to 1; the outline, the fold and the rim are always drawn at full resolution.
 * @property lens The lens the glass makes of its edge, which bends the backdrop towards the rim.
 * @property dispersion The share of the bend by which red and blue part along the edge, from 0,
 * to 1.
 * @property rimShade How much light the rim of a lens takes at most, from 0 to 1, in the soft shade of its outline: under its upper edge inside the
 * lens and under its foot on the page.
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
 * brighter and untoned; 0 keeps the toned rim.
 * @property shadow The colour of the soft shadow under a Liquid Glass surface at its deepest, from [largeFrostSize]; smaller
 * glass, thinner, casts less of it.
 * @property shadowRadius The blur radius of the shadow from [largeFrostSize].
 * @property zoom How much smaller Liquid Glass shows what lies under its body: 1 shows it at its own size, and 1.25 a
 * fifth smaller.
 * @property backdropDim The share of black Liquid Glass sees laid over its backdrop before it tones it, from 0 to 1, as
 * glass standing over a dimmed screen reads the screen dimmed; its rim reads it dimmed too.
 * @property pressExpansion How far a pressed surface's longer side grows, the shorter growing in proportion, as Apple's
 * glass buttons grow under the finger; 0 leaves [pressGrowth] alone to swell it.
 * @property pressTintGlow How much brighter a tinted surface turns while pressed, as a prominent button lightens under the
 * finger; 1 keeps its tint.
 * @property rimLight The share of white the rim turns all the way round, from 0 to 1, as a glass button's rim catches the
 * light; 0 leaves the rim to [specular].
 * @property pressLighten How far a pressed surface turns towards white, the whole surface alike, as a multiple of the
 * mean luminance of what lies under it: barely over dark content, to
 * white over bright content; 0 leaves it to [pressGlow].
 * @property pressWhite The share of white a pressed surface turns towards at least, whatever lies under it, from 0 to 1, as
 * the items of Apple's tab bar light under the finger even over black; 0 leaves it to [pressLighten].
 * @property pressLight How much light a pressed surface adds everywhere, from 0 to 1, whatever gathers about the finger.
 * @property pressSaturation How saturated a pressed surface shows its backdrop as [pressGlow] lights it: 1 keeps its
 * colours, more deepens them, as Apple's glass buttons deepen what lies under them while they light.
 * @property pressZoom How much further from its centre a pressed surface reads its backdrop; 1 reads it where it lies.
 * @property pressBlur How much further a pressed surface blurs its backdrop as [pressGlow] lights it, as the radius it softens it over.
 * @property pressBrighten How much light a pressed surface adds to its backdrop as [pressGlow] lights it, from 0 to 1,
 * the same whatever lies under it, so it lights even over black, as Apple's glass buttons do.
 * @property touchLight How much white light gathers under the finger on interactive glass and follows it, at its middle,
 * from 0 to 1; 0 for glass that adds no white where it is touched.
 * @property touchLightSpread How far the light under the finger spreads, as a Gaussian's standard deviation.
 * @property touchGlow How much brighter interactive glass shows its own colours under the finger, at its middle, as a
 * factor; 0 for glass whose colours do not brighten where it is touched.
 * @property touchSaturation The saturation of the colours [touchGlow] brightens, 1 leaving it unchanged.
 * @property touchBySize How far the size of a piece changes what a press makes of it, from 0, the same on every piece, as on a menu, to 1, as on
 * interactive glass.
 * @property touchSpares How much less a light colour takes of the light under the finger, by its luminance, from 0 to 1.
 * @property touchDeepens How much deeper in its own colour the whole of a long piece turns as it lights, for the light it gains everywhere.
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
    val far: QuvenGlassFar? = null,
    val tintFollows: Float = 1f,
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
    val tabTone: QuvenGlassTone = QuvenGlassTone(lift = -0.0738f, depth = 0f, gain = 0.887f, saturation = 1.148f),
    val tabMist: Dp = 2.dp,
    val platterTone: QuvenGlassTone = QuvenGlassTone.None,
    val platterMist: Dp = 0.dp,
    val blursWithin: Boolean = false,
    val rim: QuvenGlassRim = QuvenGlassRim.Frosted,
    val rimShade: Float = 0f,
    val pressLight: Float = 0.05f,
    val touchSpares: Float = 0f,
    val touchDeepens: Float = 0f,
    val touchBySize: Float = 1f,
) {

    /**
     * Returns the blur under a surface whose shorter side is [shorterSide]: [thinFrost] up to [thinSize], [thickFrost]
     * at [thickFrostSize], [largeFrost] from [largeFrostSize], in proportion between. The haze alone goes on reaching farther: a panel
     * takes light from the farther about it the taller it stands.
     *
     * @param shorterSide The surface's shorter side, in pixels.
     * @param density The density the sizes are read at.
     * @return The blur.
     */
    internal fun frostFor(shorterSide: Float, density: Density): QuvenGlassFrost = with(density) {
        val thin = thinSize.toPx()
        val thick = thickFrostSize.toPx().coerceAtLeast(thin)
        val large = largeFrostSize.toPx().coerceAtLeast(thick)
        val frost = when {
            shorterSide <= thin -> thinFrost
            shorterSide < thick -> lerpFrost(thinFrost, thickFrost, (shorterSide - thin) / (thick - thin))
            shorterSide < large -> lerpFrost(thickFrost, largeFrost, (shorterSide - thick) / (large - thick))
            else -> largeFrost
        }
        val hazed = ((shorterSide - HazeStarts.toPx()) / (HazeWhole - HazeStarts).toPx()).coerceIn(0f, 1f)
        val haze = largeFrost.haze * hazed
        if (haze == 0f) frost.copy(haze = 0f) else frost.copy(haze = haze, farther = maxOf(frost.wide, shorterSide.toDp() * HazeReach))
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
                pressLight = 0f,
                touchGlow = TintTouchGlow,
                touchSaturation = TintTouchSaturation,
                touchLight = TintTouchLight,
                touchLightSpread = TintTouchSpread,
                touchSpares = TintTouchSpares,
                touchDeepens = TouchDeepens,
            )
        } else {
            litByTouch().copy(pressGrowth = 0f, pressExpansion = ButtonPressExpansion)
        }

    /**
     * Returns this material as a menu draws it: still lit by the press of the control it grows from, and lit by a finger as far about itself on a
     * short menu as on a tall one, as Apple's system menus are. Its tone and its blur are those of any glass of its size, and its rim catches less light.
     *
     * @return The menu's material.
     */
    public fun forMenus(): QuvenGlassStyle = copy(
        rim = panelRim().let { it.copy(onTablet = minOf(it.onTablet, MenuShareOnTablet)) },
        pressGlow = MenuPressGlow,
        touchGlow = MenuTouchGlow,
        touchSaturation = MenuTouchSaturation,
        touchLight = 0f,
        touchLightSpread = MenuTouchSpread,
        touchBySize = 0f,
    )

    /**
     * Returns this material as a panel that is no menu draws it, such as a popover: a menu's glass, with a brighter rim on a tablet.
     *
     * @return The panel's material.
     */
    internal fun forPanels(): QuvenGlassStyle = forMenus().copy(rim = panelRim())

    private fun panelRim(): QuvenGlassRim = rim.copy(shines = minOf(rim.shines, PanelShine))

    /**
     * Returns this material as a split view's sidebar draws it: blurring what lies around it so
     * deeply that the detail beside it glows in from its edge, its rim lit.
     *
     * @return The sidebar's material.
     */
    internal fun forSidebars(): QuvenGlassStyle = withBlur(SidebarBlur).copy(rimLight = SidebarRimLight)

    /**
     * Returns this material as a sidebar flush with the screen's edges draws it: a dark glass that keeps the hue of
     * what passes under it and little of its shapes, without a rim of light or a shadow.
     *
     * @return The sidebar's material.
     */
    internal fun forDockedSidebars(): QuvenGlassStyle =
        withFrost(DockedFrost).withTone(DockedTone).copy(far = DockedFar, specular = 0f, rimLight = 0f, shadow = Color.Transparent)

    /**
     * Returns this material as a sheet draws it: that of a panel over a dimmed screen, which alone among large glass takes none of the
     * light that lies farther about it.
     *
     * @return The material.
     */
    internal fun forSheets(): QuvenGlassStyle = overDimmedScreen().let { it.copy(largeFrost = it.largeFrost.copy(haze = 0f)) }

    // The finger's light on a panel over a dimmed screen.
    private fun overDimmedScreen(): QuvenGlassStyle = forPanels().dimmed(ScreenDim).copy(
        touchGlow = PanelTouchGlow,
        touchSaturation = PanelTouchSaturation,
        touchLight = PanelTouchLight,
        touchLightSpread = PanelTouchSpread,
    )

    /**
     * Returns this material as an alert draws it over the screen it dims, as Apple's alerts: a menu's glass, its rim
     * faintly lit.
     *
     * @return The alert's material.
     */
    internal fun forAlerts(): QuvenGlassStyle = overDimmedScreen().copy(rimLight = AlertRimLight)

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
    public fun interactive(): QuvenGlassStyle = forButtons().copy(touchPassesThrough = true)

    private fun litByTouch(): QuvenGlassStyle =
        copy(
            touchGlow = TouchGlow,
            touchSaturation = TouchSaturation,
            touchLight = TouchLightAdded,
            touchLightSpread = TouchSpread,
            touchDeepens = TouchDeepens,
            pressLight = 0f,
        )

    /**
     * Returns this material as a group of toolbar buttons draws it: it grows under the finger as a glass button does and
     * lights around the finger, even over black, as Apple's toolbar items do.
     *
     * @return The group's material.
     */
    internal fun forToolbarItems(): QuvenGlassStyle = forButtons().copy(touchLightSpread = ToolbarTouchSpread)

    /**
     * Returns this material as a pressable item of a tab bar draws it, such as its Search circle: it grows under the finger
     * and lights towards white even over black, as Apple's tab bar items do.
     *
     * @return The item's material.
     */
    internal fun forBarItems(): QuvenGlassStyle = copy(pressLight = 0f, pressWhite = BarItemPressWhite, pressGrowth = 0f, pressExpansion = BarItemPressExpansion)

    /**
     * Returns this material as a tab bar's track of options draws it: the whole track grows under the finger and lights
     * around it, and the chosen option stands on [tabPlatter], as Apple's tab bar does.
     *
     * @return The track's material.
     */
    internal fun forTracks(): QuvenGlassStyle = forTabBarContainers().litByTouch().copy(pressGrowth = 0f, pressExpansion = ButtonPressExpansion)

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
            // Clear glass takes the blur of its rim, where it bends most.
            thinFrost = QuvenGlassFrost.uniform(1.3.dp),
            thickFrost = QuvenGlassFrost.uniform(1.24.dp),
            largeFrost = QuvenGlassFrost.uniform(1.18.dp),
            thinSize = 36.dp,
            thickFrostSize = 100.dp,
            largeFrostSize = 170.dp,
        ).withTone(QuvenGlassTone.Clear)

        private const val BarItemPressWhite = 0.41f
        // The finger's light on a control.
        private const val TouchGlow = 2.11f
        private const val TouchSaturation = 1.664f
        private const val TouchLightAdded = 0.129f
        private val TouchSpread = 59.dp

        // The finger's light on a prominent button, by its tint.
        private const val TintTouchGlow = 1.588f
        private const val TintTouchSaturation = 1.826f
        private const val TintTouchLight = 0.148f
        private val TintTouchSpread = 55.dp
        private const val TintTouchSpares = 0.789f

        // The press of a long surface, tinted or plain.
        private const val TouchDeepens = 4f
        private val ToolbarTouchSpread = 43.dp
        private val BarItemPressExpansion = 9.dp
        private const val MenuPressGlow = 3.6f

        // The finger's light on a menu's row.
        private const val MenuTouchGlow = 1.59f
        private const val MenuTouchSaturation = 1.245f
        private val MenuTouchSpread = 90.dp

        // The finger's light on an alert and on a sheet.
        private const val PanelTouchGlow = 1.21f
        private const val PanelTouchSaturation = 1.13f
        private const val PanelTouchLight = 0.012f
        private val PanelTouchSpread = 95.dp
        private val ButtonPressExpansion = 16.dp

        // The light a sidebar takes from the screen around it.
        private val DockedFrost = QuvenGlassFrost(sharp = 6.dp, wide = 15.dp, share = 0.766f, colour = 0.755f, shade = 0f)
        private val DockedTone = QuvenGlassTone(lift = 0.13f, depth = 0f, gain = 0.303f, saturation = 0.458f)
        private val DockedFar = QuvenGlassFar(sigma = 100.dp, light = 0.055f, colour = 0.454f, sparing = 0.415f)
        private val SidebarBlur = 145.dp
        private const val SidebarRimLight = 0.2f
        private const val AlertRimLight = 0.03f

        // The rim of a panel, as a share of small glass's.
        private const val PanelShine = 0.86f

        // The rim of a menu on a tablet.
        private const val MenuShareOnTablet = 0.6f
    }
}

/**
 * Returns this material as glass over a screen dimmed by [dim] draws it, as the system's sheets and alerts do: it reads the screen dimmed.
 *
 * @param dim The share of black laid over the screen, from 0 to 1.
 * @return The material.
 */
internal fun QuvenGlassStyle.dimmed(dim: Float): QuvenGlassStyle = copy(backdropDim = dim)

/**
 * Returns this material as it clears: its bend leaves it first, with the first of its tone, then its own blur, for the sharp page of thin glass, and its
 * glow last.
 *
 * @param dull The share of its own blur left, from 0 to 1.
 * @param tone The share of its tone and of its shadow left, from 0 to 1, which its bend follows.
 * @param glow The share of its glow left, from 0 to 1.
 * @param bare How much of the page shows through it unblurred, from 0 to 1.
 * @param yields How far the page's bright details still give way to its glow, from 0 to 1.
 * @return The material.
 */
internal fun QuvenGlassStyle.cleared(dull: Float, tone: Float, glow: Float, bare: Float = 0f, yields: Float = glow * glow): QuvenGlassStyle {
    if (dull >= 1f && tone >= 1f && glow >= 1f && yields >= 1f && bare <= 0f) return this
    fun QuvenGlassFrost.left(): QuvenGlassFrost = glowing(glow, yields).copy(bare = bare)
    return copy(
        thinFrost = thinFrost.left(),
        thickFrost = lerpFrost(thinFrost, thickFrost, dull).left(),
        largeFrost = lerpFrost(thinFrost, largeFrost, dull).left(),
        thinTone = lerpTone(QuvenGlassTone.None, thinTone, tone),
        thickTone = lerpTone(QuvenGlassTone.None, thickTone, tone),
        largeTone = lerpTone(QuvenGlassTone.None, largeTone, tone),
        shadow = shadow.copy(alpha = shadow.alpha * tone),
    ).run {
        val comes = ((tone - EdgeComes) / (EdgeStands - EdgeComes)).coerceIn(0f, 1f)
        bending(lerp(EdgeLeft, 1f, comes), width = lerp(EdgeNarrowed, 1f, comes))
    }
}

/**
 * Returns this material bending the page less at its edge.
 *
 * @param share The share of its bend left, from 0 to 1.
 * @param width How wide the edge that bends it still is, as a share of its own.
 * @return The material.
 */
internal fun QuvenGlassStyle.bending(share: Float, width: Float = 1f): QuvenGlassStyle =
    if (share >= 1f && width >= 1f) this
    else copy(lens = with(lens) { copy(bevel = bevel * width, bevelShare = bevelShare * width, reach = reach * share, reachShare = reachShare * share) })

/** The share of its tone from which clearing glass begins to bend the page as it does at rest. */
private const val EdgeComes = 0.35f

/** The share of its tone from which it bends the page whole. */
private const val EdgeStands = 0.76f

/** The share of its bend thin glass has. */
private const val EdgeLeft = 0.25f

/** The share of its edge's width thin glass has. */
private const val EdgeNarrowed = 0.5f

/** The darkness of the screen behind a context menu's lifted control or an alert. */
internal const val ScreenDim = 0.48f

/** The shorter side past which glass takes in some haze, and the one from which it takes all of it. */
private val HazeStarts = 70.dp
private val HazeWhole = 140.dp

/** The reach of the haze, as a share of the glass's shorter side. */
private const val HazeReach = 0.4f
