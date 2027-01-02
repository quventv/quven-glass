package tv.quven.glass

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp

/**
 * Represents the platter under the held tab of a bar's track, which outlasts the track while the bar folds.
 *
 * @param direction The direction the bar is laid out in.
 * @param inset How far the circle the bar folds into sinks into the bar from every side, in pixels.
 * @param growth Reads how the platter comes out of that circle.
 */
@Stable
internal class HeldPlatter(private val direction: LayoutDirection, private val inset: Float = 0f, private val growth: () -> PlatterGrowth = { PlatterGrowth.Whole }) {

    private var source: GlassPillSource? by mutableStateOf(null)

    /**
     * Takes the pill of the track that stands in the bar.
     *
     * @param pill Reads the pill, or `null` for a track that draws none in its glass.
     */
    fun take(pill: GlassPillSource?) {
        source = pill
    }

    /**
     * Returns the source the track draws its pill from, still coming out of the circle where the bar has just opened.
     *
     * @param pill Reads the pill where the track holds it.
     * @return The source.
     */
    fun standing(pill: GlassPillSource): GlassPillSource = GlassPillSource { size -> pill.pill(size)?.let { grownOn(size, it) } }

    /**
     * Returns the source the folding capsule reads the platter from: it stands where the track left it and goes with the faces, and comes back out
     * of the circle with the light of the press that opened the bar.
     *
     * @param moved Reads how far right of where the track left it the held tab stands now, in pixels.
     * @param fold Reads the fold.
     * @return The source.
     */
    fun folding(moved: () -> Float = { 0f }, fold: () -> TabsFold): GlassPillSource = GlassPillSource { _ ->
        val now = fold()
        source?.pill(now.facesSize)?.let { now.carried(grownOn(now.facesSize, it.translate(Offset(moved(), 0f))), direction).copy(light = growth().light) }
    }

    private fun grownOn(bar: Size, pill: GlassPill): GlassPill {
        val side = bar.height - inset * 2f
        val left = if (direction == LayoutDirection.Ltr) inset else bar.width - inset - side
        return pill.outOf(Rect(Offset(left, inset), Size(side, side)), growth().grown)
    }
}

/**
 * Represents how the platter of the held tab comes out of the circle a folded bar stands as.
 *
 * @property grown How far it has come from the circle to its place under the tab, from 0 to 1.
 * @property light The share left of the light of the press that opened the bar, which it keeps inside it, or `null` once that is over.
 */
internal class PlatterGrowth(val grown: Float, val light: Float?) {
    companion object {
        /** Gets the platter of a bar that stands open. */
        val Whole: PlatterGrowth = PlatterGrowth(grown = 1f, light = null)
    }
}

/**
 * Returns this pill on its way out of a circle, its middle ahead of its edges.
 *
 * @param circle The circle.
 * @param grown How far it has come, from 0 to 1.
 * @return The pill.
 */
internal fun GlassPill.outOf(circle: Rect, grown: Float): GlassPill {
    if (grown >= 1f) return this
    val left = 1f - grown
    val middle = lerp(circle.center, rect.center, 1f - left * left)
    val size = lerp(circle.size, rect.size, grown)
    return copy(rect = Rect(middle - Offset(size.width / 2f, size.height / 2f), size), radius = lerp(circle.height / 2f, radius, grown))
}

/** The platter a bar that folds keeps of the track it draws at rest, or `null` outside one. */
internal val LocalHeldPlatter: ProvidableCompositionLocal<HeldPlatter?> = compositionLocalOf { null }

/**
 * Returns a pill of the resting track as it stands in this capsule: scaled and faded with the faces.
 *
 * @param pill The pill, in the resting capsule's pixels.
 * @param direction The direction the bar is laid out in.
 * @return The pill, in the folding capsule's pixels.
 */
internal fun TabsFold.carried(pill: GlassPill, direction: LayoutDirection): GlassPill {
    // The faces scale from the middle of their start edge.
    val aside = if (direction == LayoutDirection.Ltr) 0f else facesSize.width * (1f - facesScale) - (facesSize.width - tabs.right)
    val down = facesSize.height / 2f * (1f - facesScale)
    val start = if (direction == LayoutDirection.Ltr) tabs.left else 0f
    return pill.scaledFromOrigin(facesScale).translate(Offset(aside - start, down - tabs.top)).let { it.copy(alpha = it.alpha * facesAlpha) }
}
