package tv.quven.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The heights a [QuvenGlassSheet] rests at. */
public enum class QuvenGlassSheetDetent {
    /** About half the window, the sheet floating on glass inside the window's edges. */
    Medium,

    /** The window's height below its top inset, the sheet opaque and edge to edge; on a tablet, a card in the middle where it is the sheet's only height. */
    Large,
}

/**
 * The sheets a screen raises: one stands at a time, in the [QuvenGlassSheetHost] it is given to, while every
 * [QuvenGlassSheet] under [LocalQuvenGlassSheetHost] raises its own.
 */
@Stable
public class QuvenGlassSheetHostState internal constructor() {

    /** Gets the sheet standing or leaving. */
    internal val slot: PresentationSlot<SheetRequest> = PresentationSlot()
}

/**
 * Creates and remembers a [QuvenGlassSheetHostState].
 *
 * @return The state.
 */
@Composable
public fun rememberQuvenGlassSheetHostState(): QuvenGlassSheetHostState = remember { QuvenGlassSheetHostState() }

/** Gets the sheets the screen's [QuvenGlassSheet]s raise, or `null` where no host is provided. */
public val LocalQuvenGlassSheetHost: ProvidableCompositionLocal<QuvenGlassSheetHostState?> = staticCompositionLocalOf { null }

/**
 * Raises a sheet from the bottom edge of the window, as Apple's sheets rise: at about half the window it floats on
 * glass inside the window's edges over the dimmed screen, and drawn up it turns opaque halfway to full height, where it reaches the
 * edges. It follows a drag, from its grabber or from content scrolled to its top, rests at the nearest of [detents],
 * and a drag or a fling below the lowest closes it, as do a press on the dimmed screen and Back, all by invoking
 * [onDismissRequest]. It stands while this is drawn and slides away once it is not.
 *
 * @param onDismissRequest Invoked when the viewer closes the sheet.
 * @param modifier Modifier applied to the sheet's content.
 * @param detents The heights the sheet rests at; it opens at the first.
 * @param content The sheet's content, laid out below the grabber a sheet of more than one detent draws.
 * @throws IllegalStateException No [QuvenGlassSheetHost] is provided above the sheet, or [detents] is empty.
 */
@Composable
public fun QuvenGlassSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    detents: List<QuvenGlassSheetDetent> = DefaultDetents,
    content: @Composable ColumnScope.() -> Unit,
) {
    check(detents.isNotEmpty()) { "A QuvenGlassSheet needs at least one detent." }
    val host = checkNotNull(LocalQuvenGlassSheetHost.current) { "A QuvenGlassSheet needs a QuvenGlassSheetHost above it." }
    val request = remember { SheetRequest() }
    SideEffect { request.update(onDismissRequest, modifier, detents, content) }
    PresentWhileComposed(host.slot, request)
}

/**
 * Draws the sheet a screen has raised above everything drawn before it, over a veil that dims the screen. Place it last
 * in the screen's root, where it fills the window, and provide [state] through [LocalQuvenGlassSheetHost] to the
 * content.
 *
 * @param state The sheets the screen raises.
 * @param modifier Modifier applied to the host, which fills its parent.
 * @param style The material of the sheet's glass.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced: the sheet then moves on short, even slides.
 */
@Composable
public fun QuvenGlassSheetHost(
    state: QuvenGlassSheetHostState,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
) {
    val request = state.slot.shown ?: return
    val density = LocalDensity.current
    val topInset = WindowInsets.safeDrawing.getTop(density).toFloat()
    val screenCorner = screenCornerRadius()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val height = constraints.maxHeight.toFloat()
        val detents = request.detents
        val geometry = remember(constraints, topInset, screenCorner, detents, density) {
            SheetGeometry.of(constraints.maxWidth.toFloat(), height, topInset, screenCorner, detents, density)
        }
        val scope = rememberCoroutineScope()
        val motion = remember(request) { SheetMotion(height, scope) }
        val rests = detents.map(geometry::topOf)
        val outline = remember(geometry, motion) { SheetOutline(geometry) { motion.top } }
        val isOpaque by remember(geometry, motion) { derivedStateOf { geometry.isOpaqueAt(motion.top) } }
        val opacity = animateFloatAsState(if (isOpaque) 1f else 0f, sheetSpec(reduceMotion), label = "sheet ground")
        // The window may change under a standing sheet, turned or given its insets late: the sheet keeps to its rest, wherever that is now.
        LaunchedEffect(request, request.standing, geometry) {
            if (request.standing) {
                motion.settleOn(motion.rest.coerceAtMost(rests.lastIndex), rests, 0f, reduceMotion)
            } else {
                motion.moveTo(height, 0f, reduceMotion).join()
                state.slot.release(request)
            }
        }
        if (request.standing) BackHandler(onBack = request.onDismissRequest)
        val release: (Float) -> Unit = { velocity ->
            val rest = motion.restFor(velocity, rests, height)
            // A sheet flung closed asks its owner to close it, and returns to its first rest should the owner keep it.
            if (rest == null) request.onDismissRequest()
            motion.settleOn(rest ?: 0, rests, velocity, reduceMotion)
        }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(Color.Black, alpha = geometry.dimAt(motion.top)) }
                .pointerInput(request) { keepPresses(request.onDismissRequest) },
        )
        SheetLayout(geometry = geometry, top = { motion.top }) {
            SheetCard(
                request,
                geometry.furniture,
                scale = { geometry.scaleAt(motion.top) },
                Modifier
                    .liquidGlass(backdrop, remember(style) { style.forSheets() }, outline, reduceMotion = reduceMotion, adapts = false)
                    .sheetGround(outline, geometry.ground) { opacity.value }
                    .sheetDrag(motion, rests, release),
            )
        }
    }
}

