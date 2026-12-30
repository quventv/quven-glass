package tv.quven.glass

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerCompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** How content meets the bars standing over its edges, as Apple's scroll edge effects draw it since iOS 27. */
public enum class QuvenGlassScrollEdgeStyle(internal val look: ScrollEdgeLook) {
    /** The content blurs and darkens progressively towards the edge of the screen, so the bar floats over it. */
    Soft(SoftScrollEdge),

    /** The content shows through a band of dark glass as tall as the bar, ending on a sharp line. */
    Hard(HardScrollEdge()),
}

/**
 * Draws the scroll edge effect of Apple's bars over this content, under a bar of [top] at its top edge and one of [bottom] at its bottom
 * edge. Apply it to the content that scrolls under the bars, not to the bars. The blur needs Android 12; before it the content only darkens.
 *
 * @param top The height of the bar standing over the top edge, or 0 for none.
 * @param bottom The height of the bar standing over the bottom edge, or 0 for none.
 * @param style How the content meets the bars.
 * @param color A colour laid over a hard edge's band, opaque to hide the content, or [Color.Unspecified] for the system's glass.
 * @return The modifier.
 */
public fun Modifier.quvenGlassScrollEdge(
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    style: QuvenGlassScrollEdgeStyle = QuvenGlassScrollEdgeStyle.Soft,
    color: Color = Color.Unspecified,
): Modifier =
    // Kept offscreen, so glass animating over the content reads its blurred edges instead of blurring them again.
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen) then ScrollEdgeElement(top, bottom, style.look.covered(color))

private data class ScrollEdgeElement(val top: Dp, val bottom: Dp, val look: ScrollEdgeLook) : ModifierNodeElement<ScrollEdgeNode>() {

    override fun create(): ScrollEdgeNode = ScrollEdgeNode(top, bottom, look)

    override fun update(node: ScrollEdgeNode) = node.stand(top, bottom, look)

    override fun InspectorInfo.inspectableProperties() {
        name = "quvenGlassScrollEdge"
        properties["top"] = top
        properties["bottom"] = bottom
        properties["look"] = look
    }
}

private class ScrollEdgeNode(top: Dp, bottom: Dp, look: ScrollEdgeLook) : Modifier.Node(), DrawModifierNode {

    private var layers: EdgeLayers? = null
    private var edges = barredEdges(top, bottom, look)

    /** Stands the edges under other bars, or draws them with another look. */
    fun stand(top: Dp, bottom: Dp, look: ScrollEdgeLook) {
        edges = barredEdges(top, bottom, look)
    }

    override fun onAttach() {
        layers = EdgeLayers(requireGraphicsContext())
    }

    override fun onDetach() {
        layers?.release()
        layers = null
    }

    override fun ContentDrawScope.draw() {
        val drawn = layers
        if (drawn == null || edges.isEmpty()) return drawContent()
        drawn.content.record { this@draw.drawContent() }
        drawLayer(drawn.content)
        edges.forEach { edge -> with(edge) { draw(drawn) } }
    }
}

/**
 * The layers a content's edges are drawn through.
 *
 * @param graphics The graphics context they are created in and released to.
 */
private class EdgeLayers(private val graphics: GraphicsContext) {
    /** The content as it stands. */
    val content: GraphicsLayer = graphics.createGraphicsLayer()

    private val top = graphics.createGraphicsLayer()
    private val bottom = graphics.createGraphicsLayer()

    /** The content's blurs, which both bands share. */
    val blurs: BackdropAura = BackdropAura(graphics, content)

    /**
     * Returns the layer of an edge's band.
     *
     * @param isTop Whether the edge is the top one.
     * @return The layer.
     */
    fun bandOf(isTop: Boolean): GraphicsLayer = if (isTop) top else bottom

    /** Releases the layers. */
    fun release() {
        blurs.release()
        listOf(content, top, bottom).forEach(graphics::releaseGraphicsLayer)
    }
}

// The edges that stand under a bar, the top one first.
private fun barredEdges(top: Dp, bottom: Dp, look: ScrollEdgeLook): List<BarredEdge> =
    listOf(BarredEdge(look, top.value, isTop = true), BarredEdge(look, bottom.value, isTop = false)).filter { it.bar > 0f }

