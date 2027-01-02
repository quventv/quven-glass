package tv.quven.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.node.traverseAncestors
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize

/**
 * The content glass surfaces stand over: one source records it into a layer every time it draws, and every surface
 * reading the backdrop draws that layer again under itself, bent, blurred and lit.
 *
 * @property seeThrough Whether glass over this backdrop keeps the source's own alpha, letting what lies under the glass
 * show where the source drew nothing: the backdrop a control records its own track into, which a lens over it bends.
 */
@Stable
public class QuvenGlassBackdrop internal constructor(internal val seeThrough: Boolean = false) : GlassGround {

    private val readers = mutableListOf<BackdropReader>()

    /** Gets the layer the source records its content into, or `null` while no source is attached. */
    internal var layer: GraphicsLayer? = null
        private set

    /** Gets the position of the source in the root, or [Offset.Unspecified] before it is placed. */
    internal var origin: Offset = Offset.Unspecified
        private set

    /** Gets how many times its size the source shows in the root, as one in a bar that grows under a finger does. */
    internal var scale: Float = 1f
        private set

    /**
     * Gets where a finger presses the source, in the root, or `null` while none does, which interactive glass letting
     * presses through lights under.
     */
    internal var finger: Offset? by mutableStateOf(null)
        private set

    /**
     * Follows the finger pressing the source.
     *
     * @param at Where the finger presses, in the root, or `null` once it lifts.
     */
    internal fun touch(at: Offset?) {
        finger = at
    }

    /**
     * Adds a source, which records its content into [layer].
     *
     * @param layer The layer the source records into.
     */
    internal fun attach(layer: GraphicsLayer) {
        this.layer = layer
        notifyReaders()
    }

    /**
     * Removes the source that records into [layer]; a later source that replaced it stays attached.
     *
     * @param layer The layer the source recorded into.
     */
    internal fun detach(layer: GraphicsLayer) {
        if (this.layer !== layer) return
        this.layer = null
        origin = Offset.Unspecified
        notifyReaders()
    }

    /**
     * Places the source at [origin] in the root.
     *
     * @param origin The source's position in the root.
     * @param scale How many times its size it shows there.
     */
    internal fun place(origin: Offset, scale: Float = 1f) {
        if (this.origin == origin && this.scale == scale) return
        this.origin = origin
        this.scale = scale
        notifyReaders()
    }

    /**
     * Returns where a point of the root lies in what the source recorded.
     *
     * @param inRoot The point.
     * @return The point in the source's own coordinates, or [Offset.Unspecified] before the source is placed.
     */
    internal fun toSource(inRoot: Offset): Offset = if (origin.isSpecified && inRoot.isSpecified) (inRoot - origin) / scale else Offset.Unspecified

    /**
     * Adds a surface to tell whenever the source attaches, detaches or moves.
     *
     * @param reader The surface.
     */
    internal fun addReader(reader: BackdropReader) {
        readers += reader
    }

    /**
     * Removes a surface added by [addReader].
     *
     * @param reader The surface.
     */
    internal fun removeReader(reader: BackdropReader) {
        readers -= reader
    }

    override fun DrawScope.drawUnder(at: Offset) {
        val page = layer ?: return
        val offset = origin - at
        if (offset.isSpecified) translate(offset.x, offset.y) { drawLayer(page) }
    }

    override fun liesUnder(node: DelegatableNode): Boolean = !node.isInsideSourceOf(this)

    private fun notifyReaders() {
        for (index in readers.indices.reversed()) readers.getOrNull(index)?.onBackdropChanged()
    }
}

/** Defines the content under a source that can be recorded with it. */
internal interface GlassGround {

    /**
     * Draws what lies there.
     *
     * @param at Where the origin of this scope stands in the root.
     */
    fun DrawScope.drawUnder(at: Offset)

    /**
     * Returns a value indicating whether this lies under a node, rather than holding it: what holds a node cannot be recorded under it.
     *
     * @param node The node.
     * @return `true` if it lies under the node; otherwise, `false`.
     */
    fun liesUnder(node: DelegatableNode): Boolean = true
}

/**
 * Remembers what a control stands over: the page behind [backdrop] and, over it, the glass of the container it stands in.
 *
 * @param backdrop The page's backdrop, or `null` for none.
 * @return What lies there, the furthest first.
 */
@Composable
internal fun rememberGrounds(backdrop: QuvenGlassBackdrop?): List<GlassGround> {
    val container = LocalGlassContainer.current?.takeIf { it.backdrop === backdrop }
    return remember(backdrop, container) { listOfNotNull(backdrop, container) }
}

/** A surface that draws a [QuvenGlassBackdrop] again and must redraw when its source changes. */
internal fun interface BackdropReader {

    /** Invoked when the source attaches, detaches or moves. */
    fun onBackdropChanged()
}

/**
 * Creates and remembers a [QuvenGlassBackdrop].
 *
 * @return The backdrop.
 */
@Composable
public fun rememberQuvenGlassBackdrop(): QuvenGlassBackdrop = remember { QuvenGlassBackdrop() }

