package tv.quven.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import kotlin.math.cos
import kotlin.math.sin

/**
 * A pill drawn inside a glass surface: the platter under the held option, which turns into a lens while it moves or
 * is pressed.
 *
 * @property rect The pill's rectangle, in the coordinates of the node that draws the surface.
 * @property radius The radius of the pill's corners.
 * @property alpha The pill's opacity, from 0 to 1.
 * @property lens How far the pill acts as a lens, from 0 to 1.
 * @property lift How far the pill is pressed, from 0 to 1; a pressed pill joins its surface's outline and may swell
 * past it.
 * @property light The share left of the light a finger gathered on the surface, which the pill keeps inside it, or `null` where that light lies
 * all over the surface.
 */
internal data class GlassPill(
    val rect: Rect,
    val radius: Float,
    val alpha: Float,
    val lens: Float,
    val lift: Float,
    val light: Float? = null,
) {

    /**
     * Returns this pill moved by [offset].
     *
     * @param offset The distance to move by.
     * @return The moved pill.
     */
    fun translate(offset: Offset): GlassPill = copy(rect = rect.translate(offset))

    /**
     * Returns this pill as it stands once everything about it has grown from the origin.
     *
     * @param scale How many times larger it stands.
     * @return The grown pill.
     */
    fun scaledFromOrigin(scale: Float): GlassPill =
        copy(rect = Rect(rect.topLeft * scale, rect.size * scale), radius = radius * scale)
}

/**
 * Represents one surface of a glass layer.
 *
 * @property form The surface's form, already swollen by its press.
 * @property glow How brightly the surface lights under the finger, from 0 to 1; as far as it is pressed unless a press
 * lights it on a timing of its own.
 * @property pill The pill inside the surface, or `null` for none.
 * @property light How light the surface has turned, from 0 to 1.
 * @property white The share of white the surface turns towards at least while lit, its material's
 * [QuvenGlassStyle.pressWhite].
 * @property touch The light a finger gathers on the surface, in the layer's pixels.
 * @property live Whether the surface may be pressed, touched or lifted, or holds a pill.
 * @property restSide The surface's shorter side before its press grew it, in pixels, which its edge and its blur keep: Apple's glass grows without
 * thickening.
 */
internal data class GlassSurface(
    val form: GlassForm,
    val glow: Float,
    val pill: GlassPill?,
    val light: Float = 0f,
    val white: Float = 0f,
    val touch: TouchLight = TouchLight.None,
    val live: Boolean = true,
    val restSide: Float = form.rect.minDimension,
) {

    /**
     * Returns this surface as it stands once everything about it has grown from the origin.
     *
     * @param scale How many times larger it stands.
     * @return The grown surface.
     */
    fun scaledFromOrigin(scale: Float): GlassSurface = copy(
        form = form.scaled(scale).translate(form.rect.center * (scale - 1f)),
        pill = pill?.scaledFromOrigin(scale),
        touch = touch.scaledFromOrigin(scale),
        restSide = restSide * scale,
    )
}

/**
 * A light gathered under a finger on a glass surface.
 *
 * @property at Where the finger is.
 * @property sigma How far the light spreads, as a Gaussian's standard deviation; 0 for none.
 * @property shine What the light adds, as far as it has gathered.
 */
internal data class TouchLight(val at: Offset, val sigma: Float, val shine: PressShine) {

    /**
     * Returns this light moved by [offset].
     *
     * @param offset The distance to move by.
     * @return The moved light.
     */
    fun translate(offset: Offset): TouchLight = copy(at = at + offset)

    /**
     * Returns this light as it stands once everything about it has grown from the origin.
     *
     * @param scale How many times larger it stands.
     * @return The grown light.
     */
    fun scaledFromOrigin(scale: Float): TouchLight = copy(at = at * scale, sigma = sigma * scale)

    companion object {
        /** Gets the light of a surface no finger touches. */
        val None: TouchLight = TouchLight(Offset.Zero, 0f, PressShine.None)
    }
}

/**
 * Represents the place of a blur of the backdrop beside the picture in a recorded layer.
 *
 * @property origin Where the picture's own origin falls in the blur, in the layer.
 * @property bounds The part of the layer the blur fills.
 * @property scale The blur's size as a share of the picture's.
 */
internal class BlurShelf(val origin: Offset, val bounds: Rect, val scale: Float) {

    companion object {
        /** Gets the shelf of a blur that is not kept. */
        val None: BlurShelf = BlurShelf(Offset.Zero, Rect.Zero, 1f)
    }
}

