package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawModifierNode
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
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
public fun Modifier.quvenGlassInk(): Modifier = then(InkElement).drawnOnce { picture, room ->
    // Before Android 10 the ground keeps its colours, as no blend takes them away.
    if (BlendMode.Color.isSupported()) {
        drawInked(picture, room, Weighed)
        drawInked(picture, room, Greyed)
        drawInked(picture, room, Raised)
    }
    drawInked(picture, room, Dimmed)
    drawInked(picture, room, Added)
}

/**
 * Draws this node's white glyph or words as Apple draws the entries of a tab bar that are not chosen: a little less than white, with a third of the light
 * of the glass under them, each colour by itself. Whole, they come out white as before; their edges stand brighter over glass of a strong colour.
 *
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassLabel(): Modifier = then(InkElement).drawnOnce { picture, room ->
    drawInked(picture, room, LabelDimmed)
    drawInked(picture, room, LabelAdded)
}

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
        traverseDescendants(InkElement) {
            found = true
            TraverseDescendantsAction.CancelTraversal
        }
        return found
    }
}

// Marks a node drawn as ink, which draws itself as a picture and blends with what lies under it.
private object InkElement : ModifierNodeElement<InkNode>() {

    override fun create(): InkNode = InkNode()

    override fun update(node: InkNode) = Unit

    override fun hashCode(): Int = 0

    override fun equals(other: Any?): Boolean = other === this
}

private class InkNode : Modifier.Node(), TraversableNode {
    override val traverseKey: Any get() = InkElement
}

// Draws the node into a picture, a little wider than itself, and hands it to be laid down, or draws it as it is where no picture is asked for.
private fun Modifier.drawnOnce(laid: DrawScope.(picture: GraphicsLayer, room: Rect) -> Unit): Modifier = drawWithCache { drawnOnce({ true }, laid) }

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

// Read on a chosen tab at rest and under its held lens, over ten pages of an iPhone and eight of an iPad with iOS 27, within 0.6 levels of 255:
// the share kept of the ground's light, that light being the ground's colours weighed by the ink's.
private const val GroundKept = 0.6f

// What red, green and blue count for in the luminance [BlendMode.Color] keeps.
private const val RedLuminance = 0.3f
private const val GreenLuminance = 0.59f
private const val BlueLuminance = 0.11f

// How much of a pixel the ink covers from where the pixel counts as whole. Only there is the ground weighed and raised: raising multiplies whatever a
// letter's edge leaves of the ground, and drew a light line about every letter. An edge takes the ground's luminance, the same over a grey.
private const val WholeFrom = 0.8f
private const val FullLight = 255f
private val WhereWhole = floatArrayOf(0f, 0f, 0f, FullLight, -FullLight * FullLight * WholeFrom)

// Letters reach a little past the box they are measured in.
private const val Overhang = 4f

// Leaves of each of the ground's colours as much as the ink has of it, less what the luminance taken next counts it for.
private val Weighed = inkPaint(
    BlendMode.Multiply,
    red = floatArrayOf(BlueLuminance / RedLuminance, 0f, 0f, 0f, 0f),
    green = floatArrayOf(0f, BlueLuminance / GreenLuminance, 0f, 0f, 0f),
    blue = floatArrayOf(0f, 0f, 1f, 0f, 0f),
    coverage = WhereWhole,
)

// A grey laid in its hue alone keeps the ground's luminance. Taking the ground's saturation instead gives the same grey on paper, and black on a
// Mali GPU wherever the ground has a colour and the ink is clear.
private val Greyed = floatArrayOf(0f, 0f, 0f, 0f, FullLight / 2f).let { grey ->
    inkPaint(BlendMode.Color, grey, grey, grey, coverage = floatArrayOf(0f, 0f, 0f, 1f / WholeFrom, 0f))
}

// Brings the grey back up to the ground's light: a dodge divides it by what a colour lacks to white, here by the sum of the ink's colours.
private val Raised = floatArrayOf(-BlueLuminance, -BlueLuminance, -BlueLuminance, 0f, FullLight).let { inkPaint(BlendMode.ColorDodge, it, it, it, WhereWhole) }

private val Dimmed = keeping(GroundKept)

private val Added = Paint().apply { blendMode = BlendMode.Plus }

// Read on the bars of an iPhone and of an iPad with iOS 27 over pages of four colours, at rest and under a finger, within 0.3 levels of 255 at rest, where
// plain white is 7 off: how white an entry is, and the share it keeps of what lies under it.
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
