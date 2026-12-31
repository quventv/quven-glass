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
 * @property partingAgainst How much of [parting] goes against the edge's normal at the lens's ends, and not along the edge.
 */
@Immutable
public data class QuvenGlassLens(
    val bevel: Dp = 20.dp,
    val bevelShare: Float = 0.25f,
    val reach: Dp = 60.dp,
    val reachShare: Float = 0.5f,
    val spread: Dp = 0.dp,
    val spreadWidth: Dp = 0.dp,
    val parting: Dp = 0.dp,
    val partingWidth: Dp = 0.dp,
    val outset: Dp = 0.dp,
    val partingAgainst: Float = 0.38f,
) {

    /**
     * Returns how far beyond the glass its rim shows.
     *
     * @param shorterSide The glass's shorter side, in pixels.
     * @return The distance, in pixels; 0 for a lens that shows what lies inside.
     */
    internal fun outreach(shorterSide: Float): Float = (-reachShare * shorterSide).coerceAtLeast(0f)

    /**
     * Returns which way red is gathered for a normal of the edge, blue going the other: two rows of a matrix, what it goes across and what it goes
     * down.
     *
     * Read all round two lenses of an iPhone with iOS 27: along the long edges by [parting], by [partingAgainst] of it against the normal at the short ones,
     * and along those as far in either. Apple parts the colours along the axes of the panel, not of the window: on an iPhone or an iPad on its
     * side red stands where blue does on the same device upright.
     *
     * @param isOnItsSide Whether the screen is wider than it is tall.
     * @return The matrix, in dp.
     */
    internal fun partingAxes(isOnItsSide: Boolean): FloatArray {
        val along = parting.value
        val against = -partingAgainst * along
        return if (isOnItsSide) floatArrayOf(0f, -PartingSides, -along, against) else floatArrayOf(against, along, PartingSides, 0f)
    }

    private companion object {
        const val PartingSides = 2.4f
    }
}
