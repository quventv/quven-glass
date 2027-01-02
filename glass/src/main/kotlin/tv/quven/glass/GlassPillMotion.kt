package tv.quven.glass

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val SquashPerStretch = 0.35f
private const val MaxSquash = 0.22f
private const val LensPerStretch = 0.5f
private const val PillFadeMillis = 250
private const val TravelRiseMillis = 60

// The lift of a tapped lens relative to a held one.
private const val TravelLift = 0.6f

// The share of the way left when the lens settles.
private const val TravelLanding = 0.1f
private const val TravelSettleDamping = 0.9f
private const val TravelSettleStiffness = 1500f

/**
 * Specifies the stiffness of a pill's two edges, as shares of the slide spring's.
 *
 * @property leading The share the edge leading the move slides on.
 * @property trailing The share the edge trailing the move slides on.
 */
internal class PillEdges(val leading: Float, val trailing: Float) {

    /**
     * Returns the stiffness an edge slides on.
     *
     * @param stiffness The stiffness of the material's slide spring.
     * @param leads Whether the edge leads the move.
     * @return The edge's stiffness.
     */
    fun stiffness(stiffness: Float, leads: Boolean): Float = stiffness * if (leads) leading else trailing

    companion object {
        /** Gets edges that slide together, so the pill keeps its width. */
        val Together: PillEdges = PillEdges(leading = 1f, trailing = 1f)

        /** Gets a leading edge that runs ahead and a trailing one that follows, so the pill stretches on its way. */
        val Stretching: PillEdges = PillEdges(leading = 1.23f, trailing = 0.8f)
    }
}

/**
 * Specifies the springs of a pill: the one it slides on, shared between its edges, and those of its press.
 *
 * @property damping The damping ratio of the slide's spring.
 * @property stiffness The stiffness of the slide's spring.
 * @property edges How the pill's two edges share the slide.
 * @property press The springs the press rises and falls on.
 * @property delayMillis How long after the finger the pill sets off for another option, in milliseconds.
 * @property arrival The distance from its option at which the pill counts as arrived.
 * @property followsPress Whether the pill sets off for an option as a finger goes down on it, as the lens of a tab bar does;
 * otherwise, it does once the option is chosen.
 * @property trail The spring the pill trails a dragging finger on, or `null` where it stays under it.
 */
internal class PillDynamics(
    val damping: Float,
    val stiffness: Float,
    val edges: PillEdges,
    val press: PressSprings,
    val delayMillis: Int = 0,
    val arrival: Dp = 8.dp,
    val followsPress: Boolean = true,
    val trail: AnimationSpec<Float>? = null,
) {

    /**
     * Returns the animation an edge of the pill slides on.
     *
     * @param leads Whether the edge leads the move.
     * @return The animation.
     */
    fun slide(leads: Boolean): AnimationSpec<Float> = spring<Float>(damping, edges.stiffness(stiffness, leads)).after(delayMillis)
}

/**
 * Returns the height a stretched pill keeps, as a share of its resting height: the further it stretches, the thinner it
 * draws.
 *
 * @param width The pill's width.
 * @param restWidth The pill's resting width.
 * @return The share, from `1 - 0.22` to 1.
 */
internal fun pillSquash(width: Float, restWidth: Float): Float {
    if (restWidth <= 0f) return 1f
    return 1f - ((width / restWidth - 1f) * SquashPerStretch).coerceIn(0f, MaxSquash)
}

/**
 * Returns how far the pill acts as a lens: fully while pressed, and in proportion to its stretch while it moves.
 *
 * @param width The pill's width.
 * @param restWidth The pill's resting width.
 * @param press How far the pill is pressed, from 0 to 1.
 * @return The lens, from 0 to 1.
 */
internal fun pillLens(width: Float, restWidth: Float, press: Float): Float {
    val stretch = if (restWidth <= 0f) 0f else ((width / restWidth - 1f) * LensPerStretch).coerceIn(0f, 1f)
    return max(press.coerceIn(0f, 1f), stretch)
}

