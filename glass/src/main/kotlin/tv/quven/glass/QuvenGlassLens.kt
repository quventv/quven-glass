package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Describes glass as a lens: flat, with an edge rounded off in a quarter of a circle, which shows at the rim what lies further in
 * under the glass. A point at a depth `d` inside the edge, within the bevel's width `w`, shows the backdrop
 * `reach * (1 - sqrt(1 - (1 - d / w)^2))` further in; past the bevel the backdrop stands where it is.
 *
 * Small glass keeps its proportions as it grows, up to [bevel] and [reach], as measured on Apple's regular glass.
 *
 * @property bevel The greatest width of the bevel.
 * @property bevelShare The width of the bevel as a share of the glass's shorter side, up to [bevel].
 * @property reach The furthest in the rim shows; 0 bends nothing.
 * @property reachShare How far in the rim shows as a share of the glass's shorter side, up to [reach]; negative for a rim that shows what
 * lies beyond the glass.
 * @property spread How much further out than it stands a point at the edge would show the backdrop, as the lens of a switch or of a tab
 * bar gathers what lies about its middle: at a depth `d` it shows `spread * (1 - d / spreadWidth)^2` further out, less the rim's own bend,
 * and never anything beyond its own edge. A larger lens gathers a little more, 1.5% of its shorter side. 0 gathers nothing.
 * @property spreadWidth How deep inside the edge the spread is gone.
 * @property parting How far along the edge of a held lens the furthest of its spectrum is gathered, red one way and blue the other: Apple's
 * lenses turn their colours along the rim, where a prism would part them across it. 0 parts nothing.
 * @property partingWidth How deep inside the edge the spectrum has given way to the picture whole.
 * @property outset How far outside the edge that shows the lens begins, as if its glass went on a little under the rim: the bend reads its
 * depth from there.
 */
@Immutable
public data class QuvenGlassLens(
    val bevel: Dp = 20.dp,
    val bevelShare: Float = 0.24f,
    val reach: Dp = 60.dp,
    val reachShare: Float = 0.54f,
    val spread: Dp = 0.dp,
    val spreadWidth: Dp = 0.dp,
    val parting: Dp = 0.dp,
    val partingWidth: Dp = 0.dp,
    val outset: Dp = 0.dp,
) {

    /**
     * Returns how far beyond the glass its rim shows.
     *
     * @param shorterSide The glass's shorter side, in pixels.
     * @return The distance, in pixels; 0 for a lens that shows what lies inside.
     */
    internal fun outreach(shorterSide: Float): Float = (-reachShare * shorterSide).coerceAtLeast(0f)
}
