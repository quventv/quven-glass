package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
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
 * Lets a row be swiped towards its start to show its actions, as Apple's lists do since iOS 27: the row lifts off the page, its
 * ground lighter and its end rounding as it goes, and each action grows out of its own middle once the row has cleared it. A swipe
 * past half their width holds them open, one less closes them, and choosing one closes the row. The actions are offered to
 * accessibility services without the swipe.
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
    val swipe = remember { RowSwipe() }
    val scope = rememberCoroutineScope()
    Box(modifier.clipToBounds()) {
        SwipedActions(actions, swipe, textStyle, Modifier.matchParentSize()) { action ->
            scope.launch { swipe.close() }
            action.onClick()
        }
        SwipedRow(actions, swipe, enabled && actions.isNotEmpty(), content)
    }
}

/** Where a swiped row stands, and whether it is on its way back over its actions. */
@Stable
internal class RowSwipe {

    private val shift = Animatable(0f)

    /** Gets or sets the room the actions take at the row's end, in pixels. */
    var reveal: Float by mutableFloatStateOf(0f)

    /** Gets a value indicating whether the row is closing, when its actions shrink whatever still shows of them. */
    var isClosing: Boolean by mutableStateOf(false)
        private set

    /** Gets how far the row stands towards its start, in pixels. */
    val moved: Float
        get() = -shift.value

    /** Gets how far the row has opened, from 0 to 1. */
    val share: Float
        get() = if (reveal <= 0f) 0f else (moved / reveal).coerceIn(0f, 1f)

    /**
     * Drags the row.
     *
     * @param delta The drag, in pixels, negative towards the row's start.
     */
    suspend fun drag(delta: Float) {
        isClosing = false
        shift.snapTo(swipedTo(shift.value, delta, reveal))
    }

    /** Lets the row settle where it was let go. */
    suspend fun settle() {
        val rest = settledSwipe(shift.value, reveal)
        isClosing = rest == 0f
        shift.animateTo(rest, SettleSpring)
    }

    /** Closes the row. */
    suspend fun close() {
        isClosing = true
        shift.animateTo(0f, SettleSpring)
    }

    private companion object {
        val SettleSpring = spring<Float>(dampingRatio = 1f, stiffness = 177f)
    }
}

/** Draws the row where its swipe has taken it, lifted off the page as far as it has gone. */
@Composable
private fun SwipedRow(actions: List<QuvenGlassSwipeAction>, swipe: RowSwipe, enabled: Boolean, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Box(
        Modifier
            .fillMaxWidth()
            // The offset is mirrored by the layout itself, so it takes the place towards the start as it stands.
            .offset { IntOffset(-swipe.moved.roundToInt(), 0) }
            .draggable(
                orientation = Orientation.Horizontal,
                enabled = enabled,
                state = rememberDraggableState { delta -> scope.launch { swipe.drag(delta * sign) } },
                onDragStopped = { swipe.settle() },
            )
            // The row is what a screen reader stands on, so it carries the actions itself.
            .semantics(mergeDescendants = true) {
                customActions = actions.map { action -> CustomAccessibilityAction(action.label) { action.onClick(); true } }
            }
            .graphicsLayer {
                clip = swipe.share > 0f
                val round = (HalfCircle * swipe.share).roundToInt()
                shape = RoundedCornerShape(topStartPercent = 0, topEndPercent = round, bottomEndPercent = round, bottomStartPercent = 0)
            }
            .drawWithContent {
                drawContent()
                drawRect(LiftedGround, alpha = swipe.share, blendMode = BlendMode.Plus)
            },
    ) { content() }
}

/** Lays the actions out at the row's end and grows each as the row clears it. */
@Composable
private fun SwipedActions(
    actions: List<QuvenGlassSwipeAction>,
    swipe: RowSwipe,
    textStyle: TextStyle,
    modifier: Modifier,
    onChosen: (QuvenGlassSwipeAction) -> Unit,
) {
    // The actions under a closed row are covered, so they are kept from accessibility until the row is swiped open.
    val open by remember(swipe) { derivedStateOf { swipe.moved != 0f } }
    Box(modifier.then(if (open) Modifier else Modifier.clearAndSetSemantics {}), Alignment.CenterEnd) {
        Row(
            Modifier.fillMaxHeight().onSizeChanged { swipe.reveal = it.width.toFloat() }.padding(start = ActionGap, end = ActionEnd),
            Arrangement.spacedBy(ActionGap),
        ) {
            actions.asReversed().forEach { action -> SwipedAction(action, swipe, textStyle, onChosen) }
        }
    }
}

@Composable
private fun SwipedAction(action: QuvenGlassSwipeAction, swipe: RowSwipe, textStyle: TextStyle, onChosen: (QuvenGlassSwipeAction) -> Unit) {
    var middle by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    val clearance = with(LocalDensity.current) { ActionClearance.toPx() }
    val cleared by remember(swipe, clearance) { derivedStateOf { !swipe.isClosing && swipe.moved > middle + clearance } }
    val grown by animateFloatAsState(if (cleared) 1f else 0f, tween(if (cleared) GrowMillis else ShrinkMillis, easing = GrowEasing), label = "swipe action")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        Modifier
            .fillMaxHeight()
            .padding(vertical = ActionInset)
            .widthIn(min = ActionWidth)
            .onPlaced { placed ->
                val row = placed.parentLayoutCoordinates ?: return@onPlaced
                val at = placed.positionInParent().x + placed.size.width / 2f
                middle = if (rtl) at else row.size.width - at
            }
            .graphicsLayer {
                scaleX = grown
                scaleY = grown
                alpha = if (grown > 0f) 1f else 0f
            }
            .clip(ActionShape)
            .background(action.color)
            .clickable(role = Role.Button) { onChosen(action) }
            .padding(horizontal = ActionPadding),
        contentAlignment = Alignment.Center,
    ) {
        GlassWords(action.label, style = ActionText.merge(textStyle), maxLines = 1)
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

// Read on an iPhone with iOS 27.
private val ActionText = TextStyle(color = Color.White, fontSize = 13.sp)
private val ActionShape = RoundedCornerShape(16.dp)
private val ActionWidth = 63.dp
private val ActionPadding = 11.5.dp
private val ActionInset = 4.33.dp
private val ActionGap = 10.17.dp
private val ActionEnd = 10.33.dp

/** How far past an action's middle the row goes before the action grows. */
private val ActionClearance = 8.dp
private const val GrowMillis = 280
private const val ShrinkMillis = 200
private val GrowEasing = CubicBezierEasing(0.39f, 0.575f, 0.565f, 1f)

/** What a row lifted off the page adds to its ground, and how round its end becomes, in hundredths of its height. */
private val LiftedGround = Color(0xFF2C2C2E)
private const val HalfCircle = 50
private const val Resistance = 0.3f
