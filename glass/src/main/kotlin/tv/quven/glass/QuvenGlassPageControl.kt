package tv.quven.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Draws Apple's page control: a capsule of dots, the current page's in white, which a tap moves one page towards the side
 * tapped and a drag scrubs through.
 *
 * @param count The number of pages.
 * @param current The page shown, from 0.
 * @param onSelect Invoked with the page asked for.
 * @param modifier Modifier applied to the control.
 * @param containerColor The colour of the capsule behind the dots, transparent for none.
 */
@Composable
public fun QuvenGlassPageControl(
    count: Int,
    current: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = PageControlContainer,
) {
    if (count <= 0) return
    val select by rememberUpdatedState(onSelect)
    val at by rememberUpdatedState(current)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier
            .height(ContainerHeight)
            .clip(CircleShape)
            .background(containerColor)
            .progressSemantics(current.toFloat(), 0f..(count - 1).coerceAtLeast(1).toFloat(), (count - 2).coerceAtLeast(0))
            // A screen reader turns the pages as it moves a slider.
            .semantics {
                setProgress { asked ->
                    val page = asked.roundToInt().coerceIn(0, count - 1)
                    if (page != at) select(page)
                    true
                }
            }
            .pointerInput(count, rtl) {
                detectTapGestures { tap ->
                    val forward = (tap.x > size.width / 2f) != rtl
                    select((at + if (forward) 1 else -1).coerceIn(0, count - 1))
                }
            }
            .pointerInput(count, rtl) {
                detectHorizontalDragGestures { change, _ ->
                    val share = (change.position.x / size.width).coerceIn(0f, 0.999f)
                    val page = (share * count).toInt()
                    select(if (rtl) count - 1 - page else page)
                }
            }
            .padding(horizontal = ContainerInset),
        horizontalArrangement = Arrangement.spacedBy(DotGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { page ->
            Box(Modifier.size(DotSize).clip(CircleShape).background(if (page == current) Color.White else DotColor))
        }
    }
}

private val ContainerHeight = 25.5.dp
private val ContainerInset = 14.dp
private val DotSize = 7.5.dp
private val DotGap = 10.2.dp
private val PageControlContainer = Color(0xFF1E1E1E)
private val DotColor = Color(0xFF5A5A5A)
