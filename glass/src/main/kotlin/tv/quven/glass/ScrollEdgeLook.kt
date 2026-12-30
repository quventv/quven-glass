package tv.quven.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import kotlin.math.max
import kotlin.math.pow

/**
 * A blur of the content laid over it row by row.
 *
 * @property sigma Its standard deviation, in dp.
 * @property share Returns how much of a row it covers, from 0 to 1, by the row's depth and the height of the bar over it.
 */
internal class EdgeBlur(val sigma: Float, val share: (depth: Float, bar: Float) -> Float)

/**
 * What one style of scroll edge makes of the content under a bar, row by row: a row's depth is its distance from the screen's edge, in dp.
 * Blurs lie over the content one on another, the result takes a tone and black is laid over it.
 */
internal abstract class ScrollEdgeLook {

    /** Gets the blurs laid over the content, from the finest to the widest. */
    abstract val blurs: List<EdgeBlur>

    /** Gets what the band makes of the content's colours, or `null` where it leaves them. */
    abstract val tone: ColorFilter?

    /** Gets the colour laid over the band, or [Color.Unspecified] for none. */
    open val cover: Color get() = Color.Unspecified

    /**
     * Returns how deep the edge reaches.
     *
     * @param bar The height of the bar over it, in dp.
     * @return The reach, in dp.
     */
    abstract fun reach(bar: Float): Float

    /**
     * Returns how much black lies over a row.
     *
     * @param depth The row's depth.
     * @param bar The height of the bar over it.
     * @return The opacity, from 0 to 1.
     */
    abstract fun dimmed(depth: Float, bar: Float): Float

    /**
     * Returns this look with a colour an application gives its band.
     *
     * @param color The colour, or [Color.Unspecified] for the system's own.
     * @return The look.
     */
    open fun covered(color: Color): ScrollEdgeLook = this
}

/**
 * The soft edge, which blurs and darkens towards the screen's edge and ends nowhere: as deep under a navigation bar as under a toolbar, and
 * under a taller bar the same shade standing further in, whole behind it.
 */
internal object SoftScrollEdge : ScrollEdgeLook() {
    override val blurs: List<EdgeBlur> = listOf(
        // A veil of blur first, so no line turns from sharp to deep at once.
        EdgeBlur(1.2f) { depth, bar -> 1f - smoothstep(75f, Reach, depth - wholeUnder(bar)) },
        EdgeBlur(3f) { depth, bar -> 1f - smoothstep(10f, 75f, depth - wholeUnder(bar)) },
        EdgeBlur(EdgeHaze) { depth, bar -> 0.52f * (1f - smoothstep(0f, 100f, depth - wholeUnder(bar))) },
    )
    override val tone: ColorFilter? get() = null

    override fun reach(bar: Float): Float = Reach + wholeUnder(bar)

    override fun dimmed(depth: Float, bar: Float): Float =
        MostBlack * (1f - smoothstep(0f, 1f, ((depth - wholeUnder(bar)) / Reach).coerceAtLeast(0f).pow(DimCurve)))

    // How deep the shade stays whole: nothing under the system's own bars, half of what a taller one adds.
    private fun wholeUnder(bar: Float): Float = TallShare * max(0f, bar - NavigationBar)

    private const val Reach = 115.4f
    private const val MostBlack = 0.562f
    private const val DimCurve = 1.132f
    private const val NavigationBar = 122f
    private const val TallShare = 0.49f
}

/**
 * The hard edge, a band of dark glass as tall as the bar that ends on a sharp line, near which it blurs a little less.
 *
 * @property cover The colour an application hides the content under, or [Color.Unspecified] for the system's glass.
 */
internal class HardScrollEdge(override val cover: Color = Color.Unspecified) : ScrollEdgeLook() {
    override val blurs: List<EdgeBlur> = listOf(
        EdgeBlur(5.6f) { depth, bar -> 1f - 0.3f * max(0f, 1f - (bar - depth) / 45f).pow(1.3f) },
        EdgeBlur(EdgeHaze) { _, _ -> 0.42f },
    )
    override val tone: ColorFilter get() = DarkGlass

    override fun reach(bar: Float): Float = bar

    override fun dimmed(depth: Float, bar: Float): Float = 0f

    override fun covered(color: Color): ScrollEdgeLook = if (color == cover) this else HardScrollEdge(color)

    private companion object {
        val DarkGlass = ColorFilter.colorMatrix(QuvenGlassTone(lift = 0.03f, depth = 0f, gain = 0.402f, saturation = 0.501f).asColorMatrix())
    }
}

/**
 * Returns this tone as a matrix of the colours' channels, which holds for a tone without [QuvenGlassTone.depth].
 *
 * @return The matrix.
 */
internal fun QuvenGlassTone.asColorMatrix(): ColorMatrix {
    require(depth == 0f) { "A matrix takes nothing from a colour for its own luminance." }
    val luma = floatArrayOf(LumaRed, LumaGreen, LumaBlue)
    return ColorMatrix().also { matrix ->
        for (row in luma.indices) {
            for (column in luma.indices) matrix[row, column] = (gain - saturation) * luma[column] + if (row == column) saturation else 0f
            matrix[row, 4] = lift * 255f
        }
    }
}

// The haze gathers the light of a wide part of the content.
private const val EdgeHaze = 35f

private const val LumaRed = 0.2126f
private const val LumaGreen = 0.7152f
private const val LumaBlue = 0.0722f
