package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.util.lerp

/**
 * Describes how glass of one thickness tones the backdrop: a pixel of luminance `L` shows with luminance
 * `L + [lift] - [depth] * L^[power]`, its own colour kept and scaled by [saturation] about that luminance, as Apple's
 * glass lifts dark content and holds bright content down.
 *
 * @property lift The luminance the glass shows over black, from 0 to 1.
 * @property depth How much of `L^power` the glass takes away, from 0 to 1: the more, the lower white shows through it.
 * @property power The exponent of the luminance [depth] is taken on: 1 takes away in proportion, a higher value spares
 * the dark and middle tones.
 * @property saturation The saturation of the backdrop seen through the glass, 1 leaving it unchanged.
 */
@Immutable
public data class QuvenGlassTone(
    val lift: Float,
    val depth: Float,
    val power: Float = 1f,
    val saturation: Float = 1f,
) {

    public companion object {
        /** Gets the tone of thin glass, as on a small button or control. */
        public val Thin: QuvenGlassTone = QuvenGlassTone(lift = 0.125f, depth = 0.404f, power = 1.9f)

        /** Gets the tone of thick glass, as on a bar or a large button. */
        public val Thick: QuvenGlassTone = QuvenGlassTone(lift = 0.125f, depth = 0.567f, power = 1.9f)

        /** Gets the tone of large glass, as on a panel, a menu, a sheet, an alert or a sidebar. */
        public val Large: QuvenGlassTone = QuvenGlassTone(lift = 0.129f, depth = 0.66f, power = 1.9f)

        /** Gets the tone of thin glass turned light over a bright backdrop, where [QuvenGlassStyle.adaptation] turns it. */
        public val Light: QuvenGlassTone = QuvenGlassTone(lift = 0.787f, depth = 0.82f, saturation = 0.59f)

        /** Gets the tone of clear glass, which leaves the backdrop as it is. */
        public val Clear: QuvenGlassTone = QuvenGlassTone(lift = 0f, depth = 0f)
    }
}

/**
 * Returns the tone [fraction] of the way from [start] to [stop], each property in proportion.
 *
 * @param start The tone at 0.
 * @param stop The tone at 1.
 * @param fraction How far along, from 0 to 1.
 * @return The tone between.
 */
internal fun lerpTone(start: QuvenGlassTone, stop: QuvenGlassTone, fraction: Float): QuvenGlassTone = QuvenGlassTone(
    lift = lerp(start.lift, stop.lift, fraction),
    depth = lerp(start.depth, stop.depth, fraction),
    power = lerp(start.power, stop.power, fraction),
    saturation = lerp(start.saturation, stop.saturation, fraction),
)
