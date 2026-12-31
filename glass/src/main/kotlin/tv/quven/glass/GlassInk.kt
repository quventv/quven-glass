package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
 * so it brightens with the glass, keeps its hue and stays legible over any of it, as Apple draws a chosen tab and a destructive action.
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
    if (BlendMode.Color.isSupported()) drawInked(picture, room, Greyed)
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

// Read on an iPhone with iOS 27: the share kept of the ground's luminance, on a chosen tab at rest and under its held lens, over light and dark alike.
private const val GroundKept = 0.6f

// Letters reach a little past the box they are measured in.
private const val Overhang = 4f

// A grey laid in its hue alone keeps the ground's luminance. Taking the ground's saturation instead gives the same grey on paper, and black on a
// Mali GPU wherever the ground has a colour and the ink is clear.
private val Greyed = Paint().apply {
    colorFilter = ColorFilter.tint(Color.Gray)
    blendMode = BlendMode.Color
}

private val Dimmed = Paint().apply {
    colorFilter = ColorFilter.tint(Color.Black)
    alpha = 1f - GroundKept
}

private val Added = Paint().apply { blendMode = BlendMode.Plus }
