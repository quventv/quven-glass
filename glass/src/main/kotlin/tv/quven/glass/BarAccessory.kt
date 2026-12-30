package tv.quven.glass

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * What stands above a bar on glass of its own and comes down beside it, such as a player's controls.
 *
 * @property style The material.
 * @property backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @property reduceMotion Whether motion is reduced.
 * @property endReserve The room the minimized bar keeps at its end past the accessory, such as a sunken Search circle and the room
 * beside it.
 * @property content Draws the content in a row filling its capsule, or `null` for a bar without an accessory.
 */
internal class BarAccessory(
    val style: QuvenGlassStyle,
    val backdrop: QuvenGlassBackdrop?,
    val reduceMotion: Boolean,
    val endReserve: Dp = 0.dp,
    val content: (@Composable RowScope.() -> Unit)?,
)

/**
 * Stands a bar in its room with its accessory above it, which comes down into the bar's line as far as the bar has minimized.
 *
 * @param accessory What stands above the bar.
 * @param height The bar's height.
 * @param minimized Reads how far the bar has minimized, from 0 to 1, past either while its spring overshoots.
 * @param modifier Modifier applied to the whole.
 * @param startIn Returns where a bar starts in a room wider than it, given both widths; `null` for a whole no wider than its bar.
 * @param bar Draws the bar, at its own size.
 */
@Composable
internal fun BarWithAccessory(
    accessory: BarAccessory,
    height: Dp,
    minimized: () -> Float,
    modifier: Modifier = Modifier,
    startIn: ((room: Float, bar: Float) -> Float)? = null,
    bar: @Composable () -> Unit,
) {
    Layout(
        {
            bar()
            if (accessory.content != null) {
                Row(
                    Modifier.liquidGlass(accessory.backdrop, accessory.style, CircleShape, reduceMotion = accessory.reduceMotion),
                    verticalAlignment = Alignment.CenterVertically,
                    content = accessory.content,
                )
            }
        },
        modifier,
    ) { measurables, constraints ->
        val stood = measurables[0].measure(Constraints())
        val inset = BarSinkInset.toPx()
        val gaps = AccessoryGaps(AccessoryGap.toPx(), AccessoryInlineGap.toPx())
        val above = if (measurables.size > 1) height.toPx() - inset * 2f + gaps.above else 0f
        val strip = measurables.getOrNull(1)?.let { child ->
            val rect = accessoryRect(minimized(), stood.width.toFloat(), height.toPx(), inset, gaps, accessory.endReserve.toPx())
            child.measure(fixed(rect.width, rect.height)) to rect
        }
        val width = if (startIn != null && constraints.hasBoundedWidth) max(constraints.maxWidth, stood.width) else stood.width
        val start = startIn?.invoke(width.toFloat(), stood.width.toFloat())?.roundToInt() ?: 0
        layout(constraints.constrainWidth(width), constraints.constrainHeight((above + stood.height).roundToInt())) {
            stood.placeRelative(start, above.roundToInt())
            strip?.let { (placeable, rect) -> placeable.placeRelative(start + rect.left.roundToInt(), rect.top.roundToInt()) }
        }
    }
}

/**
 * The room about a bar's accessory, in pixels.
 *
 * @property above The room between the accessory and the resting bar under it.
 * @property inline The room between the minimized circle and the accessory beside it.
 */
internal class AccessoryGaps(val above: Float, val inline: Float)

/**
 * Returns the accessory's capsule [progress] of the way from above the resting bar to beside the minimized circle, as
 * Apple's tab bar moves its bottom accessory: as tall as the minimized circle throughout, its start drawing in to the
 * circle before it falls into the bar's line, so that growing back it rises before it widens. The top of the accessory
 * standing above the bar is 0.
 *
 * @param progress How far the bar has minimized, from 0 to 1, past either while its spring overshoots.
 * @param tabsWidth The width of the resting bar.
 * @param height The bar's height.
 * @param inset How far the minimized circle sinks into the bar from every side.
 * @param gaps The room about the accessory.
 * @param endReserve The room the minimized bar keeps at its end past the accessory, such as a sunken Search circle and
 * the room beside it; none for a bar of tabs alone.
 * @return The accessory's capsule.
 */
internal fun accessoryRect(progress: Float, tabsWidth: Float, height: Float, inset: Float, gaps: AccessoryGaps, endReserve: Float = 0f): Rect {
    val tall = height - inset * 2f
    val down = smoothstep(AccessoryDropStart, 1f, progress)
    val along = smoothstep(AccessoryShiftStart, AccessoryShiftEnd, progress)
    val top = lerp(0f, tall + gaps.above + inset, down)
    val start = lerp(0f, inset + tall + gaps.inline, along)
    val end = lerp(tabsWidth, tabsWidth - inset - endReserve, along)
    return Rect(start, top, end, top + tall)
}

// Measured on the system's tab bar on an iPhone.
internal val AccessoryGap = 9.5.dp
internal val AccessoryInlineGap = 8.dp
private const val AccessoryDropStart = 0.55f
private const val AccessoryShiftStart = 0.1f
private const val AccessoryShiftEnd = 0.7f