/** Provides the backdrop glass surfaces stand over, or `null` where they stand over none and draw the static material. */
public val LocalQuvenGlassBackdrop: ProvidableCompositionLocal<QuvenGlassBackdrop?> = staticCompositionLocalOf { null }

/**
 * Records this node's content into [backdrop] while drawing it as usual, so glass surfaces drawn after it can stand
 * over it. A glass surface inside the source would draw itself into its own backdrop, so it draws the static material.
 * The source stands in a layer of its own, so glass redrawing beside it, as it animates, records nothing again.
 *
 * @param backdrop The backdrop to record into.
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassSource(backdrop: QuvenGlassBackdrop): Modifier = quvenGlassSource(backdrop, beneath = emptyList())

/**
 * Records this node's content into [backdrop] together with the page it stands on, so glass drawn after it stands over both: a lens over a
 * bar of glass sees the page through the bar. The page is recorded and not drawn again; this node reads it as its own backdrop, and what is
 * drawn over the node reads [backdrop].
 *
 * @param backdrop The backdrop to record into.
 * @param over The page's backdrop, which this node's own glass stands over.
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassSource(backdrop: QuvenGlassBackdrop, over: QuvenGlassBackdrop): Modifier = quvenGlassSource(backdrop, beneath = listOf(over))

/**
 * Records this node's content into [backdrop], over what [beneath] holds, so glass drawn after both stands over the two of them
 * together, as a menu stands over the card it lifted off the page or the lens of a bar over the bar. What lies beneath is recorded
 * and not drawn again.
 *
 * @param backdrop The backdrop to record into.
 * @param beneath What this node is drawn over, the furthest first; empty for a source that stands for itself.
 * @return The decorated modifier.
 */
internal fun Modifier.quvenGlassSource(backdrop: QuvenGlassBackdrop, beneath: List<GlassGround>): Modifier =
    graphicsLayer() then GlassSourceElement(backdrop, beneath)

private data class GlassSourceElement(val backdrop: QuvenGlassBackdrop, val beneath: List<GlassGround>) : ModifierNodeElement<GlassSourceNode>() {
    override fun create(): GlassSourceNode = GlassSourceNode(backdrop, beneath)

    override fun update(node: GlassSourceNode) {
        node.update(backdrop, beneath)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "quvenGlassSource"
        properties["backdrop"] = backdrop
    }
}

/**
 * Returns a value indicating whether this node lies inside the source of [backdrop].
 *
 * @param backdrop The backdrop.
 * @return `true` if an ancestor records into [backdrop]; otherwise, `false`.
 */
internal fun DelegatableNode.isInsideSourceOf(backdrop: QuvenGlassBackdrop): Boolean {
    var inside = false
    traverseAncestors(GlassSourceNode.Key) { ancestor ->
        inside = (ancestor as GlassSourceNode).records(backdrop)
        !inside
    }
    return inside
}

private class GlassSourceNode(private var backdrop: QuvenGlassBackdrop, private var beneath: List<GlassGround>) :
    Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, TraversableNode, PointerInputModifierNode {

    override val traverseKey: Any = Key

    fun records(backdrop: QuvenGlassBackdrop): Boolean = this.backdrop === backdrop

    private var layer: GraphicsLayer? = null
    private var under: List<GlassGround> = emptyList()

    fun update(backdrop: QuvenGlassBackdrop, beneath: List<GlassGround>) {
        this.beneath = beneath
        findUnder()
        if (this.backdrop === backdrop) return
        layer?.let(this.backdrop::detach)
        this.backdrop = backdrop
        layer?.let(backdrop::attach)
    }

    // A layer that holds this node would record itself.
    private fun findUnder() {
        under = if (isAttached) beneath.filter { it.liesUnder(this) } else emptyList()
    }

    override fun onAttach() {
        findUnder()
        val created = requireGraphicsContext().createGraphicsLayer()
        layer = created
        backdrop.attach(created)
    }

    override fun onDetach() {
        backdrop.touch(null)
        layer?.let {
            backdrop.detach(it)
            requireGraphicsContext().releaseGraphicsLayer(it)
        }
        layer = null
    }

    override fun ContentDrawScope.draw() {
        val recording = layer ?: return drawContent()
        recording.record {
            // The page keeps its size however large the source shows.
            scale(1f / backdrop.scale, Offset.Zero) { for (ground in under) with(ground) { drawUnder(backdrop.origin) } }
            this@draw.drawContent()
        }
        if (under.isEmpty()) drawLayer(recording) else drawContent()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        backdrop.place(coordinates.positionInRoot(), coordinates.scaleInRoot())
    }

    // The source observes the pointer without consuming it.
    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Initial) return
        val change = pointerEvent.changes.firstOrNull() ?: return
        val origin = backdrop.origin
        backdrop.touch(if (change.pressed && origin.isSpecified) origin + change.position else null)
    }

    override fun onCancelPointerInput() = backdrop.touch(null)

    // What lies under the source receives the press too.
    override fun sharePointerInputWithSiblings(): Boolean = true

    companion object Key
}
