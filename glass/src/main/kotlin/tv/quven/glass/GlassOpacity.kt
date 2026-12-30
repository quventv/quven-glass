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

/** The measured levels, from the most translucent. */
internal val GlassOpacityLevels: List<GlassOpacityLevel> = listOf(
    GlassOpacityLevel(
        at = 0f,
        thinTone = QuvenGlassTone.Thin,
        thickTone = QuvenGlassTone.Thick.copy(depth = 0.5f),
        largeTone = QuvenGlassTone.Large.copy(depth = 0.561f),
        thinFrost = QuvenGlassFrost(sharp = 1.3.dp, wide = 14.dp, share = 0f),
        thickFrost = QuvenGlassFrost(sharp = 2.5.dp, wide = 19.dp, share = 0.1f),
        largeFrost = QuvenGlassFrost(sharp = 3.dp, wide = 34.dp, share = 0.38f),
    ),
    GlassOpacityLevel(
        at = 0.5f,
        thinTone = QuvenGlassTone.Thin,
        thickTone = QuvenGlassTone.Thick,
        largeTone = QuvenGlassTone.Large,
        thinFrost = QuvenGlassFrost(sharp = 1.dp, wide = 14.dp, share = 0.6f),
        thickFrost = QuvenGlassFrost(sharp = 3.dp, wide = 17.5.dp, share = 0.5f),
        largeFrost = QuvenGlassFrost(sharp = 3.dp, wide = 33.dp, share = 0.5f),
    ),
    GlassOpacityLevel(
        at = 1f,
        thinTone = QuvenGlassTone(lift = 0.125f, depth = 0.699f, power = 1.25f, saturation = 0.56f),
        thickTone = QuvenGlassTone(lift = 0.125f, depth = 0.783f, power = 1.3f, saturation = 0.56f),
        largeTone = QuvenGlassTone(lift = 0.129f, depth = 0.82f, power = 1.3f, saturation = 0.56f),
        thinFrost = QuvenGlassFrost(sharp = 0.5.dp, wide = 14.dp, share = 1f),
        thickFrost = QuvenGlassFrost(sharp = 3.dp, wide = 16.dp, share = 0.93f),
        largeFrost = QuvenGlassFrost(sharp = 3.dp, wide = 35.dp, share = 0.72f),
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
