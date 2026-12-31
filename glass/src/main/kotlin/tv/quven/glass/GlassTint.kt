package tv.quven.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.util.lerp

/**
 * What a tint makes of the glass it covers: a colour that follows the light about it.
 *
 * @property base The colour over a black page, as red, green and blue, which may lie below 0.
 * @property lift The light each of them gains over a white page.
 * @property through The share of the page's own hue that shows, by what parts it from its luminance.
 */
internal class GlassTint private constructor(val base: FloatArray, val lift: FloatArray, val through: Float) {

    companion object {
        /**
         * Returns what a tint makes of glass, read on an iPhone with iOS 27 over eighteen tints and eight pages. A colour covers the page and gains
         * a part of its own luminance, so a dark one stays dark; an exact grey is taken for no colour at all, and lets the page through.
         *
         * @param color The tint.
         * @param follows How far the tint follows the light, from 0, the colour itself everywhere, to 1.
         * @return The tint.
         */
        fun of(color: Color, follows: Float): GlassTint {
            val own = color.convert(ColorSpaces.Srgb).let { floatArrayOf(it.red, it.green, it.blue) }
            val isGrey = own.all { it == own[0] }
            val base = FloatArray(own.size) { lerp(own[it], if (isGrey) own[it] * GreyGain - GreyDepth else own[it], follows) }
            val luminance = own[0] * 0.2126f + own[1] * 0.7152f + own[2] * 0.0722f
            val lift = FloatArray(own.size) { follows * if (isGrey) GreyLift else ColourLift * luminance * (1f - own[it]) }
            return GlassTint(base, lift, through = if (isGrey) GreyThrough * follows else 0f)
        }

        // Within 3.5 of the CIEDE2000 difference on every colour, 0.7 on average.
        private const val ColourLift = 0.188f

        // Within 2 levels of 255.
        private const val GreyGain = 1.18f
        private const val GreyDepth = 0.208f
        private const val GreyLift = 0.182f
        private const val GreyThrough = 0.35f
    }
}