/** Draws a sheet's card: its grabber, where it rests at more than one height, and what it holds. */
@Composable
private fun SheetCard(request: SheetRequest, furniture: SheetFurniture, scale: () -> Float, modifier: Modifier) {
    Box(
        modifier.semantics {
            dismiss {
                request.onDismissRequest()
                true
            }
        },
    ) {
        Box(Modifier.drawnAt(scale)) {
            val grabber = furniture.grabber
            if (grabber != null && request.detents.size > 1) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = grabber.top)
                        .size(grabber.size)
                        .background(GrabberColor, CircleShape)
                        .testTag(GrabberTag),
                )
            }
            Column(request.modifier.fillMaxWidth().windowInsetsPadding(furniture.contentInsets()), content = request.content)
        }
    }
}

// Lays out what a sheet holds for the room the sheet would have at its own size, and draws it at a scale of that: a drag that changes the scale
// measures no text again.
private fun Modifier.drawnAt(scale: () -> Float): Modifier = layout { measurable, constraints ->
    val drawn = scale()
    val held = measurable.measure(Constraints.fixed((constraints.maxWidth / drawn).roundToInt(), (constraints.maxHeight / drawn).roundToInt()))
    layout(constraints.maxWidth, constraints.maxHeight) {
        held.placeWithLayer(0, 0) {
            scaleX = drawn
            scaleY = drawn
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

// The opaque ground a sheet takes on beyond halfway to full height, inside its own corners.
private fun Modifier.sheetGround(shape: Shape, ground: Color, opacity: () -> Float): Modifier = drawWithContent {
    drawOutline(shape.createOutline(size, layoutDirection, this), ground, alpha = opacity())
    drawContent()
}.clip(shape)

@Composable
private fun Modifier.sheetDrag(motion: SheetMotion, rests: List<Float>, release: (Float) -> Unit): Modifier {
    val nested = remember(motion, rests) { SheetScrollConnection(motion, rests.min(), release) }
    val drag = rememberDraggableState { delta -> motion.dragBy(delta, rests.min()) }
    return nestedScroll(nested).draggable(drag, Orientation.Vertical, onDragStopped = { velocity -> release(velocity) })
}

/** A sheet raised in a [QuvenGlassSheetHost]: what [QuvenGlassSheet] last drew, kept while it slides away. */
@Stable
internal class SheetRequest : GlassPresentation() {

    /** Gets what closing the sheet invokes. */
    var onDismissRequest: () -> Unit by mutableStateOf({})
        private set

    /** Gets the modifier applied to the sheet's content. */
    var modifier: Modifier by mutableStateOf(Modifier)
        private set

    /** Gets the heights the sheet rests at, the first the one it opens at. */
    var detents: List<QuvenGlassSheetDetent> by mutableStateOf(DefaultDetents)
        private set

    /** Gets the sheet's content. */
    var content: @Composable ColumnScope.() -> Unit by mutableStateOf({})
        private set

    /**
     * Takes what the sheet's owner draws now.
     *
     * @param onDismissRequest What closing the sheet invokes.
     * @param modifier The modifier applied to the sheet's content.
     * @param detents The heights the sheet rests at.
     * @param content The sheet's content.
     */
    fun update(
        onDismissRequest: () -> Unit,
        modifier: Modifier,
        detents: List<QuvenGlassSheetDetent>,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        this.onDismissRequest = onDismissRequest
        this.modifier = modifier
        this.detents = detents
        this.content = content
    }
}

/**
 * Where a sheet's top stands and how it moves: it follows a drag, resisting past its highest rest, and comes to rest
 * on a spring that a new drag stops at once.
 *
 * @param height The window's height, in pixels, where a closed sheet stands.
 * @param scope The scope the sheet moves in.
 */
@Stable
internal class SheetMotion(height: Float, private val scope: CoroutineScope) {

    private var moving: Job? = null

    /** Gets the sheet's top, in pixels from the window's top. */
    var top: Float by mutableFloatStateOf(height)
        private set

    /** Gets which of its rests the sheet keeps to, by its place among them: the first, until a drag ends on another. */
    var rest: Int = 0
        private set

    /**
     * Moves the sheet's top by [delta], a third as far past [highest], its highest rest, as a sheet resists being drawn
     * further than it rests; a sheet still moving stops where it stands.
     *
     * @param delta The distance, in pixels; negative upwards.
     * @param highest The top of the sheet's highest rest, in pixels.
     */
    fun dragBy(delta: Float, highest: Float) {
        moving?.cancel()
        moving = null
        top = if (delta < 0f && top + delta < highest) top + delta * BeyondResistance else top + delta
    }

    /**
     * Moves the sheet's top to [target] from [velocity], stopping any move under way.
     *
     * @param target The top to rest at, in pixels.
     * @param velocity The velocity it starts at, in pixels a second.
     * @param reduceMotion Whether motion is reduced, which turns the spring into a short, even slide.
     * @return The move, which completes once the sheet rests.
     */
    fun moveTo(target: Float, velocity: Float, reduceMotion: Boolean): Job {
        moving?.cancel()
        return scope.launch { animate(top, target, velocity, sheetSpec(reduceMotion)) { value, _ -> top = value } }.also { moving = it }
    }

    /**
     * Brings the sheet to one of its rests, which it keeps to from then on.
     *
     * @param rest The rest, by its place among [rests].
     * @param rests The tops of the sheet's rests, in pixels.
     * @param velocity The velocity it starts at, in pixels a second.
     * @param reduceMotion Whether motion is reduced.
     */
    fun settleOn(rest: Int, rests: List<Float>, velocity: Float, reduceMotion: Boolean) {
        this.rest = rest
        moveTo(rests[rest], velocity, reduceMotion)
    }

    /**
     * Returns where a sheet let go at [velocity] comes to rest: the rest nearest where it is flung, or `null` where it
     * is flung below its lowest rest and closes.
     *
     * @param velocity The velocity it is let go at, in pixels a second; positive downwards.
     * @param rests The tops of the sheet's rests, in pixels.
     * @param height The window's height, in pixels.
     * @return The rest, by its place among [rests], or `null` to close.
     */
    fun restFor(velocity: Float, rests: List<Float>, height: Float): Int? {
        val projected = top + velocity * FlingProjectionSeconds
        val lowest = rests.max()
        if (projected > lowest + (height - lowest) * CloseShare) return null
        return rests.indices.minBy { abs(rests[it] - projected) }
    }
}

/**
 * Hands a sheet the scrolling its content does not use: a drag up raises the sheet before its content scrolls, and a
 * drag down past the content's top lowers it.
 *
 * @param motion The sheet's motion.
 * @param highest The top of the sheet's highest rest, in pixels.
 * @param release Settles the sheet from a velocity.
 */
private class SheetScrollConnection(
    private val motion: SheetMotion,
    private val highest: Float,
    private val release: (Float) -> Unit,
) : NestedScrollConnection {

    private var moved = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y >= 0f || motion.top <= highest) return Offset.Zero
        moved = true
        motion.dragBy(available.y, highest)
        return Offset(0f, available.y)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        moved = true
        motion.dragBy(available.y, highest)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!moved) return Velocity.Zero
        moved = false
        release(available.y)
        return available
    }
}