/**
 * One edge of the content under its bar, which keeps its shades from frame to frame.
 *
 * @property look What the edge makes of the content.
 * @property bar The height of the bar, in dp.
 * @property isTop Whether the edge is the top one.
 */
private class BarredEdge(private val look: ScrollEdgeLook, val bar: Float, private val isTop: Boolean) {

    private var shades: EdgeShades? = null

    /** Draws the edge over the content of [layers]. */
    fun DrawScope.draw(layers: EdgeLayers) {
        val shades = shades?.takeIf { it.density == density } ?: EdgeShades(look, bar, isTop, density).also { shades = it }
        val band = layers.bandOf(isTop)
        val reach = shades.reach
        val from = if (isTop) 0f else size.height - reach
        // Made before the band is recorded: a density read inside a recording asks for itself without end.
        val blurs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blursOf(layers.blurs, shades) else emptyList()
        band.compositingStrategy = LayerCompositingStrategy.Offscreen
        band.colorFilter = look.tone
        band.record(IntSize(size.width.roundToInt(), reach.roundToInt())) {
            translate(top = -from) { drawLayer(layers.content) }
            blurs.forEach { blur -> masked(blur.mask) { translate(top = -from) { scale(1f / blur.scale, 1f / blur.scale, pivot = Offset.Zero) { drawLayer(blur.layer) } } } }
        }
        translate(top = from) {
            drawLayer(band)
            val box = Size(size.width, reach)
            if (look.cover.isSpecified) drawRect(look.cover, size = box)
            drawRect(shades.dimmed, size = box)
        }
    }

    // Each blur is made of the content, or of the one before it where it is far wider.
    private fun DrawScope.blursOf(aura: BackdropAura, shades: EdgeShades): List<SharedBlur> = with(aura) {
        val made = mutableListOf<SharedBlur>()
        look.blurs.forEachIndexed { index, blur ->
            val last = made.lastOrNull()
            val finer = look.blurs.getOrNull(index - 1)?.sigma
            val sigma = blur.sigma * density
            val isFarWider = last != null && finer != null && blur.sigma > finer * FarWider
            val layer = if (isFarWider) widened(last.layer, finer * density, sigma) else blurredBy(sigma)
            if (layer != null) made += SharedBlur(layer, if (isFarWider) last.scale * BackdropAura.Scale else BackdropAura.Scale, shades.blurs[index])
        }
        made
    }

    private fun DrawScope.masked(mask: Brush, content: DrawScope.() -> Unit) {
        val canvas = drawContext.canvas
        canvas.saveLayer(size.toRect(), Paint())
        content()
        drawRect(mask, blendMode = BlendMode.DstIn)
        canvas.restore()
    }
}

/**
 * The shades of an edge at one density: black whose opacity is, row by row, how much of the content the look dims, blurs and hazes.
 *
 * @param look What the edge makes of the content.
 * @param bar The height of the bar, in dp.
 * @param isTop Whether the edge is the top one.
 * @property density The density they are made for.
 */
private class EdgeShades(look: ScrollEdgeLook, bar: Float, private val isTop: Boolean, val density: Float) {
    /** How deep the edge reaches, in pixels. */
    val reach: Float = look.reach(bar) * density

    /** How much black lies over each row. */
    val dimmed: Brush = shade { look.dimmed(it, bar) }

    /** How much of each row the look's blurs cover, in their order. */
    val blurs: List<Brush> = look.blurs.map { blur -> shade { blur.share(it, bar) } }

    private fun shade(opacity: (Float) -> Float): Brush {
        val stops = Array(ShadeStops) { index ->
            val at = index / (ShadeStops - 1f)
            at to Color.Black.copy(alpha = opacity((if (isTop) at else 1f - at) * reach / density))
        }
        return Brush.verticalGradient(*stops, startY = 0f, endY = reach)
    }
}

/**
 * A blur of the content laid over it.
 *
 * @property layer The blur.
 * @property scale Its size as a share of the content's.
 * @property mask How much of each row it covers.
 */
private class SharedBlur(val layer: GraphicsLayer, val scale: Float, val mask: Brush)

// How many times wider than the blur before it a blur is made of that one, which holds all it needs.
private const val FarWider = 4f
private const val ShadeStops = 16
