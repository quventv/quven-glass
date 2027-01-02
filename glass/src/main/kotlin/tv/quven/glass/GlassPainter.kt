package tv.quven.glass

import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.node.requireView
import kotlin.math.abs

/**
 * Represents the painter of a node's glass surfaces: Liquid Glass over the backdrop once both are placed, and the static material
 * otherwise or where the node lies inside the backdrop's own source.
 *
 * @param node The node the painter draws for, whose graphics context holds its layer.
 */
@RequiresApi(33)
internal class GlassPainter(private val node: DelegatableNode) {

    private var renderer: LiquidGlassRenderer? = null
    private val staticPath = Path()

    /** Gets the node's position in the root, or [Offset.Unspecified] before it is placed. */
    var origin: Offset = Offset.Unspecified
        private set

    // How many times larger than in its own coordinates the node stands.
    private var scale = 1f

    /** Gets a value indicating whether the node lies inside the source of the backdrop it was attached to. */
    var isInsideSource: Boolean = false
        private set

    /**
     * Adds the painter to the observers of [backdrop].
     *
     * @param backdrop The backdrop the node stands over.
     */
    fun attach(backdrop: QuvenGlassBackdrop) {
        isInsideSource = node.isInsideSourceOf(backdrop)
    }

    /** Releases the layer and forgets the node's place. */
    fun detach() {
        renderer?.release()
        renderer = null
        origin = Offset.Unspecified
        isInsideSource = false
    }

    /**
     * Records where the node now stands.
     *
     * @param coordinates The node's coordinates.
     * @return `true` if the node moved or changed its scale; otherwise, `false`.
     */
    fun place(coordinates: LayoutCoordinates): Boolean {
        val position = coordinates.positionInRoot()
        val stands = coordinates.scaleInRoot()
        if (position == origin && stands == scale) return false
        origin = position
        scale = stands
        return true
    }

    /**
     * Draws [surfaces] over [backdrop].
     *
     * @param surfaces The surfaces, in the coordinates of this scope.
     * @param backdrop The backdrop the surfaces stand over.
     * @param style The material.
     * @param blend The distance over which two surfaces join, in pixels.
     */
    fun DrawScope.paint(surfaces: List<GlassSurface>, backdrop: QuvenGlassBackdrop, style: QuvenGlassStyle, blend: Float) {
        if (surfaces.isEmpty()) return
        val source = backdrop.layer
        val place = backdrop.toSource(origin)
        if (isInsideSource || source == null || place.isUnspecified) {
            surfaces.forEach { drawStaticSurface(it, style, staticPath) }
            return
        }
        val drawer = renderer ?: LiquidGlassRenderer(node.requireGraphicsContext()).also { renderer = it }
        val screen = GlassScreen.of(node.requireView().resources.configuration)
        fun DrawScope.draw(standing: List<GlassSurface>) =
            with(drawer) { drawGlass(standing, style, blend, source, place, backdrop.seeThrough, screen) }
        // The glass is worked out at its size beside its backdrop.
        val seen = (scale / backdrop.scale).takeIf { abs(it - 1f) > ScaleStep } ?: 1f
        if (seen == 1f) draw(surfaces) else scale(1f / seen, Offset.Zero) { draw(surfaces.map { it.scaledFromOrigin(seen) }) }
    }

    /**
     * Draws the glass as it was last painted, for a source recorded over it.
     *
     * @param at Where the origin of this scope stands in the root.
     */
    fun DrawScope.repaint(at: Offset) {
        val painted = renderer ?: return
        val offset = origin - at
        if (offset.isSpecified) translate(offset.x, offset.y) { with(painted) { drawAgain() } }
    }
}

/**
 * Returns how many times its size a node shows in the root.
 *
 * @return The scale, 1 where it is too near to matter.
 */
internal fun LayoutCoordinates.scaleInRoot(): Float {
    if (size.width == 0) return 1f
    val across = localToRoot(Offset(size.width.toFloat(), 0f)) - localToRoot(Offset.Zero)
    val scale = across.getDistance() / size.width
    return if (scale.isFinite() && abs(scale - 1f) > ScaleStep) scale else 1f
}

// The least change of scale worth working the glass out anew.
private const val ScaleStep = 0.0005f

/**
 * A node that paints glass over a backdrop: it keeps the painter, follows where it stands, and redraws when the backdrop
 * changes or the node moves.
 */
@RequiresApi(33)
internal abstract class GlassPaintingNode : DelegatingNode(), DrawModifierNode, GlobalPositionAwareModifierNode, BackdropReader {

    /** Gets the painter that draws the node's glass. */
    protected val painter: GlassPainter = GlassPainter(this)

    /** Gets where the node stands, or `null` while it is not placed. */
    protected var coordinates: LayoutCoordinates? = null
        private set

    override fun onBackdropChanged() {
        invalidateDraw()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        if (painter.place(coordinates)) onMoved()
    }

    /** Invalidates the drawing after the node has moved. */
    protected open fun onMoved() {
        invalidateDraw()
    }

    /** Releases the painter's layer and forgets where the node stood. */
    protected fun releasePainter() {
        painter.detach()
        coordinates = null
    }
}