/**
 * Lays out the sheet where [geometry] bounds it with its top where [top] reads.
 *
 * @param geometry The sheet's geometry.
 * @param top Reads the sheet's top, in pixels.
 * @param content The sheet.
 */
@Composable
private fun SheetLayout(geometry: SheetGeometry, top: () -> Float, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val bounds = geometry.boundsAt(top())
        val placeable = measurables.single().measure(Constraints.fixed(bounds.width.roundToInt(), bounds.height.roundToInt()))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()))
        }
    }
}

private val DefaultDetents = listOf(QuvenGlassSheetDetent.Medium, QuvenGlassSheetDetent.Large)

private val GrabberColor = Color(0x59FFFFFF)
internal const val GrabberTag = "quven-glass-sheet-grabber"
private const val BeyondResistance = 0.3f
private const val FlingProjectionSeconds = 0.15f
private const val CloseShare = 0.5f
private const val SettleStiffness = 372f
// Read on an iPhone with iOS 27, whose sheet keeps to this curve within a hundredth of its way, the screen darkening with it, and turns opaque on it.
private val SettleSpring = spring<Float>(dampingRatio = 1f, stiffness = SettleStiffness)

// How a sheet comes to rest, and how it turns opaque and back: on its spring, or, with motion reduced, on a short, even slide.
private fun sheetSpec(reduceMotion: Boolean): AnimationSpec<Float> = if (reduceMotion) tween(ReducedMotionFadeMillis) else SettleSpring
