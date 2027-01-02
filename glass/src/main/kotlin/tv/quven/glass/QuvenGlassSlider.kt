package tv.quven.glass

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Draws a slider as Apple's: a thin track filled up to the thumb, whose white thumb lifts into a lens of glass while it
 * is held or dragged and settles back once it is let go. The lens shows the track where it lies and bends
 * it at its rim. The thumb moves only under a drag that starts on it, as Apple's does, so a press elsewhere on
 * the track changes nothing; the arrow keys and a remote step it along.
 *
 * @param value The value the thumb stands at, within [valueRange].
 * @param onValueChange Invoked with each value the thumb is moved to.
 * @param modifier Modifier applied to the slider, which fills the width it is given.
 * @param enabled Whether the slider can be moved.
 * @param valueRange The values the slider spans.
 * @param steps The number of values between the two ends the thumb rests on, or 0 for any value.
 * @param onValueChangeFinished Invoked once a drag or a key press has moved the thumb, or `null` for nothing.
 * @param activeColor The colour of the track up to the thumb.
 * @param inactiveColor The colour of the track past the thumb, translucent over the page as Apple's is in its dark
 * appearance.
 * @param reduceMotion Whether motion is reduced: the thumb then stays a thumb while it is held.
 * @param interactionSource The source of the slider's focus, or `null` for one of its own.
 * @throws IllegalArgumentException [steps] is negative.
 */
@Composable
public fun QuvenGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = SliderActiveColor,
    inactiveColor: Color = SliderInactiveColor,
    reduceMotion: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    GlassSlider(
        value, onValueChange, modifier, enabled, SliderScale(valueRange, steps), onValueChangeFinished, activeColor,
        inactiveColor, reduceMotion, interactionSource, QuvenGlass.isLiquidSupported,
    )
}

/**
 * Draws a [QuvenGlassSlider], lifting its thumb into a lens only where [liquid] says the lens is drawn.
 *
 * @param value The value the thumb stands at.
 * @param onValueChange Invoked with each value the thumb is moved to.
 * @param modifier Modifier applied to the slider.
 * @param enabled Whether the slider can be moved.
 * @param scale The values the slider spans and the ones its thumb rests on.
 * @param onValueChangeFinished Invoked once a drag or a key press has moved the thumb, or `null` for nothing.
 * @param activeColor The colour of the track up to the thumb.
 * @param inactiveColor The colour of the track past the thumb.
 * @param reduceMotion Whether motion is reduced.
 * @param interactionSource The source of the slider's focus, or `null` for one of its own.
 * @param liquid Whether the thumb lifts into a lens; without Liquid Glass it stays a white thumb.
 */
@Composable
internal fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    scale: SliderScale,
    onValueChangeFinished: (() -> Unit)?,
    activeColor: Color,
    inactiveColor: Color,
    reduceMotion: Boolean,
    interactionSource: MutableInteractionSource?,
    liquid: Boolean,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val motion = remember { SliderThumbMotion() }
    val lifts = liquid && !reduceMotion
    LaunchedEffect(motion, lifts) { motion.lens.follow(motion.finger) { lifts && motion.finger.isDown } }
    val currentValue by rememberUpdatedState(value)
    val currentChange by rememberUpdatedState(onValueChange)
    val currentFinished by rememberUpdatedState(onValueChangeFinished)
    val handle = remember(scale) { SliderHandle(scale, { currentValue }, { currentChange(it) }, { currentFinished?.invoke() }) }
    Box(
        modifier
            .fillMaxWidth()
            .height(SliderHeight)
            .sliderValue(value, handle, enabled)
            .focusable(enabled, interactions)
            .sliderKeys(handle, enabled, rtl)
            .sliderDrag(handle, motion, enabled, rtl, glides = !reduceMotion)
            .dimmedUnless(enabled),
    ) {
        LensTrack(
            thumb = GlassLensThumb.Slider,
            lens = motion.lens,
            centre = { size -> Offset(sliderThumbCentre(size.width.toFloat(), scale.shareOf(value), rtl), size.height / 2f) },
            liquid = liquid,
        ) { drawSliderTrack(sliderThumbCentre(size.width, scale.shareOf(value), rtl), activeColor, inactiveColor, rtl) }
    }
}

/**
 * Represents a slider's value and the ways of moving it.
 *
 * @property scale The values the slider spans.
 * @property value Reads the value it stands at.
 * @property change Changes it.
 * @property finish Says that a change is over.
 */
private class SliderHandle(val scale: SliderScale, val value: () -> Float, val change: (Float) -> Unit, val finish: () -> Unit) {

    /**
     * Moves the thumb to [target] at once, as a finished change: a key press or an accessibility action.
     *
     * @param target The value asked for.
     */
    fun moveTo(target: Float) {
        val next = scale.snap(target)
        if (next == value()) return
        change(next)
        finish()
    }
}

