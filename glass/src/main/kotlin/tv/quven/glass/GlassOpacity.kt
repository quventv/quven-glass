package tv.quven.glass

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

/** The measured levels, from the most translucent. */
internal val GlassOpacityLevels: List<GlassOpacityLevel> = listOf(
    GlassOpacityLevel(
        at = 0f,
        thinTone = QuvenGlassTone(lift = 0.129f, depth = 0.368f, gain = 0.965f, saturation = 1.279f),
        thickTone = QuvenGlassTone(lift = 0.128f, depth = 0.39f, gain = 0.966f, saturation = 1.282f),
        largeTone = QuvenGlassTone(lift = 0.117f, depth = 0.514f, gain = 0.98f, saturation = 1.257f),
        thinFrost = QuvenGlassFrost(sharp = 0.2.dp, wide = Glow, share = -0.04f, colour = 0f, shade = -0.51f, contrast = 0.247f),
        thickFrost = QuvenGlassFrost(sharp = 2.2.dp, wide = Glow, share = 0.106f, shade = -0.056f, contrast = 0.199f, around = ThickAround),
        largeFrost = QuvenGlassFrost(sharp = 5.7.dp, wide = Glow, share = 0.353f, shade = 0.183f, contrast = 0.067f, around = LargeAround),
    ),
    GlassOpacityLevel(
        at = 0.5f,
        thinTone = QuvenGlassTone.Thin,
        thickTone = QuvenGlassTone.Thick,
        largeTone = QuvenGlassTone.Large,
        thinFrost = QuvenGlassFrost(sharp = 0.2.dp, wide = Glow, share = 0.56f, colour = 0.646f, shade = 0.29f, contrast = 0.111f),
        thickFrost = QuvenGlassFrost(sharp = 2.2.dp, wide = Glow, share = 0.754f, colour = 0.759f, shade = 0.782f, contrast = 0.248f, around = ThickAround),
        largeFrost = QuvenGlassFrost(sharp = 5.7.dp, wide = Glow, share = 0.729f, colour = 0.758f, shade = 0.734f, contrast = 0.151f, haze = 0.24f, around = LargeAround),
    ),
    GlassOpacityLevel(
        at = 1f,
        thinTone = QuvenGlassTone(lift = 0.124f, depth = 0.205f, gain = 0.504f, saturation = 0.652f),
        thickTone = QuvenGlassTone(lift = 0.124f, depth = 0.227f, gain = 0.508f, saturation = 0.66f),
        largeTone = QuvenGlassTone(lift = 0.12f, depth = 0.319f, gain = 0.517f, saturation = 0.73f),
        thinFrost = QuvenGlassFrost(sharp = Glow, wide = Glow, share = 1f),
        thickFrost = QuvenGlassFrost(sharp = Glow, wide = Glow, share = 1f, around = ThickAround),
        largeFrost = QuvenGlassFrost(sharp = Glow, wide = Glow, share = 1f, around = LargeAround),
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
