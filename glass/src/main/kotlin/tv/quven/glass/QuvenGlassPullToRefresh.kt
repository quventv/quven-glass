package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Lets a scrolling page be pulled down to read it again, as Apple's refreshable lists do: the spokes of the wait appear one after another as the
 * page is pulled, all of them at the distance that asks for the reading, and turn from there on, the finger still down. Let go, the page rests
 * below them until it is read.
 *
 * @param refreshing Whether the reading runs.
 * @param onRefresh Invoked once a pull, as the page passes the threshold with the finger still down.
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
    val refresh by rememberUpdatedState(onRefresh)
    val reading by rememberUpdatedState(refreshing)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val pull = remember(density) { with(density) { PagePull(PullThreshold.toPx(), PullRest.toPx(), scope, { reading }, { refresh() }) } }
    LaunchedEffect(refreshing) { pull.settle(refreshing) }
    Box(
        modifier
            .onSizeChanged { pull.height = it.height.toFloat() }
            .nestedScroll(pull)
            .semantics { if (refreshing) stateDescription = refreshingLabel },
    ) {
        Box(Modifier.offset { IntOffset(0, pull.distance.roundToInt()) }, content = content)
        PullWheel(pull, Modifier.align(Alignment.TopCenter).padding(top = WaitTop))
    }
}

/** Draws the wheel over a pulled page: its spokes as far as the page has been pulled, turning from the ask until the page is back. */
@Composable
private fun PullWheel(pull: PagePull, modifier: Modifier) {
    val isPulled by remember(pull) { derivedStateOf { pull.distance > 0f } }
    if (!pull.waits && !isPulled) return
    val wheel = modifier
        .graphicsLayer {
            scaleX = WaitSize / WheelSize.diameter
            scaleY = scaleX
            rotationZ = SpokeTurn
        }
        .size(WheelSize.diameter)
    if (pull.waits) {
        TurningWheel(wheel, isAsked = pull.asked)
    } else {
        Canvas(wheel) { drawSpokes(WheelSize, WheelColor) { pulledSpokeLight(pull.distance / pull.threshold, it) } }
    }
}

/**
 * Draws the wheel of a page that is read. Asked for by a pull it takes half a turn, while its spokes pass from the light the pull left them, all
 * alike, to the one that goes round.
 *
 * @param modifier Modifier applied to the wheel.
 * @param isAsked Whether a pull asked for the reading.
 */