private fun Modifier.sliderValue(value: Float, handle: SliderHandle, enabled: Boolean): Modifier = semantics {
    progressBarRangeInfo = ProgressBarRangeInfo(value, handle.scale.range, handle.scale.steps)
    if (!enabled) disabled()
    setProgress { target ->
        handle.moveTo(target)
        true
    }
}

private fun Modifier.sliderKeys(handle: SliderHandle, enabled: Boolean, rtl: Boolean): Modifier = onKeyEvent { event ->
    val direction = when (event.key) {
        Key.DirectionRight -> if (rtl) -1 else 1
        Key.DirectionLeft -> if (rtl) 1 else -1
        else -> 0
    }
    if (!enabled || direction == 0) return@onKeyEvent false
    if (event.type == KeyEventType.KeyDown) handle.moveTo(handle.value() + direction * handle.scale.keyStep)
    true
}

// Only a drag that starts on the thumb moves it.
private fun Modifier.sliderDrag(handle: SliderHandle, motion: SliderThumbMotion, enabled: Boolean, rtl: Boolean, glides: Boolean): Modifier =
    pointerInput(handle, enabled, rtl, glides) {
        if (!enabled) return@pointerInput
        val scale = handle.scale
        coroutineScope {
            var glide: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val travel = size.width - GlassLensThumb.Slider.thumb.width.toPx()
                if (abs(down.position.x - sliderThumbCentre(size.width.toFloat(), scale.shareOf(handle.value()), rtl)) > ThumbReach.toPx() / 2f) return@awaitEachGesture
                glide?.cancel()
                val sharePerPixel = (if (rtl) -FingerShare else FingerShare) / travel
                val carry: (Float, Float) -> Unit = { by, lead -> handle.change(scale.valueAt(motion.dragBy(by * sharePerPixel, lead * sharePerPixel))) }
                motion.hold(scale.shareOf(handle.value()), down.uptimeMillis)
                val throws = try {
                    followDrag(down, ThumbHold.toPx(), carry)
                } finally {
                    motion.release(currentEvent.changes.firstOrNull()?.uptimeMillis)
                } ?: return@awaitEachGesture
                glide = launch {
                    try {
                        if (glides) glide(throws, carry)
                    } finally {
                        handle.finish()
                    }
                }
            }
        }
    }

/**
 * Represents how a finger lets a thumb go.
 *
 * @property speed The speed of the finger's last move, in pixels a second, however long it rested after; 0 where it was taken away.
 * @property lead How far ahead of the finger the thumb stood, in pixels.
 */
private class ThumbThrow(val speed: Float, val lead: Float)

/**
 * Carries the thumb along with the finger that went [down], once it has gone [hold], until it lifts. The thumb stands where the finger is
 * about to be, [ThumbLeadMillis] on.
 *
 * @param down The change the finger went down with.
 * @param hold The way the finger goes before the thumb sets off, in pixels; what lies short of the touch slop is no drag.
 * @param carry Moves the thumb by a distance of the finger's, ahead of it by another, both in pixels.
 * @return How the finger lets the thumb go, or `null` where it never dragged.
 */
private suspend fun AwaitPointerEventScope.followDrag(down: PointerInputChange, hold: Float, carry: (by: Float, lead: Float) -> Unit): ThumbThrow? {
    val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: return null
    val tracker = VelocityTracker().apply {
        addPointerInputChange(down)
        addPointerInputChange(start)
    }
    val path = FingerPath().apply {
        add(down.uptimeMillis, down.position.x)
        add(start.uptimeMillis, start.position.x)
    }
    fun hasGone(change: PointerInputChange) = abs(change.position.x - down.position.x) >= hold
    var follows = hasGone(start)
    var lead = 0f
    val lifted = horizontalDrag(start.id) { change ->
        tracker.addPointerInputChange(change)
        path.add(change.uptimeMillis, change.position.x)
        lead = path.onward(ThumbLeadMillis)
        carry(if (follows) change.positionChange().x else 0f, lead)
        follows = follows || hasGone(change)
        change.consume()
    }
    if (lifted) return ThumbThrow(tracker.calculateVelocity().x, lead)
    carry(0f, 0f)
    return ThumbThrow(0f, 0f)
}

// Lets a thrown thumb run on until its speed is spent.
private suspend fun glide(throws: ThumbThrow, carry: (by: Float, lead: Float) -> Unit) {
    var gone = 0f
    AnimationState(initialValue = 0f, initialVelocity = throws.speed - throws.lead / GlideReach).animateDecay(exponentialDecay(GlideFriction)) {
        carry(value - gone, throws.lead)
        gone = value
    }
}

// Where the thumb's middle stands across a slider [width] pixels wide.
private fun Density.sliderThumbCentre(width: Float, share: Float, rtl: Boolean): Float {
    val thumb = GlassLensThumb.Slider.thumb.width.toPx()
    val along = thumb / 2f + (width - thumb) * share
    return if (rtl) width - along else along
}

