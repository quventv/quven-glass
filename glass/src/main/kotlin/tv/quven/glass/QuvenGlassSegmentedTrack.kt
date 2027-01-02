package tv.quven.glass

import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter

/**
 * Draws options in a row on a glass track, with a pill that marks the held one, as Apple's tab bar does. Pressed, the
 * whole track grows and lights around the finger, and the pill lifts into a lens of clear glass over it that crosses to
 * the pressed option, showing the option under it larger where the [feel] magnifies, as at the foot of a phone; the
 * platter under the lens comes back once it has settled. Sent to another option, the pill slides there on a spring, lifted into the
 * lens. Where none is held it fades where it last stood; where motion is reduced it fades out and in at its new place and the
 * track does not grow. Each option draws itself and answers its own press; given [onDraggedTo], a finger dragging along the
 * track carries the lens under it, and the option it lets go over is handed to it.
 *
 * The track is Liquid Glass over [backdrop] from Android 13, joined with its neighbours inside a
 * [QuvenGlassContainer], and the static material elsewhere.
 *
 * @param T The type of an option.
 * @param options The options, in the order they stand.
 * @param held The index of the held option, or a negative value for none.
 * @param optionHeight The height of an option.
 * @param modifier Modifier applied to the track.
 * @param style The material.
 * @param shape The shape of the track and of the pill.
 * @param gap The space between two options.
 * @param inset The space between the track's edge and its options.
 * @param pillTag The test tag of the pill, or `null` for none.
 * @param backdrop The backdrop the track stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced.
 * @param onDraggedTo Invoked with the option a drag ends over, when that is not the option it started on, which answers
 * its own press; `null` keeps the pill from following a drag.
 * @param appearance The appearance the track reports to its options, or `null` where they do not read it.
 * @param feel How the track answers a press and a move: as Apple's tab bar, or as a selector standing in a page.
 * @param optionWidth How wide each option is where they differ, or `null` for the width of
 * [optionSize].
 * @param option Draws one option, told whether it is held.
 */
@Composable
public fun <T> QuvenGlassSegmentedTrack(
    options: List<T>,
    held: Int,
    optionSize: DpSize,
    modifier: Modifier = Modifier,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    shape: Shape = CircleShape,
    gap: Dp = 0.dp,
    inset: Dp = 0.dp,
    pillTag: String? = null,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
    onDraggedTo: ((option: T) -> Unit)? = null,
    appearance: QuvenGlassAppearance? = null,
    feel: QuvenGlassTrackFeel = QuvenGlassTrackFeel.TabBar,
    optionWidth: ((option: T) -> Dp)? = null,
    option: @Composable (option: T, held: Boolean) -> Unit,
) {
    val widths = options.map { optionWidth?.invoke(it) ?: optionSize.width }
    val rooms = remember(widths, optionSize.height, gap) { OptionRooms(widths, optionSize.height, gap) }
    val presses = remember { GlassTrackPresses(keepsGrip = true) }
    presses.lay(rooms, inset, LocalDensity.current)
    val track = remember(style, feel, reduceMotion) { feel.material(style).growingUnless(reduceMotion) }
    val motion = rememberTrackedPillMotion(presses, held, rooms, feel.dynamics, reduceMotion)
    val dragAnswer = rememberDragAnswer(options, onDraggedTo)
    val liquid = backdrop != null && QuvenGlass.isLiquidSupported
    val intoLens = remember(feel) { PillLifting.IntoLens(feel.lens) }
    val lifting = feel.lifting(intoLens, liquid, reduceMotion, options.size)
    val heldPill = rememberGlassPillSource(motion, rooms.height, inset, shape, track, lifting)
    val trackLift = remember(motion, lifting) { GlassLiftSource { lifting.trackLift(motion) } }
    val platter = LocalHeldPlatter.current
    SideEffect { platter?.take(heldPill.takeIf { liquid }) }
    val pillSource = remember(platter, heldPill) { platter?.standing(heldPill) ?: heldPill }
    val growth = rememberTrackGrowth(DpSize(rooms.span, rooms.height), inset, track, trackLift)
    val grounds = rememberGrounds(backdrop)
    // The held look travels with the pill, or jumps to the option.
    val away by remember(motion, presses) { derivedStateOf { presses.pressed >= 0 || motion.isCrossing } }
    val asked = if (presses.pressed >= 0) presses.pressed else held
    val dressed = if (feel.dressesAtOnce) asked else -1
    val shownHeld = if (away) dressed else held
    // The held look shows as far as the pill does.
    val pillShown = { motion.alpha.value }
    val pill: Density.() -> RoundRect = { growth.carried(lifting.body(motion, rooms.height, this), this) }
    // The option under the lens hands its touch to the track.
    val finger = remember { FingerLight(widensAsDrawn = true) }
    val lean = remember(presses, trackLift) { TrackLean(trackLift::lift, presses::drawn) }
    val leans = if (reduceMotion) Modifier else Modifier.leaning(lean)
    Box(modifier.glassTrackPresses(presses, dragAnswer).lightsUnderFinger(finger).then(leans), propagateMinConstraints = true) {
        Box(
            lifting.track(grounds)
                .liquidGlass(backdrop, track, shape, interactionSource = null, reduceMotion, trackLift, pillSource.takeIf { liquid }, appearance, finger = finger)
                .padding(inset),
        ) {
            GlassTrackPill(motion, rooms.height, pillTag, drawsStaticPill = !liquid, track, shape)
            OptionRow(options, rooms, Modifier.outlineHole(pillShown, pill).then(growth.modifier), growth, { it == shownHeld }, option)
        }
        Box(Modifier.matchParentSize().padding(inset)) {
            with(lifting) { Lens(motion, rooms.height, growth) }
            val magnified = Modifier.insideOutline(pillShown, pill).then(growth.modifier)
            OptionRow(options, rooms, magnified.clearAndSetSemantics {}, growth, { !feel.dressesAtOnce || it == asked }, option, lifting::magnification)
        }
    }
}