@Composable
private fun TurningWheel(modifier: Modifier, isAsked: Boolean) {
    val handOver = remember { Animatable(if (isAsked) 0f else 1f) }
    LaunchedEffect(handOver) { handOver.animateTo(1f, HandOverSpring) }
    val lead by rememberInfiniteTransition(label = "pull").animateFloat(
        initialValue = 0f,
        targetValue = SpokeCount.toFloat(),
        animationSpec = infiniteRepeatable(tween(WheelRevolutionMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "lead",
    )
    Canvas(modifier.progressSemantics().graphicsLayer { rotationZ = HalfTurn * handOver.value }) {
        drawSpokes(WheelSize, WheelColor) { lerp(FullSpoke, turningSpokeLight(lead, it), handOver.value) }
    }
}

/**
 * How far a page has been pulled down, which it follows from the scrolling its content leaves over.
 *
 * @property threshold The distance that asks for a reading, in pixels.
 * @property rest The distance the page rests at while it is read, in pixels.
 * @property scope Runs the page's movement.
 * @property reading Reads whether the reading runs.
 * @property refresh Asks for a reading.
 */
@Stable
private class PagePull(
    val threshold: Float,
    private val rest: Float,
    private val scope: CoroutineScope,
    private val reading: () -> Boolean,
    private val refresh: () -> Unit,
) : NestedScrollConnection {

    private val pulled = Animatable(0f)

    // How far the finger that holds the page has pulled it: 0 where none does.
    private var dragged = 0f

    /** Gets a value indicating whether the finger that holds the page has asked for its reading. */
    var asked: Boolean by mutableStateOf(false)
        private set

    /** Gets a value indicating whether the wheel turns: from the ask, or a reading begun without one, until the page is back in its place. */
    var waits: Boolean by mutableStateOf(false)
        private set

    /** Gets or sets the page's height, in pixels, which its travel never reaches. */
    var height: Float = 0f

    /** Gets how far the page stands below its place, in pixels. */
    val distance: Float
        get() = pulled.value

    /**
     * Brings the page to where it stands while it is read, or back to its place, unless a finger holds it.
     *
     * @param reading Whether the reading runs.
     */
    suspend fun settle(reading: Boolean) {
        if (reading) waits = true
        if (dragged > 0f) return
        pulled.animateTo(if (reading) rest else 0f)
        if (!reading) waits = false
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (dragged > 0f && available.y < 0f) follow(available.y.coerceAtLeast(-dragged), source) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f) follow(available.y, source) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (dragged <= 0f && !asked) return Velocity.Zero
        dragged = 0f
        asked = false
        scope.launch { settle(reading()) }
        return available
    }

    private fun follow(delta: Float, source: NestedScrollSource): Offset {
        // A page at rest under its reading is not pulled again.
        if (source != NestedScrollSource.UserInput || dragged <= 0f && waits) return Offset.Zero
        dragged += delta
        val distance = pullDistance(dragged, height)
        scope.launch { pulled.snapTo(distance) }
        if (distance >= threshold && !asked) ask()
        return Offset(0f, delta)
    }

    private fun ask() {
        asked = true
        waits = true
        refresh()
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
 * Returns how strongly a spoke shows as a page is pulled: the top one brightens first, along half a wave, and the others after it round the
 * wheel, ever closer to it, all alike where the pull asks for the reading.
 *
 * @param share How far the pull has come of that distance.
 * @param spoke The spoke, counted clockwise from the top.
 * @return Its share of the wait's colour.
 */
internal fun pulledSpokeLight(share: Float, spoke: Int): Float {
    val leading = (1f - cos(PI.toFloat() * ((share - FirstSpokeFrom) / (1f - FirstSpokeFrom)).coerceIn(0f, 1f))) / 2f
    val falls = min(MostFall, FallGain * (1f - share).coerceAtLeast(0f).pow(FallPower))
    return FullSpoke * (leading - spoke * falls).coerceAtLeast(0f)
}

/**
 * Returns how strongly a spoke shows as the wheel of a pulled page turns: the leading one strongest and every one behind it a step fainter.
 *
 * @param lead Which spoke leads, counted clockwise from the top.
 * @param spoke The spoke, counted likewise.
 * @return Its share of the wait's colour.
 */
internal fun turningSpokeLight(lead: Float, spoke: Int): Float = LeadingSpoke - SpokeStep * (floor(lead).toInt() - spoke).mod(SpokeCount)

// Read on an iPhone with iOS 27, frame by frame through a pull held past its threshold and on eight held short of it.
private val PullThreshold = 181.5.dp
private val PullRest = 60.dp
private const val PullGive = 0.7f

private const val FullSpoke = 0.848f
private const val FirstSpokeFrom = 0.056f
private const val MostFall = 0.247f
private const val FallGain = 1.165f
private const val FallPower = 1.52f

private const val LeadingSpoke = 0.515f
private const val SpokeStep = 0.0625f
private const val WheelRevolutionMillis = 1000
private const val HalfTurn = 180f
private val HandOverSpring = spring<Float>(dampingRatio = 1f, stiffness = 21f, visibilityThreshold = 0.001f)

private val WheelSize = QuvenGlassActivityIndicatorSize.Medium
private val WheelColor = Color(0xFF9898A5)

// The system's spokes stand half a pixel round from the eight points of the wheel.
private const val SpokeTurn = 0.9f
private val WaitSize = 30.dp
private val WaitTop = 20.1.dp