/**
 * The blurs of its backdrop a recorded layer keeps.
 *
 * @property glow The aura.
 * @property haze The light of what lies farther about large glass, or [BlurShelf.None] for glass that takes none.
 * @property far The light of the whole screen, or [BlurShelf.None] for a material that takes none.
 * @property share How much of the aura a press sees through the glass, from 0 to 1.
 * @property hazes How much of its haze the glass takes, from 0 to 1.
 */
internal class GlassAura(val glow: BlurShelf, val haze: BlurShelf, val far: BlurShelf, val share: Float, val hazes: Float) {

    /** Gets how much of the layer the blurs fill, from its start corner. */
    val extent: Size
        get() = listOf(glow, haze, far).let { shelves -> Size(shelves.maxOf { it.bounds.right }, shelves.maxOf { it.bounds.bottom }) }

    companion object {
        /** Gets the aura of glass that shows none. */
        val None: GlassAura = GlassAura(BlurShelf.None, BlurShelf.None, BlurShelf.None, share = 0f, hazes = 0f)
    }
}

/**
 * Represents one form of the Liquid Glass program, bound to a [QuvenGlassStyle] and a set of [GlassSurface]s.
 *
 * @param form The form.
 */
@RequiresApi(33)
internal class LiquidGlassShader private constructor(form: LiquidGlassForm) {

    private val shader = RuntimeShader(form.source)
    private val rects = FloatArray(LiquidGlassUniform.ShapeRect.floats)
    private val radii = FloatArray(LiquidGlassUniform.ShapeRadii.floats)
    private val bevels = FloatArray(LiquidGlassUniform.ShapeBevel.floats)
    private val pictures = FloatArray(LiquidGlassUniform.ShapePicture.floats)
    private val auras = FloatArray(LiquidGlassUniform.ShapeAura.floats)
    private val yields = FloatArray(LiquidGlassUniform.ShapeYield.floats)
    private val states = FloatArray(LiquidGlassUniform.ShapeState.floats)
    private val touches = FloatArray(LiquidGlassUniform.ShapeTouch.floats)
    private val shines = FloatArray(LiquidGlassUniform.ShapeShine.floats)
    private val pillRects = FloatArray(LiquidGlassUniform.PillRect.floats)
    private val pillLooks = FloatArray(LiquidGlassUniform.PillLook.floats)
    private val pillLights = FloatArray(LiquidGlassUniform.PillLight.floats)

    /**
     * Returns the effect that turns the backdrop recorded under [surfaces] into Liquid Glass.
     *
     * @param surfaces The surfaces, in the coordinates of the recorded layer; past [MaxGlassSurfaces] they are ignored.
     * @param style The material.
     * @param blend The distance over which two surfaces join, in pixels.
     * @param density The density the material's sizes are read at.
     * @param aura Where the recorded layer keeps the wide blur.
     * @param seeThrough Whether the backdrop's own alpha holds, letting what lies under the glass show where the backdrop
     * has no content.
     * @param screen The screen it is drawn on.
     * @return The glass program, reading the backdrop the renderer has recorded.
     */
    fun effect(
        surfaces: List<GlassSurface>,
        style: QuvenGlassStyle,
        blend: Float,
        density: Density,
        aura: GlassAura,
        seeThrough: Boolean = false,
        screen: GlassScreen = GlassScreen(),
    ): RenderEffect {
        val count = minOf(surfaces.size, MaxGlassSurfaces)
        pillLooks.fill(0f)
        pillLights.fill(LightAnywhere)
        val largest = surfaces.maxOf(GlassSurface::restSide)
        for (index in 0 until count) bind(index * 4, index, surfaces[index], largest, style, density)
        bindSurfaces(count, blend)
        bindBackdrop(aura, style, seeThrough)
        bindMaterial(style, density.density, screen)
        bindPress(style, density.density)
        return RenderEffect.createRuntimeShaderEffect(shader, LiquidGlassContent)
    }

