package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.boundingRect
import androidx.compose.ui.geometry.translate
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toOffset
import kotlin.math.roundToInt

/**
 * Measures this node at the size of the rectangle [rect] reads and places it at the rectangle's corner. The rectangle
 * is read while laying out, so a rectangle that moves relays out this node alone; the node takes the least room its
 * parent allows, wherever it stands.
 *
 * @param rect Reads the rectangle, in pixels, in the parent's coordinates.
 * @return The decorated modifier.
 */
internal fun Modifier.standingAt(rect: Density.() -> Rect): Modifier = layout { measurable, constraints ->
    val bounds = rect().onWholePixels()
    val placeable = measurable.measure(Constraints.fixed(bounds.width.coerceAtLeast(0), bounds.height.coerceAtLeast(0)))
    layout(constraints.minWidth, constraints.minHeight) { placeable.place(bounds.left, bounds.top) }
}

/**
 * The outline [frame] reads, for glass on a node [standingAt] its bounds: the node keeps to whole pixels, and
 * the glass stands where the rectangle does, between two of them where that is where it falls.
 *
 * @property frame Reads the outline, in pixels, in the coordinates of the node's parent.
 */
internal data class StandingOutline(private val frame: Density.() -> RoundRect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val outline = density.frame()
        return Outline.Rounded(outline.translate(-outline.boundingRect.onWholePixels().topLeft.toOffset()))
    }
}

/**
 * Returns the outline a lens stands in: its corners are as round as those of the capsule it is at rest, whatever its movement makes of it.
 *
 * @param centre The lens's middle.
 * @param size Its size where nothing moves it.
 * @param stretch How many times longer its movement makes it.
 * @param thinning How many times thinner it does: as many, for a lens that keeps its area.
 * @return The outline.
 */
internal fun lensOutline(centre: Offset, size: Size, stretch: Float, thinning: Float = stretch): RoundRect {
    val half = Offset(size.width * stretch / 2f, size.height / thinning / 2f)
    return RoundRect(Rect(centre - half, centre + half), CornerRadius(minOf(size.height / 2f, half.y)))
}

// The pixel bounds of a node, its size and corner rounded apart.
private fun Rect.onWholePixels(): IntRect = IntRect(topLeft.round(), IntSize(width.roundToInt(), height.roundToInt()))