/**
 * Represents the bounds of the pill at one frame, in pixels from the first option's start.
 *
 * @property left The pill's start edge.
 * @property right The pill's end edge.
 * @property top The top of the pill as drawn, thinned by its stretch.
 * @property bottom The foot of the pill as drawn.
 * @property restWidth The pill's width at rest.
 * @property restHeight The pill's height at rest, the height of an option.
 * @property density The pixels of a dp at that frame.
 */
internal data class PillFrame(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val restWidth: Float,
    val restHeight: Float,
    val density: Float = 1f,
) {

    /** Gets the rectangle the pill is drawn in. */
    val rect: Rect
        get() = Rect(left, top, right, bottom)
}

/**
 * The motion of the pill of a [QuvenGlassSegmentedTrack]: its two edges, in density-independent pixels from the first
 * option's start, its opacity, its press, and the lift it travels on: moving to another option, the pill rises into a
 * magnifying lens, slides there and settles back into a platter, however short the press that moved it.
 *
 * @property finger The finger on the track, which the pill's movements are counted from.
 */
@Stable
internal class GlassPillMotion(val finger: FingerTouch = FingerTouch()) {

    /** Gets the pill's start edge. */
    val start = TimedValue(0f)

    /** Gets the pill's end edge. */
    val end = TimedValue(0f)

    /** Gets the width the pill rests at, that of the option it holds, or one between two on its way from one to the other. */
    val rest = TimedValue(0f)

    /** Gets the pill's opacity. */
    val alpha = TimedValue(0f)

    /** Gets how far the pill is pressed. */
    val press = TimedValue(0f)

    /** Gets how far the pill is lifted for its travel to another option. */
    val travel = TimedValue(0f)

    /** Gets how far the pill is lifted, by a press or for its travel; below 0 while a press springs back past rest. */
    val lift: Float
        get() = maxOf(press.value, travel.value)

    /** Gets how far the pill has travelled in all, drawn or by itself, in density-independent pixels, back towards the start taken off. */
    val travelled: Float
        get() = middle - placedAt

    private val middle: Float
        get() = (start.value + end.value) / 2f

    // Where the pill would stand had it only been placed.
    private var placedAt by mutableFloatStateOf(0f)

    /** Gets a value indicating whether the pill goes to another option by itself and is not yet within sight of it. */
    val isCrossing: Boolean
        get() = end.isRunning && !isDrawn && abs(end.targetValue - end.value) > arrival.value

    /**
     * Returns a value indicating whether the pill crosses by itself under a [lens] that does not stand yet, whose body goes along with it.
     *
     * @param lens The lens the pill lifts into.
     * @return Whether the body goes along, rather than is thrown about.
     */
    fun carriesBodyOf(lens: LensLift): Boolean = isCrossing && !lens.isStanding

    // The last finger drew the pill rather than tapped an option.
    private val isDrawn: Boolean
        get() = drawnSince != null && drawnSince == finger.landedAt

    private var drawnSince: Long? = null

    private var arrival = 0.dp
    private var placed = false
    private var asked = false

    /**
     * Returns where the pill stands at this frame, its height thinned by its stretch.
     *
     * @param height The height of an option.
     * @param density The density the frame is measured at.
     * @return The frame.
     */
    fun frame(height: Dp, density: Density): PillFrame = with(density) {
        val left = start.value.dp.toPx()
        val right = end.value.dp.toPx()
        val restWidth = rest.value.dp.toPx()
        val restHeight = height.toPx()
        val drawn = restHeight * pillSquash(right - left, restWidth)
        val top = (restHeight - drawn) / 2f
        PillFrame(left, right, top, top + drawn, restWidth, restHeight, this.density)
    }

