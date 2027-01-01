package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawModifierNode
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSupported
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.TraversableNode.Companion.TraverseDescendantsAction
import androidx.compose.ui.node.traverseAncestors
import androidx.compose.ui.node.traverseDescendants
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil

/**
 * Draws this node's glyph or words, in a colour of their own, as ink on glass: the colour is added to three fifths of the light of what lies under it,
 * as much of each colour as the ink itself has, so it brightens with the glass, keeps its hue and stays legible over any of it, as Apple draws a
 * chosen tab and a destructive action. Blue ink takes nothing from red glass but the little blue and green that glass has.
 *
 * The glyph or the words are drawn once and that picture laid down, wherever the node stands and however it is scaled: a held lens magnifies
 * the letters of a tab as they stand, softly, as the system does, where letters drawn anew would come out sharper.
 *
 * White ink needs none of it: buttons, menus and sheets draw plain white, and the entries of a tab bar have [quvenGlassLabel].
 *
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassInk(): Modifier = this then InkElement(GlassInk.Coloured)

/**
 * Draws this node's white glyph or words as the entries of a tab bar that are not chosen: a little less than white, with a third of the light
 * of the glass under them, each colour by itself.
 *
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassLabel(): Modifier = this then InkElement(GlassInk.Label)

/**
 * Keeps the ink inside this node to itself while [isApart] says the node is drawn into a layer of its own, faded or blurred, where ink
 * would meet an empty layer and not the glass.
 *
 * @param isApart Reads whether the node is drawn apart from the glass under it.
 * @return The decorated modifier.
 */
internal fun Modifier.inkApart(isApart: () -> Boolean): Modifier = this then InkApartElement(isApart)

/**
 * Draws this node, while [isEnlarged], as the picture of it at its own size: what scales the node then enlarges letters already drawn, between two
 * pixels where that is where they fall, as the system does with the words of a held track. Letters drawn anew come out sharper and on whole pixels.
 * A node that holds ink is left as it is: ink is a picture already, and has to meet the glass and not another picture.
 *
 * @param isEnlarged Reads whether anything scales the node.
 * @return The decorated modifier.
 */
internal fun Modifier.enlargedAsDrawn(isEnlarged: () -> Boolean): Modifier = this then EnlargedElement(isEnlarged)

private data class EnlargedElement(val isEnlarged: () -> Boolean) : ModifierNodeElement<EnlargedNode>() {

    override fun create(): EnlargedNode = EnlargedNode(isEnlarged)

    override fun update(node: EnlargedNode) {
        node.isEnlarged = isEnlarged
    }
}

private class EnlargedNode(var isEnlarged: () -> Boolean) : DelegatingNode() {

    init {
        delegate(CacheDrawModifierNode { drawnOnce({ isEnlarged() && !holdsInk() }) { picture, room -> lay(picture, room) } })
    }

    private fun holdsInk(): Boolean {
        var found = false
        traverseDescendants(InkNode) {
            found = true
            TraverseDescendantsAction.CancelTraversal
        }
        return found
    }
}

/** Specifies how a picture of ink is laid on the glass under it. */
private enum class GlassInk {
    /** Ink of a colour of its own, which brightens with the glass. */
    Coloured {
        override fun DrawScope.laid(picture: GraphicsLayer, room: Rect) {
            // No blend mode removes the ground's colours before Android 10.
            if (BlendMode.Color.isSupported()) {
                drawInked(picture, room, Weighed)
                drawInked(picture, room, Greyed)
                drawInked(picture, room, Raised)
            }
            drawInked(picture, room, Dimmed)
            drawInked(picture, room, Added)
        }

        override fun DrawScope.laidApart(picture: GraphicsLayer, room: Rect) = drawInked(picture, room, Lightened)
    },

    /** The white of a tab bar's entries. */
    Label {
        override fun DrawScope.laid(picture: GraphicsLayer, room: Rect) {
            drawInked(picture, room, LabelDimmed)
            drawInked(picture, room, LabelAdded)
        }

        override fun DrawScope.laidApart(picture: GraphicsLayer, room: Rect) = lay(picture, room)
    }, ;

    /**
     * Lays the ink on what this scope has drawn.
     *
     * @param picture The picture of the ink.
     * @param room The bounds the picture fills.
     */
    abstract fun DrawScope.laid(picture: GraphicsLayer, room: Rect)

    /**
     * Lays the ink where the glass is not under it but under the layer the ink is drawn into.
     *
     * @param picture The picture of the ink.
     * @param room The bounds the picture fills.
     */
    abstract fun DrawScope.laidApart(picture: GraphicsLayer, room: Rect)
}

private data class InkElement(val ink: GlassInk) : ModifierNodeElement<InkNode>() {

    override fun create(): InkNode = InkNode(ink)

    override fun update(node: InkNode) {
        node.ink = ink
    }
}

private class InkNode(var ink: GlassInk) : DelegatingNode(), TraversableNode {

    override val traverseKey: Any get() = InkNode

    init {
        delegate(CacheDrawModifierNode { drawnOnce({ true }) { picture, room -> ink.run { if (isApart()) laidApart(picture, room) else laid(picture, room) } } })
    }

