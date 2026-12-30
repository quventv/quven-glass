package tv.quven.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A chevron of the system's, measured on an iPhone.
 *
 * @property size The room its bent line spans, from the ends of its arms to its tip.
 * @property stroke How thick the line is.
 */
internal class ChevronLook(val size: DpSize, val stroke: Dp) {
    companion object {
        /** Gets the chevron beside a line of body text, as a calendar's title and a group's name carry it. */
        val Body: ChevronLook = ChevronLook(DpSize(5.dp, 10.dp), 1.92.dp)

        /** Gets the arrow that turns a calendar's page. */
        val Arrow: ChevronLook = ChevronLook(DpSize(7.6.dp, 14.9.dp), 2.62.dp)

        /** Gets the chevron that expands a tablet's edit menu. */
        val More: ChevronLook = ChevronLook(DpSize(5.dp, 9.9.dp), 2.2.dp)

        /** Gets the chevron of a menu's row. */
        val Menu: ChevronLook = ChevronLook(DpSize(4.45.dp, 8.8.dp), 1.7.dp)
    }
}

/**
 * Draws the chevron Apple's controls point with: two strokes with round ends, forward in the layout's direction.
 *
 * @param look Its size and stroke.
 * @param color Its colour.
 * @param modifier Modifier applied to the chevron.
 * @param forward Whether it points the way the layout reads; otherwise, back.
 * @param turn Reads how far it has turned to point down, from 0 to 1, as the chevron of something open does.
 */
@Composable
internal fun GlassChevron(
    look: ChevronLook,
    color: Color,
    modifier: Modifier = Modifier,
    forward: Boolean = true,
    turn: () -> Float = { 0f },
) {
    val mirrored = (LocalLayoutDirection.current == LayoutDirection.Rtl) == forward
    Canvas(
        modifier.size(look.size).graphicsLayer {
            scaleX = if (mirrored) -1f else 1f
            rotationZ = (if (mirrored) -QuarterTurn else QuarterTurn) * turn()
        },
    ) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(this@Canvas.size.width, center.y)
            lineTo(0f, this@Canvas.size.height)
        }
        drawPath(path, color, style = Stroke(look.stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private const val QuarterTurn = 90f
