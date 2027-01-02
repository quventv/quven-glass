package tv.quven.glass

import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lays out [content] in a box whose Liquid Glass surfaces are drawn together in the container's [style]: surfaces
 * closer than [spacing] flow into one another along their facing edges, and touch where they swell into each other,
 * as one piece of glass would. A container joins up to four surfaces; any further one draws on its own, in its own
 * material. Below Android 13, or without a backdrop, every surface draws the static material on its own.
 *
 * @param modifier Modifier applied to the container.
 * @param style The material every surface in the container is drawn in.
 * @param spacing The distance below which two surfaces start to join.
 * @param backdrop The backdrop the surfaces stand over, or `null` to draw the static material.
 * @param content The content, whose [quvenLiquidGlass] surfaces over [backdrop] the container draws.
 */
@Composable
public fun QuvenGlassContainer(
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    spacing: Dp = DefaultGlassSpacing,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    content: @Composable BoxScope.() -> Unit,
): Unit = GlassContainer(modifier, style, { spacing }, backdrop, shown = null, content)

/**
 * Lays out [content] as [QuvenGlassContainer] does, in a material and at a spacing that may change at every frame.
 *
 * @param modifier Modifier applied to the container.
 * @param style The material every surface in the container is drawn in.
 * @param spacing Reads the distance below which two surfaces start to join.
 * @param backdrop The backdrop the surfaces stand over, or `null` to draw the static material.
 * @param shown Turns the material into what it shows at this frame, or `null` for the whole of it.
 * @param content The content, whose surfaces over [backdrop] the container draws.
 */
@Composable
internal fun GlassContainer(
    modifier: Modifier,
    style: QuvenGlassStyle,
    spacing: () -> Dp,
    backdrop: QuvenGlassBackdrop?,
    shown: ((QuvenGlassStyle) -> QuvenGlassStyle)?,
    content: @Composable BoxScope.() -> Unit,
) {
    if (backdrop == null || !QuvenGlass.isLiquidSupported) {
        Box(modifier, content = content)
        return
    }
    val state = remember(backdrop) { GlassContainerState(backdrop) }
    // Surfaces inside join the container's glass unless they name another backdrop.
    CompositionLocalProvider(LocalGlassContainer provides state, LocalQuvenGlassBackdrop provides backdrop) {
        Box(modifier.then(GlassContainerElement(state, style, spacing, shown)), content = content)
    }
}

/** The distance below which two surfaces of a [QuvenGlassContainer] start to join, unless the caller names another. */
public val DefaultGlassSpacing: Dp = 16.dp

/**
 * The surfaces a [QuvenGlassContainer] draws, and the node that draws them.
 *
 * @property backdrop The backdrop the surfaces stand over.
 */
internal class GlassContainerState(val backdrop: QuvenGlassBackdrop) : GlassGround {

    private val surfaces = mutableListOf<LiquidGlassNode>()

    /** Gets how many surfaces the container draws. */
    val joined: Int
        get() = surfaces.size

    /** Gets or sets the node that draws the surfaces. */
    var node: GlassContainerNode? = null

    /**
     * Adds a surface the container draws, while it draws fewer than [MaxGlassSurfaces].
     *
     * @param surface The surface.
     * @return `true` if the container draws it; `false` for a surface left to draw itself.
     */
    fun add(surface: LiquidGlassNode): Boolean {
        if (surfaces.size >= MaxGlassSurfaces) return false
        surfaces += surface
        invalidate()
        return true
    }

    /**
     * Removes a surface added by [add].
     *
     * @param surface The surface.
     */
    fun remove(surface: LiquidGlassNode) {
        surfaces -= surface
        invalidate()
    }

    override fun DrawScope.drawUnder(at: Offset) {
        node?.run { drawGlassAgain(at) }
    }

    /** Invalidates the surfaces. */
    fun invalidate() {
        node?.takeIf { it.isAttached }?.invalidateDraw()
    }

    /**
     * Returns the surfaces in the coordinates of [target].
     *
     * @param target The container's coordinates.
     * @return The placed surfaces, in the order they were added.
     */
    @RequiresApi(33)
    fun surfacesIn(target: LayoutCoordinates): List<GlassSurface> =
        surfaces.mapNotNull { it.surfaceIn(target) }
}

/** Provides the container whose surfaces a [quvenLiquidGlass] node hands its drawing to. */
internal val LocalGlassContainer = staticCompositionLocalOf<GlassContainerState?> { null }

private data class GlassContainerElement(
    val state: GlassContainerState,
    val style: QuvenGlassStyle,
    val spacing: () -> Dp,
    val shown: ((QuvenGlassStyle) -> QuvenGlassStyle)?,
) : ModifierNodeElement<GlassContainerNode>() {

    @RequiresApi(33)
    override fun create(): GlassContainerNode = GlassContainerNode(state, style, spacing, shown)

    @RequiresApi(33)
    override fun update(node: GlassContainerNode) {
        node.update(state, style, spacing, shown)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "quvenGlassContainer"
        properties["style"] = style
        properties["spacing"] = spacing()
    }
}

/**
 * Draws the surfaces of a [QuvenGlassContainer] in one Liquid Glass layer, under the container's content.
 *
 * @param state The container's surfaces.
 * @param style The material.
 * @param spacing Reads the distance below which two surfaces start to join.
 * @param shown Turns the material into what it shows at this frame, or `null` for the whole of it.
 */
@RequiresApi(33)
internal class GlassContainerNode(
    private var state: GlassContainerState,
    private var style: QuvenGlassStyle,
    private var spacing: () -> Dp,
    private var shown: ((QuvenGlassStyle) -> QuvenGlassStyle)?,
) : GlassPaintingNode() {

    /**
     * Applies the arguments of a recomposed container; a container whose backdrop changed hands over a new state, whose
     * surfaces it draws from then on.
     *
     * @param state The container's surfaces.
     * @param style The material.
     * @param spacing Reads the distance below which two surfaces start to join.
     * @param shown Turns the material into what it shows at this frame, or `null` for the whole of it.
     */
    fun update(state: GlassContainerState, style: QuvenGlassStyle, spacing: () -> Dp, shown: ((QuvenGlassStyle) -> QuvenGlassStyle)?) {
        if (state !== this.state) {
            if (isAttached) release()
            this.state = state
            if (isAttached) adopt()
        }
        this.style = style
        this.spacing = spacing
        this.shown = shown
        invalidateDraw()
    }

    override fun onAttach() = adopt()

    override fun onDetach() {
        release()
        releasePainter()
    }

    private fun adopt() {
        state.node = this
        painter.attach(state.backdrop)
        state.backdrop.addReader(this)
    }

    private fun release() {
        if (state.node === this) state.node = null
        state.backdrop.removeReader(this)
    }

    /**
     * Draws the glass as it was last painted.
     *
     * @param at Where the origin of this scope stands in the root.
     */
    fun DrawScope.drawGlassAgain(at: Offset) = with(painter) { repaint(at) }

    override fun ContentDrawScope.draw() {
        coordinates?.takeIf { it.isAttached }?.let { placed ->
            with(painter) { paint(state.surfacesIn(placed), state.backdrop, shown?.invoke(style) ?: style, spacing().toPx()) }
        }
        drawContent()
    }
}
