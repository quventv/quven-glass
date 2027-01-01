package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp

/**
 * Describes the light glass takes from the whole screen about it, over its picture and its glow, as a docked sidebar does over something dark.
 *
 * @property sigma The standard deviation of the blur the light is taken from.
 * @property light How much of its luminance the glass adds.
 * @property colour How much of its colour the glass adds, over black.
 * @property sparing How much less of its colour the glass adds as the glow brightens, from 0 to [colour].
 */
@Immutable
public data class QuvenGlassFar(val sigma: Dp, val light: Float, val colour: Float, val sparing: Float)
