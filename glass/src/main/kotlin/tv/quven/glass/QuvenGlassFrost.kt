package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp

/**
 * Describes how glass blurs the backdrop: a near-sharp blur and a wide one laid over it, as Apple's glass keeps an edge
 * readable under a soft glow of what lies around it.
 *
 * @property sharp The standard deviation of the near-sharp blur.
 * @property wide The standard deviation of the wide blur.
 * @property share How much of the wide blur the glass shows, from 0, the sharp blur alone, to 1, the wide one alone.
 */
@Immutable
public data class QuvenGlassFrost(val sharp: Dp, val wide: Dp, val share: Float) {

    public companion object {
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
)
