package tv.quven.glass

import androidx.compose.ui.unit.Density

/**
 * The edge of a surface, in pixels.
 *
 * @property width How wide the bevel is.
 * @property reach How far in its rim shows.
 * @property mirrored How far outside the edge the middle of what the rim mirrors lies, in pixels.
 */
internal class GlassBevel(val width: Float, val reach: Float, val mirrored: Float) {

    /**
     * Writes the bevel as the program reads it.
     *
     * @param target The uniform's values.
     * @param at Where the surface's begin.
     */
    fun writeTo(target: FloatArray, at: Int) {
        target[at] = width
        target[at + 1] = reach
        target[at + 2] = mirrored
    }
}

/**
 * How one of the two copies of the backdrop, the picture or its aura, weighs in the glass's colour.
 *
 * @property own The weight of the copy's own colour.
 * @property loss How much of that colour is lost for each part of its luminance.
 * @property light The weight of its luminance alone.
 */
internal class GlassWeights(val own: Float, val loss: Float, val light: Float) {

    /**
     * Writes the weights as the program reads them.
     *
     * @param target The uniform's values.
     * @param at Where the surface's begin.
     * @param last The fourth value, which is not the copy's.
     */
    fun writeTo(target: FloatArray, at: Int, last: Float) {
        target[at] = own
        target[at + 1] = loss
        target[at + 2] = light
        target[at + 3] = last
    }
}

/**
 * What the Liquid Glass program needs to know of one surface, the same for all its pixels, so it is worked out here once and
 * not again for each of them: the lens of its edge and the weights of the picture and of its glow in its colour.
 *
 * @param style The material.
 * @param shorterSide The surface's shorter side, in pixels.
 * @param light How light the surface has turned, from 0 to 1.
 * @param density The density the material's sizes are read at.
 */
internal class GlassConstants(style: QuvenGlassStyle, shorterSide: Float, light: Float, density: Density) {

    /** Gets how light the surface shows: thick glass never turns. */
    val light: Float

    /** Gets the surface's edge. */
    val bevel: GlassBevel = with(density) {
        val lens = style.lens
        GlassBevel(
            width = minOf(lens.bevel.toPx(), lens.bevelShare * shorterSide).coerceAtLeast(1f),
            reach = minOf(lens.reach.toPx(), lens.reachShare * shorterSide),
            mirrored = style.rim.outlook(shorterSide, density),
        )
    }

    /** Gets how the picture weighs. */
    val picture: GlassWeights

    /** Gets how the aura weighs. */
    val aura: GlassWeights

    /** Gets how far the picture gives way where the aura is the darker. */
    val yields: Float

    /** Gets what each copy gains for the other's luminance. */
    val shared: Float

    /** Gets the light added to both. */
    val lift: Float

    init {
        with(density) {
            val thickness = smoothstep(style.thinSize.toPx(), style.thickSize.toPx(), shorterSide)
            val largeness = smoothstep(style.largeFromSize.toPx(), style.largeSize.toPx(), shorterSide)
            this@GlassConstants.light = light * (1f - thickness)
            val still = lerpTone(lerpTone(style.thinTone, style.thickTone, thickness), style.largeTone, largeness)
            val tone = lerpTone(still, style.lightTone, this@GlassConstants.light)
            val frost = style.frostFor(shorterSide, density)
            // A tone loses colour by its luminance: taken of a mixture, it loses by each copy's own and by the two together.
            shared = frost.contrast - frost.together * tone.depth * frost.share * (1f - frost.share)
            picture = tone.weighed(colour = 1f - frost.colour, shade = 1f - frost.shade, share = 1f - frost.share, shared)
            aura = tone.weighed(frost.colour, frost.shade, frost.share, shared)
            yields = frost.yields
            lift = tone.lift + style.brighten
        }
    }

    private fun QuvenGlassTone.weighed(colour: Float, shade: Float, share: Float, contrast: Float): GlassWeights {
        val own = saturation * colour
        return GlassWeights(own, depth * shade + contrast, gain * share - own)
    }
}