    private fun isApart(): Boolean {
        var apart = false
        traverseAncestors(InkApartNode) { node ->
            apart = (node as InkApartNode).isApart()
            !apart
        }
        return apart
    }

    companion object
}

private data class InkApartElement(val isApart: () -> Boolean) : ModifierNodeElement<InkApartNode>() {

    override fun create(): InkApartNode = InkApartNode(isApart)

    override fun update(node: InkApartNode) {
        node.isApart = isApart
    }
}

private class InkApartNode(var isApart: () -> Boolean) : Modifier.Node(), TraversableNode {

    override val traverseKey: Any get() = InkApartNode

    companion object
}

// Draws the node into a picture, or directly where none is needed.

private fun CacheDrawScope.drawnOnce(isAsked: () -> Boolean, laid: DrawScope.(picture: GraphicsLayer, room: Rect) -> Unit): DrawResult {
    val picture = obtainGraphicsLayer().apply { compositingStrategy = CompositingStrategy.Offscreen }
    val room = size.toRect().inflate(Overhang)
    return onDrawWithContent {
        if (!isAsked()) return@onDrawWithContent drawContent()
        picture.record(IntSize(ceil(room.width).toInt(), ceil(room.height).toInt())) {
            translate(Overhang, Overhang) { this@onDrawWithContent.drawContent() }
        }
        laid(picture, room)
    }
}

private fun DrawScope.lay(picture: GraphicsLayer, room: Rect) = translate(room.left, room.top) { drawLayer(picture) }

private fun DrawScope.drawInked(picture: GraphicsLayer, room: Rect, paint: Paint) = drawIntoCanvas { canvas ->
    canvas.saveLayer(room, paint)
    lay(picture, room)
    canvas.restore()
}

// The share kept of the ground's light, weighted by the ink's colours.
private const val GroundKept = 0.6f

// What red, green and blue count for in the luminance [BlendMode.Color] keeps.
private const val RedLuminance = 0.3f
private const val GreenLuminance = 0.59f
private const val BlueLuminance = 0.11f

// The coverage from which a pixel counts as whole.
// Raising a partly covered pixel would outline every letter.
private const val WholeFrom = 0.8f
private const val FullLight = 255f
private val WhereWhole = floatArrayOf(0f, 0f, 0f, FullLight, -FullLight * FullLight * WholeFrom)

// Glyphs may overhang their layout box.
private const val Overhang = 4f

// Scales each channel of the ground by the ink's, less its luminance.
private val Weighed = inkPaint(
    BlendMode.Multiply,
    red = floatArrayOf(BlueLuminance / RedLuminance, 0f, 0f, 0f, 0f),
    green = floatArrayOf(0f, BlueLuminance / GreenLuminance, 0f, 0f, 0f),
    blue = floatArrayOf(0f, 0f, 1f, 0f, 0f),
    coverage = WhereWhole,
)

// Hue alone keeps the ground's luminance.
// Saturation draws black on Mali GPUs where the ink is transparent.
private val Greyed = floatArrayOf(0f, 0f, 0f, 0f, FullLight / 2f).let { grey ->
    inkPaint(BlendMode.Color, grey, grey, grey, coverage = floatArrayOf(0f, 0f, 0f, 1f / WholeFrom, 0f))
}

// Restores the ground's light with a dodge.
private val Raised = floatArrayOf(-BlueLuminance, -BlueLuminance, -BlueLuminance, 0f, FullLight).let { inkPaint(BlendMode.ColorDodge, it, it, it, WhereWhole) }

private val Dimmed = keeping(GroundKept)

private val Added = Paint().apply { blendMode = BlendMode.Plus }

// Adds the light a panel's glass has under it on most pages.
private val Lightened = Paint().apply {
    val light = 0.2f * FullLight
    colorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, light, 0f, 1f, 0f, 0f, light, 0f, 0f, 1f, 0f, light, 0f, 0f, 0f, 1f, 0f)))
}

// An entry's white, and its share of the ground.
private const val LabelWhite = 0.935f
private const val LabelKept = 0.315f

private val LabelDimmed = keeping(LabelKept)

private val LabelAdded = Paint().apply {
    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(LabelWhite, LabelWhite, LabelWhite, 1f) })
    blendMode = BlendMode.Plus
}

/**
 * Makes the paint that leaves a share of the ground where the ink covers it.
 *
 * @param share The share kept, from 0 to 1.
 * @return The paint.
 */
private fun keeping(share: Float): Paint = Paint().apply {
    colorFilter = ColorFilter.tint(Color.Black)
    alpha = 1f - share
}

/**
 * Makes the paint that lays the ink on its ground in one pass, each value a row of what it takes of the ink's red, green, blue and coverage, and of light.
 *
 * @param mode How the pass meets the ground.
 * @param red What makes the red laid.
 * @param green What makes the green laid.
 * @param blue What makes the blue laid.
 * @param coverage What makes how much of a pixel is covered.
 * @return The paint.
 */
private fun inkPaint(mode: BlendMode, red: FloatArray, green: FloatArray, blue: FloatArray, coverage: FloatArray): Paint = Paint().apply {
    colorFilter = ColorFilter.colorMatrix(ColorMatrix(red + green + blue + coverage))
    blendMode = mode
}
