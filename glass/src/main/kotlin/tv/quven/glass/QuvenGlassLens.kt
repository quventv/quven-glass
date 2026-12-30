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
 * @property reachShare How far in the rim shows as a share of the glass's shorter side, up to [reach].
 */
@Immutable
public data class QuvenGlassLens(
    val bevel: Dp = 20.dp,
    val bevelShare: Float = 0.24f,
    val reach: Dp = 60.dp,
    val reachShare: Float = 0.54f,
)
