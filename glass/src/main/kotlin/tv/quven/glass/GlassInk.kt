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
 * Draws this node's glyph or words, in a colour of their own, as ink on glass: the colour is added to half the light of what lies under it,
 * so it brightens with the glass, keeps its hue and stays legible over any of it, as Apple draws a chosen tab and a destructive action.
 *
 * White ink needs none of it.
 *
 * @return The decorated modifier.
 */
public fun Modifier.quvenGlassInk(): Modifier = drawWithContent {
    // Before Android 10 the ground keeps its colours, as no blend takes them away.
    if (BlendMode.Saturation.isSupported()) drawInked(Greyed)
    drawInked(Halved)
    drawInked(Added)
}

private fun ContentDrawScope.drawInked(paint: Paint) = drawIntoCanvas { canvas ->
    canvas.saveLayer(size.toRect().inflate(Overhang), paint)
    drawContent()
    canvas.restore()
}

// Read on an iPhone with iOS 27: half the luminance of the ground, over grey and over green alike.
private const val GroundKept = 0.5f

// Letters reach a little past the box they are measured in.
private const val Overhang = 4f

private val Greyed = Paint().apply {
    colorFilter = ColorFilter.tint(Color.Gray)
    blendMode = BlendMode.Saturation
}

private val Halved = Paint().apply {
    colorFilter = ColorFilter.tint(Color.Black)
    alpha = 1f - GroundKept
}

private val Added = Paint().apply { blendMode = BlendMode.Plus }
