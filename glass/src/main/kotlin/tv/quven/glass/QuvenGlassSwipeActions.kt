package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * A press a row reveals when it is swiped aside.
 *
 * @property label The action's name, drawn in its capsule.
 * @property color The capsule's colour.
 * @property onClick Invoked when the action is chosen.
 */
@Immutable
public class QuvenGlassSwipeAction(public val label: String, public val color: Color, public val onClick: () -> Unit)

/**
 * Lets a row be swiped towards its start to show its actions, as Apple's lists do: capsules of colour standing at the
 * row's end. A swipe past half their width holds them open, one less closes them, and choosing one closes the row. The
 * actions are offered to accessibility services without the swipe.
 *
 * @param actions The row's actions, in the order they stand from the row's end inwards to its start.
 * @param modifier Modifier applied to the row.
 * @param enabled Whether the row can be swiped.
 * @param textStyle The style of the names, merged over the system's.
 * @param content The row, which paints its own ground.
 */
@Composable
public fun QuvenGlassSwipeActions(
    actions: List<QuvenGlassSwipeAction>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = TextStyle.Default,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val sign = if (rtl) -1f else 1f
    val reveal = with(density) { (ActionWidth + ActionGap).toPx() * actions.size }
    val shift = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // The capsules under a closed row are covered, so they are kept from accessibility until the row is swiped open.
    val open by remember { derivedStateOf { shift.value != 0f } }
    val close: () -> Unit = { scope.launch { shift.animateTo(0f) } }
    Box(modifier.clipToBounds()) {
        Row(
            Modifier.matchParentSize().padding(end = ActionGap).then(if (open) Modifier else Modifier.clearAndSetSemantics {}),
            horizontalArrangement = Arrangement.spacedBy(ActionGap, Alignment.End),
        ) {
            actions.asReversed().forEach { action ->
                Box(
                    Modifier
                        .width(ActionWidth)
                        .fillMaxHeight()
                        .padding(vertical = ActionInset)
                        .clip(CircleShape)
                        .background(action.color)
                        .clickable(role = Role.Button) {
                            close()
                            action.onClick()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(action.label, style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).merge(textStyle), maxLines = 1)
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                // The offset is mirrored by the layout itself, so it takes the place towards the start as it stands.
                .offset { IntOffset(shift.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = enabled && actions.isNotEmpty(),
                    state = rememberDraggableState { delta ->
                        scope.launch { shift.snapTo(swipedTo(shift.value, delta * sign, reveal)) }
                    },
                    onDragStopped = { shift.animateTo(settledSwipe(shift.value, reveal)) },
                )
                // The row is what a screen reader stands on, so it carries the actions itself.
                .semantics(mergeDescendants = true) {
                    customActions = actions.map { action -> CustomAccessibilityAction(action.label) { action.onClick(); true } }
                },
        ) { content() }
    }
}

/**
 * Returns how far a row stands once dragged by [delta]: never past its closed place towards the end, and resisting past
 * the actions' width.
 *
 * @param shift Where it stands, 0 closed, negative towards the start.
 * @param delta The drag, negative towards the start.
 * @param reveal The width of the actions.
 * @return The new place.
 */
internal fun swipedTo(shift: Float, delta: Float, reveal: Float): Float {
    val moved = shift + if (shift < -reveal && delta < 0f) delta * Resistance else delta
    return moved.coerceAtMost(0f)
}

/**
 * Returns where a row settles once let go.
 *
 * @param shift Where it was let go.
 * @param reveal The width of the actions.
 * @return Open, at `-reveal`, past half of it; otherwise, closed.
 */
internal fun settledSwipe(shift: Float, reveal: Float): Float = if (shift < -reveal / 2f) -reveal else 0f

private val ActionWidth = 74.dp
private val ActionGap = 6.dp
private val ActionInset = 4.dp
private const val Resistance = 0.3f
