package tv.quven.glass

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp

/**
 * What a press adds to the colours glass shows: about the finger, shares of them and light of its own, and light over the whole surface.
 *
 * @property saturation The share added of what parts each colour from its own luminance.
 * @property gain The share added of its luminance.
 * @property light The light added about the finger, from 0 to 1.
 * @property everywhere The light added over the whole surface, from 0 to 1.
 * @property spares How much less of the shine a light colour takes, by its luminance, from 0 to 1.
 */
internal data class PressShine(val saturation: Float, val gain: Float, val light: Float, val everywhere: Float, val spares: Float = 0f) {

    /**
     * Returns a part of this shine.
     *
     * @param share The part, from 0 to 1.
     * @return The shine.
     */
    operator fun times(share: Float): PressShine = copy(saturation = saturation * share, gain = gain * share, light = light * share, everywhere = everywhere * share)

    companion object {
        /** Gets the shine of glass no press lights. */
        val None: PressShine = PressShine(0f, 0f, 0f, 0f)
    }
}

/**
 * Returns how glass of this material shines under a press, by its size. A piece no longer than a control takes the whole of the material's light;
 * a longer one takes less of it, by its thickness, and gains a little everywhere.
 *
 * @param size The glass's size.
 * @return The shine.
 */
internal fun QuvenGlassStyle.shineOn(size: DpSize): PressShine {
    // A material whose colours do not brighten only adds its light.
    val colour = if (touchGlow > 0f) touchGlow * touchSaturation - 1f else 0f
    val luminance = if (touchGlow > 0f) touchGlow - 1f else 0f
    val shares = pressSharesOn(size)
    return PressShine(colour * shares.saturation, luminance * shares.gain, touchLight * shares.light, shares.everywhere, touchSpares)
}

/**
 * Returns how far the light about the finger reaches on glass of this material, by its size, as a Gaussian's standard deviation.
 *
 * @param size The glass's size.
 * @return The distance.
 */
internal fun QuvenGlassStyle.shineReachOn(size: DpSize): Dp = touchLightSpread * pressSharesOn(size).reach

/**
 * Returns how far the longer side of glass of this material grows under a press, by its size: as far as the material asks for a control and for a
 * long piece up to 44 dp thick, and less on a thicker one.
 *
 * @param size The glass's size.
 * @return The distance.
 */
internal fun QuvenGlassStyle.pressExpansionOn(size: DpSize): Dp = pressExpansion * PressShares.of(size).growth

private val DpSize.thickness: Dp get() = minOf(width, height)

private fun QuvenGlassStyle.pressSharesOn(size: DpSize): PressShares {
    val bySize = PressShares.of(size)
    return if (touchBySize == 1f) bySize else PressShares.Control.towards(bySize, touchBySize)
}

/** The length up to which glass lights as a control: a button 113 long does, one 125 long no longer. */
private val ControlLength = 118.dp

/**
 * What a press makes of a piece of glass, as shares of what its material asks for a control.
 *
 * @property thickness The shorter side of the piece.
 * @property saturation The share of what the light adds to the colours.
 * @property gain The share of what it adds to their luminance.
 * @property light The share of the light of its own.
 * @property everywhere The light added over the whole surface, from 0 to 1.
 * @property reach The share of how far the light goes.
 * @property growth The share of how far the piece grows.
 */
private data class PressShares(
    val thickness: Dp,
    val saturation: Float = 1f,
    val gain: Float = 1f,
    val light: Float = 1f,
    val everywhere: Float = 0f,
    val reach: Float = 1f,
    val growth: Float = 1f,
) {
    /**
     * Returns the shares [fraction] of the way from these to [other].
     *
     * @param other The shares at 1.
     * @param fraction How far along, from 0 to 1.
     * @return The shares between.
     */
    fun towards(other: PressShares, fraction: Float): PressShares {
        fun between(share: (PressShares) -> Float): Float = lerp(share(this), share(other), fraction)
        return PressShares(
            lerp(thickness, other.thickness, fraction),
            between(PressShares::saturation),
            between(PressShares::gain),
            between(PressShares::light),
            between(PressShares::everywhere),
            between(PressShares::reach),
            between(PressShares::growth),
        )
    }

    companion object {
        /** Gets what a press makes of a control. */
        val Control: PressShares = PressShares(thickness = 0.dp)

        // Read with iOS 27: the first four on seven pieces from 30 to 80 thick, buttons and interactive glass alike, the same on an iPhone and on an
        // iPad, among which their tab bars stand too; the others on interactive glass 100, 130, 160 and 260 thick of an iPhone.
        private val Readings = listOf(
            PressShares(30.dp, saturation = 0.21f, gain = 0.317f, light = 0f, everywhere = 0.055f, reach = 0.388f),
            PressShares(44.dp, saturation = 0.21f, gain = 0.335f, light = 0f, everywhere = 0.05f, reach = 0.6f),
            PressShares(62.dp, saturation = 0.21f, gain = 0.307f, light = 0f, everywhere = 0.043f, reach = 0.886f, growth = 0.875f),
            PressShares(80.dp, saturation = 0.21f, gain = 0.297f, light = 0f, everywhere = 0.035f, reach = 1.147f, growth = 0.75f),
            PressShares(100.dp, saturation = 0.255f, gain = 0.225f, light = 0.42f, reach = 1.8f, growth = 0.65f),
            PressShares(160.dp, saturation = 0.13f, gain = 0.225f, light = 0f, reach = 1.58f, growth = 0.3f),
        )

        /**
         * Returns what a press makes of a piece: a control's shares up to the length one has, and beyond it those of its thickness.
         *
         * @param size The piece's size.
         * @return The shares.
         */
        fun of(size: DpSize): PressShares = if (maxOf(size.width, size.height) > ControlLength) ofLong(size.thickness) else Control

        /**
         * Returns what a press makes of a long piece, between the two readings nearest its thickness.
         *
         * @param thickness The shorter side of the piece.
         * @return The shares.
         */
        private fun ofLong(thickness: Dp): PressShares {
            val thicker = Readings.firstOrNull { it.thickness >= thickness } ?: return Readings.last()
            val thinner = Readings.lastOrNull { it.thickness < thickness } ?: return thicker
            val way = (thickness - thinner.thickness) / (thicker.thickness - thinner.thickness)
            return thinner.towards(thicker, way).copy(thickness = thickness)
        }
    }
}