/**
 * Draws the options in a row, each in its room.
 *
 * @param T The type of an option.
 * @param options The options, in the order they stand.
 * @param rooms Where they stand.
 * @param modifier Modifier applied to the row.
 * @param growth How the track has grown, which enlarges the options as they are drawn.
 * @param held Returns whether the option at an index is drawn as held.
 * @param option Draws one option, told whether it is held.
 * @param magnification Reads how many times larger each option stands, about its own middle.
 */
@Composable
internal fun <T> OptionRow(
    options: List<T>,
    rooms: OptionRooms,
    modifier: Modifier,
    growth: TrackGrowth,
    held: (index: Int) -> Boolean,
    option: @Composable (option: T, held: Boolean) -> Unit,
    magnification: () -> Float = { 1f },
) {
    Layout(
        content = {
            options.forEachIndexed { index, item ->
                val isHeld = held(index)
                val standing = Modifier.size(rooms.widths[index], rooms.height).scaledAbout(magnification) { Offset(rooms.widths[index].toPx() / 2f, rooms.height.toPx() / 2f) }
                Box(standing.enlargedAsDrawn(growth::isGrown)) { option(item, isHeld) }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        // Gaps rounded one by one would add up.
        val placed = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        layout(constraints.constrainWidth(rooms.span.roundToPx()), constraints.constrainHeight(rooms.height.roundToPx())) {
            placed.forEachIndexed { index, piece -> placeAt(rooms.startOf(index).toPx(), piece, layoutDirection) }
        }
    }
}

// Places a piece at a distance from the start edge.
private fun Placeable.PlacementScope.placeAt(start: Float, piece: Placeable, direction: LayoutDirection) {
    val pixel = floor(start)
    val past = if (direction == LayoutDirection.Ltr) start - pixel else pixel - start
    if (abs(past) < WholePixel) piece.placeRelative(pixel.toInt(), 0) else piece.placeRelativeWithLayer(pixel.toInt(), 0) { translationX = past }
}

/**
 * Remembers a drag answer that maps an option's index to [onDraggedTo]; it stays the same across recompositions, so a
 * gesture in progress is never restarted.
 *
 * @param T The type of an option.
 * @param options The options, in the order they stand.
 * @param onDraggedTo Invoked with the option a drag ends over, or `null` to follow no drag.
 * @return The answer, or `null` where the track follows no drag.
 */
@Composable
internal fun <T> rememberDragAnswer(options: List<T>, onDraggedTo: ((option: T) -> Unit)?): ((index: Int) -> Unit)? {
    val currentOptions by rememberUpdatedState(options)
    val currentAnswer by rememberUpdatedState(onDraggedTo)
    val follows = onDraggedTo != null
    return remember(follows) { if (follows) { index -> currentAnswer?.invoke(currentOptions[index]) } else null }
}

/**
 * Remembers the motion of a track's pill and keeps it under the held option, the pressed option or a dragging finger.
 *
 * @param presses The track's presses.
 * @param held The index of the held option, or a negative value for none.
 * @param rooms Where the options stand.
 * @param dynamics How the pill moves.
 * @param reduceMotion Whether motion is reduced.
 * @return The pill's motion.
 */
@Composable
internal fun rememberTrackedPillMotion(
    presses: GlassTrackPresses,
    held: Int,
    rooms: OptionRooms,
    dynamics: PillDynamics,
    reduceMotion: Boolean,
): GlassPillMotion {
    val motion = remember(presses) { GlassPillMotion(presses.finger) }
    val density = LocalDensity.current
    val pressed = presses.pressed
    val target = if (dynamics.followsPress && pressed in 0 until rooms.count) pressed else held
    val dragging = presses.dragging
    LaunchedEffect(target, dragging, rooms, dynamics, reduceMotion) {
        if (!dragging) motion.moveTo(target, rooms, dynamics, reduceMotion)
    }
    LaunchedEffect(presses, rooms, density, dynamics) {
        snapshotFlow { presses.dragX }
            .filter { !it.isNaN() }
            .collectLatest { x -> motion.follow(with(density) { x.toDp() }, rooms, dynamics.trail) }
    }
    LaunchedEffect(motion, reduceMotion, dynamics) { motion.followPress(dynamics.press, reduceMotion) }
    return motion
}

/**
 * The option a finger holds down on a track, read before the option's own press answers, so the pill can move under it
 * at once; and the track's layout the point is read against.
 *
 * @param keepsGrip Whether a dragged pill stays as far from the finger as it was when that landed, as the lens of a tab bar does;
 * otherwise, its middle goes under the finger.
 */
@Stable
internal class GlassTrackPresses(private val keepsGrip: Boolean = false) {

    /** Gets the finger on the options. */
    val finger: FingerTouch = FingerTouch()

    /** Gets the index of the option held down, or -1 for none. */
    var pressed by mutableIntStateOf(-1)
        private set

    /** Gets where a dragging finger draws the middle of the pill, from the first option's start, or NaN while no finger drags. */
    var dragX by mutableFloatStateOf(Float.NaN)
        private set

    /** Gets how far the last finger was drawn along the track, in pixels, back towards the start below 0; it is kept until another lands. */
    var drawn by mutableFloatStateOf(0f)
        private set

    /** Gets a value indicating whether a finger drags along the track. */
    val dragging: Boolean
        get() = !dragX.isNaN()

    private var rooms = OptionRooms(emptyList(), 0.dp, 0.dp)

    // From the finger that landed to the middle of its option.
    private var grip = 0.dp
    private var landedX = 0f
    private var inset = 0.dp
    private var density = Density(1f)

    /**
     * Records the track's layout.
     *
     * @param rooms Where the options stand.
     * @param inset The space between the track's edge and its options.
     * @param density The density the layout is measured at.
     */
    fun lay(rooms: OptionRooms, inset: Dp, density: Density) {
        this.rooms = rooms
        this.inset = inset
        this.density = density
    }

    /**
     * Holds the option under [x], measured from the track's edge.
     *
     * @param x The point's distance from the track's start edge.
     * @param uptimeMillis When the finger landed there.
     */
    fun press(x: Float, uptimeMillis: Long) {
        landedX = x
        drawn = 0f
        val landed = alongRow(x)
        pressed = rooms.at(landed)
        grip = if (keepsGrip && pressed >= 0) rooms.centreOf(pressed) - landed else 0.dp
        if (pressed >= 0) finger.land(uptimeMillis)
    }

    /**
     * Moves the pill with a dragging finger at [x], measured from the track's edge.
     *
     * @param x The finger's distance from the track's start edge.
     */
    fun drag(x: Float) {
        drawn = x - landedX
        dragX = with(density) { (alongRow(x) + grip).toPx() }
    }

    /**
     * Releases the held option and any drag.
     *
     * @param uptimeMillis When the finger lifted, or `null` for one that went elsewhere.
     * @return The index of the option the drag ended over, or -1 where none was dragged or it ended between options.
     */
    fun release(uptimeMillis: Long?): Int {
        val over = if (dragging) rooms.nearest(with(density) { dragX.toDp() }) else -1
        pressed = -1
        dragX = Float.NaN
        finger.leave(uptimeMillis)
        return over
    }

    private fun alongRow(x: Float): Dp = with(density) { x.toDp() } - inset
}

/**
 * Sends the presses on the track to [presses] without consuming them; given [onDraggedTo], a finger moving past the touch slop
 * drags the pill.
 *
 * @param presses The track's presses.
 * @param onDraggedTo Invoked with the index of the option a drag ends over, or `null` to follow no drag.
 * @return The decorated modifier.
 */
internal fun Modifier.glassTrackPresses(presses: GlassTrackPresses, onDraggedTo: ((Int) -> Unit)?): Modifier =
    pointerInput(presses, onDraggedTo) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            presses.press(down.position.x, down.uptimeMillis)
            if (onDraggedTo == null) {
                presses.release(waitForUpOrCancellation(PointerEventPass.Initial)?.uptimeMillis)
            } else {
                val started = presses.pressed
                val over = presses.release(followDrag(down, presses))
                if (over >= 0 && over != started) onDraggedTo(over)
            }
        }
    }