    /**
     * Moves the pill with a dragging finger, within the row of options, as wide as the option it passes.
     *
     * @param centre Where the finger draws the middle of the pill, from the first option's start.
     * @param rooms Where the options stand.
     * @param trail The spring it trails the finger on, or `null` to stay under it.
     */
    suspend fun follow(centre: Dp, rooms: OptionRooms, trail: AnimationSpec<Float>? = null) {
        val over = rooms.nearest(centre).takeIf { it >= 0 } ?: return
        val width = rooms.widths[over]
        val from = (centre - width / 2f).coerceIn(0.dp, maxOf(0.dp, rooms.span - width))
        val found = !isDrawn
        drawnSince = finger.landedAt
        placed = true
        asked = true
        alpha.snapTo(1f)
        when {
            trail != null -> trail(from.value, width.value, trail)
            found -> place(from.value, width.value)
            else -> stand(from.value, width.value)
        }
    }

    private suspend fun trail(from: Float, width: Float, on: AnimationSpec<Float>): Unit = coroutineScope {
        launch { start.animateTo(from, on) }
        launch { rest.animateTo(width, on) }
        end.animateTo(from + width, on)
    }

    // Stands the pill somewhere without counting it as travelled.
    private suspend fun place(from: Float, width: Float) {
        val stood = middle
        stand(from, width)
        placedAt += middle - stood
    }

    private suspend fun stand(from: Float, width: Float) {
        start.snapTo(from)
        end.snapTo(from + width)
        rest.snapTo(width)
    }

    /**
     * Presses the pill while the finger is down, and lets it rise after; runs until cancelled.
     *
     * @param springs The springs the press rises and falls on.
     * @param reduceMotion Whether motion is reduced.
     */
    suspend fun followPress(springs: PressSprings, reduceMotion: Boolean): Unit = snapshotFlow { finger.isDown }.collectLatest { held ->
        press.animateTo(if (held) 1f else 0f, springs.spec(held, reduceMotion), since = finger.movedAt)
    }

    // Brings the travel's lift back to rest.
    private suspend fun settleTravel() {
        if (travel.value != 0f) travel.animateTo(0f, spring(TravelSettleDamping, TravelSettleStiffness))
    }

    /**
     * Moves the pill to option [index], or fades it where it stands for a negative index.
     *
     * @param index The option's index, or a negative value for none.
     * @param rooms Where the options stand.
     * @param dynamics How the pill moves.
     * @param reduceMotion Whether motion is reduced, which fades the pill out and in at its new place.
     */
    suspend fun moveTo(index: Int, rooms: OptionRooms, dynamics: PillDynamics, reduceMotion: Boolean): Unit = coroutineScope {
        arrival = dynamics.arrival
        // The first position is taken without animation.
        val first = !asked
        asked = true
        if (index < 0) {
            launch { settleTravel() }
            alpha.animateTo(0f, tween(PillFadeMillis))
            return@coroutineScope
        }
        val width = rooms.widths[index].value
        val toStart = rooms.startOf(index).value
        val toEnd = toStart + width
        if (!placed) {
            placed = true
            place(toStart, width)
            if (first) alpha.snapTo(1f) else alpha.animateTo(1f, tween(PillFadeMillis))
            return@coroutineScope
        }
        if (reduceMotion) {
            travel.snapTo(0f)
            if (start.value != toStart || end.value != toEnd) {
                if (alpha.value > 0f) alpha.animateTo(0f, tween(ReducedMotionFadeMillis / 2))
                place(toStart, width)
            }
            alpha.animateTo(1f, tween(ReducedMotionFadeMillis / 2))
            return@coroutineScope
        }
        val forward = toStart >= start.value
        val moves = start.value != toStart || end.value != toEnd
        val since = finger.movedAt
        launch { alpha.animateTo(1f, tween(PillFadeMillis)) }
        launch {
            if (moves) {
                val distance = abs(toEnd - end.value)
                travel.animateTo(TravelLift, tween(TravelRiseMillis, easing = FastOutSlowInEasing), since)
                // The lens settles once the pill has nearly arrived.
                snapshotFlow { abs(toEnd - end.value) <= distance * TravelLanding }.first { it }
            }
            // Settles here too when a newer move cancels this one.
            settleTravel()
        }
        launch { start.animateTo(toStart, dynamics.slide(leads = !forward), since) }
        launch { rest.animateTo(width, dynamics.slide(leads = forward), since) }
        end.animateTo(toEnd, dynamics.slide(leads = forward), since)
    }
}
