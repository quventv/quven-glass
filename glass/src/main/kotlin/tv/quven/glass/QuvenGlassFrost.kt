package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp

/**
 * Describes how glass blurs the backdrop: a near-sharp picture of it, which the lens bends, under the glow of what lies
 * around each point, which stays in place, as Apple's glass keeps an edge readable under a soft light.
 *
 * @property sharp The standard deviation of the picture's blur, never less on the screen than spreads an edge over one pixel; 0 for a picture left as it is.
 * @property wide The standard deviation of the glow's.
 * @property share How much of the luminance the glass passes is the glow's, from 0, the picture alone, to 1, the glow alone.
 * @property colour How much of the colour is the glow's.
 * @property shade How much of [QuvenGlassTone.depth] is taken for the glow's luminance, the rest for the picture's.
 * @property contrast How far a detail that stands out from its glow, brighter or darker, is held down.
 * @property haze How much of the light farther about it the glass takes where that outshines the glow, from 0 to 1, as large glass takes in the light
 * of the screen.
 * @property farther The standard deviation of that light's blur, at least [wide].
 * @property yields How far the picture gives way to the glow wherever the glow is the darker, colour by colour, from 0 to 1, as a white letter under
 * Apple's glass takes the colour about it.
 * @property together How far the picture and the glow are mixed before the glass tones them, from 0, each toned by itself, to 1, the mixture alone.
 * @property around How far about the glass the page has a part in the glow. Past it the page counts as if it stood mirrored there, so a
 * bright poster further off throws no colour on the glass.
 * @property bare How much of the picture is the page as it is, unblurred, from 0 to 1, as under Apple's glass while it comes or goes.
 */
@Immutable
public data class QuvenGlassFrost(
    val sharp: Dp,
    val wide: Dp,
    val share: Float,
    val colour: Float = share,
    val shade: Float = share,
    val contrast: Float = 0f,
    val haze: Float = 0f,
    val around: Dp = 16.dp,
    val farther: Dp = wide,
    val yields: Float = 0f,
    val together: Float = 0f,
    val bare: Float = 0f,
) {

    /** Gets a value indicating whether the glass shows any of the glow. */
    internal val glows: Boolean
        get() = share != 0f || colour != 0f || shade != 0f || contrast != 0f || yields != 0f

    /** Gets a value indicating whether the glass shows the glow alone. */
    internal val glowsAlone: Boolean
        get() = share == 1f && colour == 1f && shade == 1f && contrast == 0f

    /**
     * Returns the picture's blur on a screen, never less than a third of a pixel.
     *
     * @param density The screen's.
     * @return The standard deviation, in pixels.
     */
    internal fun sharpOn(density: Density): Float = if (sharp == 0.dp) 0f else with(density) { sharp.toPx() }.coerceAtLeast(LeastSharp)

    /**
     * Returns this frost with a [share] of its glow.
     *
     * @param share How much of it is left, from 0 to 1.
     * @param yields How far the picture still gives way to it, from 0 to 1.
     * @return The frost.
     */
    internal fun glowing(share: Float, yields: Float = share * share): QuvenGlassFrost = copy(
        share = this.share * share,
        colour = colour * share,
        shade = shade * share,
        contrast = contrast * share,
        haze = haze * share,
        yields = this.yields * yields,
        together = together * share,
    )

    public companion object {
        private const val LeastSharp = 0.7f

        /** Gets glass that does not blur. */
        public val None: QuvenGlassFrost = uniform(0.dp)

        /**
         * Returns a single blur of [sigma].
         *
         * @param sigma The standard deviation of the blur.
         * @return The frost.
         */
        public fun uniform(sigma: Dp): QuvenGlassFrost = QuvenGlassFrost(sharp = sigma, wide = sigma, share = 0f)
    }
}

/**
 * Returns the frost [fraction] of the way from [start] to [stop], each property in proportion.
 *
 * @param start The frost at 0.
 * @param stop The frost at 1.
 * @param fraction How far along, from 0 to 1.
 * @return The frost between.
 */
internal fun lerpFrost(start: QuvenGlassFrost, stop: QuvenGlassFrost, fraction: Float): QuvenGlassFrost = QuvenGlassFrost(
    sharp = lerp(start.sharp, stop.sharp, fraction),
    wide = lerp(start.wide, stop.wide, fraction),
    share = lerp(start.share, stop.share, fraction),
    colour = lerp(start.colour, stop.colour, fraction),
    shade = lerp(start.shade, stop.shade, fraction),
    contrast = lerp(start.contrast, stop.contrast, fraction),
    haze = lerp(start.haze, stop.haze, fraction),
    around = lerp(start.around, stop.around, fraction),
    farther = lerp(start.farther, stop.farther, fraction),
    yields = lerp(start.yields, stop.yields, fraction),
    together = lerp(start.together, stop.together, fraction),
    bare = lerp(start.bare, stop.bare, fraction),
)
