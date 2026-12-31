package tv.quven.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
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
 * The capsule filling the rectangle [rect] reads, for glass on a node [standingAt] the same rectangle: the node keeps to whole pixels, and
 * the glass stands where the rectangle does, between two of them where that is where it falls.
 *
 * @property rect Reads the rectangle, in pixels, in the coordinates of the node's parent.
 */
internal data class StandingCapsule(private val rect: Density.() -> Rect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bounds = density.rect()
        return Outline.Rounded(RoundRect(bounds.translate(-bounds.onWholePixels().topLeft.toOffset()), CornerRadius(bounds.minDimension / 2f)))
    }
}

// The pixels a rectangle's node takes: its size and its corner, each rounded on its own.
private fun Rect.onWholePixels(): IntRect = IntRect(topLeft.round(), IntSize(width.roundToInt(), height.roundToInt()))
