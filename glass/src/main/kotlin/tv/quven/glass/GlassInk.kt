package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas

/**
 * Draws this node's glyph or words, in a colour of their own, as ink on glass: the colour is added to half of what lies under it,
 * so it takes on the glass's light and stays legible over any of it, as Apple draws a chosen tab and a destructive action.
 *
 * White ink needs none of it.
 *
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassInk(): Modifier = drawWithContent {
    drawInked(Halved)
    drawInked(Added)
}

private fun ContentDrawScope.drawInked(paint: Paint) = drawIntoCanvas { canvas ->
    canvas.saveLayer(size.toRect().inflate(Overhang), paint)
    drawContent()
    canvas.restore()
}

// Read on an iPhone with iOS 27: 0.5 of the ground under a destructive action, 0.59 under a chosen tab's glyph.
private const val GroundKept = 0.5f

// Letters reach a little past the box they are measured in.
private const val Overhang = 4f

private val Halved = Paint().apply {
    colorFilter = ColorFilter.tint(Color.Black)
    alpha = 1f - GroundKept
}

private val Added = Paint().apply { blendMode = BlendMode.Plus }
