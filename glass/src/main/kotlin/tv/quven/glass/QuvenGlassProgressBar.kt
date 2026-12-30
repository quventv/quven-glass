package tv.quven.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Draws how far a task has gone as Apple's progress view does: a thin capsule filled from its start.
 *
 * @param progress Reads how far the task has gone, from 0 to 1; read while drawing, so a moving value recomposes nothing.
 * @param modifier Modifier applied to the bar, which fills the width it is given.
 * @param color The colour of the filled part.
 * @param trackColor The colour of the rest.
 * @param height The bar's height.
 */
@Composable
public fun QuvenGlassProgressBar(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = SliderActiveColor,
    trackColor: Color = ProgressTrackColor,
    height: Dp = ProgressHeight,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val spoken = Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f) }
    Canvas(modifier.fillMaxWidth().height(height).then(spoken)) {
        drawCapsule(Offset.Zero, size, trackColor)
        val filled = size.width * progress().coerceIn(0f, 1f)
        if (filled > 0f) {
            val width = filled.coerceAtLeast(size.height)
            drawCapsule(Offset(if (rtl) size.width - width else 0f, 0f), Size(width, size.height), color)
        }
    }
}

/**
 * Draws a capsule of [color] filling the rectangle at [topLeft] of [size].
 *
 * @param topLeft Where the capsule starts.
 * @param size Its size.
 * @param color Its colour.
 */
internal fun DrawScope.drawCapsule(topLeft: Offset, size: Size, color: Color) =
    drawRoundRect(color, topLeft, size, CornerRadius(size.height / 2f))

private val ProgressHeight = 4.dp

/** The colour of the system's unfilled track over a dark page. */
internal val ProgressTrackColor: Color = SystemFills.Remainder