private fun DrawScope.drawSliderTrack(thumb: Float, activeColor: Color, inactiveColor: Color, rtl: Boolean) {
    val height = SliderTrackHeight.toPx()
    val top = (size.height - height) / 2f
    val radius = CornerRadius(height / 2f)
    drawRoundRect(inactiveColor, Offset(0f, top), Size(size.width, height), radius)
    drawRoundRect(activeColor, Offset(if (rtl) thumb else 0f, top), Size(if (rtl) size.width - thumb else thumb, height), radius)
}

/**
 * The values a slider spans and the ones its thumb rests on.
 *
 * @property range The values the slider spans.
 * @property steps The number of values between the two ends the thumb rests on, or 0 for any value.
 * @throws IllegalArgumentException [steps] is negative.
 */
@Stable
internal data class SliderScale(val range: ClosedFloatingPointRange<Float>, val steps: Int) {

    init {
        require(steps >= 0) { "A slider rests on no fewer than zero steps." }
    }

    /** Gets how far a key press moves the thumb: one step, or a tenth of the range for a slider without steps. */
    val keyStep: Float
        get() = span / if (steps > 0) steps + 1 else KeyStepsWithoutSteps

    private val span: Float
        get() = range.endInclusive - range.start

    /**
     * Returns where [value] stands along the track.
     *
     * @param value The value.
     * @return The share of the track, from 0 to 1.
     */
    fun shareOf(value: Float): Float = if (span <= 0f) 0f else ((value - range.start) / span).coerceIn(0f, 1f)

    /**
     * Returns the value the thumb rests on at [share] of the track.
     *
     * @param share The share of the track, from 0 to 1.
     * @return The value, on a step where the slider has steps.
     */
    fun valueAt(share: Float): Float = snap(range.start + span * share.coerceIn(0f, 1f))

    /**
     * Returns [value] held to the range and, where the slider has steps, moved to the nearest one.
     *
     * @param value The value.
     * @return The value the thumb rests on.
     */
    fun snap(value: Float): Float {
        val held = value.coerceIn(range)
        if (steps == 0 || span <= 0f) return held
        val step = span / (steps + 1)
        return (range.start + ((held - range.start) / step).roundToInt() * step).coerceIn(range)
    }

    private companion object {
        const val KeyStepsWithoutSteps = 10
    }
}

/**
 * Represents the hold on a slider's thumb: the finger that holds it, and the place a drag has moved it to, before the value it
 * stands at is snapped to a step.
 */
@Stable
internal class SliderThumbMotion {

    private var dragged by mutableFloatStateOf(0f)

    /** Gets how far the thumb lifts into its lens. */
    val lens: LensLift = LensLift()

    /** Gets the finger that holds the thumb. */
    val finger: FingerTouch = FingerTouch()

    /**
     * Holds the thumb where it stands.
     *
     * @param share Where the thumb stands, as a share of the track.
     * @param uptimeMillis When the finger landed on it.
     */
    fun hold(share: Float, uptimeMillis: Long) {
        dragged = share
        finger.land(uptimeMillis)
    }

    /**
     * Moves the held thumb by [share] of the track, no further than either end.
     *
     * @param share The distance, as a share of the track; positive towards the end.
     * @param lead How far ahead of that the thumb stands for now, as a share of the track.
     * @return Where the thumb stands now, as a share of the track.
     */
    fun dragBy(share: Float, lead: Float): Float {
        dragged = (dragged + share).coerceIn(0f, 1f)
        return (dragged + lead).coerceIn(0f, 1f)
    }

    /**
     * Lets the thumb go.
     *
     * @param uptimeMillis When the finger left it, or `null` where that is not known.
     */
    fun release(uptimeMillis: Long?) = finger.leave(uptimeMillis)
}

/** The colour of an Apple slider's track up to the thumb, in its dark appearance. */
internal val SliderActiveColor = Color(0xFF0091FF)

/** The colour of an Apple slider's track past the thumb, in its dark appearance: a pale fill over the page. */
internal val SliderInactiveColor = Color.White.copy(alpha = 0.1f)

/** The height of an Apple slider. */
internal val SliderHeight: Dp = 31.dp

/** The height of an Apple slider's track. */
private val SliderTrackHeight: Dp = 6.dp

/** The distance the thumb goes for each point of the finger's. */
private const val FingerShare = 0.926f

/** The time a held thumb stands ahead of its finger, in milliseconds. */
private const val ThumbLeadMillis = 35f

/** The way a thrown thumb goes past its finger, in seconds of the finger's speed. */
private const val GlideReach = 0.1f

/** The friction a thrown thumb runs out under, as a multiple of the platform's own, which spends a speed of 4.2 a second. */
private const val GlideFriction = 1f / (4.2f * GlideReach)

/** The way a finger goes before the thumb it holds sets off. */
private val ThumbHold: Dp = 20.dp

/** The width around the thumb's centre a finger takes the thumb from. */
private val ThumbReach: Dp = 44.dp