    private fun bindSurfaces(count: Int, blend: Float) = with(shader) {
        setFloatUniform(LiquidGlassUniform.ShapeRect.uniform, rects)
        setFloatUniform(LiquidGlassUniform.ShapeRadii.uniform, radii)
        setFloatUniform(LiquidGlassUniform.ShapeBevel.uniform, bevels)
        setFloatUniform(LiquidGlassUniform.ShapePicture.uniform, pictures)
        setFloatUniform(LiquidGlassUniform.ShapeAura.uniform, auras)
        setFloatUniform(LiquidGlassUniform.ShapeYield.uniform, yields)
        setFloatUniform(LiquidGlassUniform.ShapeState.uniform, states)
        setFloatUniform(LiquidGlassUniform.ShapeTouch.uniform, touches)
        setFloatUniform(LiquidGlassUniform.ShapeShine.uniform, shines)
        setFloatUniform(LiquidGlassUniform.PillRect.uniform, pillRects)
        setFloatUniform(LiquidGlassUniform.PillLook.uniform, pillLooks)
        setFloatUniform(LiquidGlassUniform.PillLight.uniform, pillLights)
        setIntUniform(LiquidGlassUniform.ShapeCount.uniform, count)
        setFloatUniform(LiquidGlassUniform.Blend.uniform, blend)
    }

    private fun bindBackdrop(aura: GlassAura, style: QuvenGlassStyle, seeThrough: Boolean) = with(shader) {
        bindShelf(LiquidGlassUniform.Aura, LiquidGlassUniform.AuraEdge, aura.glow, aura.share)
        bindShelf(LiquidGlassUniform.Haze, LiquidGlassUniform.HazeEdge, aura.haze, GlassHaze.Sparing)
        setFloatUniform(LiquidGlassUniform.HazeLook.uniform, GlassHaze.Light * aura.hazes, GlassHaze.Colour * aura.hazes)
        val far = style.far.takeIf { aura.far !== BlurShelf.None }
        bindShelf(LiquidGlassUniform.Far, LiquidGlassUniform.FarEdge, aura.far, far?.sparing ?: 0f)
        setFloatUniform(LiquidGlassUniform.FarLook.uniform, far?.light ?: 0f, far?.colour ?: 0f)
        setFloatUniform(LiquidGlassUniform.Zoom.uniform, style.zoom)
        setFloatUniform(LiquidGlassUniform.SeeThrough.uniform, if (seeThrough) 1f else 0f)
        setFloatUniform(LiquidGlassUniform.BackdropDim.uniform, style.backdropDim)
    }

    // The half-pixel inset keeps a blur off its neighbour in the layer.
    private fun bindShelf(place: LiquidGlassUniform, edge: LiquidGlassUniform, shelf: BlurShelf, look: Float) = with(shader) {
        setFloatUniform(place.uniform, shelf.origin.x, shelf.origin.y, shelf.scale, look)
        with(shelf.bounds) { setFloatUniform(edge.uniform, left + 0.5f, top + 0.5f, right - 0.5f, bottom - 0.5f) }
    }

    private fun bindMaterial(style: QuvenGlassStyle, dp: Float, screen: GlassScreen) = with(shader) {
        val radians = Math.toRadians(style.lightAngle.toDouble())
        setFloatUniform(LiquidGlassUniform.Light.uniform, style.specular, sin(radians).toFloat(), -cos(radians).toFloat(), style.rim.below)
        with(style.rim) { setFloatUniform(LiquidGlassUniform.RimLook.uniform, mirrors, vivid, spares, bites) }
        setFloatUniform(LiquidGlassUniform.Detail.uniform, style.dispersion, dp, style.lens.outset.value * dp, style.rim.lineOn(screen).value * dp)
        with(style.lens) { setFloatUniform(LiquidGlassUniform.LensLook.uniform, spreadWidth.value * dp, spread.value * dp, partingWidth.value * dp, parting.value * dp) }
        with(style.lens.partingAxes(screen.isOnItsSide)) { setFloatUniform(LiquidGlassUniform.Parting.uniform, this[0] * dp, this[1] * dp, this[2] * dp, this[3] * dp) }
        setFloatUniform(LiquidGlassUniform.RimDark.uniform, style.rimShade, style.rim.rings, style.rim.evens, style.rim.shinesOn(screen))
        with(GlassTint.of(style.tint, style.tintFollows)) {
            setFloatUniform(LiquidGlassUniform.Tint.uniform, base[0], base[1], base[2], style.tint.alpha)
            setFloatUniform(LiquidGlassUniform.TintLift.uniform, lift[0], lift[1], lift[2], through)
        }
        setColor(LiquidGlassUniform.Platter, style.platter)
        setColor(LiquidGlassUniform.LightPlatter, style.lightPlatter)
        val pill = style.platterTone
        setFloatUniform(LiquidGlassUniform.PlatterTone.uniform, pill.lift, pill.gain, pill.saturation, style.platterMist.value * dp)
        setFloatUniform(LiquidGlassUniform.RimGlow.uniform, style.rimGlow)
        setFloatUniform(LiquidGlassUniform.RimLight.uniform, style.rimLight)
    }

