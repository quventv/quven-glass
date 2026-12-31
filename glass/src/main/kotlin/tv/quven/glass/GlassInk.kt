package tv.quven.glass

import androidx.compose.ui.Modifier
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
 * White ink needs none of it.
 *
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassInk(): Modifier = drawnOnce { picture, room ->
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
 * Draws this node, while [isEnlarged], as the picture of it at its own size: what scales the node then enlarges letters already drawn, between two
 * pixels where that is where they fall, as the system does with the words of a held track. Letters drawn anew come out sharper and on whole pixels.
 *
 * @param isEnlarged Reads whether anything scales the node.
 * @return The decorated modifier.
 */
internal fun Modifier.enlargedAsDrawn(isEnlarged: () -> Boolean): Modifier = drawnOnce(isEnlarged) { picture, room -> lay(picture, room) }

// Draws the node into a picture, a little wider than itself, and hands it to be laid down, or draws it as it is where no picture is asked for.
private fun Modifier.drawnOnce(isAsked: () -> Boolean = { true }, laid: DrawScope.(picture: GraphicsLayer, room: Rect) -> Unit): Modifier = drawWithCache {
    val picture = obtainGraphicsLayer().apply { compositingStrategy = CompositingStrategy.Offscreen }
    val room = size.toRect().inflate(Overhang)
    onDrawWithContent {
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

private val Dimmed = Paint().apply {
    colorFilter = ColorFilter.tint(Color.Black)
    alpha = 1f - GroundKept
}

private val Added = Paint().apply { blendMode = BlendMode.Plus }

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
