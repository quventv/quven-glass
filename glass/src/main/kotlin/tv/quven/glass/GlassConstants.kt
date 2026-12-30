package tv.quven.glass

import androidx.compose.ui.unit.Density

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

    /** Gets the bevel's width and how far in its rim shows, in pixels. */
    val bevel: FloatArray

    /** Gets the picture's own weight, its loss for its luminance, its luminance's weight, and what each picture gains for the
     * other's luminance. */
    val picture: FloatArray

    /** Gets the glow's own weight, its loss for its luminance, its luminance's weight and the light added to both. */
    val glow: FloatArray

    init {
        with(density) {
            val thickness = smoothstep(style.thinSize.toPx(), style.thickSize.toPx(), shorterSide)
            val largeness = smoothstep(style.largeFromSize.toPx(), style.largeSize.toPx(), shorterSide)
            this@GlassConstants.light = light * (1f - thickness)
            bevel = bevelOf(style.lens, shorterSide)
            val still = lerpTone(lerpTone(style.thinTone, style.thickTone, thickness), style.largeTone, largeness)
            val tone = lerpTone(still, style.lightTone, this@GlassConstants.light)
            val frost = style.frostFor(shorterSide, density)
            val ownColour = tone.saturation * (1f - frost.colour)
            val glowColour = tone.saturation * frost.colour
            picture = floatArrayOf(
                ownColour,
                tone.depth * (1f - frost.shade) + frost.contrast,
                tone.gain * (1f - frost.share) - ownColour,
                frost.contrast,
            )
            glow = floatArrayOf(
                glowColour,
                tone.depth * frost.shade + frost.contrast,
                tone.gain * frost.share - glowColour,
                tone.lift + style.brighten,
            )
        }
    }

    private fun Density.bevelOf(lens: QuvenGlassLens, shorterSide: Float): FloatArray = floatArrayOf(
        minOf(lens.bevel.toPx(), lens.bevelShare * shorterSide).coerceAtLeast(1f),
        minOf(lens.reach.toPx(), lens.reachShare * shorterSide),
    )
}