    private fun bindPress(style: QuvenGlassStyle, dp: Float) = with(shader) {
        setFloatUniform(LiquidGlassUniform.PressGlow.uniform, style.pressGlow)
        setFloatUniform(LiquidGlassUniform.PressTintGlow.uniform, style.pressTintGlow)
        // Glass that whitens under a press takes that as its light.
        setFloatUniform(LiquidGlassUniform.PressLight.uniform, if (style.pressLighten > 0f) 0f else style.pressLight)
        setFloatUniform(LiquidGlassUniform.PressLighten.uniform, style.pressLighten)
        setFloatUniform(LiquidGlassUniform.PressSaturation.uniform, style.pressSaturation)
        setFloatUniform(LiquidGlassUniform.PressZoom.uniform, style.pressZoom)
        setFloatUniform(LiquidGlassUniform.PressBlur.uniform, style.pressBlur.value * dp)
        setFloatUniform(LiquidGlassUniform.PressBrighten.uniform, style.pressBrighten)
        setFloatUniform(LiquidGlassUniform.TouchDeepens.uniform, style.touchDeepens)
    }

    // Writes a surface's own values into the uniform arrays.
    private fun bind(at: Int, index: Int, surface: GlassSurface, largest: Float, style: QuvenGlassStyle, density: Density) {
        val form = surface.form
        // A wedge wears the glass of the panel it joins.
        val constants = GlassConstants(style, if (form.wedge == 0f) surface.restSide else largest, surface.light, density)
        rects.put(at, form.rect.left, form.rect.top, form.rect.right, form.rect.bottom)
        radii.put(at, form.topLeft, form.topRight, form.bottomRight, form.bottomLeft)
        constants.bevel.writeTo(bevels, index * 3)
        constants.picture.writeTo(pictures, at, last = constants.shared)
        constants.aura.writeTo(auras, at, last = constants.lift)
        yields[index] = constants.yields
        states.put(at, surface.glow, surface.white, constants.light, form.wedge)
        with(surface.touch) {
            touches.put(at, this.at.x, this.at.y, sigma, shine.everywhere)
            shines.put(at, shine.saturation, shine.gain, shine.light, shine.spares)
        }
        val pill = surface.pill ?: return
        pillRects.put(at, pill.rect.left, pill.rect.top, pill.rect.right, pill.rect.bottom)
        pillLooks.put(at, pill.alpha, pill.lens, pill.radius, pill.lift)
        pillLights[index] = pill.light ?: LightAnywhere
    }

    private fun FloatArray.put(at: Int, x: Float, y: Float, z: Float, w: Float) {
        this[at] = x
        this[at + 1] = y
        this[at + 2] = z
        this[at + 3] = w
    }

    private fun setColor(uniform: LiquidGlassUniform, color: Color) =
        shader.setFloatUniform(uniform.uniform, color.red, color.green, color.blue, color.alpha)

    companion object {
        // What the shader reads for a light no pill keeps.
        private const val LightAnywhere = -1f


        private val programs = LiquidGlassForm.entries.associateWith { form -> lazy(LazyThreadSafetyMode.SYNCHRONIZED) { LiquidGlassShader(form) } }

        /**
         * Gets the program in [form], built once per process: building it is the costly part, and every surface draws
         * through it from the main thread, one after another. An effect keeps the uniforms it was made with, so no surface
         * reads another's.
         *
         * @param form The form.
         * @return The program.
         * @throws IllegalArgumentException The runtime cannot build the program.
         */
        fun of(form: LiquidGlassForm): LiquidGlassShader = programs.getValue(form).value

        /**
         * Returns the lightest form that draws [surfaces].
         *
         * @param surfaces The surfaces.
         * @param style The material.
         * @param seeThrough Whether the backdrop's own alpha holds.
         * @return The form.
         */
        fun formFor(surfaces: List<GlassSurface>, style: QuvenGlassStyle, seeThrough: Boolean): LiquidGlassForm {
            val answers = seeThrough || style.zoom != 1f || style.rimGlow > 0f || surfaces.any(GlassSurface::live)
            return LiquidGlassForm.entries.firstOrNull { it.surfaces >= surfaces.size && (it.live || !answers) } ?: LiquidGlassForm.Joined
        }
    }
}
