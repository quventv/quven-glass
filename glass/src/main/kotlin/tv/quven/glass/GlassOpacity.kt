package tv.quven.glass

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The tones and frosts of regular glass at one of the levels of Apple's Liquid Glass opacity, measured on an iPhone with
 * iOS 27.
 *
 * @property at The level, from 0, fully translucent, to 1, fully opaque.
 */
internal data class GlassOpacityLevel(
    val at: Float,
    val thinTone: QuvenGlassTone,
    val thickTone: QuvenGlassTone,
    val largeTone: QuvenGlassTone,
    val thinFrost: QuvenGlassFrost,
    val thickFrost: QuvenGlassFrost,
    val largeFrost: QuvenGlassFrost,
)

/** How far the glow of what lies around a point spreads, the same whatever the glass's size, as measured. */
private val Glow = 15.dp

/** How far about it glass of a hundred points takes its glow from, and how far large glass does, as measured; thinner glass keeps to 16. */
private val ThickAround = 36.dp
private val LargeAround = 90.dp

/**
 * Returns the frost of regular glass, whose picture and glow are mixed before the glass tones them, as measured.
 *
 * @param sharp The standard deviation of the picture's blur.
 * @param glow How much of the mixture is the glow's.
 * @param yields How far the picture gives way to a darker glow.
 * @param around How far about the glass the page has a part in the glow.
 * @param haze How much of the light farther about it the glass takes.
 * @return The frost.
 */
private fun mixed(sharp: Dp, glow: Float, yields: Float, around: Dp = 16.dp, haze: Float = 0f): QuvenGlassFrost =
    QuvenGlassFrost(sharp = sharp, wide = Glow, share = glow, haze = haze, around = around, yields = yields, together = 1f)

/** The measured levels, from the most translucent. */
internal val GlassOpacityLevels: List<GlassOpacityLevel> = listOf(
    GlassOpacityLevel(
        at = 0f,
        thinTone = QuvenGlassTone(lift = 0.129f, depth = 0.368f, gain = 0.965f, saturation = 1.279f),
        thickTone = QuvenGlassTone(lift = 0.128f, depth = 0.39f, gain = 0.966f, saturation = 1.282f),
        largeTone = QuvenGlassTone(lift = 0.117f, depth = 0.514f, gain = 0.98f, saturation = 1.257f),
        thinFrost = mixed(sharp = 0.2.dp, glow = 0f, yields = 0.68f),
        thickFrost = mixed(sharp = 2.2.dp, glow = 0.1f, yields = 0.66f, around = ThickAround),
        largeFrost = mixed(sharp = 5.7.dp, glow = 0.25f, yields = 0.7f, around = LargeAround, haze = 1f),
    ),
    GlassOpacityLevel(
        at = 0.5f,
        thinTone = QuvenGlassTone.Thin,
        thickTone = QuvenGlassTone.Thick,
        largeTone = QuvenGlassTone.Large,
        thinFrost = mixed(sharp = 0.2.dp, glow = 0.5f, yields = 0.9f),
        thickFrost = mixed(sharp = 2.2.dp, glow = 0.5f, yields = 0.9f, around = ThickAround),
        largeFrost = mixed(sharp = 5.7.dp, glow = 0.55f, yields = 1f, around = LargeAround, haze = 1f),
    ),
    GlassOpacityLevel(
        at = 1f,
        thinTone = QuvenGlassTone(lift = 0.124f, depth = 0.205f, gain = 0.504f, saturation = 0.652f),
        thickTone = QuvenGlassTone(lift = 0.124f, depth = 0.227f, gain = 0.508f, saturation = 0.66f),
        largeTone = QuvenGlassTone(lift = 0.12f, depth = 0.319f, gain = 0.517f, saturation = 0.73f),
        thinFrost = mixed(sharp = Glow, glow = 1f, yields = 1f),
        thickFrost = mixed(sharp = Glow, glow = 1f, yields = 1f, around = ThickAround),
        largeFrost = mixed(sharp = Glow, glow = 1f, yields = 1f, around = LargeAround, haze = 1f),
    ),
)

/**
 * Returns the level of regular glass at [opacity], between the two measured levels it falls between.
 *
 * @param opacity The level of Apple's opacity, from 0 to 1.
 * @return The level.
 */
internal fun glassOpacityAt(opacity: Float): GlassOpacityLevel {
    val level = opacity.coerceIn(0f, 1f)
    val stop = GlassOpacityLevels.indexOfFirst { it.at >= level }.coerceAtLeast(1)
    val low = GlassOpacityLevels[stop - 1]
    val high = GlassOpacityLevels[stop]
    val fraction = ((level - low.at) / (high.at - low.at)).coerceIn(0f, 1f)
    return GlassOpacityLevel(
        at = level,
        thinTone = lerpTone(low.thinTone, high.thinTone, fraction),
        thickTone = lerpTone(low.thickTone, high.thickTone, fraction),
        largeTone = lerpTone(low.largeTone, high.largeTone, fraction),
        thinFrost = lerpFrost(low.thinFrost, high.thinFrost, fraction),
        thickFrost = lerpFrost(low.thickFrost, high.thickFrost, fraction),
        largeFrost = lerpFrost(low.largeFrost, high.largeFrost, fraction),
    )
}
