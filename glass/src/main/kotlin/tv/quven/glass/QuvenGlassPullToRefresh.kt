package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Lets a scrolling page be pulled down to read it again, as Apple's refreshable lists do: the spokes of the wait appear
 * one after another as the page is pulled, and turn while the reading runs, the page resting below them.
 *
 * @param refreshing Whether the reading runs.
 * @param onRefresh Invoked once the page is let go past the threshold.
 * @param refreshingLabel The state's words while the reading runs, for accessibility.
 * @param modifier Modifier applied to the whole.
 * @param content The page, which scrolls.
 */
@Composable
public fun QuvenGlassPullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    refreshingLabel: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { PullThreshold.toPx() }
    val rest = with(density) { PullRest.toPx() }
    val refresh by rememberUpdatedState(onRefresh)
    val reading by rememberUpdatedState(refreshing)
    val pulled = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var dragged by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(refreshing) {
        dragged = 0f
        pulled.animateTo(if (refreshing) rest else 0f)
    }
    val connection = remember(threshold) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y >= 0f || dragged <= 0f || reading) return Offset.Zero
                val consumed = available.y.coerceAtLeast(-dragged)
                dragged += consumed
                scope.launch { pulled.snapTo(pullDistance(dragged, height)) }
                return Offset(0f, consumed)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f || reading) return Offset.Zero
                dragged += available.y
                scope.launch { pulled.snapTo(pullDistance(dragged, height)) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragged <= 0f || reading) return Velocity.Zero
                val passed = pullDistance(dragged, height) >= threshold
                dragged = 0f
                if (passed) {
                    refresh()
                    pulled.animateTo(rest)
                }
                // A reading that never began, or ended while the page settled, leaves nothing to rest under.
                if (!reading) pulled.animateTo(0f)
                return available
            }
        }
    }
    Box(
        modifier
            .onSizeChanged { height = it.height.toFloat() }
            .nestedScroll(connection)
            .semantics { if (refreshing) stateDescription = refreshingLabel },
    ) {
        Box(Modifier.offset { IntOffset(0, pulled.value.roundToInt()) }, content = content)
        if (refreshing || pulled.value > 0f) {
            val scale = WaitSize / QuvenGlassActivityIndicatorSize.Medium.diameter
            val spoken = Modifier
                .align(Alignment.TopCenter)
                .padding(top = WaitTop)
                .graphicsLayer {
                    alpha = if (refreshing) 1f else spokesOpacity(pulled.value / threshold)
                    scaleX = scale
                    scaleY = scale
                }
            if (refreshing) {
                QuvenGlassActivityIndicator(spoken)
            } else {
                Canvas(spoken.size(QuvenGlassActivityIndicatorSize.Medium.diameter)) {
                    drawSpokes(QuvenGlassActivityIndicatorSize.Medium, ActivityIndicatorColor, lead = 0f, shown = spokesShown(pulled.value / threshold))
                }
            }
        }
    }
}

/**
 * Returns how far the page moves for a finger pulled [dragged] pixels: a little less than the finger at first, and ever less.
 *
 * @param dragged The finger's travel.
 * @param height The height of the page, which the travel never reaches.
 * @return The page's travel.
 */
internal fun pullDistance(dragged: Float, height: Float): Float = if (height <= 0f) 0f else height * (1f - 1f / (1f + dragged * PullGive / height))

/**
 * Returns the share of the spokes a pull has drawn: one after another, the last of them all at once as it reaches the distance that
 * asks for a reading.
 *
 * @param share How far the pull has come of that distance.
 * @return The share, from 0 to 1.
 */
internal fun spokesShown(share: Float): Float =
    if (share < LastSpokesFrom) lerp(1f / SpokeCount, SlowSpokes, ((share - FirstSpokeFrom) / (LastSpokesFrom - FirstSpokeFrom)).coerceIn(0f, 1f))
    else lerp(SlowSpokes, 1f, ((share - LastSpokesFrom) / (1f - LastSpokesFrom)).coerceIn(0f, 1f))

/**
 * Returns how strongly a pull draws its spokes.
 *
 * @param share How far the pull has come of the distance that asks for a reading.
 * @return The opacity, from 0 to 1.
 */
internal fun spokesOpacity(share: Float): Float = ((share - FirstSpokeFrom) / (1f - FirstSpokeFrom)).coerceIn(0f, 1f)

// Read on an iPhone with iOS 27.
private val PullThreshold = 140.dp
private val PullRest = 60.dp
private const val PullGive = 0.7f
private val WaitSize = 29.dp
private val WaitTop = 19.5.dp
private const val FirstSpokeFrom = 0.3f
private const val LastSpokesFrom = 0.95f
private const val SlowSpokes = 0.55f
