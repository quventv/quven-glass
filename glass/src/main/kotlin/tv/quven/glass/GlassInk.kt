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
import androidx.compose.ui.graphics.isSupported

/**
 * Draws this node's glyph or words, in a colour of their own, as ink on glass: the colour is added to three fifths of the light of what lies under it,
 * so it brightens with the glass, keeps its hue and stays legible over any of it, as Apple draws a chosen tab and a destructive action.
 *
 * White ink needs none of it.
 *
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassInk(): Modifier = drawWithContent {
    // Before Android 10 the ground keeps its colours, as no blend takes them away.
    if (BlendMode.Color.isSupported()) drawInked(Greyed)
    drawInked(Dimmed)
    drawInked(Added)
}

private fun ContentDrawScope.drawInked(paint: Paint) = drawIntoCanvas { canvas ->
    canvas.saveLayer(size.toRect().inflate(Overhang), paint)
    drawContent()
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