/**
 * Drags the pill under the finger that went [down] once it moves past the touch slop, until it lifts.
 *
 * @param down The change the finger went down with.
 * @param presses The track's presses.
 * @return When it lifted, or `null` where it was taken away.
 */
private suspend fun AwaitPointerEventScope.followDrag(down: PointerInputChange, presses: GlassTrackPresses): Long? {
    var dragging = false
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
        if (change == null || !change.pressed) return change?.uptimeMillis
        dragging = dragging || abs(change.position.x - down.position.x) > viewConfiguration.touchSlop
        if (dragging) presses.drag(change.position.x)
    }
}

/**
 * Remembers what the glass reads of the pill: its rectangle as it slides, stretches and swells, its radius, opacity,
 * lens and lift.
 *
 * @param motion The pill's motion.
 * @param optionHeight The height of an option.
 * @param inset The space between the track's edge and its options.
 * @param shape The pill's shape.
 * @param style The material.
 * @param lifting How the pill lifts: within the track's glass or into a lens of its own.
 * @return The source the glass reads the pill from.
 */
@Composable
internal fun rememberGlassPillSource(
    motion: GlassPillMotion,
    optionHeight: Dp,
    inset: Dp,
    shape: Shape,
    style: QuvenGlassStyle,
    lifting: PillLifting,
): GlassPillSource {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(motion, density, layoutDirection, optionHeight, inset, shape, style, lifting) {
        GlassPillSource { _ ->
            val frame = motion.frame(optionHeight, density)
            val swell = motion.lift.coerceAtLeast(0f) * style.pressGrowth * PillPressShare * frame.restHeight / 2f
            val offset = with(density) { inset.toPx() }
            val rect = Rect(frame.left + offset - swell, frame.top + offset - swell, frame.right + offset + swell, frame.bottom + offset + swell)
            val radius = GlassForm.of(shape, rect.size, layoutDirection, density)?.topLeft ?: (rect.height / 2f)
            lifting.pill(motion, frame, rect, radius)
        }
    }
}

/**
 * Lays out the pill where its motion stands: a box that carries the pill's test tag in both materials and draws the
 * static pill where the track draws no Liquid Glass.
 *
 * @param motion The pill's motion.
 * @param optionHeight The height of an option.
 * @param tag The pill's test tag, or `null` for none.
 * @param drawsStaticPill Whether the box draws the static pill.
 * @param style The material.
 * @param shape The pill's shape.
 */
@Composable
internal fun GlassTrackPill(motion: GlassPillMotion, optionHeight: Dp, tag: String?, drawsStaticPill: Boolean, style: QuvenGlassStyle, shape: Shape) {
    Box(
        Modifier
            .standingAt { motion.frame(optionHeight, this).rect }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .then(if (drawsStaticPill) Modifier.graphicsLayer { alpha = motion.alpha.value }.quvenGlassPill(style, shape) else Modifier),
    )
}

/** The distance from a whole pixel under which a place counts as one. */
private const val WholePixel = 0.01f

/** The share of the material's press growth a pressed pill swells by, past the track it lies in. */
private const val PillPressShare = 2.5f
