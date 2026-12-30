package tv.quven.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

/**
 * Draws the chevron Apple's controls point with: two strokes with round ends, forward in the layout's direction.
 *
 * @param size The chevron's size, from the middle of its stroke.
 * @param stroke The width of its stroke.
 * @param color Its colour.
 * @param modifier Modifier applied to the chevron.
 * @param forward Whether it points the way the layout reads; otherwise, back.
 * @param turn Reads how far it has turned to point down, from 0 to 1, as the chevron of something open does.
 */
@Composable
internal fun GlassChevron(
    size: DpSize,
    stroke: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    forward: Boolean = true,
    turn: () -> Float = { 0f },
) {
    val mirrored = (LocalLayoutDirection.current == LayoutDirection.Rtl) == forward
    Canvas(
        modifier.size(size).graphicsLayer {
            scaleX = if (mirrored) -1f else 1f
            rotationZ = (if (mirrored) -QuarterTurn else QuarterTurn) * turn()
        },
    ) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(this@Canvas.size.width, center.y)
            lineTo(0f, this@Canvas.size.height)
        }
        drawPath(path, color, style = Stroke(stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private const val QuarterTurn = 90f
