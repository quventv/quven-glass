package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.util.lerp

/**
 * Describes how glass of one thickness tones the backdrop: a pixel of colour `C` and luminance `L` shows as
 * `[lift] + [gain] * L + [saturation] * (C - L) - [depth] * L * C`, so a grey shows with luminance
 * `[lift] + [gain] * L - [depth] * L * L`, as Apple's glass lifts dark content and holds bright content down.
 *
 * @property lift The luminance the glass shows over black, from 0 to 1.
 * @property depth How much of itself a colour loses for its own luminance, from 0 to 1: the more, the lower white shows
 * through the glass, while the dark and middle tones are spared.
 * @property gain How much of the backdrop's luminance the glass passes, before [depth] is taken from it.
 * @property saturation The saturation of the backdrop, before [depth] is taken from it.
 */
@Immutable
public data class QuvenGlassTone(
    val lift: Float,
    val depth: Float,
    val gain: Float = 1f,
    val saturation: Float = 1f,
) {

    public companion object {
        /** Gets the tone of thin glass, as on a small button or a control. */
        public val Thin: QuvenGlassTone = QuvenGlassTone(lift = 0.124f, depth = 0.362f, gain = 0.968f, saturation = 1.272f)

        /** Gets the tone of thick glass, as on a large button. */
        public val Thick: QuvenGlassTone = QuvenGlassTone(lift = 0.127f, depth = 0.42f, gain = 0.981f, saturation = 1.285f)

        /** Gets the tone of large glass, as on a panel, a menu, a sheet, an alert or a sidebar. */
        public val Large: QuvenGlassTone = QuvenGlassTone(lift = 0.115f, depth = 0.619f, gain = 0.99f, saturation = 1.262f)

        /** Gets the tone of thin glass turned light over a bright backdrop, where [QuvenGlassStyle.adaptation] turns it. */
        public val Light: QuvenGlassTone = QuvenGlassTone(lift = 0.787f, depth = 0f, gain = 0.18f, saturation = 0.59f)

        /** Gets the tone of clear glass, which lightens the backdrop a little and holds nothing down. */
        public val Clear: QuvenGlassTone = QuvenGlassTone(lift = 0.125f, depth = 0f, gain = 0.955f, saturation = 1.055f)

        /** Gets the tone of glass that leaves the backdrop as it is, as the lens of a control's thumb. */
        public val None: QuvenGlassTone = QuvenGlassTone(lift = 0f, depth = 0f)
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
    gain = lerp(start.gain, stop.gain, fraction),
    saturation = lerp(start.saturation, stop.saturation, fraction),
)
